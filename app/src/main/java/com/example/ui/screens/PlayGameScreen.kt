package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.chess.AnnotationColor
import com.example.chess.BoardTheme
import com.example.chess.ChessEngine
import com.example.chess.GameOutcome
import com.example.chess.Piece
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.Square
import com.example.ui.components.BoardArrowToolbar
import com.example.ui.components.ChessBoardView
import com.example.ui.components.ChessPieceGraphic
import com.example.ui.components.CoachBannerCard
import com.example.ui.components.PromotionPickerDialog
import com.example.ui.theme.MonoNotationFamily
import com.example.viewmodel.ActiveGameState
import com.example.viewmodel.CoachUiState
import com.example.viewmodel.PlayMode
import kotlin.math.abs

@Composable
fun PlayGameScreen(
    gameState: ActiveGameState,
    coachState: CoachUiState,
    boardTheme: BoardTheme,
    isMuted: Boolean,
    isOnlineSupported: Boolean,
    currentUserId: String,
    playerName: String,
    playerRating: Int,
    onSquareClick: (Square) -> Unit,
    onPromotionSelected: (PieceType) -> Unit,
    onDismissPromotion: () -> Unit,
    onFlipBoard: () -> Unit,
    onResign: () -> Unit,
    onNewBotGame: () -> Unit,
    onOfferDraw: () -> Unit,
    onAcceptDraw: () -> Unit,
    onDeclineDraw: () -> Unit,
    onToggleMute: () -> Unit,
    onReplayVoiceline: () -> Unit,
    onAskAiCoach: (() -> Unit)?,
    onRequestPostGameReview: (() -> Unit)?,
    onChangeBot: (() -> Unit)? = null,
    onToggleAutoLiveAi: (() -> Unit)? = null,
    onReplayBotBanter: (() -> Unit)? = null,
    onToggleArrowMode: () -> Unit = {},
    onSelectAnnotationColor: (AnnotationColor) -> Unit = {},
    onToggleArrow: (Square, Square, AnnotationColor) -> Unit = { _, _, _ -> },
    onToggleHighlight: (Square, AnnotationColor) -> Unit = { _, _ -> },
    onClearAnnotations: () -> Unit = {}
) {
    val materialPair = remember(gameState.position) {
        ChessEngine.calculateMaterialBalance(gameState.position)
    }
    val whiteAdv = remember(gameState.position) {
        ChessEngine.materialAdvantageWhite(gameState.position)
    }

    val opponentAvatarRes: Int = when {
        gameState.mode == PlayMode.BOT && gameState.activeBot != null -> gameState.activeBot.avatarRes
        gameState.mode == PlayMode.BOT -> gameState.botCoach.avatarRes
        else -> R.drawable.img_hero_king
    }
    val playerAvatarRes: Int = R.drawable.img_hero_king

    val topIsBlack = !gameState.flipped
    val topColor = if (topIsBlack) PieceColor.BLACK else PieceColor.WHITE
    val bottomColor = topColor.opposite()

    val topName: String
    val topRating: Int
    val topAvatarRes: Int
    val bottomName: String
    val bottomRating: Int
    val bottomAvatarRes: Int

    if (gameState.mode == PlayMode.PASS_AND_PLAY) {
        topName = if (topColor == PieceColor.BLACK) "Black Player" else "White Player"
        topRating = 1200
        topAvatarRes = R.drawable.img_hero_king
        bottomName = if (bottomColor == PieceColor.BLACK) "Black Player" else "White Player"
        bottomRating = 1200
        bottomAvatarRes = R.drawable.img_hero_king
    } else if (topColor == gameState.playerColor) {
        topName = playerName
        topRating = playerRating
        topAvatarRes = playerAvatarRes
        bottomName = gameState.opponentName
        bottomRating = gameState.opponentRating
        bottomAvatarRes = opponentAvatarRes
    } else {
        topName = gameState.opponentName
        topRating = gameState.opponentRating
        topAvatarRes = opponentAvatarRes
        bottomName = playerName
        bottomRating = playerRating
        bottomAvatarRes = playerAvatarRes
    }

    val topCaptured = if (topColor == PieceColor.WHITE) materialPair.first else materialPair.second
    val bottomCaptured = if (bottomColor == PieceColor.WHITE) materialPair.first else materialPair.second
    val topLead = if (topColor == PieceColor.WHITE && whiteAdv > 0) whiteAdv
    else if (topColor == PieceColor.BLACK && whiteAdv < 0) abs(whiteAdv) else 0
    val bottomLead = if (bottomColor == PieceColor.WHITE && whiteAdv > 0) whiteAdv
    else if (bottomColor == PieceColor.BLACK && whiteAdv < 0) abs(whiteAdv) else 0

    val topClockMs = if (topColor == PieceColor.WHITE) gameState.whiteTimeMs else gameState.blackTimeMs
    val bottomClockMs = if (bottomColor == PieceColor.WHITE) gameState.whiteTimeMs else gameState.blackTimeMs

    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val isWideScreen = maxWidth >= 720.dp

        if (isWideScreen) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1160.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PlayerClockBar(
                        name = topName,
                        rating = topRating,
                        avatarRes = topAvatarRes,
                        isActiveTurn = gameState.outcome == GameOutcome.ONGOING && gameState.position.turn == topColor,
                        isThinking = gameState.isBotThinking && topColor != gameState.playerColor,
                        capturedPieces = topCaptured,
                        materialLead = topLead,
                        clockMs = topClockMs
                    )
                    ChessBoardView(
                        position = gameState.position,
                        boardTheme = boardTheme,
                        flipped = gameState.flipped,
                        selectedSquare = gameState.selectedSquare,
                        legalTargets = gameState.legalMovesForSelection,
                        lastMoveFrom = gameState.lastMoveFrom,
                        lastMoveTo = gameState.lastMoveTo,
                        interactive = gameState.outcome == GameOutcome.ONGOING && !gameState.isBotThinking,
                        onSquareClick = onSquareClick,
                        annotations = gameState.annotations,
                        arrowModeEnabled = gameState.arrowModeEnabled,
                        activeAnnotationColor = gameState.activeAnnotationColor,
                        onToggleArrow = onToggleArrow,
                        onToggleHighlight = onToggleHighlight,
                        onClearAnnotations = onClearAnnotations,
                        modifier = Modifier.weight(1f)
                    )
                    PlayerClockBar(
                        name = bottomName,
                        rating = bottomRating,
                        avatarRes = bottomAvatarRes,
                        isActiveTurn = gameState.outcome == GameOutcome.ONGOING && gameState.position.turn == bottomColor,
                        isThinking = false,
                        capturedPieces = bottomCaptured,
                        materialLead = bottomLead,
                        clockMs = bottomClockMs
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(0.9f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BoardArrowToolbar(
                        arrowModeEnabled = gameState.arrowModeEnabled,
                        activeColor = gameState.activeAnnotationColor,
                        hasAnnotations = !gameState.annotations.isEmpty,
                        onToggleArrowMode = onToggleArrowMode,
                        onSelectColor = onSelectAnnotationColor,
                        onClearAnnotations = onClearAnnotations
                    )
                    PlaySidePanel(
                        gameState = gameState,
                        coachState = coachState,
                        isMuted = isMuted,
                        isOnlineSupported = isOnlineSupported,
                        currentUserId = currentUserId,
                        onFlipBoard = onFlipBoard,
                        onResign = onResign,
                        onNewBotGame = onNewBotGame,
                        onOfferDraw = onOfferDraw,
                        onAcceptDraw = onAcceptDraw,
                        onDeclineDraw = onDeclineDraw,
                        onToggleMute = onToggleMute,
                        onReplayVoiceline = onReplayVoiceline,
                        onToggleAutoLiveAi = onToggleAutoLiveAi,
                        onAskAiCoach = onAskAiCoach,
                        onRequestPostGameReview = onRequestPostGameReview,
                        onChangeBot = onChangeBot,
                        onReplayBotBanter = onReplayBotBanter
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CoachBannerCard(
                    coach = coachState.activeCoach,
                    voiceline = coachState.currentVoiceline,
                    isMuted = isMuted,
                    isAiLoading = coachState.isAiLoading,
                    isAiCommentary = coachState.isAiCommentary,
                    isAutoLiveAiEnabled = coachState.isAutoLiveAiEnabled,
                    onToggleMute = onToggleMute,
                    onSpeakAgain = onReplayVoiceline,
                    onToggleAutoLiveAi = if (isOnlineSupported) onToggleAutoLiveAi else null,
                    onAskAiCoach = if (isOnlineSupported) onAskAiCoach else null
                )

                AiErrorBanner(coachState.aiError)

                DrawOfferBannerIfVisible(
                    gameState = gameState,
                    currentUserId = currentUserId,
                    onAcceptDraw = onAcceptDraw,
                    onDeclineDraw = onDeclineDraw
                )

                PlayerClockBar(
                    name = topName,
                    rating = topRating,
                    avatarRes = topAvatarRes,
                    isActiveTurn = gameState.outcome == GameOutcome.ONGOING && gameState.position.turn == topColor,
                    isThinking = gameState.isBotThinking && topColor != gameState.playerColor,
                    capturedPieces = topCaptured,
                    materialLead = topLead,
                    clockMs = topClockMs
                )

                BotBanterBanner(
                    gameState = gameState,
                    onChangeBot = onChangeBot,
                    onReplayBotBanter = onReplayBotBanter
                )

                ChessBoardView(
                    position = gameState.position,
                    boardTheme = boardTheme,
                    flipped = gameState.flipped,
                    selectedSquare = gameState.selectedSquare,
                    legalTargets = gameState.legalMovesForSelection,
                    lastMoveFrom = gameState.lastMoveFrom,
                    lastMoveTo = gameState.lastMoveTo,
                    interactive = gameState.outcome == GameOutcome.ONGOING && !gameState.isBotThinking,
                    onSquareClick = onSquareClick,
                    annotations = gameState.annotations,
                    arrowModeEnabled = gameState.arrowModeEnabled,
                    activeAnnotationColor = gameState.activeAnnotationColor,
                    onToggleArrow = onToggleArrow,
                    onToggleHighlight = onToggleHighlight,
                    onClearAnnotations = onClearAnnotations
                )

                BoardArrowToolbar(
                    arrowModeEnabled = gameState.arrowModeEnabled,
                    activeColor = gameState.activeAnnotationColor,
                    hasAnnotations = !gameState.annotations.isEmpty,
                    onToggleArrowMode = onToggleArrowMode,
                    onSelectColor = onSelectAnnotationColor,
                    onClearAnnotations = onClearAnnotations
                )

                PlayerClockBar(
                    name = bottomName,
                    rating = bottomRating,
                    avatarRes = bottomAvatarRes,
                    isActiveTurn = gameState.outcome == GameOutcome.ONGOING && gameState.position.turn == bottomColor,
                    isThinking = false,
                    capturedPieces = bottomCaptured,
                    materialLead = bottomLead,
                    clockMs = bottomClockMs
                )

                MoveHistoryStrip(pgnMoves = gameState.pgnMoves)

                GameControlsRow(
                    gameState = gameState,
                    onFlipBoard = onFlipBoard,
                    onOfferDraw = onOfferDraw,
                    onNewBotGame = onNewBotGame,
                    onResign = onResign
                )

                GameOverCard(
                    gameState = gameState,
                    coachState = coachState,
                    isOnlineSupported = isOnlineSupported,
                    onRequestPostGameReview = onRequestPostGameReview,
                    onNewBotGame = onNewBotGame
                )

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    if (gameState.pendingPromotionMoves.isNotEmpty()) {
        PromotionPickerDialog(
            color = gameState.position.turn,
            onSelect = onPromotionSelected,
            onDismiss = onDismissPromotion
        )
    }
}

@Composable
private fun PlaySidePanel(
    gameState: ActiveGameState,
    coachState: CoachUiState,
    isMuted: Boolean,
    isOnlineSupported: Boolean,
    currentUserId: String,
    onFlipBoard: () -> Unit,
    onResign: () -> Unit,
    onNewBotGame: () -> Unit,
    onOfferDraw: () -> Unit,
    onAcceptDraw: () -> Unit,
    onDeclineDraw: () -> Unit,
    onToggleMute: () -> Unit,
    onReplayVoiceline: () -> Unit,
    onToggleAutoLiveAi: (() -> Unit)?,
    onAskAiCoach: (() -> Unit)?,
    onRequestPostGameReview: (() -> Unit)?,
    onChangeBot: (() -> Unit)?,
    onReplayBotBanter: (() -> Unit)?
) {
    CoachBannerCard(
        coach = coachState.activeCoach,
        voiceline = coachState.currentVoiceline,
        isMuted = isMuted,
        isAiLoading = coachState.isAiLoading,
        isAiCommentary = coachState.isAiCommentary,
        isAutoLiveAiEnabled = coachState.isAutoLiveAiEnabled,
        onToggleMute = onToggleMute,
        onSpeakAgain = onReplayVoiceline,
        onToggleAutoLiveAi = if (isOnlineSupported) onToggleAutoLiveAi else null,
        onAskAiCoach = if (isOnlineSupported) onAskAiCoach else null
    )
    AiErrorBanner(coachState.aiError)
    DrawOfferBannerIfVisible(
        gameState = gameState,
        currentUserId = currentUserId,
        onAcceptDraw = onAcceptDraw,
        onDeclineDraw = onDeclineDraw
    )
    BotBanterBanner(
        gameState = gameState,
        onChangeBot = onChangeBot,
        onReplayBotBanter = onReplayBotBanter
    )
    MoveHistoryStrip(pgnMoves = gameState.pgnMoves)
    GameControlsRow(
        gameState = gameState,
        onFlipBoard = onFlipBoard,
        onOfferDraw = onOfferDraw,
        onNewBotGame = onNewBotGame,
        onResign = onResign
    )
    GameOverCard(
        gameState = gameState,
        coachState = coachState,
        isOnlineSupported = isOnlineSupported,
        onRequestPostGameReview = onRequestPostGameReview,
        onNewBotGame = onNewBotGame
    )
}

@Composable
private fun AiErrorBanner(aiError: String?) {
    if (aiError != null) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = aiError,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.padding(10.dp)
            )
        }
    }
}

