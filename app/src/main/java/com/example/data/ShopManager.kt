package com.example.data

import android.content.Context
import com.example.model.MissionRewardType
import com.example.model.PlayerInventory
import com.example.model.PowerUpBundle
import com.example.model.PowerUpShopItem

class ShopManager(context: Context) {
    private val prefs = context.getSharedPreferences("whack_a_peak_missions_db", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_COINS = "player_coins"
        private const val KEY_WILD_CARDS = "inventory_wild_cards"
        private const val KEY_UNDO_TOKENS = "inventory_undo_tokens"
        private const val KEY_PEEK_TOKENS = "inventory_peek_tokens"

        private const val DEFAULT_STARTING_COINS = 100
        private const val DEFAULT_STARTING_WILDS = 1
        private const val DEFAULT_STARTING_UNDOS = 2
        private const val DEFAULT_STARTING_PEEKS = 1

        val BUNDLES = listOf(
            PowerUpBundle(
                id = "bundle_triple_wild",
                title = "Triple Wild Pack",
                subtitle = "3x Golden Mallet Smash Charges",
                badge = "POPULAR 🔥",
                iconEmoji = "★",
                costCoins = 360,
                originalCostCoins = 450,
                wildCardsCount = 3,
                description = "Smash any 3 cards on the board without needing rank matching!"
            ),
            PowerUpBundle(
                id = "bundle_undo_master",
                title = "Time Warp Undo Bundle",
                subtitle = "5x Move Reversal Tokens",
                badge = "LIFESAVER 🛡️",
                iconEmoji = "↩",
                costCoins = 280,
                originalCostCoins = 400,
                undoTokensCount = 5,
                description = "Reverse 5 moves to recover from mistakes and protect your combos!"
            ),
            PowerUpBundle(
                id = "bundle_eagle_peek",
                title = "Periscope Peek Pack",
                subtitle = "4x Hidden Deck Peeks",
                badge = "TACTICAL 👁️",
                iconEmoji = "👁️",
                costCoins = 260,
                originalCostCoins = 400,
                peekTokensCount = 4,
                description = "Reveal the next 4 hidden cards in the stock deck in advance!"
            ),
            PowerUpBundle(
                id = "bundle_grand_tri_peak",
                title = "Grand Tri-Peak Ultimate Kit",
                subtitle = "Complete Arsenal • 40% OFF!",
                badge = "BEST VALUE 👑",
                iconEmoji = "🎁",
                costCoins = 680,
                originalCostCoins = 1100,
                wildCardsCount = 3,
                undoTokensCount = 3,
                peekTokensCount = 3,
                extraLivesCount = 1,
                description = "3 Wild Cards + 3 Undo Tokens + 3 Peeks + 1 Extra Heart Refill!"
            ),
            PowerUpBundle(
                id = "bundle_starter_duo",
                title = "Duo Survival Kit",
                subtitle = "2x Wild Cards + 2x Undos",
                badge = "STARTER ⚡",
                iconEmoji = "⚡",
                costCoins = 350,
                originalCostCoins = 460,
                wildCardsCount = 2,
                undoTokensCount = 2,
                description = "2 Wild Cards and 2 Undos for clutch moments!"
            )
        )

        val SINGLE_ITEMS = listOf(
            PowerUpShopItem(
                rewardType = MissionRewardType.WILD_MALLET_CHARGE,
                title = "Single Wild Card",
                costCoins = 150,
                description = "1x instant Wild Mallet to smash any card on the tableau.",
                icon = "★"
            ),
            PowerUpShopItem(
                rewardType = MissionRewardType.FREE_RE_DEAL,
                title = "Single Undo Token",
                costCoins = 80,
                description = "1x Move Reversal token to undo your last action.",
                icon = "↩"
            ),
            PowerUpShopItem(
                rewardType = MissionRewardType.PEEK_CHARGE,
                title = "Single Periscope Peek",
                costCoins = 100,
                description = "1x scout peek to reveal the next hidden card in stock.",
                icon = "👁️"
            ),
            PowerUpShopItem(
                rewardType = MissionRewardType.EXTRA_LIFE,
                title = "Heart Life Refill",
                costCoins = 200,
                description = "Restores +1 lost heart life immediately.",
                icon = "❤️"
            )
        )
    }

