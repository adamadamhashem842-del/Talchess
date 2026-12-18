package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.chess.BoardTheme
import com.example.chess.ChessEngine
import com.example.chess.ChessMove
import com.example.chess.ChessPosition
import com.example.chess.Piece
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.Square
import com.example.ui.theme.CheckCrimson
import com.example.ui.theme.MonoNotationFamily

@Composable
fun ChessBoardView(
    position: ChessPosition,
    boardTheme: BoardTheme,
    flipped: Boolean,
    selectedSquare: Square?,
    legalTargets: List<ChessMove>,
    lastMoveFrom: Square?,
    lastMoveTo: Square?,
    interactive: Boolean,
    onSquareClick: (Square) -> Unit,
    modifier: Modifier = Modifier
) {
    val legalTargetSquares = legalTargets.map { it.to }.toSet()
    val whiteInCheckSq = if (ChessEngine.isInCheck(position, PieceColor.WHITE)) {
        ChessEngine.findKing(position, PieceColor.WHITE)
    } else null
    val blackInCheckSq = if (ChessEngine.isInCheck(position, PieceColor.BLACK)) {
        ChessEngine.findKing(position, PieceColor.BLACK)
    } else null

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val boardSize = min(maxWidth, maxHeight.takeIf { it < maxWidth * 1.4f } ?: maxWidth)
        Surface(
            modifier = Modifier
                .size(boardSize)
                .testTag("chess_board"),
            shape = RoundedCornerShape(10.dp),
            tonalElevation = 6.dp,
            shadowElevation = 8.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                for (visualRow in 0 until 8) {
                    val rank = if (flipped) visualRow else 7 - visualRow
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        for (visualCol in 0 until 8) {
                            val file = if (flipped) 7 - visualCol else visualCol
                            val sq = Square(file, rank)
                            val isLight = (file + rank) % 2 == 1
                            val isSelected = selectedSquare == sq
                            val isLastMove = sq == lastMoveFrom || sq == lastMoveTo
                            val isKingInCheck = sq == whiteInCheckSq || sq == blackInCheckSq
                            val isLegalTarget = sq in legalTargetSquares
                            val piece = position.pieceAt(sq)

                            val baseBg = if (isLight) boardTheme.lightSquare else boardTheme.darkSquare
                            val sqBg = when {
                                isKingInCheck -> CheckCrimson.copy(alpha = 0.85f)
                                isSelected -> boardTheme.selectedSquare
                                isLastMove -> boardTheme.highlightSquare.copy(alpha = 0.78f)
                                else -> baseBg
                            }
                            val coordColor = if (isLight) {
                                boardTheme.darkSquare.copy(alpha = 0.88f)
                            } else {
                                boardTheme.lightSquare.copy(alpha = 0.88f)
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .background(sqBg)
                                    .clickable(enabled = interactive) { onSquareClick(sq) }
                                    .testTag("square_${sq.toAlgebraic()}")
                                    .semantics {
                                        contentDescription = buildString {
                                            append("Square ${sq.toAlgebraic()}")
                                            if (piece != null) {
                                                append(", ${piece.color.name.lowercase()} ${piece.type.name.lowercase()}")
                                            }
                                            if (isLegalTarget) append(", legal move target")
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (visualCol == 0) {
                                    Text(
                                        text = "${'1' + rank}",
                                        fontFamily = MonoNotationFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp,
                                        color = coordColor,
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(start = 2.dp, top = 1.dp)
                                    )
                                }
                                if (visualRow == 7) {
                                    Text(
                                        text = "${'a' + file}",
                                        fontFamily = MonoNotationFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp,
                                        color = coordColor,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(end = 2.dp, bottom = 1.dp)
                                    )
                                }

                                if (piece != null) {
                                    ChessPieceGraphic(
                                        piece = piece,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(3.dp)
                                    )
                                }

                                if (isLegalTarget) {
                                    if (piece != null) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(3.dp)
                                                .border(
                                                    width = 3.dp,
                                                    color = Color(0xFF1B1F23).copy(alpha = 0.42f),
                                                    shape = CircleShape
                                                )
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(13.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF1B1F23).copy(alpha = 0.34f))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PromotionPickerDialog(
    color: PieceColor,
    onSelect: (PieceType) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Promote Pawn",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                options.forEach { pieceType ->
                    Surface(
                        onClick = { onSelect(pieceType) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .size(60.dp)
                            .testTag("promote_${pieceType.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier.padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ChessPieceGraphic(piece = Piece(color, pieceType))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
