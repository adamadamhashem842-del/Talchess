package com.example.coach

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "AiCoachRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class AiCoachRepository {
    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        systemPersona: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content { text(systemPersona) }
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun runWithFallback(
        systemPersona: String,
        prompt: String,
        onStreamChunk: (String) -> Unit
    ): String {
        val primary by lazy {
            createModel("gemini-4-hydrogen", ThinkingLevel.LOW, systemPersona)
        }
        val fallback by lazy {
            createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemPersona)
        }

        suspend fun streamFrom(model: GenerativeModel): String {
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamChunk(buffer.toString())
                }
            }
            return buffer.toString()
        }

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { streamFrom(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { streamFrom(fallback) }
    }

    suspend fun generateLivePositionComment(
        coach: GrandmasterCoach,
        fen: String,
        recentSanMoves: List<String>,
        playerColorName: String,
        positionContext: String = "",
        triggerReason: String = "manual analysis request",
        onPartial: (String) -> Unit = {}
    ): Result<String> {
        return try {
            val movesText = if (recentSanMoves.isEmpty()) "Opening position" else recentSanMoves.takeLast(14).joinToString(" ")
            val talDramaNote = if (coach.id == "tal") {
                "Lean strongly into Mikhail Tal's poetic, electric, dramatic style (metaphors of fire, lightning, dark forests, king hunts, and bold intuition) while staying 100% grounded in the real position below."
            } else {
                "Stay vividly in your Grandmaster character while staying 100% grounded in the real position below."
            }
            val contextBlock = if (positionContext.isNotBlank()) "Board telemetry: $positionContext\n" else ""
            val prompt = """
                Trigger moment: $triggerReason
                Current board FEN: $fen
                $contextBlock Recent SAN moves: $movesText
                The user is playing $playerColorName.
                $talDramaNote
                Deliver a dramatic, concrete, in-character commentary (2-3 punchy sentences max) reacting specifically to the king safety, tactical tension, or attacking plan on this exact board right now.
            """.trimIndent()
            val text = runWithFallback(coach.aiSystemPersona, prompt, onPartial)
            if (text.isBlank()) Result.failure(IllegalStateException("Coach returned an empty reply."))
            else Result.success(text.trim())
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Live coach commentary timed out", e)
            Result.failure(Exception("Coach commentary timed out. Please try again.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Live coach commentary failed", e)
            Result.failure(e)
        }
    }

    suspend fun generatePostGameReview(
        coach: GrandmasterCoach,
        pgnMoves: List<String>,
        finalFen: String,
        outcomeDescription: String,
        playerColorName: String,
        onPartial: (String) -> Unit = {}
    ): Result<String> {
        return try {
            val movesList = if (pgnMoves.isEmpty()) "No moves recorded" else pgnMoves.joinToString(" ")
            val prompt = """
                Review this completed chess game for the user (who played $playerColorName):
                Outcome: $outcomeDescription
                Moves (SAN): $movesList
                Final FEN: $finalFen
                Provide a crisp, inspiring Grandmaster post-game review in character:
                1) One key strength in their play
                2) The decisive turning point or tactical theme
                3) One actionable training tip for their next game.
            """.trimIndent()
            val text = runWithFallback(coach.aiSystemPersona, prompt, onPartial)
            if (text.isBlank()) Result.failure(IllegalStateException("Coach returned an empty review."))
            else Result.success(text.trim())
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Post-game review timed out", e)
            Result.failure(Exception("Post-game review timed out. Please try again.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Post-game review failed", e)
            Result.failure(e)
        }
    }

    suspend fun explainPuzzleTactic(
        coach: GrandmasterCoach,
        puzzleTitle: String,
        theme: String,
        fen: String,
        solutionUci: List<String>,
        onPartial: (String) -> Unit = {}
    ): Result<String> {
        return try {
            val prompt = """
                Explain the tactical idea behind the puzzle "$puzzleTitle" (Theme: $theme).
                Position FEN: $fen
                Winning UCI move sequence: ${solutionUci.joinToString(" -> ")}
                In 2-3 clear, exciting sentences in character, explain why the first move works and what tactical motif decides the position.
            """.trimIndent()
            val text = runWithFallback(coach.aiSystemPersona, prompt, onPartial)
            if (text.isBlank()) Result.failure(IllegalStateException("Coach returned an empty explanation."))
            else Result.success(text.trim())
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Puzzle explanation timed out", e)
            Result.failure(Exception("Coach explanation timed out. Please try again.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Puzzle explanation failed", e)
            Result.failure(e)
        }
    }
}
