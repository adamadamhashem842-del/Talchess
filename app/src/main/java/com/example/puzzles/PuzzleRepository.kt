package com.example.puzzles

data class ChessPuzzle(
    val id: String,
    val title: String,
    val theme: String,
    val rating: Int,
    val fen: String,
    val solutionUci: List<String>,
    val hintText: String,
    val coachNote: String
)

object PuzzleRepository {
    val puzzles: List<ChessPuzzle> = listOf(
        ChessPuzzle(
            id = "pz_backrank_1",
            title = "Corridor Execution",
            theme = "Back Rank Mate",
            rating = 800,
            fen = "6k1/5ppp/8/8/8/8/5PPP/4R1K1 w - - 0 1",
            solutionUci = listOf("e1e8"),
            hintText = "Black's king has no escape square on the seventh rank.",
            coachNote = "Back-rank weaknesses punish neglected pawn shelter immediately."
        ),
        ChessPuzzle(
            id = "pz_scholar_f7",
            title = "F7 Lightning Strike",
            theme = "Mate in 1",
            rating = 850,
            fen = "r1bqk1nr/ppp2ppp/2np4/2b1p3/2B1P3/5Q2/PPPP1PPP/RNB1K1NR w KQkq - 0 4",
            solutionUci = listOf("f3f7"),
            hintText = "The f7 pawn is only defended by the king, while two pieces eye it.",
            coachNote = "Strike f7 before Black completes castling!"
        ),
        ChessPuzzle(
            id = "pz_opera_mate",
            title = "Morphy's Opera Mate",
            theme = "Mate in 1",
            rating = 950,
            fen = "4kb2/5p2/8/6B1/8/8/8/3R2K1 w - - 0 1",
            solutionUci = listOf("d1d8"),
            hintText = "Your bishop guards d8 and covers e7—send the rook to the eighth rank.",
            coachNote = "Opera-house geometry: bishop controls the diagonal while the rook delivers mate."
        ),
        ChessPuzzle(
            id = "pz_arabian_mate",
            title = "Arabian Checkmate",
            theme = "Mate in 1",
            rating = 1050,
            fen = "7k/8/5N2/8/8/8/7R/6K1 w - - 0 1",
            solutionUci = listOf("h2h7"),
            hintText = "Your knight covers g8 and defends the h7 square.",
            coachNote = "Rook and Knight harmonize for the timeless Arabian mate."
        ),
        ChessPuzzle(
            id = "pz_pin_win_queen",
            title = "Absolute Pin",
            theme = "Pin & Win",
            rating = 1100,
            fen = "4k3/4q3/8/8/8/8/4R3/4K3 w - - 0 1",
            solutionUci = listOf("e2e7"),
            hintText = "The Black queen is pinned to the king along the e-file.",
            coachNote = "Exploit absolute pins decisively—the pinned piece cannot step aside."
        ),
        ChessPuzzle(
            id = "pz_double_check_fork",
            title = "Riga Double Check Fork",
            theme = "Double Check & Fork",
            rating = 1200,
            fen = "4k3/8/8/1q6/4N3/8/8/4R1K1 w - - 0 1",
            solutionUci = listOf("e4d6"),
            hintText = "Move the knight to deliver a discovered check while attacking the queen.",
            coachNote = "Double check forces the king to move, leaving the Black queen undefended!"
        ),
        ChessPuzzle(
            id = "pz_royal_skewer",
            title = "Eighth Rank Skewer",
            theme = "Skewer",
            rating = 1250,
            fen = "4k2q/8/8/8/8/8/8/R3K3 w - - 0 1",
            solutionUci = listOf("a1a8"),
            hintText = "Check the king along the eighth rank to win the queen behind it.",
            coachNote = "A skewer is the reverse of a pin—force the king to abandon the queen."
        ),
        ChessPuzzle(
            id = "pz_backrank_double_rook",
            title = "Twin Rook Deflection",
            theme = "Mate in 2",
            rating = 1350,
            fen = "3rr1k1/5ppp/8/8/8/8/4RPPP/4R1K1 w - - 0 1",
            solutionUci = listOf("e2e8", "d8e8", "e1e8"),
            hintText = "Sacrifice your first rook on e8 to deflect the defender.",
            coachNote = "Battery pressure on an open file breaks the back-rank guard."
        ),
        ChessPuzzle(
            id = "pz_queen_deflection",
            title = "Queen Corridor Sacrifice",
            theme = "Mate in 2",
            rating = 1400,
            fen = "3r2k1/5ppp/8/8/8/8/4QPPP/4R1K1 w - - 0 1",
            solutionUci = listOf("e2e8", "d8e8", "e1e8"),
            hintText = "Give up the queen on e8 so your rook finishes the job.",
            coachNote = "Mikhail Tal style: the queen is merely bait to clear the e8 square!"
        ),
        ChessPuzzle(
            id = "pz_philidor_smothered",
            title = "Philidor's Legacy",
            theme = "Smothered Mate in 2",
            rating = 1500,
            fen = "5r1k/6pp/7N/8/8/1Q6/8/6K1 w - - 0 1",
            solutionUci = listOf("b3g8", "f8g8", "h6f7"),
            hintText = "Sacrifice your queen on g8 to force the rook to block the king's escape.",
            coachNote = "A classic smothered mate: the opponent's own rook entombs their king."
        ),
        ChessPuzzle(
            id = "pz_bodens_crossfire",
            title = "Boden's Crossfire",
            theme = "Mate in 2",
            rating = 1600,
            fen = "2kr4/pp1n4/8/8/5B2/2Q5/P3B3/4K3 w - - 0 1",
            solutionUci = listOf("c3c6", "b7c6", "e2a6"),
            hintText = "Smash open the c6 square with a queen sacrifice to unleash both bishops.",
            coachNote = "Two bishops slicing intersecting diagonals leave the king nowhere to hide."
        ),
        ChessPuzzle(
            id = "pz_anastasia_mate",
            title = "Anastasia's Masterpiece",
            theme = "Mate in 3",
            rating = 1750,
            fen = "5rk1/5ppp/8/3N1Q2/8/6R1/8/6K1 w - - 0 1",
            solutionUci = listOf("d5e7", "g8h8", "f5h7", "h8h7", "g3h3"),
            hintText = "Start with a knight check on e7, then sacrifice the queen on h7!",
            coachNote = "Pure Tal magic: knight cuts off g8 & g6, queen drags the king to h7, rook mates!"
        )
    )
}
