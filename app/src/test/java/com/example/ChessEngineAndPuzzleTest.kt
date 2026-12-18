package com.example

import com.example.chess.AnnotationColor
import com.example.chess.BoardAnnotations
import com.example.chess.BotCatalog
import com.example.chess.BotDifficulty
import com.example.chess.ChessBotEngine
import com.example.chess.ChessEngine
import com.example.chess.CoachStyle
import com.example.chess.GameOutcome
import com.example.chess.PieceColor
import com.example.chess.Square
import com.example.puzzles.PuzzleRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessEngineAndPuzzleTest {

    @Test
    fun startingPositionHas20LegalMoves() {
        val pos = ChessEngine.initialPosition()
        assertEquals(20, ChessEngine.legalMoves(pos).size)
    }

    @Test
    fun fenRoundTripMatchesStartingFen() {
        val pos = ChessEngine.initialPosition()
        assertEquals(ChessEngine.STARTING_FEN, ChessEngine.toFen(pos))
    }

    @Test
    fun foolsMateDetectsCheckmate() {
        var pos = ChessEngine.initialPosition()
        val uciSequence = listOf("f2f3", "e7e5", "g2g4", "d8h4")
        var lastOutcome = GameOutcome.ONGOING
        for (uci in uciSequence) {
            val move = ChessEngine.uciToMove(pos, uci)
            assertNotNull("Expected legal move $uci", move)
            val eval = ChessEngine.applyMove(pos, move!!)
            pos = eval.newPosition
            lastOutcome = eval.outcome
        }
        assertEquals(GameOutcome.BLACK_WIN, lastOutcome)
    }

    @Test
    fun allPuzzlesHaveValidLegalUciSolutions() {
        assertTrue("Expected at least 10 puzzles", PuzzleRepository.puzzles.size >= 10)
        for (puzzle in PuzzleRepository.puzzles) {
            var pos = ChessEngine.fromFen(puzzle.fen)
            var lastEvalOutcome = GameOutcome.ONGOING
            for (uci in puzzle.solutionUci) {
                val move = ChessEngine.uciToMove(pos, uci)
                assertNotNull("Puzzle ${puzzle.id} has illegal move $uci in FEN ${ChessEngine.toFen(pos)}", move)
                val eval = ChessEngine.applyMove(pos, move!!)
                pos = eval.newPosition
                lastEvalOutcome = eval.outcome
            }
            if (puzzle.theme.contains("Mate", ignoreCase = true)) {
                assertEquals(
                    "Puzzle ${puzzle.id} (${puzzle.title}) should end in checkmate",
                    GameOutcome.WHITE_WIN,
                    lastEvalOutcome
                )
            }
        }
    }

    @Test
    fun talBotSelectsLegalMoveQuickly() = runBlocking {
        val pos = ChessEngine.initialPosition()
        val move = ChessBotEngine.selectBestMove(pos, BotDifficulty.CLUB, CoachStyle.TAL_ATTACK)
        assertNotNull(move)
        assertTrue(ChessEngine.legalMoves(pos).contains(move))
    }

    @Test
    fun allCatalogBotsProduceLegalMoves() = runBlocking {
        val pos = ChessEngine.initialPosition()
        val legal = ChessEngine.legalMoves(pos)
        assertTrue("Expected at least 6 bots", BotCatalog.all.size >= 6)
        for (bot in BotCatalog.all) {
            val move = ChessBotEngine.selectBestMove(
                pos = pos,
                depth = bot.searchDepth,
                qDepth = bot.quiescenceDepth,
                randomnessCentipawns = bot.randomnessCentipawns,
                style = bot.style
            )
            assertNotNull("Bot ${bot.name} returned null move", move)
            assertTrue("Bot ${bot.name} returned illegal move", legal.contains(move))
            assertTrue("Bot ${bot.name} missing avatarRes", bot.avatarRes != 0)
            assertTrue("Bot ${bot.name} missing voicelines", bot.openingLines.isNotEmpty() && bot.checkLines.isNotEmpty())
        }
    }

    @Test
    fun boardAnnotationsToggleArrowsAndHighlights() {
        val e2 = Square.fromAlgebraic("e2")!!
        val e4 = Square.fromAlgebraic("e4")!!
        var board = BoardAnnotations()
        board = board.toggleArrow(e2, e4, AnnotationColor.EMERALD)
        assertEquals(1, board.arrows.size)
        // Same arrow + same color toggles off
        board = board.toggleArrow(e2, e4, AnnotationColor.EMERALD)
        assertTrue(board.arrows.isEmpty())
        // Same square toggles highlight
        board = board.toggleArrow(e4, e4, AnnotationColor.AMBER)
        assertEquals(1, board.highlights.size)
        board = board.toggleHighlight(e4, AnnotationColor.AMBER)
        assertTrue(board.highlights.isEmpty())
    }

    @Test
    fun positionContextReflectsCheckAndPhase() {
        val scholarThreat = ChessEngine.fromFen("rnbqkbnr/pppp1ppp/8/4p3/4P3/5Q2/PPPP1PPP/RNB1KBNR b KQkq - 1 2")
        val ctx = ChessEngine.analyzePositionContext(scholarThreat, "Qf3", PieceColor.WHITE)
        assertTrue(ctx.contains("Opening"))
        assertTrue(ctx.contains("Qf3"))
        assertTrue(ctx.contains("Black to move"))
    }
}
