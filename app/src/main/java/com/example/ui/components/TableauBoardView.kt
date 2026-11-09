package com.example.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.logic.TriPeaksEngine
import com.example.model.GameCard

@Composable
fun TableauBoardView(
    tableau: List<GameCard>,
    wasteCard: GameCard?,
    isWildMalletActive: Boolean,
    showHints: Boolean = true,
    hintedCardId: Int? = null,
    onWhackCard: (cardId: Int, tapX: Float, tapY: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val totalWidth = maxWidth
        val totalHeight = maxHeight

        // Dynamic card sizing based on screen width (compact vs tablet)
        // In row 3, we have 10 cards. With overlapping spacing, card width is ~0.16 of total width (min 52.dp, max 80.dp)
        val calculatedCardWidth = (totalWidth * 0.165f).coerceIn(48.dp, 84.dp)
        val calculatedCardHeight = calculatedCardWidth * 1.36f

        tableau.forEachIndexed { index, card ->
            val pos = TriPeaksEngine.CARD_POSITIONS.getOrNull(index) ?: return@forEachIndexed
            val isExposed = TriPeaksEngine.isCardExposed(index, tableau)
            val isValidMatch = isExposed && (isWildMalletActive || card.canMatchWith(wasteCard))
            val isHinted = card.id == hintedCardId

            // X and Y positions centered around card width & height
            val xOffset = (totalWidth * pos.xPercent) - (calculatedCardWidth / 2)
            val yOffset = (totalHeight * pos.yPercent) - (calculatedCardHeight / 2)

            MoleCardView(
                card = card,
                isExposed = isExposed,
                isValidMatch = isValidMatch,
                showHints = showHints,
                isHinted = isHinted,
                cardWidth = calculatedCardWidth,
                cardHeight = calculatedCardHeight,
                onWhack = { cardId ->
                    val tapX = (pos.xPercent * totalWidth.value)
                    val tapY = (pos.yPercent * totalHeight.value)
                    onWhackCard(cardId, tapX, tapY)
                },
                modifier = Modifier.offset(x = xOffset, y = yOffset)
            )
        }
    }
}