@Composable
private fun DrawOfferBannerIfVisible(
    gameState: ActiveGameState,
    currentUserId: String,
    onAcceptDraw: () -> Unit,
    onDeclineDraw: () -> Unit
) {
    if (gameState.mode == PlayMode.ONLINE &&
        gameState.outcome == GameOutcome.ONGOING &&
        gameState.drawOfferByUid.isNotBlank() &&
        gameState.drawOfferByUid != currentUserId
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${gameState.opponentName} offers a draw",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onDeclineDraw) { Text("Decline") }
                Button(onClick = onAcceptDraw) { Text("Accept") }
            }
        }
    }
}

@Composable
private fun BotBanterBanner(
    gameState: ActiveGameState,
    onChangeBot: (() -> Unit)?,
    onReplayBotBanter: (() -> Unit)?
) {
    val bot = gameState.activeBot
    val banter = gameState.botBanter
    if (gameState.mode == PlayMode.BOT && bot != null && !banter.isNullOrBlank()) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = bot.avatarRes),
                    contentDescription = "${bot.name} portrait",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .border(1.dp, MaterialTheme.colorScheme.secondary, CircleShape)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${bot.name}: \"$banter\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (onReplayBotBanter != null) {
                    IconButton(
                        onClick = onReplayBotBanter,
                        modifier = Modifier.testTag("hear_bot_banter_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Hear ${bot.name} voiceline",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                if (onChangeBot != null) {
                    TextButton(
                        onClick = onChangeBot,
                        modifier = Modifier.testTag("switch_bot_button")
                    ) {
                        Text("Switch")
                    }
                }
            }
        }
    }
}

