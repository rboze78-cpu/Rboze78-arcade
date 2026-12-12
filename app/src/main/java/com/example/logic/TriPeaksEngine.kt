package com.example.logic

import com.example.model.CardRank
import com.example.model.CardSuit
import com.example.model.GameCard
import com.example.model.GameMode
import com.example.model.SpecialCardType
import java.util.Collections

object TriPeaksEngine {
    const val TABLEAU_SIZE = 28

    // Covering graph: for each card index (0..27), list of indices that directly cover it
    val COVERED_BY_MAP: Map<Int, List<Int>> = mapOf(
        // Row 0 (Peaks)
        0 to listOf(3, 4),
        1 to listOf(5, 6),
        2 to listOf(7, 8),

        // Row 1
        3 to listOf(9, 10),
        4 to listOf(10, 11),
        5 to listOf(12, 13),
        6 to listOf(13, 14),
        7 to listOf(15, 16),
        8 to listOf(16, 17),

        // Row 2
        9 to listOf(18, 19),
        10 to listOf(19, 20),
        11 to listOf(20, 21),
        12 to listOf(21, 22),
        13 to listOf(22, 23),
        14 to listOf(23, 24),
        15 to listOf(24, 25),
        16 to listOf(25, 26),
        17 to listOf(26, 27)

        // Row 3 (18..27) are not covered by any cards
    )

    // Precomputed peak membership: Peak 0 (Left), Peak 1 (Center), Peak 2 (Right)
    fun getPeakIndex(cardIndex: Int): Int = when (cardIndex) {
        0, 3, 4, 9, 10, 11 -> 0
        1, 5, 6, 12, 13, 14 -> 1
        2, 7, 8, 15, 16, 17 -> 2
        in 18..20 -> 0
        in 21..24 -> 1
        else -> 2
    }

    // Row & Col layout metadata for UI positioning
    data class CardPosition(val row: Int, val col: Int, val xPercent: Float, val yPercent: Float)

    val CARD_POSITIONS: List<CardPosition> = run {
        val list = mutableListOf<CardPosition>()

        // Row 0 (3 peaks)
        list.add(CardPosition(0, 0, 0.20f, 0.08f)) // Peak 0
        list.add(CardPosition(0, 1, 0.50f, 0.08f)) // Peak 1
        list.add(CardPosition(0, 2, 0.80f, 0.08f)) // Peak 2

        // Row 1 (6 cards)
        list.add(CardPosition(1, 0, 0.15f, 0.28f))
        list.add(CardPosition(1, 1, 0.25f, 0.28f))
        list.add(CardPosition(1, 2, 0.45f, 0.28f))
        list.add(CardPosition(1, 3, 0.55f, 0.28f))
        list.add(CardPosition(1, 4, 0.75f, 0.28f))
        list.add(CardPosition(1, 5, 0.85f, 0.28f))

        // Row 2 (9 cards)
        list.add(CardPosition(2, 0, 0.10f, 0.48f))
        list.add(CardPosition(2, 1, 0.20f, 0.48f))
        list.add(CardPosition(2, 2, 0.30f, 0.48f))
        list.add(CardPosition(2, 3, 0.40f, 0.48f))
        list.add(CardPosition(2, 4, 0.50f, 0.48f))
        list.add(CardPosition(2, 5, 0.60f, 0.48f))
        list.add(CardPosition(2, 6, 0.70f, 0.48f))
        list.add(CardPosition(2, 7, 0.80f, 0.48f))
        list.add(CardPosition(2, 8, 0.90f, 0.48f))

        // Row 3 (10 base cards)
        for (i in 0 until 10) {
            val x = 0.05f + (i * 0.10f)
            list.add(CardPosition(3, i, x, 0.68f))
        }
        list
    }

    // Generate fresh standard 52-card deck
    fun generateFullDeck(): MutableList<GameCard> {
        val deck = mutableListOf<GameCard>()
        var idCounter = 0
        for (suit in CardSuit.values()) {
            for (rank in CardRank.values()) {
                deck.add(
                    GameCard(
                        id = idCounter++,
                        suit = suit,
                        rank = rank,
                        specialType = SpecialCardType.NONE
                    )
                )
            }
        }
        return deck
    }

    data class DealResult(
        val tableau: List<GameCard>,
        val wasteCard: GameCard,
        val stock: List<GameCard>
    )

    // Deals cards and introduces special Joker and Bomb cards based on game mode
    fun dealNewGame(mode: GameMode): DealResult {
        return dealWithRandom(mode, kotlin.random.Random.Default)
    }

    // Deterministic deal for Daily Challenges and Friend Challenges sharing the exact same seed
    fun dealSeededGame(mode: GameMode, seed: Long): DealResult {
        return dealWithRandom(mode, kotlin.random.Random(seed))
    }

