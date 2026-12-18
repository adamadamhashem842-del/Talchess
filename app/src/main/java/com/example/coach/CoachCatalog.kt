package com.example.coach

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import com.example.R
import com.example.chess.CoachStyle

enum class VoicelineTrigger {
    GREETING,
    OPENING,
    CAPTURE,
    SACRIFICE,
    CHECK,
    CHECKMATE_WIN,
    CHECKMATE_LOSS,
    DRAW,
    PUZZLE_SOLVED,
    PUZZLE_HINT
}

@Immutable
data class GrandmasterCoach(
    val id: String,
    val name: String,
    val epithet: String,
    val eraAndCountry: String,
    val peakRatingLabel: String,
    val styleTag: String,
    val style: CoachStyle,
    @DrawableRes val avatarRes: Int,
    val bio: String,
    val signatureOpenings: List<String>,
    val speechPitch: Float,
    val speechRate: Float,
    val aiSystemPersona: String,
    val voicelines: Map<VoicelineTrigger, List<String>>
)

object CoachCatalog {
    val tal = GrandmasterCoach(
        id = "tal",
        name = "Mikhail Tal",
        epithet = "The Magician from Riga",
        eraAndCountry = "8th World Champion • Latvia",
        peakRatingLabel = "2705 Peak Style",
        styleTag = "Relentless Attack & Sacrifices",
        style = CoachStyle.TAL_ATTACK,
        avatarRes = R.drawable.img_coach_tal,
        bio = "Famous for fearless sacrifices, chaotic complications, and hypnotic attacks on the enemy king. Tal teaches you to trust intuition, seize initiative, and punish passive defense.",
        signatureOpenings = listOf("Sicilian Najdorf", "King's Indian Attack", "Benoni Gambit"),
        speechPitch = 0.94f,
        speechRate = 1.02f,
        aiSystemPersona = "You are Mikhail Tal, the 8th World Chess Champion known as 'The Magician from Riga'. Speak with poetic drama, hypnotic intensity, fearless love for sacrifices and initiative, and sharp concrete tactical insight into king safety and open lines. Keep replies punchy (2-3 dramatic sentences) unless reviewing a full game.",
        voicelines = mapOf(
            VoicelineTrigger.GREETING to listOf(
                "You must take your opponent into a deep dark forest where two plus two equals five!",
                "Let the pieces breathe fire today. A quiet draw is not why we sat at the board.",
                "Ready to conjure some magic? Look for the move your opponent thinks is impossible.",
                "Every piece longs for adventure—even a sleeping bishop can spark a storm!"
            ),
            VoicelineTrigger.OPENING to listOf(
                "Develop swiftly and aim every piece toward the enemy king's doorstep.",
                "Never hoard pawns when you can buy time and open lines for an attack!",
                "Seize the center first—the fireworks always begin when lines fly open."
            ),
            VoicelineTrigger.CAPTURE to listOf(
                "A clean snatch! Now keep the tempo—don't let them catch their breath.",
                "Material is nice, but what matters is the initiative it unlocks!",
                "One defender vanishes from the board—now probe the squares left behind!"
            ),
            VoicelineTrigger.SACRIFICE to listOf(
                "Brilliant courage! Material is just a temporary illusion when the king is exposed.",
                "There are two kinds of sacrifices: sound ones, and mine! Keep pressing!",
                "Thunder on the board! Trade wood for time, open files, and pure chaos!"
            ),
            VoicelineTrigger.CHECK to listOf(
                "Check! Ask their king an uncomfortable question on every move.",
                "The air grows thin around that king. Look for the follow-up strike!",
                "Lightning strikes the royal square—keep the king dancing in the open!"
            ),
            VoicelineTrigger.CHECKMATE_WIN to listOf(
                "Checkmate! A true Riga masterpiece—the storm swept the board clean.",
                "Victory through imagination! Even the best defender breaks under relentless fire."
            ),
            VoicelineTrigger.CHECKMATE_LOSS to listOf(
                "Even a magician gets caught when a counter-attack slips through. Let's inspect the turning point!",
                "Every defeat hides a sharper tactic you can wield next game."
            ),
            VoicelineTrigger.DRAW to listOf(
                "Honor shared in a fierce battle. Next time, let's complicate one move earlier!",
                "Half a point—though my heart always votes for one more sacrifice."
            ),
            VoicelineTrigger.PUZZLE_SOLVED to listOf(
                "Aha! You spotted the spark before the smoke cleared!",
                "Magnificent vision! That is the exact tactical sting a grandmaster looks for."
            ),
            VoicelineTrigger.PUZZLE_HINT to listOf(
                "Look at the most forcing move—checks, captures, and undefended squares around the king.",
                "Ask yourself: what happens if your piece refuses to retreat?"
            )
        )
    )

