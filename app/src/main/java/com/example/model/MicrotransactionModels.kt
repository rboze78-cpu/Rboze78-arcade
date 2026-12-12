package com.example.model

enum class MicrotransactionPack(
    val productId: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val formattedPrice: String,
    val priceMicros: Long,
    val coins: Int,
    val wildCards: Int,
    val undoTokens: Int,
    val peekTokens: Int,
    val badge: String,
    val iconEmoji: String,
    val unlocksAllDecks: Boolean = false
) {
    MINER_POUCH(
        productId = "com.example.whackapeak.coins_1000",
        title = "Miner's Coin Pouch",
        subtitle = "1,000 Gold Coins",
        description = "A pocketful of shiny gold nuggets to buy card decks and quick power-up refills.",
        formattedPrice = "$0.99",
        priceMicros = 990000L,
        coins = 1000,
        wildCards = 0,
        undoTokens = 0,
        peekTokens = 0,
        badge = "STARTER",
        iconEmoji = "🪙"
    ),
    EXCAVATOR_SACK(
        productId = "com.example.whackapeak.coins_3500",
        title = "Excavator's Gold Sack",
        subtitle = "3,500 Coins + 1 Wild + 1 Undo",
        description = "A heavy burlap sack packed with gold bullion plus tactical emergency tools.",
        formattedPrice = "$2.49",
        priceMicros = 2490000L,
        coins = 3500,
        wildCards = 1,
        undoTokens = 1,
        peekTokens = 0,
        badge = "POPULAR ⭐",
        iconEmoji = "💰"
    ),
    PROSPECTOR_STARTER_BUNDLE(
        productId = "com.example.whackapeak.starter_pack",
        title = "Prospector Starter Kit",
        subtitle = "5,000 Coins + 3 Wilds + 3 Undos + 3 Peeks",
        description = "Essential gear for serious mole hunters. Packed with coins and full arsenal refills.",
        formattedPrice = "$2.99",
        priceMicros = 2990000L,
        coins = 5000,
        wildCards = 3,
        undoTokens = 3,
        peekTokens = 3,
        badge = "SPECIAL DEAL 🔥",
        iconEmoji = "🎒"
    ),
    TREASURE_CHEST(
        productId = "com.example.whackapeak.coins_8000",
        title = "Cavern Treasure Chest",
        subtitle = "8,000 Coins + 5 Wilds + 5 Undos + 3 Peeks",
        description = "An ancient iron-bound chest brimming with gold and powerful arcade supplies.",
        formattedPrice = "$4.99",
        priceMicros = 4990000L,
        coins = 8000,
        wildCards = 5,
        undoTokens = 5,
        peekTokens = 3,
        badge = "BEST VALUE 🏆",
        iconEmoji = "💎"
    ),
    MOLE_KING_ROYAL_VAULT(
        productId = "com.example.whackapeak.coins_25000",
        title = "Mole King's Royal Vault",
        subtitle = "25,000 Coins + 15 Wilds + 15 Undos + Unlocks All Decks!",
        description = "The ultimate king's ransom! Plunder King Digsby's secret hoard and unlock every premium card deck theme forever.",
        formattedPrice = "$9.99",
        priceMicros = 9990000L,
        coins = 25000,
        wildCards = 15,
        undoTokens = 15,
        peekTokens = 15,
        badge = "ROYAL FORTUNE 👑",
        iconEmoji = "👑",
        unlocksAllDecks = true
    );

    companion object {
        fun findByProductId(productId: String): MicrotransactionPack? {
            return values().firstOrNull { it.productId == productId }
        }
    }
}

sealed class PurchaseResult {
    data class Success(
        val pack: MicrotransactionPack,
        val orderId: String,
        val isSandbox: Boolean = false
    ) : PurchaseResult()

    data object UserCancelled : PurchaseResult()

    data class Error(val message: String) : PurchaseResult()

    data object Pending : PurchaseResult()
}
