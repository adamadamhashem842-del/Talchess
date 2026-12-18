package com.example.data

import android.content.Context
import com.example.R
import com.example.chess.ChessEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.max

sealed interface MatchmakingOutcome {
    data object Waiting : MatchmakingOutcome
    data class Matched(val matchId: String) : MatchmakingOutcome
}

class ChessCloudRepository(
    private val db: FirebaseFirestore
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth get() = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun sanitizeName(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        return if (trimmed.isEmpty()) "Chess Player" else trimmed.take(40)
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user profile observation." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(userId: String, displayName: String?): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val ref = db.collection("users").document(uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to sanitizeName(displayName),
                    "rating" to 1200L,
                    "puzzleRating" to 1000L,
                    "gamesPlayed" to 0L,
                    "wins" to 0L,
                    "losses" to 0L,
                    "draws" to 0L,
                    "puzzlesSolved" to 0L,
                    "puzzleStreak" to 0L,
                    "favoriteCoachId" to "tal",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateFavoriteCoach(userId: String, coachId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val safeCoachId = coachId.trim().take(32).ifBlank { "tal" }
            db.collection("users").document(uid).update(
                mapOf(
                    "favoriteCoachId" to safeCoachId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordPuzzleSolve(userId: String, solved: Boolean, puzzleRating: Int): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val userRef = db.collection("users").document(uid)
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val currentRating = (snap.getLong("puzzleRating") ?: 1000L).toInt()
                val currentSolved = snap.getLong("puzzlesSolved") ?: 0L
                val currentStreak = snap.getLong("puzzleStreak") ?: 0L

                val delta = if (solved) {
                    val diff = ((puzzleRating - currentRating) / 50).coerceIn(-6, 18)
                    (12 + diff).coerceIn(6, 30)
                } else {
                    -10
                }
                val newRating = (currentRating + delta).coerceIn(100, 3500).toLong()
                val newSolved = if (solved) currentSolved + 1L else currentSolved
                val newStreak = if (solved) currentStreak + 1L else 0L

                tx.update(
                    userRef,
                    mapOf(
                        "puzzleRating" to newRating,
                        "puzzlesSolved" to newSolved,
                        "puzzleStreak" to newStreak,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordMatchOutcomeOnProfile(userId: String, outcome: String, isOnlineRated: Boolean): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val userRef = db.collection("users").document(uid)
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val currentRating = (snap.getLong("rating") ?: 1200L).toInt()
                val gamesPlayed = (snap.getLong("gamesPlayed") ?: 0L) + 1L
                val wins = (snap.getLong("wins") ?: 0L) + if (outcome == "win") 1L else 0L
                val losses = (snap.getLong("losses") ?: 0L) + if (outcome == "loss") 1L else 0L
                val draws = (snap.getLong("draws") ?: 0L) + if (outcome == "draw") 1L else 0L

                val ratingDelta = if (isOnlineRated) {
                    when (outcome) {
                        "win" -> 18
                        "loss" -> -15
                        else -> 2
                    }
                } else {
                    0
                }
                val newRating = (currentRating + ratingDelta).coerceIn(100, 3500).toLong()

                tx.update(
                    userRef,
                    mapOf(
                        "rating" to newRating,
                        "gamesPlayed" to gamesPlayed,
                        "wins" to wins,
                        "losses" to losses,
                        "draws" to draws,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeGameHistory(userId: String): Flow<List<GameRecord>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user history observation." }
        val path = "users/$uid/game_history"
        emitAll(
            db.collection("users").document(uid).collection("game_history")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(GameRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveGameRecord(
        userId: String,
        opponentName: String,
        mode: String,
        playerColor: String,
        outcome: String,
        resultReason: String,
        pgnMoves: List<String>,
        finalFen: String,
        coachId: String
    ): Result<Unit> {
        var docPath = "users/$userId/game_history"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val docRef = db.collection("users").document(uid).collection("game_history").document()
            docPath = docRef.path
            val safeMoves = pgnMoves.take(500)
            val payload = mapOf(
                "userId" to uid,
                "opponentName" to opponentName.trim().take(50).ifBlank { "Opponent" },
                "mode" to if (mode in listOf("online", "bot", "pass_and_play")) mode else "bot",
                "playerColor" to if (playerColor == "b") "b" else "w",
                "outcome" to if (outcome in listOf("win", "loss", "draw")) outcome else "draw",
                "resultReason" to resultReason.trim().take(40).ifBlank { "completed" },
                "movesCount" to safeMoves.size.toLong().coerceIn(0L, 600L),
                "pgnMoves" to safeMoves,
                "finalFen" to finalFen.take(160),
                "coachId" to coachId.take(32).ifBlank { "tal" },
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinOrCreateMatchmaking(
        userId: String,
        displayName: String,
        rating: Long,
        timeControlSec: Int
    ): Result<MatchmakingOutcome> {
        val validTc = if (timeControlSec in listOf(180, 300, 600)) timeControlSec else 300
        val cleanName = sanitizeName(displayName)
        val safeRating = rating.coerceIn(100L, 3500L)

        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }

            // Clean up any stale queue ticket for self first
            try {
                db.collection("match_queue").document(uid).delete().await()
            } catch (_: Exception) {
            }

            // Look for waiting opponent with matching time control
            val candidates = db.collection("match_queue")
                .whereEqualTo("status", "waiting")
                .whereEqualTo("timeControlSec", validTc.toLong())
                .limit(6)
                .get()
                .await()

            val opponentDoc = candidates.documents.firstOrNull { doc ->
                doc.id != uid && doc.getString("userId") != uid
            }

            if (opponentDoc != null) {
                val matchedRoomId = db.runTransaction { tx ->
                    val freshOpponent = tx.get(opponentDoc.reference)
                    if (!freshOpponent.exists() || freshOpponent.getString("status") != "waiting") {
                        return@runTransaction null
                    }
                    val oppUid = freshOpponent.getString("userId") ?: return@runTransaction null
                    if (oppUid == uid) return@runTransaction null
                    val oppName = sanitizeName(freshOpponent.getString("displayName"))
                    val oppRating = (freshOpponent.getLong("rating") ?: 1200L).coerceIn(100L, 3500L)

                    val roomRef = db.collection("match_rooms").document()
                    val initialMs = validTc * 1000L
                    val roomPayload = mapOf(
                        "whiteId" to oppUid,
                        "blackId" to uid,
                        "whiteName" to oppName,
                        "blackName" to cleanName,
                        "whiteRating" to oppRating,
                        "blackRating" to safeRating,
                        "memberUids" to listOf(oppUid, uid),
                        "fen" to ChessEngine.STARTING_FEN,
                        "pgnMoves" to emptyList<String>(),
                        "lastMove" to "",
                        "turn" to "w",
                        "status" to "active",
                        "timeControlSec" to validTc.toLong(),
                        "whiteTimeMs" to initialMs,
                        "blackTimeMs" to initialMs,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    tx.set(roomRef, roomPayload)
                    tx.update(
                        opponentDoc.reference,
                        mapOf(
                            "status" to "matched",
                            "matchId" to roomRef.id,
                            "opponentName" to cleanName,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    roomRef.id
                }.await()

                if (matchedRoomId != null) {
                    return Result.success(MatchmakingOutcome.Matched(matchedRoomId))
                }
            }

            // Enqueue self
            val ticketPayload = mapOf(
                "userId" to uid,
                "displayName" to cleanName,
                "rating" to safeRating,
                "timeControlSec" to validTc.toLong(),
                "status" to "waiting",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("match_queue").document(uid).set(ticketPayload).await()
            Result.success(MatchmakingOutcome.Waiting)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "match_queue/$userId")
            Result.failure(e)
        }
    }

    fun observeMyQueueTicket(userId: String): Flow<MatchQueueTicket?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user queue observation." }
        val path = "match_queue/$uid"
        emitAll(
            db.collection("match_queue").document(uid)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(MatchQueueTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun cancelMatchmaking(userId: String): Result<Unit> {
        val path = "match_queue/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            db.collection("match_queue").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeActiveMatchRooms(userId: String): Flow<List<MatchRoom>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user match list observation." }
        val path = "match_rooms"
        emitAll(
            db.collection("match_rooms")
                .whereArrayContains("memberUids", uid)
                .limit(10)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMatchRoom(matchId: String): Flow<MatchRoom?> = flow {
        val uid = requireUserId()
        val path = "match_rooms/$matchId"
        emitAll(
            db.collection("match_rooms").document(matchId)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(MatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun submitOnlineMove(
        matchId: String,
        newFen: String,
        newPgnMoves: List<String>,
        lastMoveUci: String,
        nextTurn: String,
        whiteTimeMs: Long,
        blackTimeMs: Long,
        isFinished: Boolean,
        winnerId: String?,
        resultReason: String?
    ): Result<Unit> {
        val path = "match_rooms/$matchId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any?>(
                "fen" to newFen.take(160),
                "pgnMoves" to newPgnMoves.take(500),
                "lastMove" to lastMoveUci.take(10),
                "turn" to if (nextTurn == "b") "b" else "w",
                "whiteTimeMs" to max(0L, whiteTimeMs).coerceAtMost(3_600_000L),
                "blackTimeMs" to max(0L, blackTimeMs).coerceAtMost(3_600_000L),
                "drawOfferBy" to "",
                "status" to if (isFinished) "finished" else "active",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isFinished) {
                updates["winnerId"] = winnerId ?: ""
                updates["resultReason"] = (resultReason ?: "completed").take(40)
            }
            @Suppress("UNCHECKED_CAST")
            val cleanUpdates = updates.filterValues { it != null } as Map<String, Any>
            db.collection("match_rooms").document(matchId).update(cleanUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun finishOnlineMatch(
        matchId: String,
        winnerId: String,
        resultReason: String
    ): Result<Unit> {
        val path = "match_rooms/$matchId"
        return try {
            requireUserId()
            db.collection("match_rooms").document(matchId).update(
                mapOf(
                    "status" to "finished",
                    "winnerId" to winnerId,
                    "resultReason" to resultReason.take(40),
                    "drawOfferBy" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDrawOffer(matchId: String, offerByUidOrEmpty: String): Result<Unit> {
        val path = "match_rooms/$matchId"
        return try {
            requireUserId()
            db.collection("match_rooms").document(matchId).update(
                mapOf(
                    "drawOfferBy" to offerByUidOrEmpty,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