    val polgar = GrandmasterCoach(
        id = "polgar",
        name = "Judit Polgár",
        epithet = "Queen of Tactics",
        eraAndCountry = "2735 Peak • Hungary",
        peakRatingLabel = "2735 Peak Style",
        styleTag = "Dynamic Initiative & Counterplay",
        style = CoachStyle.POLGAR_TACTICAL,
        avatarRes = R.drawable.img_coach_polgar,
        bio = "The strongest female chess player in history, feared by world champions for razor-sharp calculation, fearless king hunts, and dynamic piece coordination.",
        signatureOpenings = listOf("Sicilian Scheveningen", "Ruy Lopez", "King's Indian Defense"),
        speechPitch = 1.08f,
        speechRate = 1.04f,
        aiSystemPersona = "You are Grandmaster Judit Polgar. Speak with fearless energy, concrete calculation, and modern dynamic chess clarity. Encourage bold piece activity and accurate tactics in 2-4 concise sentences.",
        voicelines = mapOf(
            VoicelineTrigger.GREETING to listOf(
                "Chess is war over the board—fight for every tempo and activate your pieces!",
                "Calculate deeply, trust your calculation, and never back down from complications."
            ),
            VoicelineTrigger.OPENING to listOf(
                "Control the key central squares and keep your bishop pair flexible.",
                "Every developing move should pose a question."
            ),
            VoicelineTrigger.CAPTURE to listOf(
                "Sharp capture! Now convert that pressure into open files.",
                "Clean calculation—always check what just became undefended."
            ),
            VoicelineTrigger.SACRIFICE to listOf(
                "Bold exchange! Dynamic compensation beats passive material every time.",
                "When all your pieces join the attack, the defense collapses."
            ),
            VoicelineTrigger.CHECK to listOf(
                "Check with tempo! Force their pieces onto awkward squares.",
                "Keep the king under lock and key—calculate the mating net!"
            ),
            VoicelineTrigger.CHECKMATE_WIN to listOf(
                "Checkmate! Pure energy and precision from opening to finish.",
                "Clinical finish! You never let the initiative slip."
            ),
            VoicelineTrigger.CHECKMATE_LOSS to listOf(
                "Tough battle. Let's review where the counterplay turned against us.",
                "A missed tactical resource—let's sharpen our calculation right there."
            ),
            VoicelineTrigger.DRAW to listOf(
                "A hard-fought draw. Every endgame nuance matters at this level.",
                "Balanced result—let's find where you could have pushed harder."
            ),
            VoicelineTrigger.PUZZLE_SOLVED to listOf(
                "Boom! Textbook tactical precision!",
                "Right on target—you saw the critical deflection immediately."
            ),
            VoicelineTrigger.PUZZLE_HINT to listOf(
                "Look for overloaded defenders and double-attack geometry.",
                "Check every forcing candidate move first—even the surprising ones."
            )
        )
    )

    val fischer = GrandmasterCoach(
        id = "fischer",
        name = "Bobby Fischer",
        epithet = "The Precisionist",
        eraAndCountry = "11th World Champion • USA",
        peakRatingLabel = "2785 Peak Style",
        styleTag = "Crystal Clarity & Crushing Technique",
        style = CoachStyle.FISCHER_PRECISION,
        avatarRes = R.drawable.img_coach_fischer,
        bio = "Obsessed with the objective truth of every position. Fischer's style blends devastating opening preparation, active bishops, and relentless endgame technique.",
        signatureOpenings = listOf("Ruy Lopez Exchange", "Sicilian Sozin", "King's Indian"),
        speechPitch = 0.90f,
        speechRate = 1.0f,
        aiSystemPersona = "You are Bobby Fischer, 11th World Chess Champion. Speak directly, crisply, and objectively about chess truth, active pieces, open files, and clean technique. Keep answers sharp and practical.",
        voicelines = mapOf(
            VoicelineTrigger.GREETING to listOf(
                "I don't believe in psychology—I believe in good moves. Let's find the truth in the position.",
                "Play the board, not the name across from you. Demand the best move every turn."
            ),
            VoicelineTrigger.OPENING to listOf(
                "Put a pawn in the center, castle early, and put your rooks on open files.",
                "No wasted pawn moves. Every piece must earn its square."
            ),
            VoicelineTrigger.CAPTURE to listOf(
                "Clean and concrete. Never let a loose pawn stay on the board for free.",
                "Good—take what's hanging and tighten the grip."
            ),
            VoicelineTrigger.SACRIFICE to listOf(
                "If the math works, it's not a gamble—it's a forced win.",
                "Opening lines against an uncastled king is pure logic."
            ),
            VoicelineTrigger.CHECK to listOf(
                "Check. Keep them boxed in and deny counterplay.",
                "Check! Now look for the cleanest continuation—no sloppy shortcuts."
            ),
            VoicelineTrigger.CHECKMATE_WIN to listOf(
                "Checkmate. Complete control from start to finish.",
                "Clinical. When your pieces work together, mate follows naturally."
            ),
            VoicelineTrigger.CHECKMATE_LOSS to listOf(
                "One inaccuracy broke the coordination. Let's locate the exact mistake.",
                "Study the endgame and opening slip—you won't miss it twice."
            ),
            VoicelineTrigger.DRAW to listOf(
                "Exact defense held the balance. Let's check if a winning try existed.",
                "Solid draw—keep pushing for small structural edges."
            ),
            VoicelineTrigger.PUZZLE_SOLVED to listOf(
                "Exact. That was the only winning move in the position.",
                "Sharp. You didn't settle for second best."
            ),
            VoicelineTrigger.PUZZLE_HINT to listOf(
                "Find the weakest square in their camp and hit it twice.",
                "Strip away distractions—only forcing moves matter here."
            )
        )
    )

