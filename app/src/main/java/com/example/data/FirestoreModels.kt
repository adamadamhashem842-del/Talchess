package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Chess Player",
    val rating: Long = 1200L,
    val puzzleRating: Long = 1000L,
    val gamesPlayed: Long = 0L,
    val wins: Long = 0L,
    val losses: Long = 0L,
    val draws: Long = 0L,
    val puzzlesSolved: Long = 0L,
    val puzzleStreak: Long = 0L,
    val favoriteCoachId: String = "tal",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchQueueTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val rating: Long = 1200L,
    val timeControlSec: Long = 300L,
    val status: String = "waiting",
    val matchId: String? = null,
    val opponentName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchRoom(
    @DocumentId val id: String = "",
    val whiteId: String = "",
    val blackId: String = "",
    val whiteName: String = "",
    val blackName: String = "",
    val whiteRating: Long = 1200L,
    val blackRating: Long = 1200L,
    val memberUids: List<String> = emptyList(),
    val fen: String = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
    val pgnMoves: List<String> = emptyList(),
    val lastMove: String = "",
    val turn: String = "w",
    val status: String = "active",
    val winnerId: String? = null,
    val resultReason: String? = null,
    val drawOfferBy: String? = null,
    val timeControlSec: Long = 300L,
    val whiteTimeMs: Long = 300_000L,
    val blackTimeMs: Long = 300_000L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val opponentName: String = "",
    val mode: String = "bot",
    val playerColor: String = "w",
    val outcome: String = "draw",
    val resultReason: String = "",
    val movesCount: Long = 0L,
    val pgnMoves: List<String> = emptyList(),
    val finalFen: String = "",
    val coachId: String = "tal",
    @ServerTimestamp val createdAt: Timestamp? = null
)
