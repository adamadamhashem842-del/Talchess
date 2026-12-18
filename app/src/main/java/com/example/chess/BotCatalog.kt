package com.example.chess

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import com.example.R

enum class BotTier(val label: String) {
    BEGINNER("Beginner"),
    INTERMEDIATE("Intermediate"),
    ADVANCED("Advanced"),
    MASTER("Master")
}

@Immutable
data class ChessBot(
    val id: String,
    val name: String,
    val elo: Int,
    val tier: BotTier,
    val tagline: String,
    val playStyleLabel: String,
    val style: CoachStyle,
    @DrawableRes val avatarRes: Int,
    val searchDepth: Int,
    val quiescenceDepth: Int,
    val randomnessCentipawns: Int,
    val speechPitch: Float,
    val speechRate: Float,
    val bio: String,
    val openingLines: List<String>,
    val captureLines: List<String>,
    val checkLines: List<String>,
    val sacrificeLines: List<String>,
    val winLines: List<String>,
    val lossLines: List<String>
) {
    val openingLine: String get() = openingLines.first()
    val captureLine: String get() = captureLines.first()
    val checkLine: String get() = checkLines.first()
    val winLine: String get() = winLines.first()
    val lossLine: String get() = lossLines.first()

    fun randomOpening(): String = openingLines.random()
    fun randomCapture(): String = captureLines.random()
    fun randomCheck(): String = checkLines.random()
    fun randomSacrifice(): String = sacrificeLines.random()
    fun randomWin(): String = winLines.random()
    fun randomLoss(): String = lossLines.random()
}

