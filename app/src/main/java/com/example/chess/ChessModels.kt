package com.example.chess

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class PieceColor {
    WHITE, BLACK;

    fun opposite(): PieceColor = if (this == WHITE) BLACK else WHITE
    fun fenChar(): Char = if (this == WHITE) 'w' else 'b'

    companion object {
        fun fromFenChar(c: String): PieceColor =
            if (c.equals("b", ignoreCase = true)) BLACK else WHITE
    }
}

enum class PieceType(val valueCentipawns: Int, val sanLetter: String) {
    PAWN(100, ""),
    KNIGHT(320, "N"),
    BISHOP(330, "B"),
    ROOK(500, "R"),
    QUEEN(900, "Q"),
    KING(20000, "K")
}

@Immutable
data class Piece(
    val color: PieceColor,
    val type: PieceType
) {
    fun fenChar(): Char {
        val base = when (type) {
            PieceType.PAWN -> 'p'
            PieceType.KNIGHT -> 'n'
            PieceType.BISHOP -> 'b'
            PieceType.ROOK -> 'r'
            PieceType.QUEEN -> 'q'
            PieceType.KING -> 'k'
        }
        return if (color == PieceColor.WHITE) base.uppercaseChar() else base
    }

    companion object {
        fun fromFenChar(c: Char): Piece? {
            val color = if (c.isUpperCase()) PieceColor.WHITE else PieceColor.BLACK
            val type = when (c.lowercaseChar()) {
                'p' -> PieceType.PAWN
                'n' -> PieceType.KNIGHT
                'b' -> PieceType.BISHOP
                'r' -> PieceType.ROOK
                'q' -> PieceType.QUEEN
                'k' -> PieceType.KING
                else -> return null
            }
            return Piece(color, type)
        }
    }
}

@Immutable
data class Square(val file: Int, val rank: Int) {
    val index: Int get() = rank * 8 + file

    fun isValid(): Boolean = file in 0..7 && rank in 0..7

    fun toAlgebraic(): String = "${'a' + file}${'1' + rank}"

    companion object {
        fun fromIndex(index: Int): Square = Square(index % 8, index / 8)

        fun fromAlgebraic(str: String): Square? {
            if (str.length < 2) return null
            val f = str[0] - 'a'
            val r = str[1] - '1'
            return if (f in 0..7 && r in 0..7) Square(f, r) else null
        }
    }
}

@Immutable
data class CastlingRights(
    val whiteKingSide: Boolean = true,
    val whiteQueenSide: Boolean = true,
    val blackKingSide: Boolean = true,
    val blackQueenSide: Boolean = true
) {
    fun toFenString(): String {
        val sb = StringBuilder()
        if (whiteKingSide) sb.append('K')
        if (whiteQueenSide) sb.append('Q')
        if (blackKingSide) sb.append('k')
        if (blackQueenSide) sb.append('q')
        return if (sb.isEmpty()) "-" else sb.toString()
    }

    companion object {
        fun fromFenString(str: String): CastlingRights {
            if (str == "-") return CastlingRights(false, false, false, false)
            return CastlingRights(
                whiteKingSide = 'K' in str,
                whiteQueenSide = 'Q' in str,
                blackKingSide = 'k' in str,
                blackQueenSide = 'q' in str
            )
        }
    }
}

@Immutable
data class ChessPosition(
    val board: List<Piece?>,
    val turn: PieceColor,
    val castling: CastlingRights,
    val enPassantSquare: Square?,
    val halfMoveClock: Int,
    val fullMoveNumber: Int
) {
    fun pieceAt(square: Square): Piece? =
        if (square.isValid()) board[square.index] else null

    fun pieceAt(file: Int, rank: Int): Piece? =
        if (file in 0..7 && rank in 0..7) board[rank * 8 + file] else null

    fun boardHashKey(): String =
        ChessEngine.toFen(this).substringBeforeLast(" ").substringBeforeLast(" ")
}

@Immutable
data class ChessMove(
    val from: Square,
    val to: Square,
    val promotion: PieceType? = null,
    val isCastleKingSide: Boolean = false,
    val isCastleQueenSide: Boolean = false,
    val isEnPassant: Boolean = false
) {
    fun toUci(): String {
        val promo = when (promotion) {
            PieceType.QUEEN -> "q"
            PieceType.ROOK -> "r"
            PieceType.BISHOP -> "b"
            PieceType.KNIGHT -> "n"
            else -> ""
        }
        return "${from.toAlgebraic()}${to.toAlgebraic()}$promo"
    }
}

