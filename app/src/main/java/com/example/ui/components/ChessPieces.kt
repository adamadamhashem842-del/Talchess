package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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

@Composable
fun ChessPieceGraphic(
    piece: Piece,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        drawChessPiece(piece)
    }
}

fun DrawScope.drawChessPiece(piece: Piece) {
    val fill = if (piece.color == PieceColor.WHITE) WhiteFill else BlackFill
    val stroke = if (piece.color == PieceColor.WHITE) WhiteStroke else BlackStroke
    val accent = if (piece.color == PieceColor.WHITE) WhiteAccent else BlackAccent
    val w = size.width
    val h = size.height
    val strokeWidth = (w * 0.048f).coerceAtLeast(1.5f)
    val outlineStyle = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)

    // Subtle drop shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.22f),
        topLeft = Offset(w * 0.20f, h * 0.84f),
        size = Size(w * 0.60f, h * 0.09f)
    )

    when (piece.type) {
        PieceType.PAWN -> drawPawn(w, h, fill, stroke, accent, outlineStyle)
        PieceType.ROOK -> drawRook(w, h, fill, stroke, accent, outlineStyle)
        PieceType.KNIGHT -> drawKnight(w, h, fill, stroke, accent, outlineStyle)
        PieceType.BISHOP -> drawBishop(w, h, fill, stroke, accent, outlineStyle)
        PieceType.QUEEN -> drawQueen(w, h, fill, stroke, accent, outlineStyle)
        PieceType.KING -> drawKing(w, h, fill, stroke, accent, outlineStyle)
    }
}

private fun DrawScope.drawBasePedestal(
    w: Float,
    h: Float,
    leftFrac: Float,
    rightFrac: Float,
    fill: Color,
    stroke: Color,
    outline: Stroke
) {
    val left = w * leftFrac
    val width = w * (rightFrac - leftFrac)
    drawRoundRect(
        color = fill,
        topLeft = Offset(left, h * 0.77f),
        size = Size(width, h * 0.11f),
        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
    )
    drawRoundRect(
        color = stroke,
        topLeft = Offset(left, h * 0.77f),
        size = Size(width, h * 0.11f),
        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
        style = outline
    )
}

private fun DrawScope.drawPawn(
    w: Float,
    h: Float,
    fill: Color,
    stroke: Color,
    accent: Color,
    outline: Stroke
) {
    val body = Path().apply {
        moveTo(w * 0.31f, h * 0.78f)
        cubicTo(w * 0.33f, h * 0.62f, w * 0.41f, h * 0.54f, w * 0.42f, h * 0.46f)
        lineTo(w * 0.58f, h * 0.46f)
        cubicTo(w * 0.59f, h * 0.54f, w * 0.67f, h * 0.62f, w * 0.69f, h * 0.78f)
        close()
    }
    drawPath(body, color = fill)
    drawPath(body, color = stroke, style = outline)

    // Collar
    drawRoundRect(
        color = accent,
        topLeft = Offset(w * 0.36f, h * 0.43f),
        size = Size(w * 0.28f, h * 0.055f),
        cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
    )
    drawRoundRect(
        color = stroke,
        topLeft = Offset(w * 0.36f, h * 0.43f),
        size = Size(w * 0.28f, h * 0.055f),
        cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
        style = outline
    )

    // Head
    drawCircle(color = fill, radius = w * 0.14f, center = Offset(w * 0.50f, h * 0.30f))
    drawCircle(color = stroke, radius = w * 0.14f, center = Offset(w * 0.50f, h * 0.30f), style = outline)

    drawBasePedestal(w, h, 0.24f, 0.76f, fill, stroke, outline)
}

private fun DrawScope.drawRook(
    w: Float,
    h: Float,
    fill: Color,
    stroke: Color,
    accent: Color,
    outline: Stroke
) {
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
    drawPath(tower, color = fill)
    drawPath(tower, color = stroke, style = outline)

    drawLine(
        color = accent,
        start = Offset(w * 0.33f, h * 0.37f),
        end = Offset(w * 0.67f, h * 0.37f),
        strokeWidth = outline.width
    )
    drawBasePedestal(w, h, 0.22f, 0.78f, fill, stroke, outline)
}

private fun DrawScope.drawKnight(
    w: Float,
    h: Float,
    fill: Color,
    stroke: Color,
    accent: Color,
    outline: Stroke
) {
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
    drawPath(horse, color = fill)
    drawPath(horse, color = stroke, style = outline)

    // Eye & mane accent
    drawCircle(color = stroke, radius = w * 0.032f, center = Offset(w * 0.41f, h * 0.29f))
    drawLine(
        color = accent,
        start = Offset(w * 0.56f, h * 0.29f),
        end = Offset(w * 0.64f, h * 0.62f),
        strokeWidth = outline.width * 0.85f,
        cap = StrokeCap.Round
    )
    drawBasePedestal(w, h, 0.22f, 0.78f, fill, stroke, outline)
}