    fun getCoins(): Int {
        if (!prefs.contains(KEY_COINS)) {
            prefs.edit().putInt(KEY_COINS, DEFAULT_STARTING_COINS).apply()
            return DEFAULT_STARTING_COINS
        }
        return prefs.getInt(KEY_COINS, DEFAULT_STARTING_COINS)
    }

    fun addCoins(amount: Int): Int {
        val newBalance = getCoins() + amount
        prefs.edit().putInt(KEY_COINS, newBalance).apply()
        return newBalance
    }

    fun spendCoins(cost: Int): Boolean {
        val current = getCoins()
        if (current >= cost) {
            prefs.edit().putInt(KEY_COINS, current - cost).apply()
            return true
        }
        return false
    }

    fun getWildCards(): Int {
        return prefs.getInt(KEY_WILD_CARDS, DEFAULT_STARTING_WILDS)
    }

    fun addWildCards(amount: Int): Int {
        val updated = getWildCards() + amount
        prefs.edit().putInt(KEY_WILD_CARDS, updated).apply()
        return updated
    }

    fun consumeWildCard(): Boolean {
        val current = getWildCards()
        if (current > 0) {
            prefs.edit().putInt(KEY_WILD_CARDS, current - 1).apply()
            return true
        }
        return false
    }

    fun getUndoTokens(): Int {
        return prefs.getInt(KEY_UNDO_TOKENS, DEFAULT_STARTING_UNDOS)
    }

    fun addUndoTokens(amount: Int): Int {
        val updated = getUndoTokens() + amount
        prefs.edit().putInt(KEY_UNDO_TOKENS, updated).apply()
        return updated
    }

    fun consumeUndoToken(): Boolean {
        val current = getUndoTokens()
        if (current > 0) {
            prefs.edit().putInt(KEY_UNDO_TOKENS, current - 1).apply()
            return true
        }
        return false
    }

    fun getPeekTokens(): Int {
        return prefs.getInt(KEY_PEEK_TOKENS, DEFAULT_STARTING_PEEKS)
    }

    fun addPeekTokens(amount: Int): Int {
        val updated = getPeekTokens() + amount
        prefs.edit().putInt(KEY_PEEK_TOKENS, updated).apply()
        return updated
    }

    fun consumePeekToken(): Boolean {
        val current = getPeekTokens()
        if (current > 0) {
            prefs.edit().putInt(KEY_PEEK_TOKENS, current - 1).apply()
            return true
        }
        return false
    }

    fun getInventory(): PlayerInventory {
        return PlayerInventory(
            coins = getCoins(),
            wildCards = getWildCards(),
            undoTokens = getUndoTokens(),
            peekTokens = getPeekTokens()
        )
    }

    fun purchaseBundle(bundle: PowerUpBundle): Boolean {
        if (spendCoins(bundle.costCoins)) {
            if (bundle.wildCardsCount > 0) addWildCards(bundle.wildCardsCount)
            if (bundle.undoTokensCount > 0) addUndoTokens(bundle.undoTokensCount)
            if (bundle.peekTokensCount > 0) addPeekTokens(bundle.peekTokensCount)
            return true
        }
        return false
    }

    fun purchaseSingleItem(item: PowerUpShopItem): Boolean {
        if (spendCoins(item.costCoins)) {
            when (item.rewardType) {
                MissionRewardType.WILD_MALLET_CHARGE -> addWildCards(1)
                MissionRewardType.FREE_RE_DEAL -> addUndoTokens(1)
                MissionRewardType.PEEK_CHARGE -> addPeekTokens(1)
                MissionRewardType.EXTRA_LIFE -> Unit // Handled directly in game
                MissionRewardType.COINS -> Unit
            }
            return true
        }
        return false
    }

    fun resetInventoryForTesting() {
        prefs.edit()
            .putInt(KEY_COINS, DEFAULT_STARTING_COINS)
            .putInt(KEY_WILD_CARDS, DEFAULT_STARTING_WILDS)
            .putInt(KEY_UNDO_TOKENS, DEFAULT_STARTING_UNDOS)
            .putInt(KEY_PEEK_TOKENS, DEFAULT_STARTING_PEEKS)
            .apply()
    }
}
