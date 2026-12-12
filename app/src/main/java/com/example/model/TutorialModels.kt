package com.example.model

enum class TutorialHighlightTarget {
    NONE,
    TABLEAU_CARD,
    STOCK_PILE,
    WILD_BUTTON
}

enum class TutorialBannerAnchor {
    TOP,
    BOTTOM
}

enum class TutorialStep(
    val stepNumber: Int,
    val totalSteps: Int,
    val badgeLabel: String,
    val title: String,
    val instruction: String,
    val highlightTarget: TutorialHighlightTarget,
    val expectedCardId: Int? = null,
    val bannerAnchor: TutorialBannerAnchor = TutorialBannerAnchor.TOP
) {
    WHACK_PLUS_ONE(
        stepNumber = 1,
        totalSteps = 6,
        badgeLabel = "STEP 1 OF 6",
        title = "Whack +/-1 Matching Moles",
        instruction = "Tap the glowing 7♥ mole! Match any exposed card 1 rank higher or lower than your 6♠ Target Card.",
        highlightTarget = TutorialHighlightTarget.TABLEAU_CARD,
        expectedCardId = 12,
        bannerAnchor = TutorialBannerAnchor.TOP
    ),
    WHACK_STREAK_UNCOVER(
        stepNumber = 2,
        totalSteps = 6,
        badgeLabel = "STEP 2 OF 6",
        title = "Chain Combos & Uncover Moles",
        instruction = "Whack 8♣ (+1) right away for a 2x Combo Streak and flip the covered mole hiding underneath!",
        highlightTarget = TutorialHighlightTarget.TABLEAU_CARD,
        expectedCardId = 13,
        bannerAnchor = TutorialBannerAnchor.TOP
    ),
    DRAW_STOCK(
        stepNumber = 3,
        totalSteps = 6,
        badgeLabel = "STEP 3 OF 6",
        title = "Draw From the 3D Stock Pile",
        instruction = "No +/-1 match on the board? Tap the glowing Stock Pile in the tray to draw a fresh Target Card.",
        highlightTarget = TutorialHighlightTarget.STOCK_PILE,
        expectedCardId = null,
        bannerAnchor = TutorialBannerAnchor.TOP
    ),
    WHACK_ACE_KING_GOLDEN(
        stepNumber = 4,
        totalSteps = 6,
        badgeLabel = "STEP 4 OF 6",
        title = "Ace–King Wrap & Golden Mole",
        instruction = "Aces wrap around to Kings! Whack Golden Mole K♦ onto A♥ to charge your Wild Mallet to 100%.",
        highlightTarget = TutorialHighlightTarget.TABLEAU_CARD,
        expectedCardId = 5,
        bannerAnchor = TutorialBannerAnchor.BOTTOM
    ),
    ACTIVATE_WILD(
        stepNumber = 5,
        totalSteps = 6,
        badgeLabel = "STEP 5 OF 6",
        title = "Arm Your Wild Mallet",
        instruction = "Wild Card is 100% charged! Tap Wild Card in the bottom tray to smash any mole regardless of rank.",
        highlightTarget = TutorialHighlightTarget.WILD_BUTTON,
        expectedCardId = null,
        bannerAnchor = TutorialBannerAnchor.TOP
    ),
    WHACK_ANY_WITH_WILD(
        stepNumber = 5,
        totalSteps = 6,
        badgeLabel = "STEP 5 OF 6",
        title = "Smash Any Exposed Mole",
        instruction = "Golden Mallet armed! Whack 2♦ even though it doesn't match K♦ to uncover the final mole.",
        highlightTarget = TutorialHighlightTarget.TABLEAU_CARD,
        expectedCardId = 14,
        bannerAnchor = TutorialBannerAnchor.TOP
    ),
    DETONATE_BOMB(
        stepNumber = 6,
        totalSteps = 6,
        badgeLabel = "STEP 6 OF 6",
        title = "Detonate the Bomb Mole!",
        instruction = "Whack Bomb Mole 3♣ (+1 from 2♦) to trigger an explosive blast that clears neighboring cards and the Peak!",
        highlightTarget = TutorialHighlightTarget.TABLEAU_CARD,
        expectedCardId = 6,
        bannerAnchor = TutorialBannerAnchor.BOTTOM
    ),
    COMPLETED(
        stepNumber = 6,
        totalSteps = 6,
        badgeLabel = "GRADUATED!",
        title = "Tri-Peaks Pro Ready!",
        instruction = "You've mastered +/-1 matching, Ace–King wraps, streaks, Stock draws, Wild Mallets, and Bomb blasts!",
        highlightTarget = TutorialHighlightTarget.NONE,
        expectedCardId = null,
        bannerAnchor = TutorialBannerAnchor.TOP
    )
}

data class TutorialUiState(
    val isActive: Boolean = false,
    val step: TutorialStep = TutorialStep.WHACK_PLUS_ONE,
    val targetCardId: Int? = null,
    val nudgeMessage: String? = null,
    val returnMode: GameMode = GameMode.CLASSIC,
    val returnDifficulty: Difficulty = Difficulty.MEDIUM,
    val isReplay: Boolean = false,
    val rewardCoinsAwarded: Int = 0
)