enum class GameOutcome {
    ONGOING,
    WHITE_WIN,
    BLACK_WIN,
    DRAW
}

data class MoveEvaluation(
    val newPosition: ChessPosition,
    val san: String,
    val isCapture: Boolean,
    val capturedPiece: Piece?,
    val isCheck: Boolean,
    val isCheckmate: Boolean,
    val isStalemate: Boolean,
    val isDraw: Boolean,
    val outcome: GameOutcome,
    val reason: String
)

enum class BoardTheme(
    val id: String,
    val displayName: String,
    val lightSquare: Color,
    val darkSquare: Color,
    val highlightSquare: Color,
    val selectedSquare: Color
) {
    TOURNAMENT_EMERALD(
        id = "emerald",
        displayName = "Tournament Emerald",
        lightSquare = Color(0xFFEEEED2),
        darkSquare = Color(0xFF4B7356),
        highlightSquare = Color(0xFFBACB44),
        selectedSquare = Color(0xFFF6F669)
    ),
    WALNUT_CLASSIC(
        id = "walnut",
        displayName = "Walnut Classic",
        lightSquare = Color(0xFFF0D9B5),
        darkSquare = Color(0xFFB58863),
        highlightSquare = Color(0xFFCDD26A),
        selectedSquare = Color(0xFFF7EC74)
    ),
    MIDNIGHT_OBSIDIAN(
        id = "obsidian",
        displayName = "Obsidian Gold",
        lightSquare = Color(0xFF9AA5B1),
        darkSquare = Color(0xFF34414E),
        highlightSquare = Color(0xFFD9A94E),
        selectedSquare = Color(0xFF66B28B)
    ),
    OCEAN_SLATE(
        id = "slate",
        displayName = "Ocean Slate",
        lightSquare = Color(0xFFDEE3E6),
        darkSquare = Color(0xFF6B8BA4),
        highlightSquare = Color(0xFF7FD1AE),
        selectedSquare = Color(0xFF99E2C4)
    )
}

enum class AnnotationColor(
    val label: String,
    val arrowColor: Color,
    val highlightColor: Color
) {
    EMERALD(
        label = "Green",
        arrowColor = Color(0xD922C55E),
        highlightColor = Color(0x7022C55E)
    ),
    AMBER(
        label = "Gold",
        arrowColor = Color(0xD9F59E0B),
        highlightColor = Color(0x70F59E0B)
    ),
    CRIMSON(
        label = "Red",
        arrowColor = Color(0xD9EF4444),
        highlightColor = Color(0x70EF4444)
    ),
    CYAN(
        label = "Blue",
        arrowColor = Color(0xD938BDF8),
        highlightColor = Color(0x7038BDF8)
    )
}

@Immutable
data class BoardArrow(
    val from: Square,
    val to: Square,
    val color: AnnotationColor = AnnotationColor.EMERALD
)

@Immutable
data class BoardHighlight(
    val square: Square,
    val color: AnnotationColor = AnnotationColor.AMBER
)

@Immutable
data class BoardAnnotations(
    val arrows: List<BoardArrow> = emptyList(),
    val highlights: List<BoardHighlight> = emptyList()
) {
    val isEmpty: Boolean get() = arrows.isEmpty() && highlights.isEmpty()

    fun toggleArrow(from: Square, to: Square, color: AnnotationColor): BoardAnnotations {
        if (from == to) return toggleHighlight(from, color)
        val existing = arrows.firstOrNull { it.from == from && it.to == to }
        val next = if (existing != null && existing.color == color) {
            arrows.filterNot { it.from == from && it.to == to }
        } else {
            arrows.filterNot { it.from == from && it.to == to } + BoardArrow(from, to, color)
        }
        return copy(arrows = next)
    }

    fun toggleHighlight(square: Square, color: AnnotationColor): BoardAnnotations {
        val existing = highlights.firstOrNull { it.square == square }
        val next = if (existing != null && existing.color == color) {
            highlights.filterNot { it.square == square }
        } else {
            highlights.filterNot { it.square == square } + BoardHighlight(square, color)
        }
        return copy(highlights = next)
    }
}

