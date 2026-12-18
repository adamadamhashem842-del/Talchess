package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.chess.AnnotationColor
import com.example.chess.BoardTheme
import com.example.chess.BotCatalog
import com.example.chess.BotDifficulty
import com.example.chess.ChessBot
import com.example.chess.ChessBotEngine
import com.example.chess.ChessEngine
import com.example.chess.ChessMove
import com.example.chess.GameOutcome
import com.example.chess.MoveEvaluation
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.Square
import com.example.coach.CoachCatalog
import com.example.coach.CoachVoiceManager
import com.example.coach.GrandmasterCoach
import com.example.coach.VoicelineTrigger
import com.example.puzzles.PuzzleRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Purely local offline ViewModel used when user enters Offline Practice Mode
 * without signing in — makes zero Firestore or network calls.
 */
class OfflinePracticeViewModel(
    val voiceManager: CoachVoiceManager
) : ViewModel() {

    private val _gameState = MutableStateFlow(ActiveGameState())
    val gameState: StateFlow<ActiveGameState> = _gameState.asStateFlow()

    private val _puzzleState = MutableStateFlow(PuzzleSessionState())
    val puzzleState: StateFlow<PuzzleSessionState> = _puzzleState.asStateFlow()

    private val _coachState = MutableStateFlow(CoachUiState())
    val coachState: StateFlow<CoachUiState> = _coachState.asStateFlow()

    private val _boardTheme = MutableStateFlow(BoardTheme.TOURNAMENT_EMERALD)
    val boardTheme: StateFlow<BoardTheme> = _boardTheme.asStateFlow()

    private var botJob: Job? = null
    private var clockJob: Job? = null

    init {
        startChessBotGame(BotCatalog.defaultBot, PieceColor.WHITE)
    }

    fun setBoardTheme(theme: BoardTheme) {
        _boardTheme.value = theme
    }

    fun selectCoach(coach: GrandmasterCoach) {
        val line = CoachCatalog.pickVoiceline(coach, VoicelineTrigger.GREETING)
        _coachState.update { it.copy(activeCoach = coach, currentVoiceline = line) }
        voiceManager.speak(line, coach)
    }

    fun replayVoiceline() {
        val st = _coachState.value
        voiceManager.speak(st.currentVoiceline, st.activeCoach)
    }

    fun replayBotBanter() {
        val gs = _gameState.value
        val bot = gs.activeBot ?: return
        val line = gs.botBanter ?: return
        voiceManager.speakBot(line, bot, flushQueue = true)
    }

    fun toggleGameArrowMode() {
        _gameState.update { it.copy(arrowModeEnabled = !it.arrowModeEnabled) }
    }

    fun selectGameAnnotationColor(color: AnnotationColor) {
        _gameState.update { it.copy(activeAnnotationColor = color) }
    }

    fun toggleGameArrow(from: Square, to: Square, color: AnnotationColor) {
        _gameState.update { it.copy(annotations = it.annotations.toggleArrow(from, to, color)) }
    }

    fun toggleGameHighlight(square: Square, color: AnnotationColor) {
        _gameState.update { it.copy(annotations = it.annotations.toggleHighlight(square, color)) }
    }

    fun clearGameAnnotations() {
        _gameState.update {
            if (it.annotations.isEmpty) it else it.copy(annotations = it.annotations.copy(arrows = emptyList(), highlights = emptyList()))
        }
    }

    fun togglePuzzleArrowMode() {
        _puzzleState.update { it.copy(arrowModeEnabled = !it.arrowModeEnabled) }
    }

    fun selectPuzzleAnnotationColor(color: AnnotationColor) {
        _puzzleState.update { it.copy(activeAnnotationColor = color) }
    }

    fun togglePuzzleArrow(from: Square, to: Square, color: AnnotationColor) {
        _puzzleState.update { it.copy(annotations = it.annotations.toggleArrow(from, to, color)) }
    }

    fun togglePuzzleHighlight(square: Square, color: AnnotationColor) {
        _puzzleState.update { it.copy(annotations = it.annotations.toggleHighlight(square, color)) }
    }

    fun clearPuzzleAnnotations() {
        _puzzleState.update {
            if (it.annotations.isEmpty) it else it.copy(annotations = it.annotations.copy(arrows = emptyList(), highlights = emptyList()))
        }
    }

    fun startChessBotGame(
        bot: ChessBot,
        playerColor: PieceColor = PieceColor.WHITE
    ) {
        botJob?.cancel()
        val initial = ChessEngine.initialPosition()
        val opening = bot.randomOpening()
        _gameState.value = ActiveGameState(
            mode = PlayMode.BOT,
            position = initial,
            playerColor = playerColor,
            flipped = playerColor == PieceColor.BLACK,
            opponentName = bot.name,
            opponentRating = bot.elo,
            activeBot = bot,
            botBanter = opening
        )
        val coach = _coachState.value.activeCoach
        val line = CoachCatalog.pickVoiceline(coach, VoicelineTrigger.OPENING)
        _coachState.update { it.copy(currentVoiceline = line) }
        voiceManager.speak(line, coach)
        voiceManager.speakBot(opening, bot, flushQueue = false)
        startClock()
        if (playerColor == PieceColor.BLACK) triggerBotMove()
    }

    fun startBotGame(
        botCoach: GrandmasterCoach = _coachState.value.activeCoach,
        difficulty: BotDifficulty = _gameState.value.botDifficulty,
        playerColor: PieceColor = PieceColor.WHITE
    ) {
        botJob?.cancel()
        val initial = ChessEngine.initialPosition()
        _gameState.value = ActiveGameState(
            mode = PlayMode.BOT,
            position = initial,
            playerColor = playerColor,
            flipped = playerColor == PieceColor.BLACK,
            opponentName = "${botCoach.name} (${difficulty.label})",
            opponentRating = difficulty.elo,
            botDifficulty = difficulty,
            botCoach = botCoach,
            activeBot = null,
            botBanter = null
        )
        val line = CoachCatalog.pickVoiceline(botCoach, VoicelineTrigger.OPENING)
        _coachState.update { it.copy(activeCoach = botCoach, currentVoiceline = line) }
        voiceManager.speak(line, botCoach)
        startClock()
        if (playerColor == PieceColor.BLACK) triggerBotMove()
    }

    fun rematchCurrentLocalGame() {
        val st = _gameState.value
        when (st.mode) {
            PlayMode.PASS_AND_PLAY -> startPassAndPlay()
            PlayMode.BOT -> {
                val bot = st.activeBot
                if (bot != null) {
                    startChessBotGame(bot, st.playerColor)
                } else {
                    startBotGame(st.botCoach, st.botDifficulty, st.playerColor)
                }
            }
            PlayMode.ONLINE -> Unit
        }
    }

    fun startPassAndPlay() {
        botJob?.cancel()
        _gameState.value = ActiveGameState(
            mode = PlayMode.PASS_AND_PLAY,
            position = ChessEngine.initialPosition(),
            opponentName = "Local Friend",
            activeBot = null,
            botBanter = null
        )
        val coach = _coachState.value.activeCoach
        val line = CoachCatalog.pickVoiceline(coach, VoicelineTrigger.GREETING)
        _coachState.update { it.copy(currentVoiceline = line) }
        startClock()
    }

    fun flipBoard() {
        _gameState.update { it.copy(flipped = !it.flipped) }
    }

    fun onSquareClicked(square: Square) {
        val state = _gameState.value
        if (state.outcome != GameOutcome.ONGOING || state.isBotThinking) return
        if (state.mode == PlayMode.BOT && state.position.turn != state.playerColor) return

        val matches = state.legalMovesForSelection.filter { it.to == square }
        if (matches.isNotEmpty()) {
            if (matches.size > 1 && matches.any { it.promotion != null }) {
                _gameState.update { it.copy(pendingPromotionMoves = matches) }
            } else {
                executeMove(matches.first())
            }
            return
        }

        val piece = state.position.pieceAt(square)
        if (piece != null && piece.color == state.position.turn) {
            _gameState.update {
                it.copy(
                    selectedSquare = square,
                    legalMovesForSelection = ChessEngine.legalMovesFrom(state.position, square)
                )
            }
        } else {
            _gameState.update { it.copy(selectedSquare = null, legalMovesForSelection = emptyList()) }
        }
    }

    fun onPromotionSelected(pieceType: PieceType) {
        val move = _gameState.value.pendingPromotionMoves.firstOrNull { it.promotion == pieceType }
        _gameState.update { it.copy(pendingPromotionMoves = emptyList()) }
        if (move != null) executeMove(move)
    }

    fun dismissPromotion() {
        _gameState.update { it.copy(pendingPromotionMoves = emptyList()) }
    }

    fun resignGame() {
        val state = _gameState.value
        if (state.outcome != GameOutcome.ONGOING) return
        clockJob?.cancel()
        botJob?.cancel()
        val outcome = if (state.mode == PlayMode.BOT) {
            if (state.playerColor == PieceColor.WHITE) GameOutcome.BLACK_WIN else GameOutcome.WHITE_WIN
        } else {
            if (state.position.turn == PieceColor.WHITE) GameOutcome.BLACK_WIN else GameOutcome.WHITE_WIN
        }
        _gameState.update {
            it.copy(
                outcome = outcome,
                resultReason = "resign",
                botBanter = it.activeBot?.winLine ?: it.botBanter
            )
        }
        val coach = _coachState.value.activeCoach
        val line = CoachCatalog.pickVoiceline(coach, VoicelineTrigger.CHECKMATE_LOSS)
        _coachState.update { it.copy(currentVoiceline = line) }
        voiceManager.speak(line, coach)
    }

    private fun executeMove(move: ChessMove) {
        val state = _gameState.value
        val eval = ChessEngine.applyMove(state.position, move, state.positionCounts)
        val newMoves = state.pgnMoves + eval.san
        val hash = eval.newPosition.boardHashKey()
        val newCounts = state.positionCounts.toMutableMap().apply {
            put(hash, (get(hash) ?: 0) + 1)
        }
        val bot = state.activeBot
        val moverWasBot = state.mode == PlayMode.BOT && state.position.turn != state.playerColor
        var botSpokeLine: String? = null
        val nextBanter = if (bot != null) {
            when {
                eval.isCheckmate -> {
                    val playerWon = (eval.outcome == GameOutcome.WHITE_WIN && state.playerColor == PieceColor.WHITE) ||
                        (eval.outcome == GameOutcome.BLACK_WIN && state.playerColor == PieceColor.BLACK)
                    (if (playerWon) bot.randomLoss() else bot.randomWin()).also { botSpokeLine = it }
                }
                moverWasBot && eval.isCheck -> bot.randomCheck().also { botSpokeLine = it }
                eval.isCapture && (eval.capturedPiece?.type?.valueCentipawns ?: 0) >= 320 && !moverWasBot -> {
                    bot.randomSacrifice().also { botSpokeLine = it }
                }
                moverWasBot && eval.isCapture -> bot.randomCapture().also { botSpokeLine = it }
                else -> state.botBanter
            }
        } else {
            state.botBanter
        }
        _gameState.update {
            it.copy(
                position = eval.newPosition,
                selectedSquare = null,
                legalMovesForSelection = emptyList(),
                pendingPromotionMoves = emptyList(),
                lastMoveFrom = move.from,
                lastMoveTo = move.to,
                pgnMoves = newMoves,
                positionCounts = newCounts,
                outcome = eval.outcome,
                resultReason = eval.reason,
                botBanter = nextBanter
            )
        }
        reactCoach(eval, state.playerColor)
        if (bot != null && botSpokeLine != null) {
            voiceManager.speakBot(botSpokeLine!!, bot, flushQueue = false)
        }
        if (eval.outcome != GameOutcome.ONGOING) {
            clockJob?.cancel()
        } else if (state.mode == PlayMode.BOT) {
            triggerBotMove()
        }
    }

    private fun reactCoach(eval: MoveEvaluation, playerColor: PieceColor) {
        val coach = _coachState.value.activeCoach
        val trigger = when {
            eval.isCheckmate -> {
                val won = (eval.outcome == GameOutcome.WHITE_WIN && playerColor == PieceColor.WHITE) ||
                    (eval.outcome == GameOutcome.BLACK_WIN && playerColor == PieceColor.BLACK)
                if (won) VoicelineTrigger.CHECKMATE_WIN else VoicelineTrigger.CHECKMATE_LOSS
            }
            eval.isDraw -> VoicelineTrigger.DRAW
            eval.isCheck -> VoicelineTrigger.CHECK
            eval.isCapture && (eval.capturedPiece?.type?.valueCentipawns ?: 0) >= 320 -> VoicelineTrigger.SACRIFICE
            eval.isCapture -> VoicelineTrigger.CAPTURE
            else -> return
        }
        val line = CoachCatalog.pickVoiceline(coach, trigger)
        _coachState.update { it.copy(currentVoiceline = line) }
        voiceManager.speak(line, coach)
    }

    private fun triggerBotMove() {
        botJob?.cancel()
        botJob = viewModelScope.launch {
            _gameState.update { it.copy(isBotThinking = true) }
            delay(360L)
            val snap = _gameState.value
            if (snap.outcome != GameOutcome.ONGOING || snap.position.turn == snap.playerColor) {
                _gameState.update { it.copy(isBotThinking = false) }
                return@launch
            }
            val activeBot = snap.activeBot
            val move = if (activeBot != null) {
                ChessBotEngine.selectBestMove(
                    pos = snap.position,
                    depth = activeBot.searchDepth,
                    qDepth = activeBot.quiescenceDepth,
                    randomnessCentipawns = activeBot.randomnessCentipawns,
                    style = activeBot.style
                )
            } else {
                ChessBotEngine.selectBestMove(snap.position, snap.botDifficulty, snap.botCoach.style)
            }
            _gameState.update { it.copy(isBotThinking = false) }
            if (move != null) executeMove(move)
        }
    }

    private fun startClock() {
        clockJob?.cancel()
        clockJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val st = _gameState.value
                if (st.outcome != GameOutcome.ONGOING) break
                if (st.pgnMoves.isEmpty()) continue
                if (st.position.turn == PieceColor.WHITE) {
                    val next = (st.whiteTimeMs - 1000L).coerceAtLeast(0L)
                    _gameState.update {
                        if (next == 0L) it.copy(whiteTimeMs = 0L, outcome = GameOutcome.BLACK_WIN, resultReason = "timeout")
                        else it.copy(whiteTimeMs = next)
                    }
                    if (next == 0L) break
                } else {
                    val next = (st.blackTimeMs - 1000L).coerceAtLeast(0L)
                    _gameState.update {
                        if (next == 0L) it.copy(blackTimeMs = 0L, outcome = GameOutcome.WHITE_WIN, resultReason = "timeout")
                        else it.copy(blackTimeMs = next)
                    }
                    if (next == 0L) break
                }
            }
        }
    }

    fun onPuzzleSquareClicked(square: Square) {
        val pState = _puzzleState.value
        if (pState.isSolved) return
        val matches = pState.legalMovesForSelection.filter { it.to == square }
        if (matches.isNotEmpty()) {
            val move = matches.firstOrNull { it.promotion == PieceType.QUEEN } ?: matches.first()
            val expectedUci = pState.puzzle.solutionUci.getOrNull(pState.moveStepIndex) ?: return
            if (move.toUci() == expectedUci) {
                val eval = ChessEngine.applyMove(pState.position, move)
                val nextIdx = pState.moveStepIndex + 1
                if (nextIdx >= pState.puzzle.solutionUci.size) {
                    val delta = 12
                    _puzzleState.update {
                        it.copy(
                            position = eval.newPosition,
                            moveStepIndex = nextIdx,
                            selectedSquare = null,
                            legalMovesForSelection = emptyList(),
                            lastMoveFrom = move.from,
                            lastMoveTo = move.to,
                            isSolved = true,
                            isWrongAttempt = false,
                            localPuzzleRating = it.localPuzzleRating + delta,
                            localStreak = it.localStreak + 1,
                            localSolvedCount = it.localSolvedCount + 1,
                            statusMessage = "Solved! ${pState.puzzle.coachNote}"
                        )
                    }
                    val coach = _coachState.value.activeCoach
                    val line = CoachCatalog.pickVoiceline(coach, VoicelineTrigger.PUZZLE_SOLVED)
                    _coachState.update { it.copy(currentVoiceline = line) }
                    voiceManager.speak(line, coach)
                } else {
                    _puzzleState.update {
                        it.copy(
                            position = eval.newPosition,
                            moveStepIndex = nextIdx,
                            selectedSquare = null,
                            legalMovesForSelection = emptyList(),
                            lastMoveFrom = move.from,
                            lastMoveTo = move.to,
                            statusMessage = "Good move! Keep calculating..."
                        )
                    }
                    viewModelScope.launch {
                        delay(420L)
                        val cur = _puzzleState.value
                        val replyUci = cur.puzzle.solutionUci.getOrNull(nextIdx) ?: return@launch
                        val replyMove = ChessEngine.uciToMove(cur.position, replyUci) ?: return@launch
                        val replyEval = ChessEngine.applyMove(cur.position, replyMove)
                        _puzzleState.update {
                            it.copy(
                                position = replyEval.newPosition,
                                moveStepIndex = nextIdx + 1,
                                lastMoveFrom = replyMove.from,
                                lastMoveTo = replyMove.to,
                                statusMessage = "Your turn—finish the combination!"
                            )
                        }
                    }
                }
            } else {
                _puzzleState.update {
                    it.copy(
                        selectedSquare = null,
                        legalMovesForSelection = emptyList(),
                        isWrongAttempt = true,
                        localStreak = 0,
                        statusMessage = "Not quite! Look for a sharper forcing move."
                    )
                }
            }
            return
        }

        val piece = pState.position.pieceAt(square)
        if (piece != null && piece.color == pState.position.turn) {
            _puzzleState.update {
                it.copy(
                    selectedSquare = square,
                    legalMovesForSelection = ChessEngine.legalMovesFrom(pState.position, square),
                    isWrongAttempt = false
                )
            }
        } else {
            _puzzleState.update { it.copy(selectedSquare = null, legalMovesForSelection = emptyList()) }
        }
    }

    fun showPuzzleHint() {
        val puzzle = _puzzleState.value.puzzle
        _puzzleState.update { it.copy(showHint = true, statusMessage = puzzle.hintText) }
        val coach = _coachState.value.activeCoach
        val line = CoachCatalog.pickVoiceline(coach, VoicelineTrigger.PUZZLE_HINT)
        _coachState.update { it.copy(currentVoiceline = line) }
        voiceManager.speak(line, coach)
    }

    fun loadPuzzleAt(index: Int) {
        val list = PuzzleRepository.puzzles
        val safeIdx = ((index % list.size) + list.size) % list.size
        val next = list[safeIdx]
        _puzzleState.update {
            it.copy(
                currentIndex = safeIdx,
                puzzle = next,
                position = ChessEngine.fromFen(next.fen),
                moveStepIndex = 0,
                selectedSquare = null,
                legalMovesForSelection = emptyList(),
                lastMoveFrom = null,
                lastMoveTo = null,
                statusMessage = "Find the best tactical move!",
                isSolved = false,
                isWrongAttempt = false,
                showHint = false
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        botJob?.cancel()
        clockJob?.cancel()
    }
}
