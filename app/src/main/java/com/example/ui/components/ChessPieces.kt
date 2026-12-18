package com.example.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.chess.Piece
import com.example.chess.PieceColor
import com.example.chess.PieceType

private val WhiteFill = Color(0xFFFDF8EE)
private val WhiteStroke = Color(0xFF231F1B)
private val WhiteAccent = Color(0xFFD6C7A9)

private val BlackFill = Color(0xFF20242A)
private val BlackStroke = Color(0xFFE9DFCA)
private val BlackAccent = Color(0xFF47505C)
private val ShadowColor = Color(0x38000000)

@Composable
fun ChessPieceGraphic(
    piece: Piece,
    modifier: Modifier = Modifier
) {
    // drawWithCache constructs Path/Stroke geometry only when size or piece changes,
    // eliminating per-frame allocations on older Android devices and Chromebooks.
    Spacer(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val fill = if (piece.color == PieceColor.WHITE) WhiteFill else BlackFill
                val stroke = if (piece.color == PieceColor.WHITE) WhiteStroke else BlackStroke
                val accent = if (piece.color == PieceColor.WHITE) WhiteAccent else BlackAccent
                val w = size.width
                val h = size.height
                val strokeWidth = (w * 0.048f).coerceAtLeast(1.5f)
                val outlineStyle = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val drawLambda = buildCachedPieceDraw(piece.type, w, h, fill, stroke, accent, outlineStyle)
                onDrawBehind {
                    drawLambda()
                }
            }
    )
}

