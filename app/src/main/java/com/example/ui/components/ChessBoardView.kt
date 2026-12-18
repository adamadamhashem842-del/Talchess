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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.isAltPressed
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.chess.AnnotationColor
import com.example.chess.BoardAnnotations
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

private val TargetRingColor = Color(0x6B1B1F23)
private val TargetDotColor = Color(0x571B1F23)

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
    modifier: Modifier = Modifier,
    annotations: BoardAnnotations = BoardAnnotations(),
    arrowModeEnabled: Boolean = false,
    activeAnnotationColor: AnnotationColor = AnnotationColor.EMERALD,
    onToggleArrow: ((Square, Square, AnnotationColor) -> Unit)? = null,
    onToggleHighlight: ((Square, AnnotationColor) -> Unit)? = null,
    onClearAnnotations: (() -> Unit)? = null
) {
    val legalTargetSquares = remember(legalTargets) {
        legalTargets.mapTo(HashSet(legalTargets.size * 2 + 1)) { it.to }
    }
    val whiteInCheckSq = remember(position) {
        if (ChessEngine.isInCheck(position, PieceColor.WHITE)) {
            ChessEngine.findKing(position, PieceColor.WHITE)
        } else null
    }
    val blackInCheckSq = remember(position) {
        if (ChessEngine.isInCheck(position, PieceColor.BLACK)) {
            ChessEngine.findKing(position, PieceColor.BLACK)
        } else null
    }

    var previewFrom by remember { mutableStateOf<Square?>(null) }
    var previewTo by remember { mutableStateOf<Square?>(null) }
    var previewColor by remember { mutableStateOf(activeAnnotationColor) }

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val boundedHeight = if (maxHeight.value.isFinite()) maxHeight else maxWidth
        val boardSize = min(maxWidth, boundedHeight)
        Surface(
            modifier = Modifier
                .size(boardSize)
                .testTag("chess_board"),
            shape = RoundedCornerShape(10.dp),
            tonalElevation = 2.dp,
            shadowElevation = 2.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(flipped, arrowModeEnabled, activeAnnotationColor, onToggleArrow, onToggleHighlight) {
                        if (onToggleArrow == null && onToggleHighlight == null) return@pointerInput
                        awaitPointerEventScope {
                            var drawing = false
                            var startSq: Square? = null
                            var lastSq: Square? = null
                            var strokeColor = activeAnnotationColor

                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val firstChange = event.changes.firstOrNull() ?: continue

                                if (!drawing) {
                                    val isSecondaryPress = event.type == PointerEventType.Press && event.buttons.isSecondaryPressed
                                    val isArrowTouchPress = arrowModeEnabled && event.type == PointerEventType.Press && firstChange.pressed
                                    if (isSecondaryPress || isArrowTouchPress) {
                                        val sq = offsetToBoardSquare(firstChange.position, size, flipped)
                                        if (sq != null) {
                                            drawing = true
                                            startSq = sq
                                            lastSq = sq
                                            strokeColor = when {
                                                event.keyboardModifiers.isShiftPressed -> AnnotationColor.CYAN
                                                event.keyboardModifiers.isAltPressed -> AnnotationColor.CRIMSON
                                                event.keyboardModifiers.isCtrlPressed -> AnnotationColor.AMBER
                                                else -> activeAnnotationColor
                                            }
                                            previewFrom = sq
                                            previewTo = sq
                                            previewColor = strokeColor
                                            event.changes.forEach { it.consume() }
                                        }
                                    }
                                } else {
                                    event.changes.forEach { it.consume() }
                                    val sq = offsetToBoardSquare(firstChange.position, size, flipped)
                                    if (sq != null) {
                                        lastSq = sq
                                        previewTo = sq
                                    }
                                    val allReleased = event.type == PointerEventType.Release ||
                                        event.changes.none { it.pressed }
                                    if (allReleased) {
                                        val from = startSq
                                        val to = lastSq ?: from
                                        if (from != null && to != null) {
                                            if (from == to) {
                                                onToggleHighlight?.invoke(from, strokeColor)
                                            } else {
                                                onToggleArrow?.invoke(from, to, strokeColor)
                                            }
                                        }
                                        drawing = false
                                        startSq = null
                                        lastSq = null
                                        previewFrom = null
                                        previewTo = null
                                    }
                                }
                            }
                        }
                    }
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
                                key(visualRow * 8 + visualCol) {
                                    val file = if (flipped) 7 - visualCol else visualCol
                                    val sq = Square(file, rank)
                                    val isLight = (file + rank) % 2 == 1
                                    val piece = position.pieceAt(sq)
                                    val isLegalTarget = sq in legalTargetSquares
                                    val showHandCursor = arrowModeEnabled ||
                                        (interactive && (isLegalTarget || (piece != null && piece.color == position.turn)))

                                    BoardSquareCell(
                                        square = sq,
                                        piece = piece,
                                        isLight = isLight,
                                        isSelected = selectedSquare == sq,
                                        isLastMove = sq == lastMoveFrom || sq == lastMoveTo,
                                        isKingInCheck = sq == whiteInCheckSq || sq == blackInCheckSq,
                                        isLegalTarget = isLegalTarget,
                                        rankLabel = if (visualCol == 0) "${'1' + rank}" else null,
                                        fileLabel = if (visualRow == 7) "${'a' + file}" else null,
                                        boardTheme = boardTheme,
                                        interactive = interactive && !arrowModeEnabled,
                                        showHandCursor = showHandCursor,
                                        onSquareClick = { clickedSq ->
                                            if (!annotations.isEmpty) {
                                                onClearAnnotations?.invoke()
                                            }
                                            onSquareClick(clickedSq)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                ChessBoardAnnotationsOverlay(
                    annotations = annotations,
                    previewFrom = previewFrom,
                    previewTo = previewTo,
                    previewColor = previewColor,
                    flipped = flipped
                )
            }
        }
    }
}

@Composable
private fun BoardSquareCell(
    square: Square,
    piece: Piece?,
    isLight: Boolean,
    isSelected: Boolean,
    isLastMove: Boolean,
    isKingInCheck: Boolean,
    isLegalTarget: Boolean,
    rankLabel: String?,
    fileLabel: String?,
    boardTheme: BoardTheme,
    interactive: Boolean,
    showHandCursor: Boolean,
    onSquareClick: (Square) -> Unit,
    modifier: Modifier = Modifier
) {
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

    val hoverModifier = if (showHandCursor) {
        Modifier.pointerHoverIcon(PointerIcon.Hand)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .background(sqBg)
            .then(hoverModifier)
            .clickable(enabled = interactive) { onSquareClick(square) }
            .testTag("square_${square.toAlgebraic()}")
            .semantics {
                contentDescription = buildString {
                    append("Square ${square.toAlgebraic()}")
                    if (piece != null) {
                        append(", ${piece.color.name.lowercase()} ${piece.type.name.lowercase()}")
                    }
                    if (isLegalTarget) append(", legal move target")
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (rankLabel != null) {
            Text(
                text = rankLabel,
                fontFamily = MonoNotationFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                color = coordColor,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 2.dp, top = 1.dp)
            )
        }
        if (fileLabel != null) {
            Text(
                text = fileLabel,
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
                            color = TargetRingColor,
                            shape = CircleShape
                        )
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(13.dp)
                        .clip(CircleShape)
                        .background(TargetDotColor)
                )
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
