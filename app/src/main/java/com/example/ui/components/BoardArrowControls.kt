package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.chess.AnnotationColor
import com.example.chess.BoardAnnotations
import com.example.chess.BoardArrow
import com.example.chess.Square
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

fun offsetToBoardSquare(
    offset: Offset,
    boardSize: IntSize,
    flipped: Boolean
): Square? {
    if (boardSize.width <= 0 || boardSize.height <= 0) return null
    val col = ((offset.x / boardSize.width.toFloat()) * 8f).toInt().coerceIn(0, 7)
    val row = ((offset.y / boardSize.height.toFloat()) * 8f).toInt().coerceIn(0, 7)
    val file = if (flipped) 7 - col else col
    val rank = if (flipped) row else 7 - row
    return Square(file, rank)
}

@Composable
fun ChessBoardAnnotationsOverlay(
    annotations: BoardAnnotations,
    previewFrom: Square?,
    previewTo: Square?,
    previewColor: AnnotationColor,
    flipped: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val sqWidth = size.width / 8f
        val sqHeight = size.height / 8f

        // 1. Highlighted squares
        for (hl in annotations.highlights) {
            val topLeft = squareTopLeft(hl.square, flipped, sqWidth, sqHeight)
            drawRect(
                color = hl.color.highlightColor,
                topLeft = topLeft,
                size = Size(sqWidth, sqHeight)
            )
            drawRect(
                color = hl.color.arrowColor,
                topLeft = topLeft,
                size = Size(sqWidth, sqHeight),
                style = Stroke(width = (sqWidth * 0.06f).coerceAtLeast(2f))
            )
        }

        // 2. Confirmed tactical arrows (straight, diagonal, and Chess.com bent Knight arrows)
        for (arrow in annotations.arrows) {
            drawChessArrow(
                from = arrow.from,
                to = arrow.to,
                color = arrow.color.arrowColor,
                flipped = flipped,
                sqWidth = sqWidth,
                sqHeight = sqHeight
            )
        }

        // 3. Live drag preview arrow or preview square highlight
        if (previewFrom != null && previewTo != null) {
            if (previewFrom == previewTo) {
                val topLeft = squareTopLeft(previewFrom, flipped, sqWidth, sqHeight)
                drawRect(
                    color = previewColor.highlightColor,
                    topLeft = topLeft,
                    size = Size(sqWidth, sqHeight)
                )
            } else {
                drawChessArrow(
                    from = previewFrom,
                    to = previewTo,
                    color = previewColor.arrowColor.copy(alpha = 0.65f),
                    flipped = flipped,
                    sqWidth = sqWidth,
                    sqHeight = sqHeight
                )
            }
        }
    }
}

private fun squareTopLeft(
    square: Square,
    flipped: Boolean,
    sqWidth: Float,
    sqHeight: Float
): Offset {
    val col = if (flipped) 7 - square.file else square.file
    val row = if (flipped) square.rank else 7 - square.rank
    return Offset(col * sqWidth, row * sqHeight)
}

private fun squareCenter(
    square: Square,
    flipped: Boolean,
    sqWidth: Float,
    sqHeight: Float
): Offset {
    val col = if (flipped) 7 - square.file else square.file
    val row = if (flipped) square.rank else 7 - square.rank
    return Offset((col + 0.5f) * sqWidth, (row + 0.5f) * sqHeight)
}