private fun buildCachedPieceDraw(
    type: PieceType,
    w: Float,
    h: Float,
    fill: Color,
    stroke: Color,
    accent: Color,
    outline: Stroke
): DrawScope.() -> Unit {
    val shadowTopLeft = Offset(w * 0.20f, h * 0.84f)
    val shadowSize = Size(w * 0.60f, h * 0.09f)

    return when (type) {
        PieceType.PAWN -> {
            val base = buildBaseGeometry(w, h, 0.24f, 0.76f)
            val body = Path().apply {
                moveTo(w * 0.31f, h * 0.78f)
                cubicTo(w * 0.33f, h * 0.62f, w * 0.41f, h * 0.54f, w * 0.42f, h * 0.46f)
                lineTo(w * 0.58f, h * 0.46f)
                cubicTo(w * 0.59f, h * 0.54f, w * 0.67f, h * 0.62f, w * 0.69f, h * 0.78f)
                close()
            }
            val collarTopLeft = Offset(w * 0.36f, h * 0.43f)
            val collarSize = Size(w * 0.28f, h * 0.055f)
            val collarCorner = CornerRadius(w * 0.03f, w * 0.03f)
            val headCenter = Offset(w * 0.50f, h * 0.30f)
            val headRadius = w * 0.14f

            val drawer: DrawScope.() -> Unit = {
                drawOval(color = ShadowColor, topLeft = shadowTopLeft, size = shadowSize)
                drawPath(body, color = fill)
                drawPath(body, color = stroke, style = outline)
                drawRoundRect(color = accent, topLeft = collarTopLeft, size = collarSize, cornerRadius = collarCorner)
                drawRoundRect(color = stroke, topLeft = collarTopLeft, size = collarSize, cornerRadius = collarCorner, style = outline)
                drawCircle(color = fill, radius = headRadius, center = headCenter)
                drawCircle(color = stroke, radius = headRadius, center = headCenter, style = outline)
                drawCachedBase(base, fill, stroke, outline)
            }
            drawer
        }
        PieceType.ROOK -> {
            val base = buildBaseGeometry(w, h, 0.22f, 0.78f)
            val tower = Path().apply {
                moveTo(w * 0.28f, h * 0.77f)
                lineTo(w * 0.33f, h * 0.36f)
                lineTo(w * 0.26f, h * 0.32f)
                lineTo(w * 0.26f, h * 0.17f)
                lineTo(w * 0.36f, h * 0.17f)
                lineTo(w * 0.36f, h * 0.24f)
                lineTo(w * 0.44f, h * 0.24f)
                lineTo(w * 0.44f, h * 0.17f)
                lineTo(w * 0.56f, h * 0.17f)
                lineTo(w * 0.56f, h * 0.24f)
                lineTo(w * 0.64f, h * 0.24f)
                lineTo(w * 0.64f, h * 0.17f)
                lineTo(w * 0.74f, h * 0.17f)
                lineTo(w * 0.74f, h * 0.32f)
                lineTo(w * 0.67f, h * 0.36f)
                lineTo(w * 0.72f, h * 0.77f)
                close()
            }
            val lineStart = Offset(w * 0.33f, h * 0.37f)
            val lineEnd = Offset(w * 0.67f, h * 0.37f)

            val drawer: DrawScope.() -> Unit = {
                drawOval(color = ShadowColor, topLeft = shadowTopLeft, size = shadowSize)
                drawPath(tower, color = fill)
                drawPath(tower, color = stroke, style = outline)
                drawLine(color = accent, start = lineStart, end = lineEnd, strokeWidth = outline.width)
                drawCachedBase(base, fill, stroke, outline)
            }
            drawer
        }
        PieceType.KNIGHT -> {
            val base = buildBaseGeometry(w, h, 0.22f, 0.78f)
            val horse = Path().apply {
                moveTo(w * 0.28f, h * 0.77f)
                cubicTo(w * 0.28f, h * 0.58f, w * 0.38f, h * 0.52f, w * 0.44f, h * 0.46f)
                lineTo(w * 0.34f, h * 0.49f)
                cubicTo(w * 0.24f, h * 0.49f, w * 0.20f, h * 0.42f, w * 0.22f, h * 0.36f)
                lineTo(w * 0.36f, h * 0.24f)
                lineTo(w * 0.38f, h * 0.13f)
                lineTo(w * 0.48f, h * 0.20f)
                cubicTo(w * 0.66f, h * 0.22f, w * 0.77f, h * 0.42f, w * 0.73f, h * 0.77f)
                close()
            }
            val eyeCenter = Offset(w * 0.41f, h * 0.29f)
            val eyeRadius = w * 0.032f
            val maneStart = Offset(w * 0.56f, h * 0.29f)
            val maneEnd = Offset(w * 0.64f, h * 0.62f)
            val maneWidth = outline.width * 0.85f

            val drawer: DrawScope.() -> Unit = {
                drawOval(color = ShadowColor, topLeft = shadowTopLeft, size = shadowSize)
                drawPath(horse, color = fill)
                drawPath(horse, color = stroke, style = outline)
                drawCircle(color = stroke, radius = eyeRadius, center = eyeCenter)
                drawLine(color = accent, start = maneStart, end = maneEnd, strokeWidth = maneWidth, cap = StrokeCap.Round)
                drawCachedBase(base, fill, stroke, outline)
            }
            drawer
        }
        PieceType.BISHOP -> {
            val base = buildBaseGeometry(w, h, 0.22f, 0.78f)
            val finialCenter = Offset(w * 0.50f, h * 0.14f)
            val finialRadius = w * 0.055f
            val mitre = Path().apply {
                moveTo(w * 0.30f, h * 0.77f)
                cubicTo(w * 0.31f, h * 0.58f, w * 0.39f, h * 0.52f, w * 0.39f, h * 0.44f)
                cubicTo(w * 0.31f, h * 0.36f, w * 0.36f, h * 0.22f, w * 0.50f, h * 0.19f)
                cubicTo(w * 0.64f, h * 0.22f, w * 0.69f, h * 0.36f, w * 0.61f, h * 0.44f)
                cubicTo(w * 0.61f, h * 0.52f, w * 0.69f, h * 0.58f, w * 0.70f, h * 0.77f)
                close()
            }
            val slashStart = Offset(w * 0.43f, h * 0.37f)
            val slashEnd = Offset(w * 0.57f, h * 0.27f)
            val bandStart = Offset(w * 0.38f, h * 0.47f)
            val bandEnd = Offset(w * 0.62f, h * 0.47f)
            val bandWidth = outline.width * 0.9f

            val drawer: DrawScope.() -> Unit = {
                drawOval(color = ShadowColor, topLeft = shadowTopLeft, size = shadowSize)
                drawCircle(color = fill, radius = finialRadius, center = finialCenter)
                drawCircle(color = stroke, radius = finialRadius, center = finialCenter, style = outline)
                drawPath(mitre, color = fill)
                drawPath(mitre, color = stroke, style = outline)
                drawLine(color = stroke, start = slashStart, end = slashEnd, strokeWidth = bandWidth, cap = StrokeCap.Round)
                drawLine(color = accent, start = bandStart, end = bandEnd, strokeWidth = bandWidth)
                drawCachedBase(base, fill, stroke, outline)
            }
            drawer
        }
        PieceType.QUEEN -> {
            val base = buildBaseGeometry(w, h, 0.21f, 0.79f)
            val crown = Path().apply {
                moveTo(w * 0.27f, h * 0.77f)
                lineTo(w * 0.17f, h * 0.31f)
                lineTo(w * 0.34f, h * 0.46f)
                lineTo(w * 0.35f, h * 0.22f)
                lineTo(w * 0.46f, h * 0.43f)
                lineTo(w * 0.50f, h * 0.19f)
                lineTo(w * 0.54f, h * 0.43f)
                lineTo(w * 0.65f, h * 0.22f)
                lineTo(w * 0.66f, h * 0.46f)
                lineTo(w * 0.83f, h * 0.31f)
                lineTo(w * 0.73f, h * 0.77f)
                close()
            }
            val tip0 = Offset(w * 0.17f, h * 0.28f)
            val tip1 = Offset(w * 0.35f, h * 0.19f)
            val tip2 = Offset(w * 0.50f, h * 0.16f)
            val tip3 = Offset(w * 0.65f, h * 0.19f)
            val tip4 = Offset(w * 0.83f, h * 0.28f)
            val tipRadius = w * 0.038f
            val bandStart = Offset(w * 0.30f, h * 0.67f)
            val bandEnd = Offset(w * 0.70f, h * 0.67f)

            val drawer: DrawScope.() -> Unit = {
                drawOval(color = ShadowColor, topLeft = shadowTopLeft, size = shadowSize)
                drawPath(crown, color = fill)
                drawPath(crown, color = stroke, style = outline)
                drawCircle(color = fill, radius = tipRadius, center = tip0)
                drawCircle(color = stroke, radius = tipRadius, center = tip0, style = outline)
                drawCircle(color = fill, radius = tipRadius, center = tip1)
                drawCircle(color = stroke, radius = tipRadius, center = tip1, style = outline)
                drawCircle(color = fill, radius = tipRadius, center = tip2)
                drawCircle(color = stroke, radius = tipRadius, center = tip2, style = outline)
                drawCircle(color = fill, radius = tipRadius, center = tip3)
                drawCircle(color = stroke, radius = tipRadius, center = tip3, style = outline)
                drawCircle(color = fill, radius = tipRadius, center = tip4)
                drawCircle(color = stroke, radius = tipRadius, center = tip4, style = outline)
                drawLine(color = accent, start = bandStart, end = bandEnd, strokeWidth = outline.width)
                drawCachedBase(base, fill, stroke, outline)
            }
            drawer
        }
        PieceType.KING -> {
            val base = buildBaseGeometry(w, h, 0.21f, 0.79f)
            val crossVStart = Offset(w * 0.50f, h * 0.10f)
            val crossVEnd = Offset(w * 0.50f, h * 0.26f)
            val crossHStart = Offset(w * 0.42f, h * 0.16f)
            val crossHEnd = Offset(w * 0.58f, h * 0.16f)
            val crossWidth = outline.width * 1.3f
            val body = Path().apply {
                moveTo(w * 0.27f, h * 0.77f)
                cubicTo(w * 0.19f, h * 0.48f, w * 0.22f, h * 0.31f, w * 0.38f, h * 0.30f)
                cubicTo(w * 0.45f, h * 0.29f, w * 0.48f, h * 0.34f, w * 0.50f, h * 0.38f)
                cubicTo(w * 0.52f, h * 0.34f, w * 0.55f, h * 0.29f, w * 0.62f, h * 0.30f)
                cubicTo(w * 0.78f, h * 0.31f, w * 0.81f, h * 0.48f, w * 0.73f, h * 0.77f)
                close()
            }
            val ribStart = Offset(w * 0.50f, h * 0.38f)
            val ribEnd = Offset(w * 0.50f, h * 0.67f)
            val ribWidth = outline.width * 0.85f
            val bandStart = Offset(w * 0.30f, h * 0.67f)
            val bandEnd = Offset(w * 0.70f, h * 0.67f)

            val drawer: DrawScope.() -> Unit = {
                drawOval(color = ShadowColor, topLeft = shadowTopLeft, size = shadowSize)
                drawLine(color = stroke, start = crossVStart, end = crossVEnd, strokeWidth = crossWidth, cap = StrokeCap.Round)
                drawLine(color = stroke, start = crossHStart, end = crossHEnd, strokeWidth = crossWidth, cap = StrokeCap.Round)
                drawPath(body, color = fill)
                drawPath(body, color = stroke, style = outline)
                drawLine(color = stroke, start = ribStart, end = ribEnd, strokeWidth = ribWidth)
                drawLine(color = accent, start = bandStart, end = bandEnd, strokeWidth = outline.width)
                drawCachedBase(base, fill, stroke, outline)
            }
            drawer
        }
    }
}

private class BaseGeometry(
    val topLeft: Offset,
    val size: Size,
    val corner: CornerRadius
)

private fun buildBaseGeometry(w: Float, h: Float, leftFrac: Float, rightFrac: Float): BaseGeometry =
    BaseGeometry(
        topLeft = Offset(w * leftFrac, h * 0.77f),
        size = Size(w * (rightFrac - leftFrac), h * 0.11f),
        corner = CornerRadius(w * 0.04f, w * 0.04f)
    )

private fun DrawScope.drawCachedBase(
    base: BaseGeometry,
    fill: Color,
    stroke: Color,
    outline: Stroke
) {
    drawRoundRect(color = fill, topLeft = base.topLeft, size = base.size, cornerRadius = base.corner)
    drawRoundRect(color = stroke, topLeft = base.topLeft, size = base.size, cornerRadius = base.corner, style = outline)
}
