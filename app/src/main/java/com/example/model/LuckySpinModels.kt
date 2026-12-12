package com.example.model

enum class LuckySpinRewardType {
    COINS,
    WILD_CARD,
    UNDO_TOKEN,
    PEEK_TOKEN,
    JACKPOT_BUNDLE
}

data class LuckySpinSegment(
    val id: String,
    val index: Int,
    val label: String,
    val shortLabel: String,
    val iconEmoji: String,
    val rewardType: LuckySpinRewardType,
    val coinsAmount: Int = 0,
    val wildCardsAmount: Int = 0,
    val undoTokensAmount: Int = 0,
    val peekTokensAmount: Int = 0,
    val weight: Int,
    val sliceColorHex: Long,
    val accentColorHex: Long,
    val isRare: Boolean = false
) {
    fun rewardHeadline(): String = when (rewardType) {
        LuckySpinRewardType.COINS -> "+$coinsAmount Golden Coins!"
        LuckySpinRewardType.WILD_CARD -> "+$wildCardsAmount Rare Wild Card!"
        LuckySpinRewardType.UNDO_TOKEN -> "+$undoTokensAmount Undo Tokens!"
        LuckySpinRewardType.PEEK_TOKEN -> "+$peekTokensAmount Peek Tokens!"
        LuckySpinRewardType.JACKPOT_BUNDLE -> "JACKPOT! +$coinsAmount Coins & +$wildCardsAmount Wild Card!"
    }
}

data class LuckySpinResult(
    val segment: LuckySpinSegment,
    val spinDateStr: String,
    val totalSpinsCount: Int
)

data class LuckySpinStatus(
    val canSpinToday: Boolean = true,
    val lastSpinDate: String? = null,
    val totalSpinsCount: Int = 0,
    val lastRewardSummary: String? = null,
    val lastRewardEmoji: String? = null
)

object LuckySpinCatalog {
    val SEGMENTS: List<LuckySpinSegment> = listOf(
        LuckySpinSegment(
            id = "spin_coins_40",
            index = 0,
            label = "40 Coins",
            shortLabel = "40 🪙",
            iconEmoji = "🪙",
            rewardType = LuckySpinRewardType.COINS,
            coinsAmount = 40,
            weight = 24,
            sliceColorHex = 0xFF2E7D32L,
            accentColorHex = 0xFFA5D6A7L
        ),
        LuckySpinSegment(
            id = "spin_rare_wild",
            index = 1,
            label = "1x Wild Card",
            shortLabel = "★ Wild",
            iconEmoji = "★",
            rewardType = LuckySpinRewardType.WILD_CARD,
            wildCardsAmount = 1,
            weight = 8,
            sliceColorHex = 0xFF6A1B9AL,
            accentColorHex = 0xFFE1BEE7L,
            isRare = true
        ),
        LuckySpinSegment(
            id = "spin_coins_75",
            index = 2,
            label = "75 Coins",
            shortLabel = "75 🪙",
            iconEmoji = "💰",
            rewardType = LuckySpinRewardType.COINS,
            coinsAmount = 75,
            weight = 20,
            sliceColorHex = 0xFFF57F17L,
            accentColorHex = 0xFFFFE082L
        ),
        LuckySpinSegment(
            id = "spin_rare_undo",
            index = 3,
            label = "2x Undo Tokens",
            shortLabel = "2x ↩",
            iconEmoji = "↩️",
            rewardType = LuckySpinRewardType.UNDO_TOKEN,
            undoTokensAmount = 2,
            weight = 12,
            sliceColorHex = 0xFF1565C0L,
            accentColorHex = 0xFF90CAF9L,
            isRare = true
        ),
        LuckySpinSegment(
            id = "spin_coins_120",
            index = 4,
            label = "120 Coins",
            shortLabel = "120 🪙",
            iconEmoji = "🪙",
            rewardType = LuckySpinRewardType.COINS,
            coinsAmount = 120,
            weight = 14,
            sliceColorHex = 0xFFD84315L,
            accentColorHex = 0xFFFFCCBCL
        ),
        LuckySpinSegment(
            id = "spin_rare_peek",
            index = 5,
            label = "2x Peek Tokens",
            shortLabel = "2x 👁️",
            iconEmoji = "👁️",
            rewardType = LuckySpinRewardType.PEEK_TOKEN,
            peekTokensAmount = 2,
            weight = 12,
            sliceColorHex = 0xFF00695CL,
            accentColorHex = 0xFF80CBC4L,
            isRare = true
        ),
        LuckySpinSegment(
            id = "spin_coins_200",
            index = 6,
            label = "200 Coins",
            shortLabel = "200 🪙",
            iconEmoji = "💎",
            rewardType = LuckySpinRewardType.COINS,
            coinsAmount = 200,
            weight = 7,
            sliceColorHex = 0xFFAD1457L,
            accentColorHex = 0xFFF8BBD0L
        ),
        LuckySpinSegment(
            id = "spin_jackpot",
            index = 7,
            label = "Vault Jackpot",
            shortLabel = "👑 300+★",
            iconEmoji = "👑",
            rewardType = LuckySpinRewardType.JACKPOT_BUNDLE,
            coinsAmount = 300,
            wildCardsAmount = 1,
            weight = 3,
            sliceColorHex = 0xFFFFB300L,
            accentColorHex = 0xFF3E2723L,
            isRare = true
        )
    )
}
