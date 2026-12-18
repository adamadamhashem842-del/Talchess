package com.example.chess

import kotlin.math.abs

object ChessEngine {
    const val STARTING_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

    fun initialPosition(): ChessPosition = fromFen(STARTING_FEN)

    fun fromFen(fen: String): ChessPosition {
        val parts = fen.trim().split(Regex("\\s+"))
        val board = MutableList<Piece?>(64) { null }
        val ranks = parts[0].split("/")
        for (fenRankIdx in ranks.indices) {
            val rank = 7 - fenRankIdx
            if (rank !in 0..7) continue
            var file = 0
            for (ch in ranks[fenRankIdx]) {
                if (ch.isDigit()) {
                    file += ch.digitToInt()
                } else {
                    val piece = Piece.fromFenChar(ch)
                    if (piece != null && file in 0..7) {
                        board[rank * 8 + file] = piece
                    }
                    file++
                }
            }
        }
        val turn = if (parts.getOrNull(1) == "b") PieceColor.BLACK else PieceColor.WHITE
        val castling = CastlingRights.fromFenString(parts.getOrNull(2) ?: "-")
        val ep = parts.getOrNull(3)?.let { if (it == "-") null else Square.fromAlgebraic(it) }
        val halfMove = parts.getOrNull(4)?.toIntOrNull() ?: 0
        val fullMove = parts.getOrNull(5)?.toIntOrNull() ?: 1
        return ChessPosition(board, turn, castling, ep, halfMove, fullMove)
    }

    fun toFen(pos: ChessPosition): String {
        val sb = StringBuilder()
        for (rank in 7 downTo 0) {
            var emptyCount = 0
            for (file in 0..7) {
                val piece = pos.pieceAt(file, rank)
                if (piece == null) {
                    emptyCount++
                } else {
                    if (emptyCount > 0) {
                        sb.append(emptyCount)
                        emptyCount = 0
                    }
                    sb.append(piece.fenChar())
                }
            }
            if (emptyCount > 0) sb.append(emptyCount)
            if (rank > 0) sb.append('/')
        }
        sb.append(' ').append(pos.turn.fenChar())
        sb.append(' ').append(pos.castling.toFenString())
        sb.append(' ').append(pos.enPassantSquare?.toAlgebraic() ?: "-")
        sb.append(' ').append(pos.halfMoveClock)
        sb.append(' ').append(pos.fullMoveNumber)
        return sb.toString()
    }

    fun findKing(pos: ChessPosition, color: PieceColor): Square? {
        for (i in 0 until 64) {
            val p = pos.board[i]
            if (p != null && p.color == color && p.type == PieceType.KING) {
                return Square.fromIndex(i)
            }
        }
        return null
    }

    fun isInCheck(pos: ChessPosition, color: PieceColor): Boolean {
        val kingSq = findKing(pos, color) ?: return false
        return isSquareAttackedBy(pos, kingSq, color.opposite())
    }

