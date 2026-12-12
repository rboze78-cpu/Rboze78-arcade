package com.example.model.firebase

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val coins: Long = 100L,
    val wildCards: Long = 1L,
    val undoTokens: Long = 2L,
    val peekTokens: Long = 1L,
    val highScore: Long = 0L,
    val bossesDefeated: Long = 0L,
    val selectedAvatar: String = "👑",
    val equippedMoleSkin: String = "mole_skin_classic",
    val unlockedMoleSkins: List<String> = listOf("mole_skin_classic"),
    val equippedCardDeck: String = "deck_woodland_natural",
    val unlockedCardDecks: List<String> = listOf("deck_woodland_natural"),
    val completedDailyDates: List<String> = emptyList(),
    val bestDailyStreak: Long = 0L,
    val unlockedTrophyIds: List<String> = emptyList(),
    val lifetimeMolesWhacked: Long = 0L,
    val lifetimeScore: Long = 0L,
    val bestMaxStreak: Long = 0L,
    val lifetimeBombsDetonated: Long = 0L,
    val unlockedAchievementIds: List<String> = emptyList(),
    val claimedAchievementIds: List<String> = emptyList(),
    val dailyMissionLogDate: String = "",
    val dailyMissionLogEntries: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class CloudLeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val playerName: String = "",
    val score: Long = 0L,
    val difficulty: String = "MEDIUM",
    val gameMode: String = "CLASSIC",
    val maxStreak: Long = 0L,
    val molesWhacked: Long = 0L,
    val isVictory: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class FriendChallenge(
    @DocumentId val id: String = "",
    val challengeCode: String = "",
    val creatorUserId: String = "",
    val creatorName: String = "",
    val creatorAvatar: String = "👑",
    val layoutSeed: Long = 1L,
    val layoutName: String = "Daily Challenge",
    val dailyDate: String = "",
    val difficulty: String = "MEDIUM",
    val targetScore: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class FriendChallengeAttempt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val challengeCode: String = "",
    val playerName: String = "",
    val playerAvatar: String = "👑",
    val score: Long = 0L,
    val isVictory: Boolean = false,
    val beatTarget: Boolean = false,
    val starsEarned: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

