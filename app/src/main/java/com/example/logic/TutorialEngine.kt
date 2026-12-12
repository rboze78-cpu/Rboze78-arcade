package com.example.logic

import com.example.model.CardRank
import com.example.model.CardSuit
import com.example.model.GameCard
import com.example.model.SpecialCardType
import com.example.model.TutorialStep

object TutorialEngine {
    const val GRADUATION_COIN_REWARD = 100
    const val LESSON_PEAK_TIP_INDEX = 1
    const val LESSON_LEFT_GUARD_INDEX = 12
    const val LESSON_CENTER_GUARD_INDEX = 13
    const val LESSON_RIGHT_GUARD_INDEX = 14
    const val LESSON_GOLDEN_INDEX = 5
    const val LESSON_BOMB_INDEX = 6
    const val LESSON_DECOY_INDEX = 7

    private val activeLessonSlots = mapOf(
        LESSON_PEAK_TIP_INDEX to Triple(CardSuit.SPADES, CardRank.QUEEN, SpecialCardType.NONE),
        LESSON_GOLDEN_INDEX to Triple(CardSuit.DIAMONDS, CardRank.KING, SpecialCardType.GOLDEN_MOLE),
        LESSON_BOMB_INDEX to Triple(CardSuit.CLUBS, CardRank.THREE, SpecialCardType.BOMB),
        LESSON_DECOY_INDEX to Triple(CardSuit.SPADES, CardRank.NINE, SpecialCardType.NONE),
        LESSON_LEFT_GUARD_INDEX to Triple(CardSuit.HEARTS, CardRank.SEVEN, SpecialCardType.NONE),
        LESSON_CENTER_GUARD_INDEX to Triple(CardSuit.CLUBS, CardRank.EIGHT, SpecialCardType.NONE),
        LESSON_RIGHT_GUARD_INDEX to Triple(CardSuit.DIAMONDS, CardRank.TWO, SpecialCardType.NONE)
    )

    private val initiallyExposedSlots = setOf(
        LESSON_LEFT_GUARD_INDEX,
        LESSON_CENTER_GUARD_INDEX,
        LESSON_RIGHT_GUARD_INDEX,
        LESSON_DECOY_INDEX
    )

    fun buildLessonDeal(): TriPeaksEngine.DealResult {
        val tableau = (0 until TriPeaksEngine.TABLEAU_SIZE).map { index ->
            val pos = TriPeaksEngine.CARD_POSITIONS[index]
            val coveredBy = TriPeaksEngine.COVERED_BY_MAP[index] ?: emptyList()
            val covering = TriPeaksEngine.COVERED_BY_MAP.filter { it.value.contains(index) }.keys.toList()
            val slotSpec = activeLessonSlots[index]

            if (slotSpec == null) {
                GameCard(
                    id = index,
                    suit = CardSuit.SPADES,
                    rank = CardRank.ACE,
                    row = pos.row,
                    col = pos.col,
                    peakIndex = TriPeaksEngine.getPeakIndex(index),
                    coveredByIndices = coveredBy,
                    coveringIndices = covering,
                    isFaceUp = true,
                    isRemoved = true,
                    isPoppedUp = false
                )
            } else {
                val isExposed = index in initiallyExposedSlots
                GameCard(
                    id = index,
                    suit = slotSpec.first,
                    rank = slotSpec.second,
                    specialType = slotSpec.third,
                    row = pos.row,
                    col = pos.col,
                    peakIndex = TriPeaksEngine.getPeakIndex(index),
                    coveredByIndices = coveredBy,
                    coveringIndices = covering,
                    isFaceUp = isExposed,
                    isRemoved = false,
                    isPoppedUp = isExposed
                )
            }
        }

        val initialWaste = GameCard(
            id = 9001,
            suit = CardSuit.SPADES,
            rank = CardRank.SIX,
            isFaceUp = true
        )

        val stock = listOf(
            GameCard(
                id = 9002,
                suit = CardSuit.HEARTS,
                rank = CardRank.ACE,
                isFaceUp = false
            )
        )

        return TriPeaksEngine.DealResult(
            tableau = tableau,
            wasteCard = initialWaste,
            stock = stock
        )
    }

    fun nextStepAfterWhack(currentStep: TutorialStep): TutorialStep = when (currentStep) {
        TutorialStep.WHACK_PLUS_ONE -> TutorialStep.WHACK_STREAK_UNCOVER
        TutorialStep.WHACK_STREAK_UNCOVER -> TutorialStep.DRAW_STOCK
        TutorialStep.WHACK_ACE_KING_GOLDEN -> TutorialStep.ACTIVATE_WILD
        TutorialStep.WHACK_ANY_WITH_WILD -> TutorialStep.DETONATE_BOMB
        TutorialStep.DETONATE_BOMB -> TutorialStep.COMPLETED
        else -> currentStep
    }

    fun nextStepAfterStockDraw(currentStep: TutorialStep): TutorialStep =
        if (currentStep == TutorialStep.DRAW_STOCK) TutorialStep.WHACK_ACE_KING_GOLDEN else currentStep

    fun nextStepAfterWildActivated(currentStep: TutorialStep): TutorialStep =
        if (currentStep == TutorialStep.ACTIVATE_WILD) TutorialStep.WHACK_ANY_WITH_WILD else currentStep
}