    private fun dealWithRandom(mode: GameMode, random: kotlin.random.Random): DealResult {
        val fullDeck = generateFullDeck()
        fullDeck.shuffle(random)

        // 28 cards for tableau
        val tableauCards = fullDeck.subList(0, TABLEAU_SIZE).toMutableList()
        // Remaining 24 cards for Waste + Stock
        val remaining = fullDeck.subList(TABLEAU_SIZE, fullDeck.size).toMutableList()

        // Special Card Distribution
        when (mode) {
            GameMode.CLASSIC -> {
                // 1 Joker and 1 Bomb in tableau (Row 1 or Row 2 where uncovering is rewarding)
                val tableauSpecialSlots = listOf(4, 7, 10, 13, 16).shuffled(random)
                tableauCards[tableauSpecialSlots[0]] = tableauCards[tableauSpecialSlots[0]].copy(specialType = SpecialCardType.JOKER)
                tableauCards[tableauSpecialSlots[1]] = tableauCards[tableauSpecialSlots[1]].copy(specialType = SpecialCardType.BOMB)

                // 1 Joker and 1 Bomb in the Stock Pile
                val stockSpecialSlots = (1 until remaining.size).shuffled(random)
                remaining[stockSpecialSlots[0]] = remaining[stockSpecialSlots[0]].copy(specialType = SpecialCardType.JOKER)
                remaining[stockSpecialSlots[1]] = remaining[stockSpecialSlots[1]].copy(specialType = SpecialCardType.BOMB)
                remaining[stockSpecialSlots[2]] = remaining[stockSpecialSlots[2]].copy(specialType = SpecialCardType.GOLDEN_MOLE)
            }
            GameMode.BURROW_BLAST -> {
                // Extra Bombs and Jokers!
                val tableauSpecialSlots = listOf(3, 6, 8, 11, 14, 17, 21, 24).shuffled(random)
                tableauCards[tableauSpecialSlots[0]] = tableauCards[tableauSpecialSlots[0]].copy(specialType = SpecialCardType.BOMB)
                tableauCards[tableauSpecialSlots[1]] = tableauCards[tableauSpecialSlots[1]].copy(specialType = SpecialCardType.BOMB)
                tableauCards[tableauSpecialSlots[2]] = tableauCards[tableauSpecialSlots[2]].copy(specialType = SpecialCardType.JOKER)
                tableauCards[tableauSpecialSlots[3]] = tableauCards[tableauSpecialSlots[3]].copy(specialType = SpecialCardType.GOLDEN_MOLE)

                val stockSpecialSlots = (1 until remaining.size).shuffled(random)
                remaining[stockSpecialSlots[0]] = remaining[stockSpecialSlots[0]].copy(specialType = SpecialCardType.BOMB)
                remaining[stockSpecialSlots[1]] = remaining[stockSpecialSlots[1]].copy(specialType = SpecialCardType.JOKER)
                remaining[stockSpecialSlots[2]] = remaining[stockSpecialSlots[2]].copy(specialType = SpecialCardType.BOMB)
            }
            GameMode.ARCADE_RUSH -> {
                val tableauSpecialSlots = listOf(4, 9, 12, 15, 20, 25).shuffled(random)
                tableauCards[tableauSpecialSlots[0]] = tableauCards[tableauSpecialSlots[0]].copy(specialType = SpecialCardType.JOKER)
                tableauCards[tableauSpecialSlots[1]] = tableauCards[tableauSpecialSlots[1]].copy(specialType = SpecialCardType.BOMB)
                tableauCards[tableauSpecialSlots[2]] = tableauCards[tableauSpecialSlots[2]].copy(specialType = SpecialCardType.GOLDEN_MOLE)

                val stockSpecialSlots = (1 until remaining.size).shuffled(random)
                remaining[stockSpecialSlots[0]] = remaining[stockSpecialSlots[0]].copy(specialType = SpecialCardType.JOKER)
                remaining[stockSpecialSlots[1]] = remaining[stockSpecialSlots[1]].copy(specialType = SpecialCardType.GOLDEN_MOLE)
            }
            GameMode.DAILY_CHALLENGE -> {
                val tableauSpecialSlots = listOf(3, 7, 11, 15, 19, 23).shuffled(random)
                tableauCards[tableauSpecialSlots[0]] = tableauCards[tableauSpecialSlots[0]].copy(specialType = SpecialCardType.JOKER)
                tableauCards[tableauSpecialSlots[1]] = tableauCards[tableauSpecialSlots[1]].copy(specialType = SpecialCardType.BOMB)
                tableauCards[tableauSpecialSlots[2]] = tableauCards[tableauSpecialSlots[2]].copy(specialType = SpecialCardType.GOLDEN_MOLE)

                val stockSpecialSlots = (1 until remaining.size).shuffled(random)
                remaining[stockSpecialSlots[0]] = remaining[stockSpecialSlots[0]].copy(specialType = SpecialCardType.JOKER)
                remaining[stockSpecialSlots[1]] = remaining[stockSpecialSlots[1]].copy(specialType = SpecialCardType.BOMB)
                remaining[stockSpecialSlots[2]] = remaining[stockSpecialSlots[2]].copy(specialType = SpecialCardType.GOLDEN_MOLE)
            }
            GameMode.BOSS_RUSH -> {
                val tableauSpecialSlots = listOf(3, 7, 10, 14, 17, 22).shuffled(random)
                tableauCards[tableauSpecialSlots[0]] = tableauCards[tableauSpecialSlots[0]].copy(specialType = SpecialCardType.BOMB)
                tableauCards[tableauSpecialSlots[1]] = tableauCards[tableauSpecialSlots[1]].copy(specialType = SpecialCardType.JOKER)
                tableauCards[tableauSpecialSlots[2]] = tableauCards[tableauSpecialSlots[2]].copy(specialType = SpecialCardType.GOLDEN_MOLE)
                tableauCards[tableauSpecialSlots[3]] = tableauCards[tableauSpecialSlots[3]].copy(specialType = SpecialCardType.BOMB)

                val stockSpecialSlots = (1 until remaining.size).shuffled(random)
                remaining[stockSpecialSlots[0]] = remaining[stockSpecialSlots[0]].copy(specialType = SpecialCardType.JOKER)
                remaining[stockSpecialSlots[1]] = remaining[stockSpecialSlots[1]].copy(specialType = SpecialCardType.BOMB)
                remaining[stockSpecialSlots[2]] = remaining[stockSpecialSlots[2]].copy(specialType = SpecialCardType.GOLDEN_MOLE)
            }
        }

        // Initialize covering relationships and initial face-up states
        val processedTableau = tableauCards.mapIndexed { index, card ->
            val pos = CARD_POSITIONS[index]
            val coveredBy = COVERED_BY_MAP[index] ?: emptyList()
            // Inverting covering map to get which cards this index covers
            val covering = COVERED_BY_MAP.filter { it.value.contains(index) }.keys.toList()
            // Row 3 is always exposed and face up initially
            val isExposed = coveredBy.isEmpty()

            card.copy(
                row = pos.row,
                col = pos.col,
                peakIndex = getPeakIndex(index),
                coveredByIndices = coveredBy,
                coveringIndices = covering,
                isFaceUp = isExposed,
                isRemoved = false,
                isPoppedUp = isExposed
            )
        }

        // 1st card in remaining is the initial Waste card
        val initialWaste = remaining[0].copy(isFaceUp = true)
        val stockDeck = remaining.subList(1, remaining.size).map { it.copy(isFaceUp = false) }

        return DealResult(
            tableau = processedTableau,
            wasteCard = initialWaste,
            stock = stockDeck
        )
    }

