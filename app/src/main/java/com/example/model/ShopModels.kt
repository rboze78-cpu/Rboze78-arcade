package com.example.model

data class PowerUpBundle(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val iconEmoji: String,
    val costCoins: Int,
    val originalCostCoins: Int,
    val wildCardsCount: Int = 0,
    val undoTokensCount: Int = 0,
    val peekTokensCount: Int = 0,
    val extraLivesCount: Int = 0,
    val description: String
) {
    val savingsPercent: Int
        get() = if (originalCostCoins > costCoins) {
            (((originalCostCoins - costCoins).toFloat() / originalCostCoins) * 100).toInt()
        } else 0
}

data class PlayerInventory(
    val coins: Int = 100,
    val wildCards: Int = 1,
    val undoTokens: Int = 2,
    val peekTokens: Int = 1
)
