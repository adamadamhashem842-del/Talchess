package com.example.chess

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.random.Random

enum class BotDifficulty(val label: String, val elo: Int, val depth: Int, val randomnessCentipawns: Int) {
    CASUAL("Casual", 650, 1, 95),
    CLUB("Club Player", 1050, 2, 35),
    EXPERT("Expert", 1450, 3, 10),
    MASTER("Grandmaster", 1850, 3, 0)
}

enum class CoachStyle {
    TAL_ATTACK,
    POLGAR_TACTICAL,
    FISCHER_PRECISION,
    CAPABLANCA_POSITIONAL
}

object ChessBotEngine {
    private val pawnTable = intArrayOf(
        0,  0,  0,  0,  0,  0,  0,  0,
        5, 10, 10,-20,-20, 10, 10,  5,
        5, -5,-10,  0,  0,-10, -5,  5,
        0,  0,  0, 22, 22,  0,  0,  0,
        5,  5, 12, 26, 26, 12,  5,  5,
        12, 12, 22, 32, 32, 22, 12, 12,
        50, 50, 50, 50, 50, 50, 50, 50,
        0,  0,  0,  0,  0,  0,  0,  0
    )

    private val knightTable = intArrayOf(
        -50,-40,-30,-30,-30,-30,-40,-50,
        -40,-20,  0,  5,  5,  0,-20,-40,
        -30,  5, 14, 18, 18, 14,  5,-30,
        -30,  0, 18, 22, 22, 18,  0,-30,
        -30,  5, 18, 22, 22, 18,  5,-30,
        -30,  0, 14, 18, 18, 14,  0,-30,
        -40,-20,  0,  0,  0,  0,-20,-40,
        -50,-40,-30,-30,-30,-30,-40,-50
    )

    private val bishopTable = intArrayOf(
        -20,-10,-10,-10,-10,-10,-10,-20,
        -10,  5,  0,  0,  0,  0,  5,-10,
        -10, 10, 12, 12, 12, 12, 10,-10,
        -10,  0, 12, 16, 16, 12,  0,-10,
        -10,  5,  8, 16, 16,  8,  5,-10,
        -10,  0,  8, 12, 12,  8,  0,-10,
        -10,  0,  0,  0,  0,  0,  0,-10,
        -20,-10,-10,-10,-10,-10,-10,-20
    )

    private val rookTable = intArrayOf(
        0,  0,  5, 10, 10,  5,  0,  0,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        10, 15, 15, 15, 15, 15, 15, 10,
        0,  0,  0,  0,  0,  0,  0,  0
    )

    private val queenTable = intArrayOf(
        -20,-10,-10, -5, -5,-10,-10,-20,
        -10,  0,  5,  0,  0,  0,  0,-10,
        -10,  5,  5,  5,  5,  5,  0,-10,
        0,  0,  5,  5,  5,  5,  0, -5,
        -5,  0,  5,  5,  5,  5,  0, -5,
        -10,  0,  5,  5,  5,  5,  0,-10,
        -10,  0,  0,  0,  0,  0,  0,-10,
        -20,-10,-10, -5, -5,-10,-10,-20
    )

    private val kingMidTable = intArrayOf(
        20, 30, 10,  0,  0, 10, 30, 20,
        20, 20,  0,  0,  0,  0, 20, 20,
        -10,-20,-20,-20,-20,-20,-20,-10,
        -20,-30,-30,-40,-40,-30,-30,-20,
        -30,-40,-40,-50,-50,-40,-40,-30,
        -30,-40,-40,-50,-50,-40,-40,-30,
        -30,-40,-40,-50,-50,-40,-40,-30,
        -30,-40,-40,-50,-50,-40,-40,-30
    )

    suspend fun selectBestMove(
        pos: ChessPosition,
        difficulty: BotDifficulty,
        style: CoachStyle
    ): ChessMove? = selectBestMove(
        pos = pos,
        depth = difficulty.depth,
        qDepth = if (difficulty == BotDifficulty.MASTER) 3 else 1,
        randomnessCentipawns = difficulty.randomnessCentipawns,
        style = style
    )

    suspend fun selectBestMove(
        pos: ChessPosition,
        depth: Int,
        qDepth: Int,
        randomnessCentipawns: Int,
        style: CoachStyle
    ): ChessMove? = withContext(Dispatchers.Default) {
        val legal = orderMoves(pos, ChessEngine.legalMoves(pos), style)
        if (legal.isEmpty()) return@withContext null

        val safeDepth = depth.coerceAtLeast(1)
        val safeQDepth = qDepth.coerceAtLeast(0)
        val maximizing = pos.turn == PieceColor.WHITE
        val scoredMoves = mutableListOf<Pair<ChessMove, Int>>()

        for (move in legal) {
            val next = ChessEngine.applyMoveUnchecked(pos, move)
            var score = alphaBeta(
                pos = next,
                depth = safeDepth - 1,
                alpha = -1_000_000,
                beta = 1_000_000,
                maximizingWhite = !maximizing,
                style = style,
                qDepth = safeQDepth
            )
            if (randomnessCentipawns > 0) {
                score += Random.nextInt(-randomnessCentipawns, randomnessCentipawns + 1)
            }
            scoredMoves.add(move to score)
        }

        if (maximizing) {
            scoredMoves.maxByOrNull { it.second }?.first
        } else {
            scoredMoves.minByOrNull { it.second }?.first
        }
    }