    // Check if card at index is exposed (has no unremoved covering cards)
    fun isCardExposed(cardIndex: Int, tableau: List<GameCard>): Boolean {
        val card = tableau.getOrNull(cardIndex) ?: return false
        if (card.isRemoved) return false
        val coveringIndices = card.coveredByIndices
        if (coveringIndices.isEmpty()) return true
        return coveringIndices.all { it in tableau.indices && tableau[it].isRemoved }
    }

    // Find cards within explosion radius of a detonated Bomb card
    fun getBombBlastRadiusIndices(bombIndex: Int, tableau: List<GameCard>): List<Int> {
        val bombCard = tableau.getOrNull(bombIndex) ?: return emptyList()
        val blastList = mutableSetOf<Int>()

        // Direct cards this bomb was covering or covered by that are not removed
        bombCard.coveringIndices.filter { it in tableau.indices && !tableau[it].isRemoved }.forEach { blastList.add(it) }
        bombCard.coveredByIndices.filter { it in tableau.indices && !tableau[it].isRemoved }.forEach { blastList.add(it) }

        // Left and right neighbors in the same row (using tableau indices)
        tableau.indices.filter { idx ->
            val other = tableau[idx]
            idx != bombIndex && other.row == bombCard.row && !other.isRemoved && kotlin.math.abs(other.col - bombCard.col) <= 1
        }.forEach { blastList.add(it) }

        // Limit to max 3 adjacent cards to keep gameplay balanced and fun
        return blastList.take(3)
    }

    // Check if specific peak is cleared
    fun isPeakCleared(peakIndex: Int, tableau: List<GameCard>): Boolean {
        val peakCardIndices = when (peakIndex) {
            0 -> listOf(0, 3, 4, 9, 10, 11)
            1 -> listOf(1, 5, 6, 12, 13, 14)
            2 -> listOf(2, 7, 8, 15, 16, 17)
            else -> emptyList()
        }
        return peakCardIndices.all { it in tableau.indices && tableau[it].isRemoved }
    }

    // Check if entire board is cleared (Victory!)
    fun isVictory(tableau: List<GameCard>): Boolean {
        return tableau.all { it.isRemoved }
    }
}
