package com.example.viewmodel

import android.util.Log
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
import com.example.coach.AiCoachRepository
import com.example.coach.CoachCatalog
import com.example.coach.CoachVoiceManager
import com.example.coach.GrandmasterCoach
import com.example.coach.VoicelineTrigger
import com.example.data.ChessCloudRepository
import com.example.data.GameRecord
import com.example.data.MatchRoom
import com.example.data.MatchmakingOutcome
import com.example.data.UserProfile
import com.example.puzzles.PuzzleRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "ClubViewModel"

class ClubViewModel(
    private val cloudRepo: ChessCloudRepository,
    private val aiCoachRepo: AiCoachRepository,
    val voiceManager: CoachVoiceManager,
    val currentUserId: String,
    private val initialDisplayName: String
) : ViewModel() {

    val profileState: StateFlow<UiState<UserProfile?>> = cloudRepo.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing profile", root)
            emit(UiState.Error(root.message ?: "Failed to load profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val gameHistoryState: StateFlow<UiState<List<GameRecord>>> = cloudRepo.observeGameHistory(currentUserId)
        .map<List<GameRecord>, UiState<List<GameRecord>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing game history", root)
            emit(UiState.Error(root.message ?: "Failed to load history"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private val _gameState = MutableStateFlow(ActiveGameState())
    val gameState: StateFlow<ActiveGameState> = _gameState.asStateFlow()

    private val _puzzleState = MutableStateFlow(PuzzleSessionState())
    val puzzleState: StateFlow<PuzzleSessionState> = _puzzleState.asStateFlow()

    private val _coachState = MutableStateFlow(CoachUiState())
    val coachState: StateFlow<CoachUiState> = _coachState.asStateFlow()

    private val _matchmakingState = MutableStateFlow(MatchmakingState())
    val matchmakingState: StateFlow<MatchmakingState> = _matchmakingState.asStateFlow()

    private val _appearanceState = MutableStateFlow(AppearanceState())
    val appearanceState: StateFlow<AppearanceState> = _appearanceState.asStateFlow()

    private val _actionBanner = MutableStateFlow<String?>(null)
    val actionBanner: StateFlow<String?> = _actionBanner.asStateFlow()

    private var queueJob: Job? = null
    private var matchRoomJob: Job? = null
    private var clockJob: Job? = null
    private var botJob: Job? = null
    private var liveAiJob: Job? = null
    private var lastAutoAiTimestampMs: Long = 0L
    private var lastSyncedCoachId: String? = null

    init {
        viewModelScope.launch {
            cloudRepo.ensureUserProfile(currentUserId, initialDisplayName)
        }
        viewModelScope.launch {
            profileState.collect { state ->
                if (state is UiState.Success && state.data != null) {
                    val profile = state.data
                    if (lastSyncedCoachId != profile.favoriteCoachId) {
                        lastSyncedCoachId = profile.favoriteCoachId
                        val coach = CoachCatalog.byId(profile.favoriteCoachId)
                        _coachState.update {
                            it.copy(
                                activeCoach = coach,
                                currentVoiceline = CoachCatalog.pickVoiceline(coach, VoicelineTrigger.GREETING)
                            )
                        }
                    }
                    _puzzleState.update {
                        it.copy(
                            localPuzzleRating = profile.puzzleRating.toInt(),
                            localStreak = profile.puzzleStreak.toInt(),
                            localSolvedCount = profile.puzzlesSolved.toInt()
                        )
                    }
                }
            }
        }
        startChessBotGame(BotCatalog.defaultBot, PieceColor.WHITE)
    }

    fun dismissBanner() {
        _actionBanner.value = null
    }

    fun setBoardTheme(theme: BoardTheme) {
        _appearanceState.update { it.copy(boardTheme = theme) }
    }

    fun toggleDarkTheme() {
        _appearanceState.update { it.copy(darkTheme = !it.darkTheme) }
    }

    fun selectCoach(coach: GrandmasterCoach, speakGreeting: Boolean = true) {
        val line = CoachCatalog.pickVoiceline(coach, VoicelineTrigger.GREETING)
        _coachState.update {
            it.copy(activeCoach = coach, currentVoiceline = line, isAiCommentary = false, aiError = null)
        }
        if (speakGreeting) voiceManager.speak(line, coach)
        viewModelScope.launch {
            cloudRepo.updateFavoriteCoach(currentUserId, coach.id)
        }
    }

    fun toggleAutoLiveAi() {
        _coachState.update { it.copy(isAutoLiveAiEnabled = !it.isAutoLiveAiEnabled) }
    }

    fun replayCurrentVoiceline() {
        val state = _coachState.value
        voiceManager.speak(state.currentVoiceline, state.activeCoach)
    }

    fun replayBotBanter() {
        val gs = _gameState.value
        val bot = gs.activeBot ?: return
        val line = gs.botBanter ?: return
        voiceManager.speakBot(line, bot, flushQueue = true)
    }

    fun speakLine(line: String, coach: GrandmasterCoach = _coachState.value.activeCoach) {
        _coachState.update { it.copy(currentVoiceline = line, isAiCommentary = false) }
        voiceManager.speak(line, coach)
    }

    private fun triggerCoachVoiceline(trigger: VoicelineTrigger, coach: GrandmasterCoach = _coachState.value.activeCoach) {
        val line = CoachCatalog.pickVoiceline(coach, trigger)
        _coachState.update { it.copy(currentVoiceline = line, isAiCommentary = false) }
        voiceManager.speak(line, coach)
    }

    // --- BOT & PASS-AND-PLAY GAMES ---

    fun startChessBotGame(
        bot: ChessBot,
        playerColor: PieceColor = PieceColor.WHITE,
        timeControlSec: Int = 300
    ) {
        stopOnlineObservers()
        botJob?.cancel()
        val initial = ChessEngine.initialPosition()
        val ms = timeControlSec * 1000L
        val openingLine = bot.randomOpening()
        _gameState.value = ActiveGameState(
            mode = PlayMode.BOT,
            position = initial,
            playerColor = playerColor,
            flipped = playerColor == PieceColor.BLACK,
            opponentName = bot.name,
            opponentRating = bot.elo,
            activeBot = bot,
            botBanter = openingLine,
            whiteTimeMs = ms,
            blackTimeMs = ms,
            timeControlSec = timeControlSec
        )
        _coachState.update { it.copy(postGameReview = null, aiError = null, isAiCommentary = false) }
        triggerCoachVoiceline(VoicelineTrigger.OPENING)
        voiceManager.speakBot(openingLine, bot, flushQueue = false)
        startLocalClock()
        if (playerColor == PieceColor.BLACK) {
            triggerBotMoveIfNeeded()
        }
    }

    fun startBotGame(
        botCoach: GrandmasterCoach = _coachState.value.activeCoach,
        difficulty: BotDifficulty = _gameState.value.botDifficulty,
        playerColor: PieceColor = PieceColor.WHITE,
        timeControlSec: Int = 300
    ) {
        stopOnlineObservers()
        botJob?.cancel()
        val initial = ChessEngine.initialPosition()
        val ms = timeControlSec * 1000L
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
            botBanter = null,
            whiteTimeMs = ms,
            blackTimeMs = ms,
            timeControlSec = timeControlSec
        )
        _coachState.update { it.copy(postGameReview = null, aiError = null) }
        triggerCoachVoiceline(VoicelineTrigger.OPENING, botCoach)
        startLocalClock()
        if (playerColor == PieceColor.BLACK) {
            triggerBotMoveIfNeeded()
        }
    }

    fun rematchCurrentLocalGame() {
        val state = _gameState.value
        when (state.mode) {
            PlayMode.PASS_AND_PLAY -> startPassAndPlay(state.timeControlSec)
            PlayMode.BOT -> {
                val bot = state.activeBot
                if (bot != null) {
                    startChessBotGame(bot, state.playerColor, state.timeControlSec)
                } else {
                    startBotGame(state.botCoach, state.botDifficulty, state.playerColor, state.timeControlSec)
                }
            }
            PlayMode.ONLINE -> Unit
        }
    }

    fun startPassAndPlay(timeControlSec: Int = 600) {
        stopOnlineObservers()
        botJob?.cancel()
        val initial = ChessEngine.initialPosition()
        val ms = timeControlSec * 1000L
        _gameState.value = ActiveGameState(
            mode = PlayMode.PASS_AND_PLAY,
            position = initial,
            playerColor = PieceColor.WHITE,
            flipped = false,
            opponentName = "Local Friend",
            opponentRating = 1200,
            activeBot = null,
            botBanter = null,
            whiteTimeMs = ms,
            blackTimeMs = ms,
            timeControlSec = timeControlSec
        )
        _coachState.update { it.copy(postGameReview = null, aiError = null) }
        triggerCoachVoiceline(VoicelineTrigger.GREETING)
        startLocalClock()
    }

    fun flipBoard() {
        _gameState.update { it.copy(flipped = !it.flipped) }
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

    fun onBoardSquareClicked(square: Square) {
        val state = _gameState.value
        if (state.outcome != GameOutcome.ONGOING || state.isBotThinking) return

        // Enforce turn ownership for BOT and ONLINE
        if (state.mode == PlayMode.BOT && state.position.turn != state.playerColor) return
        if (state.mode == PlayMode.ONLINE && state.position.turn != state.playerColor) return

        // Check if clicking a legal move destination
        val matchingMoves = state.legalMovesForSelection.filter { it.to == square }
        if (matchingMoves.isNotEmpty()) {
            if (matchingMoves.size > 1 && matchingMoves.any { it.promotion != null }) {
                _gameState.update { it.copy(pendingPromotionMoves = matchingMoves) }
            } else {
                executeMove(matchingMoves.first())
            }
            return
        }

        // Select a piece belonging to side to move
        val piece = state.position.pieceAt(square)
        if (piece != null && piece.color == state.position.turn) {
            val legal = ChessEngine.legalMovesFrom(state.position, square)
            _gameState.update {
                it.copy(selectedSquare = square, legalMovesForSelection = legal)
            }
        } else {
            _gameState.update {
                it.copy(selectedSquare = null, legalMovesForSelection = emptyList())
            }
        }
    }

    fun onPromotionSelected(pieceType: PieceType) {
        val move = _gameState.value.pendingPromotionMoves.firstOrNull { it.promotion == pieceType }
        _gameState.update { it.copy(pendingPromotionMoves = emptyList()) }
        if (move != null) {
            executeMove(move)
        }
    }

    fun dismissPromotionDialog() {
        _gameState.update { it.copy(pendingPromotionMoves = emptyList()) }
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
                eval.isCheck && moverWasBot -> bot.randomCheck().also { botSpokeLine = it }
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

        reactCoachToMove(eval, state.playerColor, newMoves.size)
        if (bot != null && botSpokeLine != null) {
            voiceManager.speakBot(botSpokeLine!!, bot, flushQueue = false)
        }

        if (state.mode == PlayMode.ONLINE && state.matchId != null) {
            pushOnlineMove(state.matchId, move, eval, newMoves)
        } else if (eval.outcome != GameOutcome.ONGOING) {
            clockJob?.cancel()
            archiveFinishedGameIfNeeded()
        } else if (state.mode == PlayMode.BOT) {
            triggerBotMoveIfNeeded()
        }
    }

    private fun reactCoachToMove(eval: MoveEvaluation, playerColor: PieceColor, totalPlies: Int) {
        val coachState = _coachState.value
        val activeCoach = coachState.activeCoach
        when {
            eval.isCheckmate -> {
                val playerWon = (eval.outcome == GameOutcome.WHITE_WIN && playerColor == PieceColor.WHITE) ||
                    (eval.outcome == GameOutcome.BLACK_WIN && playerColor == PieceColor.BLACK)
                triggerCoachVoiceline(
                    if (playerWon) VoicelineTrigger.CHECKMATE_WIN else VoicelineTrigger.CHECKMATE_LOSS,
                    activeCoach
                )
                return
            }
            eval.isDraw -> {
                triggerCoachVoiceline(VoicelineTrigger.DRAW, activeCoach)
                return
            }
            eval.isCheck -> triggerCoachVoiceline(VoicelineTrigger.CHECK, activeCoach)
            eval.isCapture && (eval.capturedPiece?.type?.valueCentipawns ?: 0) >= 320 -> {
                triggerCoachVoiceline(VoicelineTrigger.SACRIFICE, activeCoach)
            }
            eval.isCapture -> triggerCoachVoiceline(VoicelineTrigger.CAPTURE, activeCoach)
        }

        // Dramatic contextual AI commentary on ongoing key moments when Auto-Live AI is enabled
        if (coachState.isAutoLiveAiEnabled && eval.outcome == GameOutcome.ONGOING) {
            val isDramaticMoment = eval.isCheck ||
                (eval.isCapture && (eval.capturedPiece?.type?.valueCentipawns ?: 0) >= 320) ||
                (totalPlies >= 6 && totalPlies % 6 == 0)
            val now = System.currentTimeMillis()
            if (isDramaticMoment && now - lastAutoAiTimestampMs >= 11_000L) {
                lastAutoAiTimestampMs = now
                val reason = when {
                    eval.isCheck -> "dramatic check on move ${eval.san}"
                    eval.isCapture && (eval.capturedPiece?.type?.valueCentipawns ?: 0) >= 320 -> "major piece exchange or sacrifice on ${eval.san}"
                    else -> "evolving middlegame tension after ${eval.san}"
                }
                askAiCoachLiveAnalysis(triggerReason = reason, isAutoTriggered = true)
            }
        }
    }

    private fun triggerBotMoveIfNeeded() {
        val state = _gameState.value
        if (state.mode != PlayMode.BOT || state.outcome != GameOutcome.ONGOING) return
        if (state.position.turn == state.playerColor) return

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
                ChessBotEngine.selectBestMove(
                    pos = snap.position,
                    difficulty = snap.botDifficulty,
                    style = snap.botCoach.style
                )
            }
            _gameState.update { it.copy(isBotThinking = false) }
            if (move != null) {
                executeMove(move)
            }
        }
    }

    private fun startLocalClock() {
        clockJob?.cancel()
        clockJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val state = _gameState.value
                if (state.outcome != GameOutcome.ONGOING) break
                if (state.pgnMoves.isEmpty()) continue
                if (state.position.turn == PieceColor.WHITE) {
                    val nextMs = (state.whiteTimeMs - 1000L).coerceAtLeast(0L)
                    if (nextMs == 0L) {
                        handleTimeout(PieceColor.WHITE)
                        break
                    } else {
                        _gameState.update { it.copy(whiteTimeMs = nextMs) }
                    }
                } else {
                    val nextMs = (state.blackTimeMs - 1000L).coerceAtLeast(0L)
                    if (nextMs == 0L) {
                        handleTimeout(PieceColor.BLACK)
                        break
                    } else {
                        _gameState.update { it.copy(blackTimeMs = nextMs) }
                    }
                }
            }
        }
    }

    private fun handleTimeout(timedOutSide: PieceColor) {
        val state = _gameState.value
        if (state.outcome != GameOutcome.ONGOING) return
        val outcome = if (timedOutSide == PieceColor.WHITE) GameOutcome.BLACK_WIN else GameOutcome.WHITE_WIN
        if (state.mode == PlayMode.ONLINE && state.matchId != null) {
            val winnerId = if (timedOutSide == PieceColor.WHITE) {
                if (state.playerColor == PieceColor.BLACK) currentUserId else ""
            } else {
                if (state.playerColor == PieceColor.WHITE) currentUserId else ""
            }
            if (winnerId == currentUserId) {
                viewModelScope.launch {
                    cloudRepo.finishOnlineMatch(state.matchId, currentUserId, "timeout")
                }
            }
        } else {
            _gameState.update { it.copy(outcome = outcome, resultReason = "timeout") }
            archiveFinishedGameIfNeeded()
        }
    }

    fun resignGame() {
        val state = _gameState.value
        if (state.outcome != GameOutcome.ONGOING) return
        clockJob?.cancel()
        botJob?.cancel()

        if (state.mode == PlayMode.ONLINE && state.matchId != null) {
            viewModelScope.launch {
                val roomMatchId = state.matchId
                val roomWinnerId = "opponent" // resolved cleanly below if needed
                // Find opponent UID from room snapshot or resign via known opponent
                val res = cloudRepo.finishOnlineMatch(roomMatchId, activeOnlineOpponentId ?: "", "resign")
                if (res.isFailure) {
                    _actionBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to resign match"
                }
            }
        } else {
            val winner = if (state.position.turn == PieceColor.WHITE) GameOutcome.BLACK_WIN else GameOutcome.WHITE_WIN
            val outcome = if (state.mode == PlayMode.BOT) {
                if (state.playerColor == PieceColor.WHITE) GameOutcome.BLACK_WIN else GameOutcome.WHITE_WIN
            } else winner
            _gameState.update {
                it.copy(
                    outcome = outcome,
                    resultReason = "resign",
                    botBanter = it.activeBot?.winLine ?: it.botBanter
                )
            }
            triggerCoachVoiceline(VoicelineTrigger.CHECKMATE_LOSS)
            archiveFinishedGameIfNeeded()
        }
    }

    // --- ONLINE MULTIPLAYER MATCHMAKING ---

    private var activeOnlineOpponentId: String? = null

    fun setMatchmakingTimeControl(seconds: Int) {
        _matchmakingState.update { it.copy(selectedTimeControlSec = seconds, error = null) }
    }

    fun findOnlineMatch() {
        val profile = (profileState.value as? UiState.Success)?.data
        val displayName = profile?.displayName ?: initialDisplayName
        val rating = profile?.rating ?: 1200L
        val tc = _matchmakingState.value.selectedTimeControlSec

        _matchmakingState.update {
            it.copy(isSearching = true, statusText = "Searching for a ${tc / 60}m opponent...", error = null)
        }

        viewModelScope.launch {
            val res = cloudRepo.joinOrCreateMatchmaking(currentUserId, displayName, rating, tc)
            res.onSuccess { outcome ->
                when (outcome) {
                    is MatchmakingOutcome.Matched -> {
                        _matchmakingState.update { it.copy(isSearching = false, statusText = "Match found!") }
                        attachToOnlineMatch(outcome.matchId)
                    }
                    is MatchmakingOutcome.Waiting -> {
                        observeQueueUntilMatched()
                    }
                }
            }.onFailure { err ->
                _matchmakingState.update {
                    it.copy(isSearching = false, statusText = "", error = err.localizedMessage ?: "Matchmaking failed")
                }
            }
        }
    }

    private fun observeQueueUntilMatched() {
        queueJob?.cancel()
        queueJob = viewModelScope.launch {
            cloudRepo.observeMyQueueTicket(currentUserId)
                .catch { err ->
                    _matchmakingState.update {
                        it.copy(isSearching = false, error = err.localizedMessage ?: "Queue connection lost")
                    }
                }
                .collect { ticket ->
                    if (ticket != null && ticket.status == "matched" && !ticket.matchId.isNullOrBlank()) {
                        _matchmakingState.update {
                            it.copy(
                                isSearching = false,
                                statusText = "Paired with ${ticket.opponentName ?: "Opponent"}!"
                            )
                        }
                        val matchId = ticket.matchId
                        cloudRepo.cancelMatchmaking(currentUserId)
                        attachToOnlineMatch(matchId)
                        queueJob?.cancel()
                    }
                }
        }
    }

    fun cancelOnlineMatchmaking() {
        queueJob?.cancel()
        _matchmakingState.update { it.copy(isSearching = false, statusText = "", error = null) }
        viewModelScope.launch {
            cloudRepo.cancelMatchmaking(currentUserId)
        }
    }

    fun attachToOnlineMatch(matchId: String) {
        stopOnlineObservers()
        botJob?.cancel()
        _coachState.update { it.copy(postGameReview = null, aiError = null) }

        matchRoomJob = viewModelScope.launch {
            cloudRepo.observeMatchRoom(matchId)
                .catch { err ->
                    _actionBanner.value = err.localizedMessage ?: "Lost connection to match room"
                }
                .collect { room ->
                    if (room != null) {
                        applyRemoteMatchRoom(room)
                    }
                }
        }
        startLocalClock()
    }

    private fun applyRemoteMatchRoom(room: MatchRoom) {
        val isWhite = room.whiteId == currentUserId
        val myColor = if (isWhite) PieceColor.WHITE else PieceColor.BLACK
        activeOnlineOpponentId = if (isWhite) room.blackId else room.whiteId
        val oppName = if (isWhite) room.blackName else room.whiteName
        val oppRating = (if (isWhite) room.blackRating else room.whiteRating).toInt()
        val parsedPos = ChessEngine.fromFen(room.fen)

        val lastFrom = if (room.lastMove.length >= 4) Square.fromAlgebraic(room.lastMove.substring(0, 2)) else null
        val lastTo = if (room.lastMove.length >= 4) Square.fromAlgebraic(room.lastMove.substring(2, 4)) else null

        val mappedOutcome = when {
            room.status != "finished" -> GameOutcome.ONGOING
            room.winnerId.isNullOrBlank() || room.resultReason in listOf("draw", "stalemate", "draw_agreed", "threefold_repetition", "fifty_move_rule", "insufficient_material") -> GameOutcome.DRAW
            room.winnerId == room.whiteId -> GameOutcome.WHITE_WIN
            room.winnerId == room.blackId -> GameOutcome.BLACK_WIN
            else -> GameOutcome.DRAW
        }

        val wasRecorded = _gameState.value.matchId == room.id && _gameState.value.resultRecorded

        _gameState.value = ActiveGameState(
            mode = PlayMode.ONLINE,
            matchId = room.id,
            position = parsedPos,
            playerColor = myColor,
            flipped = !isWhite,
            lastMoveFrom = lastFrom,
            lastMoveTo = lastTo,
            pgnMoves = room.pgnMoves,
            outcome = mappedOutcome,
            resultReason = room.resultReason.orEmpty(),
            opponentName = oppName,
            opponentRating = oppRating,
            whiteTimeMs = room.whiteTimeMs,
            blackTimeMs = room.blackTimeMs,
            timeControlSec = room.timeControlSec.toInt(),
            activeBot = null,
            botBanter = null,
            drawOfferByUid = room.drawOfferBy.orEmpty(),
            resultRecorded = wasRecorded
        )

        if (mappedOutcome != GameOutcome.ONGOING && !wasRecorded) {
            clockJob?.cancel()
            archiveFinishedGameIfNeeded()
        }
    }

    private fun pushOnlineMove(
        matchId: String,
        move: ChessMove,
        eval: MoveEvaluation,
        newPgnMoves: List<String>
    ) {
        val state = _gameState.value
        val isFinished = eval.outcome != GameOutcome.ONGOING
        val winnerId = when (eval.outcome) {
            GameOutcome.WHITE_WIN -> if (state.playerColor == PieceColor.WHITE) currentUserId else activeOnlineOpponentId
            GameOutcome.BLACK_WIN -> if (state.playerColor == PieceColor.BLACK) currentUserId else activeOnlineOpponentId
            else -> ""
        }
        viewModelScope.launch {
            val res = cloudRepo.submitOnlineMove(
                matchId = matchId,
                newFen = ChessEngine.toFen(eval.newPosition),
                newPgnMoves = newPgnMoves,
                lastMoveUci = move.toUci(),
                nextTurn = eval.newPosition.turn.fenChar().toString(),
                whiteTimeMs = state.whiteTimeMs,
                blackTimeMs = state.blackTimeMs,
                isFinished = isFinished,
                winnerId = winnerId,
                resultReason = eval.reason.ifBlank { null }
            )
            if (res.isFailure) {
                _actionBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to sync move"
            }
        }
    }

    fun offerDrawOnline() {
        val state = _gameState.value
        if (state.mode == PlayMode.ONLINE && state.matchId != null && state.outcome == GameOutcome.ONGOING) {
            viewModelScope.launch {
                cloudRepo.updateDrawOffer(state.matchId, currentUserId)
            }
        }
    }

    fun acceptDrawOnline() {
        val state = _gameState.value
        if (state.mode == PlayMode.ONLINE && state.matchId != null && state.outcome == GameOutcome.ONGOING) {
            viewModelScope.launch {
                cloudRepo.finishOnlineMatch(state.matchId, "", "draw_agreed")
            }
        }
    }

    fun declineDrawOnline() {
        val state = _gameState.value
        if (state.mode == PlayMode.ONLINE && state.matchId != null) {
            viewModelScope.launch {
                cloudRepo.updateDrawOffer(state.matchId, "")
            }
        }
    }

    private fun archiveFinishedGameIfNeeded() {
        val state = _gameState.value
        if (state.outcome == GameOutcome.ONGOING || state.resultRecorded) return
        _gameState.update { it.copy(resultRecorded = true) }

        val userOutcomeStr = when (state.outcome) {
            GameOutcome.DRAW -> "draw"
            GameOutcome.WHITE_WIN -> if (state.playerColor == PieceColor.WHITE) "win" else "loss"
            GameOutcome.BLACK_WIN -> if (state.playerColor == PieceColor.BLACK) "win" else "loss"
            GameOutcome.ONGOING -> return
        }

        val modeStr = when (state.mode) {
            PlayMode.ONLINE -> "online"
            PlayMode.BOT -> "bot"
            PlayMode.PASS_AND_PLAY -> "pass_and_play"
        }

        viewModelScope.launch {
            cloudRepo.recordMatchOutcomeOnProfile(
                userId = currentUserId,
                outcome = userOutcomeStr,
                isOnlineRated = state.mode == PlayMode.ONLINE
            )
            cloudRepo.saveGameRecord(
                userId = currentUserId,
                opponentName = state.opponentName,
                mode = modeStr,
                playerColor = state.playerColor.fenChar().toString(),
                outcome = userOutcomeStr,
                resultReason = state.resultReason.ifBlank { "completed" },
                pgnMoves = state.pgnMoves,
                finalFen = ChessEngine.toFen(state.position),
                coachId = _coachState.value.activeCoach.id
            )
        }
    }

    private fun stopOnlineObservers() {
        queueJob?.cancel()
        matchRoomJob?.cancel()
        clockJob?.cancel()
    }

    // --- TACTICAL PUZZLES ---

    fun onPuzzleSquareClicked(square: Square) {
        val pState = _puzzleState.value
        if (pState.isSolved) return

        val matchingMoves = pState.legalMovesForSelection.filter { it.to == square }
        if (matchingMoves.isNotEmpty()) {
            val move = matchingMoves.firstOrNull { it.promotion == PieceType.QUEEN } ?: matchingMoves.first()
            verifyPuzzleMove(move)
            return
        }

        val piece = pState.position.pieceAt(square)
        if (piece != null && piece.color == pState.position.turn) {
            val legal = ChessEngine.legalMovesFrom(pState.position, square)
            _puzzleState.update {
                it.copy(selectedSquare = square, legalMovesForSelection = legal, isWrongAttempt = false)
            }
        } else {
            _puzzleState.update {
                it.copy(selectedSquare = null, legalMovesForSelection = emptyList())
            }
        }
    }

    private fun verifyPuzzleMove(move: ChessMove) {
        val pState = _puzzleState.value
        val expectedUci = pState.puzzle.solutionUci.getOrNull(pState.moveStepIndex) ?: return

        if (move.toUci() == expectedUci) {
            val eval = ChessEngine.applyMove(pState.position, move)
            val nextIdx = pState.moveStepIndex + 1

            if (nextIdx >= pState.puzzle.solutionUci.size) {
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
                        statusMessage = "Solved! ${pState.puzzle.coachNote}"
                    )
                }
                triggerCoachVoiceline(VoicelineTrigger.PUZZLE_SOLVED)
                viewModelScope.launch {
                    cloudRepo.recordPuzzleSolve(currentUserId, solved = true, puzzleRating = pState.puzzle.rating)
                }
            } else {
                // Apply opponent's forced reply automatically after a brief beat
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
                    statusMessage = "Not quite! Look for a sharper forcing move."
                )
            }
            viewModelScope.launch {
                cloudRepo.recordPuzzleSolve(currentUserId, solved = false, puzzleRating = pState.puzzle.rating)
            }
        }
    }

    fun showPuzzleHint() {
        val puzzle = _puzzleState.value.puzzle
        _puzzleState.update { it.copy(showHint = true, statusMessage = puzzle.hintText) }
        triggerCoachVoiceline(VoicelineTrigger.PUZZLE_HINT)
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
        _coachState.update { it.copy(puzzleExplanation = null, aiError = null) }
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

    // --- FIREBASE AI LOGIC COACH FEATURES ---

    fun askAiCoachLiveAnalysis(
        triggerReason: String = "manual analysis request",
        isAutoTriggered: Boolean = false
    ) {
        val state = _gameState.value
        val coach = _coachState.value.activeCoach
        val fen = ChessEngine.toFen(state.position)
        val colorName = if (state.playerColor == PieceColor.WHITE) "White" else "Black"
        val positionContext = ChessEngine.analyzePositionContext(
            pos = state.position,
            lastMoveSan = state.pgnMoves.lastOrNull(),
            playerColor = state.playerColor
        )

        liveAiJob?.cancel()
        liveAiJob = viewModelScope.launch {
            _coachState.update { it.copy(isAiLoading = true, aiError = null) }
            val result = aiCoachRepo.generateLivePositionComment(
                coach = coach,
                fen = fen,
                recentSanMoves = state.pgnMoves,
                playerColorName = colorName,
                positionContext = positionContext,
                triggerReason = triggerReason,
                onPartial = { partial ->
                    _coachState.update { it.copy(currentVoiceline = partial, isAiCommentary = true) }
                }
            )
            result.onSuccess { text ->
                _coachState.update {
                    it.copy(isAiLoading = false, currentVoiceline = text, isAiCommentary = true)
                }
                voiceManager.speak(text, coach)
            }.onFailure { err ->
                _coachState.update {
                    it.copy(
                        isAiLoading = false,
                        aiError = if (isAutoTriggered) null else (err.localizedMessage ?: "Unable to reach AI Coach right now.")
                    )
                }
            }
        }
    }

    fun requestPostGameAiReview() {
        val state = _gameState.value
        val coach = _coachState.value.activeCoach
        val colorName = if (state.playerColor == PieceColor.WHITE) "White" else "Black"
        val outcomeText = when (state.outcome) {
            GameOutcome.WHITE_WIN -> "White won (${state.resultReason})"
            GameOutcome.BLACK_WIN -> "Black won (${state.resultReason})"
            GameOutcome.DRAW -> "Draw (${state.resultReason})"
            GameOutcome.ONGOING -> "In progress"
        }

        viewModelScope.launch {
            _coachState.update { it.copy(isReviewLoading = true, aiError = null) }
            val result = aiCoachRepo.generatePostGameReview(
                coach = coach,
                pgnMoves = state.pgnMoves,
                finalFen = ChessEngine.toFen(state.position),
                outcomeDescription = outcomeText,
                playerColorName = colorName,
                onPartial = { partial ->
                    _coachState.update { it.copy(postGameReview = partial) }
                }
            )
            result.onSuccess { text ->
                _coachState.update { it.copy(isReviewLoading = false, postGameReview = text) }
            }.onFailure { err ->
                _coachState.update {
                    it.copy(
                        isReviewLoading = false,
                        aiError = err.localizedMessage ?: "Post-game review failed."
                    )
                }
            }
        }
    }

    fun requestPuzzleAiExplanation() {
        val pState = _puzzleState.value
        val coach = _coachState.value.activeCoach

        viewModelScope.launch {
            _coachState.update { it.copy(isPuzzleExplainLoading = true, aiError = null) }
            val result = aiCoachRepo.explainPuzzleTactic(
                coach = coach,
                puzzleTitle = pState.puzzle.title,
                theme = pState.puzzle.theme,
                fen = pState.puzzle.fen,
                solutionUci = pState.puzzle.solutionUci,
                onPartial = { partial ->
                    _coachState.update { it.copy(puzzleExplanation = partial) }
                }
            )
            result.onSuccess { text ->
                _coachState.update { it.copy(isPuzzleExplainLoading = false, puzzleExplanation = text) }
                voiceManager.speak(text, coach)
            }.onFailure { err ->
                _coachState.update {
                    it.copy(
                        isPuzzleExplainLoading = false,
                        aiError = err.localizedMessage ?: "Coach explanation failed."
                    )
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopOnlineObservers()
        botJob?.cancel()
        liveAiJob?.cancel()
    }
}
