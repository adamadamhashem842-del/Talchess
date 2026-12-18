package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.chess.BoardTheme
import com.example.chess.ChessEngine
import com.example.chess.GameOutcome
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.Square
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
    onChangeBot: (() -> Unit)? = null
) {
    val materialPair = remember(gameState.position) {
        ChessEngine.calculateMaterialBalance(gameState.position)
    }
    val whiteAdv = remember(gameState.position) {
        ChessEngine.materialAdvantageWhite(gameState.position)
    }

    val topIsBlack = !gameState.flipped
    val topColor = if (topIsBlack) PieceColor.BLACK else PieceColor.WHITE
    val bottomColor = topColor.opposite()

    val topName: String
    val topRating: Int
    val bottomName: String
    val bottomRating: Int

    if (gameState.mode == PlayMode.PASS_AND_PLAY) {
        topName = if (topColor == PieceColor.BLACK) "Black Player" else "White Player"
        topRating = 1200
        bottomName = if (bottomColor == PieceColor.BLACK) "Black Player" else "White Player"
        bottomRating = 1200
    } else {
        if (topColor == gameState.playerColor) {
            topName = playerName
            topRating = playerRating
            bottomName = gameState.opponentName
            bottomRating = gameState.opponentRating
        } else {
            topName = gameState.opponentName
            topRating = gameState.opponentRating
            bottomName = playerName
            bottomRating = playerRating
        }
    }

    val topCaptured = if (topColor == PieceColor.WHITE) materialPair.first else materialPair.second
    val bottomCaptured = if (bottomColor == PieceColor.WHITE) materialPair.first else materialPair.second
    val topLead = if (topColor == PieceColor.WHITE && whiteAdv > 0) whiteAdv
    else if (topColor == PieceColor.BLACK && whiteAdv < 0) abs(whiteAdv) else 0
    val bottomLead = if (bottomColor == PieceColor.WHITE && whiteAdv > 0) whiteAdv
    else if (bottomColor == PieceColor.BLACK && whiteAdv < 0) abs(whiteAdv) else 0

    val topClockMs = if (topColor == PieceColor.WHITE) gameState.whiteTimeMs else gameState.blackTimeMs
    val bottomClockMs = if (bottomColor == PieceColor.WHITE) gameState.whiteTimeMs else gameState.blackTimeMs

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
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
                onToggleMute = onToggleMute,
                onSpeakAgain = onReplayVoiceline,
                onAskAiCoach = if (isOnlineSupported) onAskAiCoach else null
            )

            if (coachState.aiError != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = coachState.aiError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Incoming Draw Offer Banner (Online)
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

            // Top Player Bar
            PlayerClockBar(
                name = topName,
                rating = topRating,
                isActiveTurn = gameState.outcome == GameOutcome.ONGOING && gameState.position.turn == topColor,
                isThinking = gameState.isBotThinking && topColor != gameState.playerColor,
                capturedPieces = topCaptured,
                materialLead = topLead,
                clockMs = topClockMs
            )

            // Bot Banter Chip (when playing a dedicated Chess Bot)
            val bot = gameState.activeBot
            val banter = gameState.botBanter
            if (gameState.mode == PlayMode.BOT && bot != null && !banter.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SmartToy,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${bot.name}: \"$banter\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        if (onChangeBot != null) {
                            TextButton(
                                onClick = onChangeBot,
                                modifier = Modifier.testTag("switch_bot_button")
                            ) {
                                Text("Switch Bot")
                            }
                        }
                    }
                }
            }

            // Chess Board
            ChessBoardView(
                position = gameState.position,
                boardTheme = boardTheme,
                flipped = gameState.flipped,
                selectedSquare = gameState.selectedSquare,
                legalTargets = gameState.legalMovesForSelection,
                lastMoveFrom = gameState.lastMoveFrom,
                lastMoveTo = gameState.lastMoveTo,
                interactive = gameState.outcome == GameOutcome.ONGOING && !gameState.isBotThinking,
                onSquareClick = onSquareClick
            )

            // Bottom Player Bar
            PlayerClockBar(
                name = bottomName,
                rating = bottomRating,
                isActiveTurn = gameState.outcome == GameOutcome.ONGOING && gameState.position.turn == bottomColor,
                isThinking = false,
                capturedPieces = bottomCaptured,
                materialLead = bottomLead,
                clockMs = bottomClockMs
            )

            // SAN Move Strip
            if (gameState.pgnMoves.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val movePairs = gameState.pgnMoves.chunked(2)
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

            // Action Controls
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

            // Game Over Summary & Post-Game AI Coach Review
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
                    tonalElevation = 5.dp,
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

            Spacer(modifier = Modifier.height(8.dp))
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
private fun PlayerClockBar(
    name: String,
    rating: Int,
    isActiveTurn: Boolean,
    isThinking: Boolean,
    capturedPieces: List<com.example.chess.Piece>,
    materialLead: Int,
    clockMs: Long
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isActiveTurn) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
        tonalElevation = if (isActiveTurn) 4.dp else 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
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