private fun DrawScope.drawChessArrow(
    from: Square,
    to: Square,
    color: Color,
    flipped: Boolean,
    sqWidth: Float,
    sqHeight: Float
) {
    val start = squareCenter(from, flipped, sqWidth, sqHeight)
    val end = squareCenter(to, flipped, sqWidth, sqHeight)
    val shaftWidth = (sqWidth * 0.20f).coerceAtLeast(5f)
    val headLength = sqWidth * 0.36f
    val headHalfWidth = sqWidth * 0.26f

    val df = abs(to.file - from.file)
    val dr = abs(to.rank - from.rank)
    val isKnightMove = (df == 1 && dr == 2) || (df == 2 && dr == 1)

    if (isKnightMove) {
        // L-shaped bent Chess.com knight arrow: travel along the 2-square axis first, then turn 90 degrees
        val corner = if (dr == 2) {
            Offset(start.x, end.y)
        } else {
            Offset(end.x, start.y)
        }

        val firstDx = corner.x - start.x
        val firstDy = corner.y - start.y
        val firstLen = kotlin.math.hypot(firstDx, firstDy).coerceAtLeast(1f)
        val trimmedStart = Offset(
            start.x + (firstDx / firstLen) * (sqWidth * 0.22f),
            start.y + (firstDy / firstLen) * (sqHeight * 0.22f)
        )

        val secondDx = end.x - corner.x
        val secondDy = end.y - corner.y
        val secondLen = kotlin.math.hypot(secondDx, secondDy).coerceAtLeast(1f)
        val ux = secondDx / secondLen
        val uy = secondDy / secondLen
        val shaftEnd = Offset(end.x - ux * (headLength * 0.65f), end.y - uy * (headLength * 0.65f))

        val path = Path().apply {
            moveTo(trimmedStart.x, trimmedStart.y)
            lineTo(corner.x, corner.y)
            lineTo(shaftEnd.x, shaftEnd.y)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = shaftWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawArrowHead(tip = Offset(end.x - ux * (sqWidth * 0.08f), end.y - uy * (sqHeight * 0.08f)), angle = atan2(uy, ux), headLength = headLength, headHalfWidth = headHalfWidth, color = color)
    } else {
        val dx = end.x - start.x
        val dy = end.y - start.y
        val dist = kotlin.math.hypot(dx, dy).coerceAtLeast(1f)
        val ux = dx / dist
        val uy = dy / dist
        val trimmedStart = Offset(start.x + ux * (sqWidth * 0.24f), start.y + uy * (sqHeight * 0.24f))
        val tip = Offset(end.x - ux * (sqWidth * 0.08f), end.y - uy * (sqHeight * 0.08f))
        val shaftEnd = Offset(tip.x - ux * (headLength * 0.72f), tip.y - uy * (headLength * 0.72f))

        drawLine(
            color = color,
            start = trimmedStart,
            end = shaftEnd,
            strokeWidth = shaftWidth,
            cap = StrokeCap.Round
        )
        drawArrowHead(
            tip = tip,
            angle = atan2(uy, ux),
            headLength = headLength,
            headHalfWidth = headHalfWidth,
            color = color
        )
    }
}

private fun DrawScope.drawArrowHead(
    tip: Offset,
    angle: Float,
    headLength: Float,
    headHalfWidth: Float,
    color: Color
) {
    val backX = tip.x - headLength * cos(angle)
    val backY = tip.y - headLength * sin(angle)
    val perpX = -sin(angle) * headHalfWidth
    val perpY = cos(angle) * headHalfWidth

    val headPath = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(backX + perpX, backY + perpY)
        lineTo(backX - perpX, backY - perpY)
        close()
    }
    drawPath(path = headPath, color = color)
}

@Composable
fun BoardArrowToolbar(
    arrowModeEnabled: Boolean,
    activeColor: AnnotationColor,
    hasAnnotations: Boolean,
    onToggleArrowMode: () -> Unit,
    onSelectColor: (AnnotationColor) -> Unit,
    onClearAnnotations: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                FilterChip(
                    selected = arrowModeEnabled,
                    onClick = onToggleArrowMode,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Draw,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = if (arrowModeEnabled) "Arrows: ON" else "Arrows",
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    modifier = Modifier.testTag("toggle_arrow_mode_button")
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnnotationColor.entries.forEach { color ->
                        val selected = color == activeColor
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable { onSelectColor(color) }
                                .semantics {
                                    contentDescription = "${color.label} arrow color"
                                }
                                .testTag("arrow_color_${color.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (selected) 20.dp else 15.dp)
                                    .clip(CircleShape)
                                    .background(color.arrowColor.copy(alpha = 1f))
                                    .then(
                                        if (selected) {
                                            Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                        } else {
                                            Modifier
                                        }
                                    )
                            )
                        }
                    }
                }
            }

            if (hasAnnotations) {
                IconButton(
                    onClick = onClearAnnotations,
                    modifier = Modifier.testTag("clear_arrows_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Clear,
                        contentDescription = "Clear board arrows",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Right-drag on laptop",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