@Composable
private fun MoveHistoryStrip(pgnMoves: List<String>) {
    if (pgnMoves.isNotEmpty()) {
        val movePairs = remember(pgnMoves) { pgnMoves.chunked(2) }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(movePairs) { idx, pair ->
                    val text = if (pair.size == 2) {
                        "${idx + 1}. ${pair[0]} ${pair[1]}"
                    } else {
                        "${idx + 1}. ${pair[0]}"
                    }
                    Text(
                        text = text,
                        fontFamily = MonoNotationFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (idx == movePairs.lastIndex) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun GameControlsRow(
    gameState: ActiveGameState,
    onFlipBoard: () -> Unit,
    onOfferDraw: () -> Unit,
    onNewBotGame: () -> Unit,
    onResign: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = onFlipBoard,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("flip_board_button")
        ) {
            Icon(Icons.Filled.FlipCameraAndroid, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Flip")
        }

        if (gameState.mode == PlayMode.ONLINE && gameState.outcome == GameOutcome.ONGOING) {
            OutlinedButton(
                onClick = onOfferDraw,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("offer_draw_button")
            ) {
                Icon(Icons.Filled.Handshake, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Draw")
            }
        } else {
            OutlinedButton(
                onClick = onNewBotGame,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("rematch_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("New")
            }
        }

        if (gameState.outcome == GameOutcome.ONGOING) {
            OutlinedButton(
                onClick = onResign,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("resign_button")
            ) {
                Icon(
                    Icons.Filled.Flag,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Resign", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun GameOverCard(
    gameState: ActiveGameState,
    coachState: CoachUiState,
    isOnlineSupported: Boolean,
    onRequestPostGameReview: (() -> Unit)?,
    onNewBotGame: () -> Unit
) {
    if (gameState.outcome != GameOutcome.ONGOING) {
        val headline = when (gameState.outcome) {
            GameOutcome.WHITE_WIN -> "White Wins!"
            GameOutcome.BLACK_WIN -> "Black Wins!"
            GameOutcome.DRAW -> "Game Drawn"
            GameOutcome.ONGOING -> ""
        }
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = "Ended by ${gameState.resultReason.replace('_', ' ')}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (coachState.postGameReview != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = coachState.postGameReview,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isOnlineSupported && onRequestPostGameReview != null) {
                        Button(
                            onClick = onRequestPostGameReview,
                            enabled = !coachState.isReviewLoading,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("post_game_review_button")
                        ) {
                            if (coachState.isReviewLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Reviewing...")
                            } else {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Coach Review")
                            }
                        }
                    }
                    if (gameState.mode != PlayMode.ONLINE) {
                        OutlinedButton(
                            onClick = onNewBotGame,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("Play Again")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerClockBar(
    name: String,
    rating: Int,
    @DrawableRes avatarRes: Int,
    isActiveTurn: Boolean,
    isThinking: Boolean,
    capturedPieces: List<Piece>,
    materialLead: Int,
    clockMs: Long
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isActiveTurn) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
        tonalElevation = if (isActiveTurn) 3.dp else 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Image(
                painter = painterResource(id = avatarRes),
                contentDescription = "$name avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .border(
                        width = if (isActiveTurn) 1.5.dp else 1.dp,
                        color = if (isActiveTurn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        shape = CircleShape
                    )
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "($rating)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isThinking) {
                        Spacer(modifier = Modifier.width(8.dp))
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp
                        )
                    }
                }
                if (capturedPieces.isNotEmpty() || materialLead > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        capturedPieces.take(8).forEach { p ->
                            Box(modifier = Modifier.size(16.dp)) {
                                ChessPieceGraphic(piece = p)
                            }
                        }
                        if (materialLead > 0) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "+$materialLead",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isActiveTurn) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
            ) {
                Text(
                    text = formatClock(clockMs),
                    fontFamily = MonoNotationFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isActiveTurn) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

private fun formatClock(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%02d:%02d".format(min, sec)
}