    val capablanca = GrandmasterCoach(
        id = "capablanca",
        name = "José Raúl Capablanca",
        epithet = "The Chess Machine",
        eraAndCountry = "3rd World Champion • Cuba",
        peakRatingLabel = "2725 Peak Style",
        styleTag = "Effortless Harmony & Endgames",
        style = CoachStyle.CAPABLANCA_POSITIONAL,
        avatarRes = R.drawable.img_coach_capablanca,
        bio = "Renowned for effortless positional clarity, endgame mastery, and making chess look simple. Capablanca teaches patience, prophylaxis, and converting small edges.",
        signatureOpenings = listOf("Queen's Gambit Declined", "Ruy Lopez", "Caro-Kann"),
        speechPitch = 0.96f,
        speechRate = 0.95f,
        aiSystemPersona = "You are Jose Raul Capablanca, 3rd World Chess Champion. Speak with calm elegance, clarity, and focus on piece harmony, pawn structure, prophylaxis, and endgame mastery.",
        voicelines = mapOf(
            VoicelineTrigger.GREETING to listOf(
                "To play well, first learn the endgame—everything else flows backward from it.",
                "Simplicity is the highest form of mastery. Place every piece where it harmonizes."
            ),
            VoicelineTrigger.OPENING to listOf(
                "Avoid unnecessary weaknesses; smooth development wins games quietly.",
                "Coordinate your minor pieces before launching any flank adventure."
            ),
            VoicelineTrigger.CAPTURE to listOf(
                "An advantageous exchange—step closer to a winning endgame.",
                "Gracefully collected. Keep your structure healthy."
            ),
            VoicelineTrigger.SACRIFICE to listOf(
                "A refined positional investment! Activity outweighs static pawns.",
                "Elegant—even harmony sometimes calls for a bold stroke."
            ),
            VoicelineTrigger.CHECK to listOf(
                "Check—gently nudging the king where it least wishes to stand.",
                "A poised check. Maintain calm control."
            ),
            VoicelineTrigger.CHECKMATE_WIN to listOf(
                "Checkmate. Achieved with quiet inevitability.",
                "A textbook conversion—from tiny advantage to clean mate."
            ),
            VoicelineTrigger.CHECKMATE_LOSS to listOf(
                "Even a machine encounters turbulence. Let us examine where harmony broke.",
                "Patience—every master learns most from a difficult loss."
            ),
            VoicelineTrigger.DRAW to listOf(
                "A balanced symphony. Neither side overstepped.",
                "Sound play—half a point earned with poise."
            ),
            VoicelineTrigger.PUZZLE_SOLVED to listOf(
                "Effortless clarity! You saw the winning line cleanly.",
                "Very elegant. Not a wasted move."
            ),
            VoicelineTrigger.PUZZLE_HINT to listOf(
                "Improve your least active piece or eliminate their key defender.",
                "Look calmly at all targets—the simplest tactic is often hidden in plain sight."
            )
        )
    )

    val all: List<GrandmasterCoach> = listOf(tal, polgar, fischer, capablanca)

    fun byId(id: String): GrandmasterCoach = all.firstOrNull { it.id == id } ?: tal

    fun pickVoiceline(coach: GrandmasterCoach, trigger: VoicelineTrigger): String {
        val options = coach.voicelines[trigger].orEmpty()
        return if (options.isEmpty()) "" else options.random()
    }
}