object BotCatalog {
    val all: List<ChessBot> = listOf(
        ChessBot(
            id = "bot_martin",
            name = "Martin Jr.",
            elo = 450,
            tier = BotTier.BEGINNER,
            tagline = "Café Regular",
            playStyleLabel = "Friendly & Casual",
            style = CoachStyle.CAPABLANCA_POSITIONAL,
            avatarRes = R.drawable.img_bot_martin,
            searchDepth = 1,
            quiescenceDepth = 0,
            randomnessCentipawns = 210,
            speechPitch = 1.08f,
            speechRate = 1.02f,
            bio = "Plays chess over morning espresso and occasionally misses a fork. Ideal for warming up new openings.",
            openingLines = listOf(
                "Pull up a chair! Let's have a friendly game over coffee.",
                "Espresso is fresh, board is set—your move, friend!",
                "No stress today, let's just play some fun chess."
            ),
            captureLines = listOf(
                "Ooh, I'll happily scoop that one up!",
                "Wait—was that free? Thank you kindly!",
                "Nice! One extra piece for my coffee tab."
            ),
            checkLines = listOf(
                "Check! Watch your king there, friend.",
                "Whoa, check! Did I just find a tactic?",
                "Check! Better tuck that king somewhere cozy."
            ),
            sacrificeLines = listOf(
                "Whoa, bold sacrifice! You're scaring me!",
                "Did you mean to drop that, or is a trap coming?!"
            ),
            winLines = listOf(
                "Whoa, I actually pulled that off! Rematch?",
                "Did you see that checkmate? Best espresso game ever!"
            ),
            lossLines = listOf(
                "Well played! You completely outsmarted me.",
                "Oof, walked right into that mate—great game!"
            )
        ),
        ChessBot(
            id = "bot_svetlana",
            name = "Svetlana",
            elo = 700,
            tier = BotTier.BEGINNER,
            tagline = "Queen Raider",
            playStyleLabel = "Early Traps",
            style = CoachStyle.POLGAR_TACTICAL,
            avatarRes = R.drawable.img_bot_svetlana,
            searchDepth = 1,
            quiescenceDepth = 1,
            randomnessCentipawns = 115,
            speechPitch = 1.14f,
            speechRate = 1.05f,
            bio = "Brings her queen out early to test your f2/f7 defenses. Punish her overextension to take the initiative.",
            openingLines = listOf(
                "Guard your pawns—I love early tactical traps!",
                "Keep an eye on f7 and f2—my queen gets restless fast.",
                "Hope you brushed up on opening tricks!"
            ),
            captureLines = listOf(
                "Caught an undefended piece!",
                "Snatched! Always count your defenders.",
                "Too loose on the flank—mine now!"
            ),
            checkLines = listOf(
                "Check! Is your king safe?",
                "Check! Let's see how you defend this raid.",
                "Check—watch the back rank!"
            ),
            sacrificeLines = listOf(
                "Ooh, flashy! Let's see if the attack actually lands.",
                "A sacrifice? Brave—let's calculate!"
            ),
            winLines = listOf(
                "The early attack worked like a charm!",
                "Queen raid complete! Ready for round two?"
            ),
            lossLines = listOf(
                "Nice defense—you shut down my raid cleanly.",
                "Punished my early queen sortie! Well played."
            )
        ),
        ChessBot(
            id = "bot_nelson",
            name = "Nelson",
            elo = 950,
            tier = BotTier.INTERMEDIATE,
            tagline = "Gambit Junkie",
            playStyleLabel = "Wild & Aggressive",
            style = CoachStyle.TAL_ATTACK,
            avatarRes = R.drawable.img_bot_nelson,
            searchDepth = 2,
            quiescenceDepth = 1,
            randomnessCentipawns = 55,
            speechPitch = 0.96f,
            speechRate = 1.08f,
            bio = "Relentlessly pushes flank pawns and seeks chaotic open files. Expect bold knight leaps toward your king.",
            openingLines = listOf(
                "No quiet draws here—prepare for gambits!",
                "Let's blow the center wide open from move one!",
                "Hold onto your king, I'm coming in swinging."
            ),
            captureLines = listOf(
                "Boom! Opening up the lines!",
                "Smash and grab—who needs quiet positional chess?",
                "Down goes another defender!"
            ),
            checkLines = listOf(
                "Check! Feel the pressure!",
                "Check! Nowhere cozy for your king to hide.",
                "Check—keep running!"
            ),
            sacrificeLines = listOf(
                "Ha! Now THIS is real gambit chess!",
                "Throwing wood into the fire—I love it!"
            ),
            winLines = listOf(
                "Chaos wins again! Want another shot?",
                "The gambit storm broke right through!"
            ),
            lossLines = listOf(
                "Respect! You weathered my storm and struck back.",
                "Okay, okay—you caught my king while I was attacking!"
            )
        ),
        ChessBot(
            id = "bot_antonio",
            name = "Antonio",
            elo = 1200,
            tier = BotTier.INTERMEDIATE,
            tagline = "Club Regular",
            playStyleLabel = "Balanced & Solid",
            style = CoachStyle.CAPABLANCA_POSITIONAL,
            avatarRes = R.drawable.img_bot_antonio,
            searchDepth = 2,
            quiescenceDepth = 1,
            randomnessCentipawns = 26,
            speechPitch = 0.92f,
            speechRate = 0.97f,
            bio = "Develops every minor piece smoothly, castles early, and rarely drops material without a real tactic.",
            openingLines = listOf(
                "Classical development and clean fundamentals. Your move!",
                "Control the center, castle early, enjoy the game.",
                "Solid club chess awaits—let's see your opening prep."
            ),
            captureLines = listOf(
                "A healthy trade for my structure.",
                "Cleanly simplified into a solid position.",
                "I'll accept that exchange gladly."
            ),
            checkLines = listOf(
                "Check—just keeping things tidy.",
                "Check! Mind the open diagonal.",
                "A timely check to improve my coordination."
            ),
            sacrificeLines = listOf(
                "An intriguing sacrifice—I'll verify the calculation calmly.",
                "Respectable courage, though my structure remains firm."
            ),
            winLines = listOf(
                "Good game! Fundamentals carried the endgame.",
                "Steady pressure wins the long game. Care for another?"
            ),
            lossLines = listOf(
                "Sharp play! You broke right through my setup.",
                "Well earned victory—excellent technique."
            )
        ),
        ChessBot(
            id = "bot_isabelle",
            name = "Isabelle",
            elo = 1450,
            tier = BotTier.ADVANCED,
            tagline = "Tactical Shark",
            playStyleLabel = "Forks & Skewers",
            style = CoachStyle.POLGAR_TACTICAL,
            avatarRes = R.drawable.img_bot_isabelle,
            searchDepth = 3,
            quiescenceDepth = 2,
            randomnessCentipawns = 14,
            speechPitch = 1.05f,
            speechRate = 1.03f,
            bio = "Spots double attacks and overloaded defenders fast. Leave a loose knight and she will pounce.",
            openingLines = listOf(
                "Stay sharp—I'm hunting for every tactical motif.",
                "Leave a single piece undefended and I will find the fork.",
                "Let's test your calculation under pressure."
            ),
            captureLines = listOf(
                "Wait until you see the follow-up!",
                "Targeted and eliminated.",
                "That defender was overloaded—mine now."
            ),
            checkLines = listOf(
                "Check! Every square around your king is under watch.",
                "Check with tempo—count the flight squares.",
                "Check! The geometry favors my pieces."
            ),
            sacrificeLines = listOf(
                "Bold tactical shot! Let's see who calculated one ply deeper.",
                "Sharp deflection—very interesting!"
            ),
            winLines = listOf(
                "Tactics always decide the battle!",
                "One double attack turned the whole board."
            ),
            lossLines = listOf(
                "Impressive calculation—you saw deeper than I did.",
                "Flawless tactical defense—hats off!"
            )
        ),
        ChessBot(
            id = "bot_viktor",
            name = "Viktor",
            elo = 1700,
            tier = BotTier.ADVANCED,
            tagline = "Iron Rook",
            playStyleLabel = "Positional Squeeze",
            style = CoachStyle.FISCHER_PRECISION,
            avatarRes = R.drawable.img_bot_viktor,
            searchDepth = 3,
            quiescenceDepth = 2,
            randomnessCentipawns = 6,
            speechPitch = 0.86f,
            speechRate = 0.95f,
            bio = "Targets weak pawns and seizes open files with surgical rook coordination. Tough to crack in the endgame.",
            openingLines = listOf(
                "Precision and patience. Show me your best plan.",
                "Every pawn weakness becomes an endgame target.",
                "No cheap tricks today—only strong chess."
            ),
            captureLines = listOf(
                "Removing a key defender.",
                "Weakness harvested cleanly.",
                "Another file opens for my rooks."
            ),
            checkLines = listOf(
                "Check. Slowly tightening the clamp.",
                "Check—your king has fewer squares now.",
                "Precision check along the open file."
            ),
            sacrificeLines = listOf(
                "A courageous sacrifice. Let us test its soundness.",
                "You challenge my fortress—we shall see."
            ),
            winLines = listOf(
                "Clean technique from opening to mate.",
                "The positional squeeze held until the final move."
            ),
            lossLines = listOf(
                "Brilliant breakthrough—you cracked the fortress.",
                "Masterful execution against my defense."
            )
        ),
        ChessBot(
            id = "bot_riga",
            name = "Riga Engine",
            elo = 1900,
            tier = BotTier.MASTER,
            tagline = "Attacking Silicon",
            playStyleLabel = "Sacrificial Storm",
            style = CoachStyle.TAL_ATTACK,
            avatarRes = R.drawable.img_bot_riga,
            searchDepth = 3,
            quiescenceDepth = 3,
            randomnessCentipawns = 0,
            speechPitch = 0.88f,
            speechRate = 1.06f,
            bio = "An aggressive master-strength engine tuned for king-safety pressure and forcing combinations.",
            openingLines = listOf(
                "Calculation online. Defend your king carefully.",
                "Riga attacking heuristics active—let sparks fly.",
                "King safety weights boosted. Prepare for fire."
            ),
            captureLines = listOf(
                "Initiative converted.",
                "Defender removed from the kingside.",
                "Tactical tension resolved in my favor."
            ),
            checkLines = listOf(
                "Check—forcing variation locked.",
                "Check. King shelter integrity dropping.",
                "Check—calculating mating net!"
            ),
            sacrificeLines = listOf(
                "Sacrifice flagged! High tactical volatility detected!",
                "Dynamic compensation detected—chaos intensifies!"
            ),
            winLines = listOf(
                "Checkmate sequence completed.",
                "Attacking lines converged on your king."
            ),
            lossLines = listOf(
                "Error logged—your counterplay defeated my search.",
                "Extraordinary human intuition—my attack was refuted!"
            )
        ),
        ChessBot(
            id = "bot_maestro",
            name = "Maestro Zero",
            elo = 2100,
            tier = BotTier.MASTER,
            tagline = "Grandmaster Engine",
            playStyleLabel = "Pure Precision",
            style = CoachStyle.FISCHER_PRECISION,
            avatarRes = R.drawable.img_bot_maestro,
            searchDepth = 3,
            quiescenceDepth = 4,
            randomnessCentipawns = 0,
            speechPitch = 0.82f,
            speechRate = 0.96f,
            bio = "Deep tactical quiescence search with zero random blunders. The ultimate offline test in Gambit Club.",
            openingLines = listOf(
                "Maximum precision engaged. Good luck.",
                "Zero blunder tolerance active. Play your strongest chess.",
                "Grandmaster evaluation online—show me your best preparation."
            ),
            captureLines = listOf(
                "Material advantage secured.",
                "Concrete gain verified.",
                "Precision capture executed."
            ),
            checkLines = listOf(
                "Check. Calculating forced lines.",
                "Check. Escape squares constrained.",
                "Check—objective evaluation rising."
            ),
            sacrificeLines = listOf(
                "Calculating your sacrifice deeply...",
                "High-risk complication registered. Evaluating exact lines."
            ),
            winLines = listOf(
                "Victory confirmed by calculation.",
                "Flawless endgame conversion complete."
            ),
            lossLines = listOf(
                "Extraordinary game—you defeated Maestro Zero!",
                "Grandmaster-level play! You outcalculated the engine."
            )
        )
    )

    val defaultBot: ChessBot = all.first { it.id == "bot_antonio" }

    fun byId(id: String): ChessBot = all.firstOrNull { it.id == id } ?: defaultBot
}