    private fun alphaBeta(
        pos: ChessPosition,
        depth: Int,
        alpha: Int,
        beta: Int,
        maximizingWhite: Boolean,
        style: CoachStyle,
        qDepth: Int
    ): Int {
        val legal = ChessEngine.legalMoves(pos)
        if (legal.isEmpty()) {
            return if (ChessEngine.isInCheck(pos, pos.turn)) {
                if (maximizingWhite) -900_000 - depth else 900_000 + depth
            } else {
                0
            }
        }
        if (depth <= 0) {
            return quiescence(pos, alpha, beta, maximizingWhite, style, qDepth)
        }

        val ordered = orderMoves(pos, legal, style)
        var a = alpha
        var b = beta

        if (maximizingWhite) {
            var best = -1_000_000
            for (move in ordered) {
                val next = ChessEngine.applyMoveUnchecked(pos, move)
                val eval = alphaBeta(next, depth - 1, a, b, false, style, qDepth)
                if (eval > best) best = eval
                if (best > a) a = best
                if (a >= b) break
            }
            return best
        } else {
            var best = 1_000_000
            for (move in ordered) {
                val next = ChessEngine.applyMoveUnchecked(pos, move)
                val eval = alphaBeta(next, depth - 1, a, b, true, style, qDepth)
                if (eval < best) best = eval
                if (best < b) b = best
                if (a >= b) break
            }
            return best
        }
    }

    private fun quiescence(
        pos: ChessPosition,
        alpha: Int,
        beta: Int,
        maximizingWhite: Boolean,
        style: CoachStyle,
        qDepth: Int
    ): Int {
        val standPat = evaluatePosition(pos, style)
        if (qDepth <= 0) return standPat

        var a = alpha
        var b = beta
        if (maximizingWhite) {
            if (standPat >= b) return b
            if (standPat > a) a = standPat
            val captures = ChessEngine.legalMoves(pos).filter { pos.pieceAt(it.to) != null || it.isEnPassant }
            for (move in orderMoves(pos, captures, style)) {
                val next = ChessEngine.applyMoveUnchecked(pos, move)
                val score = quiescence(next, a, b, false, style, qDepth - 1)
                if (score >= b) return b
                if (score > a) a = score
            }
            return a
        } else {
            if (standPat <= a) return a
            if (standPat < b) b = standPat
            val captures = ChessEngine.legalMoves(pos).filter { pos.pieceAt(it.to) != null || it.isEnPassant }
            for (move in orderMoves(pos, captures, style)) {
                val next = ChessEngine.applyMoveUnchecked(pos, move)
                val score = quiescence(next, a, b, true, style, qDepth - 1)
                if (score <= a) return a
                if (score < b) b = score
            }
            return b
        }
    }

    private fun orderMoves(pos: ChessPosition, moves: List<ChessMove>, style: CoachStyle): List<ChessMove> {
        return moves.sortedByDescending { move ->
            var priority = 0
            val captured = pos.pieceAt(move.to)
            val mover = pos.pieceAt(move.from)
            if (captured != null && mover != null) {
                priority += 10 * captured.type.valueCentipawns - mover.type.valueCentipawns
            }
            if (move.promotion != null) priority += 900
            if (move.isCastleKingSide || move.isCastleQueenSide) priority += 70
            if (style == CoachStyle.TAL_ATTACK || style == CoachStyle.POLGAR_TACTICAL) {
                // Encourage forward piece advances toward enemy side
                val advance = if (pos.turn == PieceColor.WHITE) move.to.rank - move.from.rank else move.from.rank - move.to.rank
                priority += advance * 8
            }
            priority
        }
    }

    fun evaluatePosition(pos: ChessPosition, style: CoachStyle): Int {
        var score = 0
        for (i in 0 until 64) {
            val piece = pos.board[i] ?: continue
            val sq = Square.fromIndex(i)
            val pstRank = if (piece.color == PieceColor.WHITE) sq.rank else 7 - sq.rank
            val pstIdx = pstRank * 8 + sq.file

            val pstBonus = when (piece.type) {
                PieceType.PAWN -> pawnTable[pstIdx]
                PieceType.KNIGHT -> knightTable[pstIdx] + if (style == CoachStyle.TAL_ATTACK && pstRank >= 4) 12 else 0
                PieceType.BISHOP -> bishopTable[pstIdx] + if (style == CoachStyle.FISCHER_PRECISION) 10 else 0
                PieceType.ROOK -> rookTable[pstIdx]
                PieceType.QUEEN -> queenTable[pstIdx] + if (style == CoachStyle.POLGAR_TACTICAL && pstRank >= 4) 10 else 0
                PieceType.KING -> kingMidTable[pstIdx]
            }

            val total = piece.type.valueCentipawns + pstBonus
            score += if (piece.color == PieceColor.WHITE) total else -total
        }

        if (style == CoachStyle.TAL_ATTACK) {
            if (ChessEngine.isInCheck(pos, PieceColor.BLACK)) score += 35
            if (ChessEngine.isInCheck(pos, PieceColor.WHITE)) score -= 35
        }
        return score
    }
}