private fun DrawScope.drawBishop(
    w: Float,
    h: Float,
    fill: Color,
    stroke: Color,
    accent: Color,
    outline: Stroke
) {
    // Finial
    drawCircle(color = fill, radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.14f))
    drawCircle(color = stroke, radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.14f), style = outline)

    val mitre = Path().apply {
        moveTo(w * 0.30f, h * 0.77f)
        cubicTo(w * 0.31f, h * 0.58f, w * 0.39f, h * 0.52f, w * 0.39f, h * 0.44f)
        cubicTo(w * 0.31f, h * 0.36f, w * 0.36f, h * 0.22f, w * 0.50f, h * 0.19f)
        cubicTo(w * 0.64f, h * 0.22f, w * 0.69f, h * 0.36f, w * 0.61f, h * 0.44f)
        cubicTo(w * 0.61f, h * 0.52f, w * 0.69f, h * 0.58f, w * 0.70f, h * 0.77f)
        close()
    }
    drawPath(mitre, color = fill)
    drawPath(mitre, color = stroke, style = outline)

    // Diagonal mitre slash
    drawLine(
        color = stroke,
        start = Offset(w * 0.43f, h * 0.37f),
        end = Offset(w * 0.57f, h * 0.27f),
        strokeWidth = outline.width * 0.9f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = accent,
        start = Offset(w * 0.38f, h * 0.47f),
        end = Offset(w * 0.62f, h * 0.47f),
        strokeWidth = outline.width * 0.9f
    )
    drawBasePedestal(w, h, 0.22f, 0.78f, fill, stroke, outline)
}

private fun DrawScope.drawQueen(
    w: Float,
    h: Float,
    fill: Color,
    stroke: Color,
    accent: Color,
    outline: Stroke
) {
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
    drawPath(crown, color = fill)
    drawPath(crown, color = stroke, style = outline)

    val tips = listOf(
        Offset(w * 0.17f, h * 0.28f),
        Offset(w * 0.35f, h * 0.19f),
        Offset(w * 0.50f, h * 0.16f),
        Offset(w * 0.65f, h * 0.19f),
        Offset(w * 0.83f, h * 0.28f)
    )
    for (tip in tips) {
        drawCircle(color = fill, radius = w * 0.038f, center = tip)
        drawCircle(color = stroke, radius = w * 0.038f, center = tip, style = outline)
    }

    drawLine(
        color = accent,
        start = Offset(w * 0.30f, h * 0.67f),
        end = Offset(w * 0.70f, h * 0.67f),
        strokeWidth = outline.width
    )
    drawBasePedestal(w, h, 0.21f, 0.79f, fill, stroke, outline)
}

private fun DrawScope.drawKing(
    w: Float,
    h: Float,
    fill: Color,
    stroke: Color,
    accent: Color,
    outline: Stroke
) {
    // Cross finial
    drawLine(
        color = stroke,
        start = Offset(w * 0.50f, h * 0.10f),
        end = Offset(w * 0.50f, h * 0.26f),
        strokeWidth = outline.width * 1.3f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = stroke,
        start = Offset(w * 0.42f, h * 0.16f),
        end = Offset(w * 0.58f, h * 0.16f),
        strokeWidth = outline.width * 1.3f,
        cap = StrokeCap.Round
    )

    val body = Path().apply {
        moveTo(w * 0.27f, h * 0.77f)
        cubicTo(w * 0.19f, h * 0.48f, w * 0.22f, h * 0.31f, w * 0.38f, h * 0.30f)
        cubicTo(w * 0.45f, h * 0.29f, w * 0.48f, h * 0.34f, w * 0.50f, h * 0.38f)
        cubicTo(w * 0.52f, h * 0.34f, w * 0.55f, h * 0.29f, w * 0.62f, h * 0.30f)
        cubicTo(w * 0.78f, h * 0.31f, w * 0.81f, h * 0.48f, w * 0.73f, h * 0.77f)
        close()
    }
    drawPath(body, color = fill)
    drawPath(body, color = stroke, style = outline)

    drawLine(
        color = stroke,
        start = Offset(w * 0.50f, h * 0.38f),
        end = Offset(w * 0.50f, h * 0.67f),
        strokeWidth = outline.width * 0.85f
    )
    drawLine(
        color = accent,
        start = Offset(w * 0.30f, h * 0.67f),
        end = Offset(w * 0.70f, h * 0.67f),
        strokeWidth = outline.width
    )
    drawBasePedestal(w, h, 0.21f, 0.79f, fill, stroke, outline)
}
