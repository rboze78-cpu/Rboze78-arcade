package com.example.model

enum class CardSuit(val symbol: String, val isRed: Boolean, val displayName: String) {
    HEARTS("♥", true, "Hearts"),
    DIAMONDS("♦", true, "Diamonds"),
    CLUBS("♣", false, "Clubs"),
    SPADES("♠", false, "Spades")
}

enum class CardRank(val value: Int, val label: String) {
    ACE(1, "A"),
    TWO(2, "2"),
    THREE(3, "3"),
    FOUR(4, "4"),
    FIVE(5, "5"),
    SIX(6, "6"),
    SEVEN(7, "7"),
    EIGHT(8, "8"),
    NINE(9, "9"),
    TEN(10, "10"),
    JACK(11, "J"),
    QUEEN(12, "Q"),
    KING(13, "K")
}

enum class SpecialCardType(val title: String, val badge: String, val description: String) {
    NONE("Standard", "", "Normal playing card"),
    JOKER("Joker Wild", "★ WILD", "Matches ANY card! Makes waste wild for next play."),
    BOMB("Dynamite Bomb", "💥 BOOM", "Clears a blast radius of neighboring cards!"),
    GOLDEN_MOLE("Golden Mole", "✦ BONUS", "Awards +500 bonus points and charges Whack Smash!")
}

enum class GameMode(val title: String, val description: String) {
    CLASSIC("Classic Peaks", "Strategic solitaire with moles, combos, & special cards"),
    DAILY_CHALLENGE("Daily Challenge", "Rotating daily layout with streak multipliers & trophy rewards!"),
    ARCADE_RUSH("Arcade Rush", "Beat the clock! Moles pop up & down dynamically"),
    BURROW_BLAST("Burrow Blast", "Chaos mode with extra Jokers & explosive Bombs!"),
    BOSS_RUSH("Boss Rush 👑", "Battle King Digsby & his royal guard with Boss HP & attacks!")
}

enum class Difficulty(
    val title: String,
    val initialLives: Int,
    val timeLimitSec: Int,
    val showHints: Boolean,
    val reDeals: Int,
    val scoreMultiplier: Float,
    val description: String
) {
    EASY(
        title = "Easy",
        initialLives = 5,
        timeLimitSec = 600, // 10 minutes
        showHints = true,
        reDeals = 2,
        scoreMultiplier = 1.0f,
        description = "5 Lives • Glowing mole hints • 10-minute timer"
    ),
    MEDIUM(
        title = "Medium",
        initialLives = 3,
        timeLimitSec = 300, // 5 minutes
        showHints = true,
        reDeals = 1,
        scoreMultiplier = 1.5f,
        description = "3 Lives • Standard hints • 5-minute timer"
    ),
    HARD(
        title = "Hard",
        initialLives = 2,
        timeLimitSec = 120, // 2 minutes
        showHints = false,
        reDeals = 0,
        scoreMultiplier = 2.5f,
        description = "2 Lives • NO hints (Pure skill!) • 2-minute timer"
    )
}

data class GameCard(
    val id: Int,
    val suit: CardSuit,
    val rank: CardRank,
    val specialType: SpecialCardType = SpecialCardType.NONE,
    val isFaceUp: Boolean = false,
    val isRemoved: Boolean = false,
    val row: Int = 0,
    val col: Int = 0,
    val peakIndex: Int = 0,
    val coveredByIndices: List<Int> = emptyList(),
    val coveringIndices: List<Int> = emptyList(),
    // Animation flags
    val isPoppedUp: Boolean = true,
    val isDazed: Boolean = false,
    val isExploding: Boolean = false,
    // Boss Rush King Digsby Mechanics
    val isLockedByBoss: Boolean = false,
    val isTelegraphed: Boolean = false
) {
    val isSpecial: Boolean get() = specialType != SpecialCardType.NONE

    fun canMatchWith(wasteCard: GameCard?): Boolean {
        // Locked cards are chained by the Mole King and cannot be whacked until freed
        if (this.isLockedByBoss) return false
        if (wasteCard == null) return true
        // Joker matches everything
        if (this.specialType == SpecialCardType.JOKER) return true
        if (wasteCard.specialType == SpecialCardType.JOKER) return true
        // Bomb cards can be detonated directly when exposed!
        if (this.specialType == SpecialCardType.BOMB) return true
        // Golden mole can be captured when exposed
        if (this.specialType == SpecialCardType.GOLDEN_MOLE) return true

        val r1 = this.rank.value
        val r2 = wasteCard.rank.value

        // Direct +/- 1
        if (kotlin.math.abs(r1 - r2) == 1) return true
        // Wrap around: King (13) and Ace (1)
        if ((r1 == 1 && r2 == 13) || (r1 == 13 && r2 == 1)) return true

        return false
    }
}

data class WhackEffect(
    val id: Long,
    val text: String,
    val xOffset: Float = 0f,
    val yOffset: Float = 0f,
    val isBomb: Boolean = false,
    val isJoker: Boolean = false,
    val isGolden: Boolean = false,
    val isHeartLoss: Boolean = false,
    val streakMultiplier: Int = 1
)

data class SolitaireSnapshot(
    val tableau: List<GameCard>,
    val wasteCard: GameCard?,
    val stock: List<GameCard>,
    val score: Int,
    val streak: Int,
    val lives: Int,
    val powerMeter: Int,
    val peekMeter: Int
)

data class GameSessionRecord(
    val id: String = java.util.UUID.randomUUID().toString(),
    val score: Int,
    val difficulty: Difficulty,
    val maxStreak: Int,
    val molesWhacked: Int,
    val isVictory: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