    fun isSquareAttackedBy(pos: ChessPosition, target: Square, attacker: PieceColor): Boolean {
        // Pawn attacks
        val pawnSourceRank = if (attacker == PieceColor.WHITE) target.rank - 1 else target.rank + 1
        if (pawnSourceRank in 0..7) {
            for (df in listOf(-1, 1)) {
                val f = target.file + df
                if (f in 0..7) {
                    val p = pos.pieceAt(f, pawnSourceRank)
                    if (p != null && p.color == attacker && p.type == PieceType.PAWN) return true
                }
            }
        }

        // Knight attacks
        val knightOffsets = arrayOf(
            -2 to -1, -2 to 1, -1 to -2, -1 to 2,
            1 to -2, 1 to 2, 2 to -1, 2 to 1
        )
        for ((df, dr) in knightOffsets) {
            val f = target.file + df
            val r = target.rank + dr
            val p = pos.pieceAt(f, r)
            if (p != null && p.color == attacker && p.type == PieceType.KNIGHT) return true
        }

        // King attacks
        for (df in -1..1) {
            for (dr in -1..1) {
                if (df == 0 && dr == 0) continue
                val p = pos.pieceAt(target.file + df, target.rank + dr)
                if (p != null && p.color == attacker && p.type == PieceType.KING) return true
            }
        }

        // Rook / Queen orthogonal rays
        val orthDirs = arrayOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
        for ((df, dr) in orthDirs) {
            var f = target.file + df
            var r = target.rank + dr
            while (f in 0..7 && r in 0..7) {
                val p = pos.pieceAt(f, r)
                if (p != null) {
                    if (p.color == attacker && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                f += df
                r += dr
            }
        }

        // Bishop / Queen diagonal rays
        val diagDirs = arrayOf(1 to 1, 1 to -1, -1 to 1, -1 to -1)
        for ((df, dr) in diagDirs) {
            var f = target.file + df
            var r = target.rank + dr
            while (f in 0..7 && r in 0..7) {
                val p = pos.pieceAt(f, r)
                if (p != null) {
                    if (p.color == attacker && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                f += df
                r += dr
            }
        }
        return false
    }

    fun legalMoves(pos: ChessPosition): List<ChessMove> {
        val pseudo = generatePseudoLegalMoves(pos)
        val legal = ArrayList<ChessMove>(pseudo.size)
        for (move in pseudo) {
            val next = applyMoveUnchecked(pos, move)
            if (!isInCheck(next, pos.turn)) {
                legal.add(move)
            }
        }
        return legal
    }

    fun legalMovesFrom(pos: ChessPosition, from: Square): List<ChessMove> {
        val piece = pos.pieceAt(from) ?: return emptyList()
        if (piece.color != pos.turn) return emptyList()
        return legalMoves(pos).filter { it.from == from }
    }

    fun uciToMove(pos: ChessPosition, uci: String): ChessMove? {
        val clean = uci.trim().lowercase()
        if (clean.length < 4) return null
        val from = Square.fromAlgebraic(clean.substring(0, 2)) ?: return null
        val to = Square.fromAlgebraic(clean.substring(2, 4)) ?: return null
        val promo = when (clean.getOrNull(4)) {
            'q' -> PieceType.QUEEN
            'r' -> PieceType.ROOK
            'b' -> PieceType.BISHOP
            'n' -> PieceType.KNIGHT
            else -> null
        }
        return legalMoves(pos).firstOrNull {
            it.from == from && it.to == to && it.promotion == promo
        }
    }

    fun applyMove(
        pos: ChessPosition,
        move: ChessMove,
        positionHistoryCounts: Map<String, Int> = emptyMap()
    ): MoveEvaluation {
        val allLegalBefore = legalMoves(pos)
        val movingPiece = pos.pieceAt(move.from)!!
        val capturedPiece = if (move.isEnPassant) {
            Piece(pos.turn.opposite(), PieceType.PAWN)
        } else {
            pos.pieceAt(move.to)
        }
        val isCapture = capturedPiece != null

        val newPos = applyMoveUnchecked(pos, move)
        val opponentLegal = legalMoves(newPos)
        val opponentInCheck = isInCheck(newPos, newPos.turn)
        val isCheckmate = opponentInCheck && opponentLegal.isEmpty()
        val isStalemate = !opponentInCheck && opponentLegal.isEmpty()

        val hash = newPos.boardHashKey()
        val repCount = (positionHistoryCounts[hash] ?: 0) + 1
        val isThreefold = repCount >= 3
        val isFiftyMove = newPos.halfMoveClock >= 100
        val isInsufficient = hasInsufficientMaterial(newPos)
        val isDraw = isStalemate || isThreefold || isFiftyMove || isInsufficient

        val outcome = when {
            isCheckmate -> if (pos.turn == PieceColor.WHITE) GameOutcome.WHITE_WIN else GameOutcome.BLACK_WIN
            isDraw -> GameOutcome.DRAW
            else -> GameOutcome.ONGOING
        }

        val reason = when {
            isCheckmate -> "checkmate"
            isStalemate -> "stalemate"
            isThreefold -> "threefold_repetition"
            isFiftyMove -> "fifty_move_rule"
            isInsufficient -> "insufficient_material"
            else -> ""
        }

        val san = buildSan(
            movingPiece = movingPiece,
            move = move,
            isCapture = isCapture,
            allLegalBefore = allLegalBefore,
            posBefore = pos,
            isCheck = opponentInCheck,
            isCheckmate = isCheckmate
        )

        return MoveEvaluation(
            newPosition = newPos,
            san = san,
            isCapture = isCapture,
            capturedPiece = capturedPiece,
            isCheck = opponentInCheck,
            isCheckmate = isCheckmate,
            isStalemate = isStalemate,
            isDraw = isDraw,
            outcome = outcome,
            reason = reason
        )
    }

    private fun buildSan(
        movingPiece: Piece,
        move: ChessMove,
        isCapture: Boolean,
        allLegalBefore: List<ChessMove>,
        posBefore: ChessPosition,
        isCheck: Boolean,
        isCheckmate: Boolean
    ): String {
        val suffix = when {
            isCheckmate -> "#"
            isCheck -> "+"
            else -> ""
        }
        if (move.isCastleKingSide) return "O-O$suffix"
        if (move.isCastleQueenSide) return "O-O-O$suffix"

        val sb = StringBuilder()
        if (movingPiece.type == PieceType.PAWN) {
            if (isCapture) {
                sb.append('a' + move.from.file).append('x')
            }
            sb.append(move.to.toAlgebraic())
            if (move.promotion != null) {
                sb.append('=').append(move.promotion.sanLetter)
            }
        } else {
            sb.append(movingPiece.type.sanLetter)
            val ambiguous = allLegalBefore.filter { other ->
                other.to == move.to &&
                    other.from != move.from &&
                    posBefore.pieceAt(other.from)?.type == movingPiece.type
            }
            if (ambiguous.isNotEmpty()) {
                val sameFile = ambiguous.any { it.from.file == move.from.file }
                val sameRank = ambiguous.any { it.from.rank == move.from.rank }
                if (!sameFile) {
                    sb.append('a' + move.from.file)
                } else if (!sameRank) {
                    sb.append('1' + move.from.rank)
                } else {
                    sb.append(move.from.toAlgebraic())
                }
            }
            if (isCapture) sb.append('x')
            sb.append(move.to.toAlgebraic())
        }
        sb.append(suffix)
        return sb.toString()
    }

    fun hasInsufficientMaterial(pos: ChessPosition): Boolean {
        val whitePieces = mutableListOf<Pair<PieceType, Square>>()
        val blackPieces = mutableListOf<Pair<PieceType, Square>>()
        for (i in 0 until 64) {
            val p = pos.board[i] ?: continue
            if (p.type == PieceType.PAWN || p.type == PieceType.ROOK || p.type == PieceType.QUEEN) {
                return false
            }
            if (p.type != PieceType.KING) {
                val sq = Square.fromIndex(i)
                if (p.color == PieceColor.WHITE) whitePieces.add(p.type to sq)
                else blackPieces.add(p.type to sq)
            }
        }
        if (whitePieces.isEmpty() && blackPieces.isEmpty()) return true
        if (whitePieces.size == 1 && blackPieces.isEmpty() &&
            (whitePieces[0].first == PieceType.BISHOP || whitePieces[0].first == PieceType.KNIGHT)
        ) return true
        if (blackPieces.size == 1 && whitePieces.isEmpty() &&
            (blackPieces[0].first == PieceType.BISHOP || blackPieces[0].first == PieceType.KNIGHT)
        ) return true
        if (whitePieces.size == 1 && blackPieces.size == 1 &&
            whitePieces[0].first == PieceType.BISHOP && blackPieces[0].first == PieceType.BISHOP
        ) {
            val wColor = (whitePieces[0].second.file + whitePieces[0].second.rank) % 2
            val bColor = (blackPieces[0].second.file + blackPieces[0].second.rank) % 2
            if (wColor == bColor) return true
        }
        return false
    }

    fun applyMoveUnchecked(pos: ChessPosition, move: ChessMove): ChessPosition {
        val newBoard = pos.board.toMutableList()
        val moving = newBoard[move.from.index]!!
        val captured = newBoard[move.to.index]

        newBoard[move.from.index] = null

        if (move.isEnPassant) {
            val capturedPawnRank = move.from.rank
            newBoard[capturedPawnRank * 8 + move.to.file] = null
        }

        if (move.isCastleKingSide) {
            val rank = move.from.rank
            newBoard[rank * 8 + 5] = newBoard[rank * 8 + 7]
            newBoard[rank * 8 + 7] = null
        } else if (move.isCastleQueenSide) {
            val rank = move.from.rank
            newBoard[rank * 8 + 3] = newBoard[rank * 8 + 0]
            newBoard[rank * 8 + 0] = null
        }

        val placedPiece = if (move.promotion != null) {
            Piece(moving.color, move.promotion)
        } else {
            moving
        }
        newBoard[move.to.index] = placedPiece

        // Update castling rights
        var wks = pos.castling.whiteKingSide
        var wqs = pos.castling.whiteQueenSide
        var bks = pos.castling.blackKingSide
        var bqs = pos.castling.blackQueenSide

        if (moving.type == PieceType.KING) {
            if (moving.color == PieceColor.WHITE) {
                wks = false; wqs = false
            } else {
                bks = false; bqs = false
            }
        }
        if (moving.type == PieceType.ROOK) {
            when (move.from) {
                Square(7, 0) -> wks = false
                Square(0, 0) -> wqs = false
                Square(7, 7) -> bks = false
                Square(0, 7) -> bqs = false
            }
        }
        when (move.to) {
            Square(7, 0) -> wks = false
            Square(0, 0) -> wqs = false
            Square(7, 7) -> bks = false
            Square(0, 7) -> bqs = false
        }

        val nextEp = if (moving.type == PieceType.PAWN && abs(move.to.rank - move.from.rank) == 2) {
            Square(move.from.file, (move.from.rank + move.to.rank) / 2)
        } else {
            null
        }

        val nextHalfMove = if (moving.type == PieceType.PAWN || captured != null || move.isEnPassant) {
            0
        } else {
            pos.halfMoveClock + 1
        }
        val nextFullMove = if (pos.turn == PieceColor.BLACK) pos.fullMoveNumber + 1 else pos.fullMoveNumber

        return ChessPosition(
            board = newBoard,
            turn = pos.turn.opposite(),
            castling = CastlingRights(wks, wqs, bks, bqs),
            enPassantSquare = nextEp,
            halfMoveClock = nextHalfMove,
            fullMoveNumber = nextFullMove
        )
    }

    private fun generatePseudoLegalMoves(pos: ChessPosition): List<ChessMove> {
        val moves = ArrayList<ChessMove>(48)
        val color = pos.turn

        for (i in 0 until 64) {
            val piece = pos.board[i] ?: continue
            if (piece.color != color) continue
            val from = Square.fromIndex(i)

            when (piece.type) {
                PieceType.PAWN -> generatePawnMoves(pos, from, color, moves)
                PieceType.KNIGHT -> generateKnightMoves(pos, from, color, moves)
                PieceType.BISHOP -> generateSlidingMoves(pos, from, color, arrayOf(1 to 1, 1 to -1, -1 to 1, -1 to -1), moves)
                PieceType.ROOK -> generateSlidingMoves(pos, from, color, arrayOf(1 to 0, -1 to 0, 0 to 1, 0 to -1), moves)
                PieceType.QUEEN -> generateSlidingMoves(
                    pos, from, color,
                    arrayOf(1 to 0, -1 to 0, 0 to 1, 0 to -1, 1 to 1, 1 to -1, -1 to 1, -1 to -1),
                    moves
                )
                PieceType.KING -> generateKingMoves(pos, from, color, moves)
            }
        }
        return moves
    }

    private fun generatePawnMoves(
        pos: ChessPosition,
        from: Square,
        color: PieceColor,
        moves: MutableList<ChessMove>
    ) {
        val dir = if (color == PieceColor.WHITE) 1 else -1
        val startRank = if (color == PieceColor.WHITE) 1 else 6
        val promoRank = if (color == PieceColor.WHITE) 7 else 0
        val promoTypes = listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)

        val oneForward = Square(from.file, from.rank + dir)
        if (oneForward.isValid() && pos.pieceAt(oneForward) == null) {
            if (oneForward.rank == promoRank) {
                for (pt in promoTypes) moves.add(ChessMove(from, oneForward, promotion = pt))
            } else {
                moves.add(ChessMove(from, oneForward))
                if (from.rank == startRank) {
                    val twoForward = Square(from.file, from.rank + 2 * dir)
                    if (pos.pieceAt(twoForward) == null) {
                        moves.add(ChessMove(from, twoForward))
                    }
                }
            }
        }

        for (df in listOf(-1, 1)) {
            val target = Square(from.file + df, from.rank + dir)
            if (!target.isValid()) continue
            val occupant = pos.pieceAt(target)
            if (occupant != null && occupant.color != color) {
                if (target.rank == promoRank) {
                    for (pt in promoTypes) moves.add(ChessMove(from, target, promotion = pt))
                } else {
                    moves.add(ChessMove(from, target))
                }
            } else if (pos.enPassantSquare == target) {
                moves.add(ChessMove(from, target, isEnPassant = true))
            }
        }
    }

    private fun generateKnightMoves(
        pos: ChessPosition,
        from: Square,
        color: PieceColor,
        moves: MutableList<ChessMove>
    ) {
        val offsets = arrayOf(
            -2 to -1, -2 to 1, -1 to -2, -1 to 2,
            1 to -2, 1 to 2, 2 to -1, 2 to 1
        )
        for ((df, dr) in offsets) {
            val to = Square(from.file + df, from.rank + dr)
            if (!to.isValid()) continue
            val occupant = pos.pieceAt(to)
            if (occupant == null || occupant.color != color) {
                moves.add(ChessMove(from, to))
            }
        }
    }

    private fun generateSlidingMoves(
        pos: ChessPosition,
        from: Square,
        color: PieceColor,
        dirs: Array<Pair<Int, Int>>,
        moves: MutableList<ChessMove>
    ) {
        for ((df, dr) in dirs) {
            var f = from.file + df
            var r = from.rank + dr
            while (f in 0..7 && r in 0..7) {
                val to = Square(f, r)
                val occupant = pos.pieceAt(to)
                if (occupant == null) {
                    moves.add(ChessMove(from, to))
                } else {
                    if (occupant.color != color) {
                        moves.add(ChessMove(from, to))
                    }
                    break
                }
                f += df
                r += dr
            }
        }
    }

    private fun generateKingMoves(
        pos: ChessPosition,
        from: Square,
        color: PieceColor,
        moves: MutableList<ChessMove>
    ) {
        for (df in -1..1) {
            for (dr in -1..1) {
                if (df == 0 && dr == 0) continue
                val to = Square(from.file + df, from.rank + dr)
                if (!to.isValid()) continue
                val occupant = pos.pieceAt(to)
                if (occupant == null || occupant.color != color) {
                    moves.add(ChessMove(from, to))
                }
            }
        }

        val homeRank = if (color == PieceColor.WHITE) 0 else 7
        if (from != Square(4, homeRank)) return
        val enemy = color.opposite()
        if (isSquareAttackedBy(pos, from, enemy)) return

        val canKingSide = if (color == PieceColor.WHITE) pos.castling.whiteKingSide else pos.castling.blackKingSide
        if (canKingSide &&
            pos.pieceAt(5, homeRank) == null &&
            pos.pieceAt(6, homeRank) == null &&
            pos.pieceAt(7, homeRank)?.let { it.color == color && it.type == PieceType.ROOK } == true &&
            !isSquareAttackedBy(pos, Square(5, homeRank), enemy) &&
            !isSquareAttackedBy(pos, Square(6, homeRank), enemy)
        ) {
            moves.add(ChessMove(from, Square(6, homeRank), isCastleKingSide = true))
        }

        val canQueenSide = if (color == PieceColor.WHITE) pos.castling.whiteQueenSide else pos.castling.blackQueenSide
        if (canQueenSide &&
            pos.pieceAt(3, homeRank) == null &&
            pos.pieceAt(2, homeRank) == null &&
            pos.pieceAt(1, homeRank) == null &&
            pos.pieceAt(0, homeRank)?.let { it.color == color && it.type == PieceType.ROOK } == true &&
            !isSquareAttackedBy(pos, Square(3, homeRank), enemy) &&
            !isSquareAttackedBy(pos, Square(2, homeRank), enemy)
        ) {
            moves.add(ChessMove(from, Square(2, homeRank), isCastleQueenSide = true))
        }
    }

    fun calculateMaterialBalance(pos: ChessPosition): Pair<List<Piece>, List<Piece>> {
        val startingCounts = mapOf(
            PieceType.QUEEN to 1,
            PieceType.ROOK to 2,
            PieceType.BISHOP to 2,
            PieceType.KNIGHT to 2,
            PieceType.PAWN to 8
        )
        val whiteOnBoard = mutableMapOf<PieceType, Int>()
        val blackOnBoard = mutableMapOf<PieceType, Int>()
        for (p in pos.board) {
            if (p == null || p.type == PieceType.KING) continue
            if (p.color == PieceColor.WHITE) {
                whiteOnBoard[p.type] = (whiteOnBoard[p.type] ?: 0) + 1
            } else {
                blackOnBoard[p.type] = (blackOnBoard[p.type] ?: 0) + 1
            }
        }
        val capturedByWhite = mutableListOf<Piece>()
        val capturedByBlack = mutableListOf<Piece>()
        for ((type, startCount) in startingCounts) {
            val missingBlack = (startCount - (blackOnBoard[type] ?: 0)).coerceAtLeast(0)
            repeat(missingBlack) { capturedByWhite.add(Piece(PieceColor.BLACK, type)) }
            val missingWhite = (startCount - (whiteOnBoard[type] ?: 0)).coerceAtLeast(0)
            repeat(missingWhite) { capturedByBlack.add(Piece(PieceColor.WHITE, type)) }
        }
        return capturedByWhite to capturedByBlack
    }

    fun materialAdvantageWhite(pos: ChessPosition): Int {
        var score = 0
        for (p in pos.board) {
            if (p == null || p.type == PieceType.KING) continue
            val valPts = when (p.type) {
                PieceType.PAWN -> 1
                PieceType.KNIGHT, PieceType.BISHOP -> 3
                PieceType.ROOK -> 5
                PieceType.QUEEN -> 9
                PieceType.KING -> 0
            }
            score += if (p.color == PieceColor.WHITE) valPts else -valPts
        }
        return score
    }
}
