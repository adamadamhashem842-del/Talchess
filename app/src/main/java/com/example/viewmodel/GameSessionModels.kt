package com.example.viewmodel

import androidx.compose.runtime.Immutable
import com.example.chess.AnnotationColor
import com.example.chess.BoardAnnotations
import com.example.chess.BoardTheme
import com.example.chess.BotCatalog
import com.example.chess.BotDifficulty
import com.example.chess.ChessBot
import com.example.chess.ChessEngine
import com.example.chess.ChessMove
import com.example.chess.ChessPosition
import com.example.chess.GameOutcome
import com.example.chess.PieceColor
import com.example.chess.Square
import com.example.coach.CoachCatalog
import com.example.coach.GrandmasterCoach
import com.example.coach.VoicelineTrigger
import com.example.puzzles.ChessPuzzle
import com.example.puzzles.PuzzleRepository

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class PlayMode {
    BOT,
    PASS_AND_PLAY,
    ONLINE
}

@Immutable
data class ActiveGameState(
    val mode: PlayMode = PlayMode.BOT,
    val matchId: String? = null,
    val position: ChessPosition = ChessEngine.initialPosition(),
    val playerColor: PieceColor = PieceColor.WHITE,
    val flipped: Boolean = false,
    val selectedSquare: Square? = null,
    val legalMovesForSelection: List<ChessMove> = emptyList(),
    val pendingPromotionMoves: List<ChessMove> = emptyList(),
    val lastMoveFrom: Square? = null,
    val lastMoveTo: Square? = null,
    val pgnMoves: List<String> = emptyList(),
    val positionCounts: Map<String, Int> = mapOf(ChessEngine.initialPosition().boardHashKey() to 1),
    val outcome: GameOutcome = GameOutcome.ONGOING,
    val resultReason: String = "",
    val opponentName: String = BotCatalog.defaultBot.name,
    val opponentRating: Int = BotCatalog.defaultBot.elo,
    val botDifficulty: BotDifficulty = BotDifficulty.CLUB,
    val botCoach: GrandmasterCoach = CoachCatalog.tal,
    val activeBot: ChessBot? = BotCatalog.defaultBot,
    val botBanter: String? = BotCatalog.defaultBot.openingLine,
    val isBotThinking: Boolean = false,
    val whiteTimeMs: Long = 300_000L,
    val blackTimeMs: Long = 300_000L,
    val timeControlSec: Int = 300,
    val drawOfferByUid: String = "",
    val resultRecorded: Boolean = false,
    val annotations: BoardAnnotations = BoardAnnotations(),
    val arrowModeEnabled: Boolean = false,
    val activeAnnotationColor: AnnotationColor = AnnotationColor.EMERALD
)

@Immutable
data class PuzzleSessionState(
    val currentIndex: Int = 0,
    val puzzle: ChessPuzzle = PuzzleRepository.puzzles.first(),
    val position: ChessPosition = ChessEngine.fromFen(PuzzleRepository.puzzles.first().fen),
    val moveStepIndex: Int = 0,
    val selectedSquare: Square? = null,
    val legalMovesForSelection: List<ChessMove> = emptyList(),
    val lastMoveFrom: Square? = null,
    val lastMoveTo: Square? = null,
    val statusMessage: String = "Find the best tactical move!",
    val isSolved: Boolean = false,
    val isWrongAttempt: Boolean = false,
    val showHint: Boolean = false,
    val localPuzzleRating: Int = 1000,
    val localStreak: Int = 0,
    val localSolvedCount: Int = 0,
    val annotations: BoardAnnotations = BoardAnnotations(),
    val arrowModeEnabled: Boolean = false,
    val activeAnnotationColor: AnnotationColor = AnnotationColor.EMERALD
)

@Immutable
data class CoachUiState(
    val activeCoach: GrandmasterCoach = CoachCatalog.tal,
    val currentVoiceline: String = CoachCatalog.pickVoiceline(CoachCatalog.tal, VoicelineTrigger.GREETING),
    val isAiCommentary: Boolean = false,
    val isAutoLiveAiEnabled: Boolean = true,
    val isAiLoading: Boolean = false,
    val aiError: String? = null,
    val postGameReview: String? = null,
    val isReviewLoading: Boolean = false,
    val puzzleExplanation: String? = null,
    val isPuzzleExplainLoading: Boolean = false
)

data class MatchmakingState(
    val isSearching: Boolean = false,
    val selectedTimeControlSec: Int = 300,
    val statusText: String = "",
    val error: String? = null
)

data class AppearanceState(
    val boardTheme: BoardTheme = BoardTheme.TOURNAMENT_EMERALD,
    val darkTheme: Boolean = true
)
