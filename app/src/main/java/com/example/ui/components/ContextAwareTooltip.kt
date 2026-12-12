package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.BossAttackState
import com.example.model.BossState
import com.example.model.MoleKingSpritePhase
import com.example.model.MoleKingTelegraph
import com.example.ui.theme.BombOrange
import com.example.ui.theme.BurrowDirtDark
import com.example.ui.theme.BurrowHole
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldGlow
import com.example.ui.theme.MeadowDarkGreen
import com.example.ui.theme.MeadowGrassGreen
import com.example.ui.theme.SuitRed
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Data model for context-aware onboarding tooltips.
 */
data class ContextTooltipData(
    val id: String,
    val title: String,
    val categoryBadge: String,
    val iconEmoji: String,
    val description: String,
    val proTip: String? = null,
    val accentColor: Color = GoldAccent
)

/**
 * Modifier that triggers a context tooltip on hover (desktop/mouse/trackpad)
 * or on long-press (touchscreen).
 */
fun Modifier.withContextTooltip(
    tooltip: ContextTooltipData,
    onShowTooltip: (ContextTooltipData) -> Unit,
    onHideTooltip: () -> Unit = {}
): Modifier = this
    .pointerInput(tooltip.id) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent()
                when (event.type) {
                    PointerEventType.Enter -> onShowTooltip(tooltip)
                    PointerEventType.Exit -> onHideTooltip()
                }
            }
        }
    }
    .pointerInput(tooltip.id) {
        detectTapGestures(
            onLongPress = {
                onShowTooltip(tooltip)
            }
        )
    }

/**
 * Overlay Dialog displaying detailed onboarding tooltip for boss mechanics or shop items.
 */
@Composable
fun ContextTooltipDialog(
    tooltip: ContextTooltipData?,
    onDismiss: () -> Unit
) {
    if (tooltip == null) return

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF1E112A),
                                BurrowHole,
                                BurrowDirtDark
                            )
                        )
                    )
                    .border(2.dp, tooltip.accentColor, RoundedCornerShape(20.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { /* prevent click-through */ }
                    )
                    .padding(18.dp)
                    .testTag("context_tooltip_dialog_${tooltip.id}")
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Top Icon Circle with Accent Glow
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(Color(0x33000000))
                            .border(1.5.dp, tooltip.accentColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = tooltip.iconEmoji, fontSize = 28.sp)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Category Badge Pill
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(tooltip.accentColor.copy(alpha = 0.2f))
                            .border(1.dp, tooltip.accentColor.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = tooltip.categoryBadge,
                            color = tooltip.accentColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Title
                    Text(
                        text = tooltip.title,
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Main Explanation Description
                    Text(
                        text = tooltip.description,
                        color = Color(0xFFE0E0E0),
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    // Pro-Tip Box
                    if (tooltip.proTip != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0x22FFFFFF))
                                .border(1.dp, GoldAccent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .padding(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.Top) {
                                Text("💡", fontSize = 14.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text(
                                        text = "PRO TACTIC",
                                        color = GoldAccent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        text = tooltip.proTip,
                                        color = Color(0xFFA5D6A7),
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Dismiss Button (min 48dp touch target)
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dismiss_tooltip_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tooltip.accentColor,
                            contentColor = BurrowDirtDark
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "GOT IT! ⚔️",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    }
}

/**
 * Small discreet info indicator badge that players can tap, hover, or long-press.
 */
@Composable
fun TooltipInfoBadge(
    tooltip: ContextTooltipData,
    onShowTooltip: (ContextTooltipData) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(Color(0x33000000))
            .border(1.dp, GoldAccent.copy(alpha = 0.7f), CircleShape)
            .withContextTooltip(tooltip, onShowTooltip)
            .clickable { onShowTooltip(tooltip) }
            .testTag("tooltip_badge_${tooltip.id}"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "ℹ",
            color = GoldAccent,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black
        )
    }
}

/**
 * Repository of context-aware tooltips for the Mole King Boss encounter and Shop screens.
 */
object ContextTooltips {

    // --- MOLE KING BOSS MECHANICS ---

    fun moleKingHealthBar(currentHp: Int, maxHp: Int, isFrenzy: Boolean): ContextTooltipData {
        return if (isFrenzy) {
            ContextTooltipData(
                id = "boss_hp_frenzy",
                title = "Frenzy Gate Activated!",
                categoryBadge = "🔥 BOSS RAGE STATE",
                iconEmoji = "🔥",
                description = "King Digsby is below 50% HP and has entered a Frenzy! His attack timers tick down twice as fast, and he unleashes frequent column lockdowns and card reshuffles.",
                proTip = "Chain quick 3+ card streaks to inflict massive damage and stun the King, pausing his enraged attack timer!",
                accentColor = Color(0xFFFF1744)
            )
        } else {
            ContextTooltipData(
                id = "boss_hp_normal",
                title = "Mole King HP & Frenzy Gate",
                categoryBadge = "👑 BOSS OBJECTIVE",
                iconEmoji = "👑",
                description = "King Digsby has $currentHp / $maxHp HP. Whacking exposed cards on the tableau directly inflicts damage to his health bar. Crossing the 50% golden gate will trigger his Enraged Frenzy state.",
                proTip = "Plan your moves to clear peaks before reaching 50% HP so you have plenty of matching options once he goes berserk!",
                accentColor = GoldAccent
            )
        }
    }

    fun moleKingSprite(spritePhase: MoleKingSpritePhase, isKing: Boolean): ContextTooltipData {
        return when (spritePhase) {
            MoleKingSpritePhase.TELEGRAPH_WINDUP -> ContextTooltipData(
                id = "boss_sprite_windup",
                title = "Mole King Telegraph Wind-Up",
                categoryBadge = "⚡ WARNING TELEGRAPH",
                iconEmoji = "⚡",
                description = "King Digsby is preparing a devastating special attack! Look at the tableau grid: red danger telegraph rings highlight which cards or columns will be locked or shuffled.",
                proTip = "Whack exposed cards immediately to stun the King before the wind-up timer expires to cancel his special attack entirely!",
                accentColor = Color(0xFFFF9100)
            )
            MoleKingSpritePhase.STUNNED -> ContextTooltipData(
                id = "boss_sprite_stunned",
                title = "King Digsby is Stunned!",
                categoryBadge = "💫 FREE CLEAR WINDOW",
                iconEmoji = "💫",
                description = "Your whacks have dazed the Mole King! Orbiting dizzy stars show he is completely incapacitated: his attack timer is paused and any active warning telegraphs have been shattered.",
                proTip = "Take advantage of the stun window to clear uncovered cards or draw from the stock pile without fear of incoming counterattacks.",
                accentColor = Color(0xFF00E5FF)
            )
            MoleKingSpritePhase.ATTACK_SLAM -> ContextTooltipData(
                id = "boss_sprite_slam",
                title = "Royal Hammer Slam!",
                categoryBadge = "💥 BOSS IMPACT",
                iconEmoji = "🔨",
                description = "King Digsby slams the grid with his Royal Scepter, locking targeted cards with golden imperial crests that prevent matching until the King is stunned.",
                proTip = "Cards locked by royal telegraphs can be shattered by stunning the boss or matching cards in neighboring rows.",
                accentColor = SuitRed
            )
            MoleKingSpritePhase.IDLE -> ContextTooltipData(
                id = "boss_sprite_idle",
                title = if (isKing) "King Digsby III (Mole King)" else "Burrow Boss Stage",
                categoryBadge = "👑 FINAL BOSS ENCOUNTER",
                iconEmoji = "👑",
                description = "Ruler of the Subterranean Kingdom. He periodically winds up telegraph attacks, locks tableau columns, and scrambles your exposed cards.",
                proTip = "Hover or long-press any boss UI indicator anytime to inspect upcoming mechanics and attack countdowns.",
                accentColor = GoldAccent
            )
        }
    }

    fun bossTelegraph(telegraph: MoleKingTelegraph): ContextTooltipData {
        return ContextTooltipData(
            id = "boss_telegraph_warning",
            title = "Warning Telegraph: ${telegraph.warningTitle}",
            categoryBadge = "⚠️ DANGER TELEGRAPH",
            iconEmoji = "⚠️",
            description = "King Digsby is targeting specific cards on the board! When the timer hits 0s, targeted tableau columns will be locked or shuffled, blocking your progress.",
            proTip = "Stun the Mole King by making swift card matches to shatter the telegraph before it executes!",
            accentColor = Color(0xFFFF1744)
        )
    }

    fun bossAttackTimer(attackTimerSec: Int, isStunned: Boolean): ContextTooltipData {
        return ContextTooltipData(
            id = "boss_attack_timer",
            title = "Boss Attack Countdown",
            categoryBadge = "⚡ BOSS ACTION TIMER",
            iconEmoji = "⚡",
            description = if (isStunned) "The boss is currently stunned! Countdown is frozen while the dizzy stars orbit his crown."
            else "The Mole King will strike in ${attackTimerSec}s unless interrupted or stunned.",
            proTip = "Drawing cards or making invalid matches will NOT pause the timer. Act decisively!",
            accentColor = if (isStunned) Color(0xFF00E5FF) else BombOrange
        )
    }

    // --- SHOP & POWER-UP MECHANICS ---

    fun wildMallet(): ContextTooltipData {
        return ContextTooltipData(
            id = "shop_wild_mallet",
            title = "Wild Mallet Card",
            categoryBadge = "★ TACTICAL POWER-UP",
            iconEmoji = "★",
            description = "The ultimate tactical savior! Activating a Wild Mallet turns your current waste card into a universal wild card that can match ANY exposed card on the tableau.",
            proTip = "Wild Cards do NOT break your streak multiplier! Use them when you have a 3x or 4x combo and no matching natural cards.",
            accentColor = GoldAccent
        )
    }

    fun undoToken(): ContextTooltipData {
        return ContextTooltipData(
            id = "shop_undo_token",
            title = "Tactical Time Undo",
            categoryBadge = "↩ REVERSAL TOKEN",
            iconEmoji = "↩",
            description = "Rewinds the board state by one step! Undoes an accidental miswhack (restoring lost lives and combo streaks) or puts a drawn card back into the stock pile.",
            proTip = "Keep 2 or 3 in reserve during Boss Rush Mode to reverse devastating miss penalties when time is tight.",
            accentColor = Color(0xFF64B5F6)
        )
    }

    fun peekToken(): ContextTooltipData {
        return ContextTooltipData(
            id = "shop_peek_token",
            title = "Stock Peek Charge",
            categoryBadge = "👁️ RECON SCOUT",
            iconEmoji = "👁️",
            description = "Scouts the underground tunnels to reveal the next face-down card in your stock pile without drawing it or using up a turn.",
            proTip = "Use Peek before deciding whether to play an Ace or King on the tableau, maximizing your wrap-around combo potential.",
            accentColor = Color(0xFF81C784)
        )
    }

    fun appearanceDecks(): ContextTooltipData {
        return ContextTooltipData(
            id = "shop_appearance_decks",
            title = "Custom Card Deck Themes",
            categoryBadge = "🎨 THEMATIC STYLING",
            iconEmoji = "🎨",
            description = "Customize your gameplay with exclusive deck designs like Woodland Wilds (Acorns & Pinecones) or Arcade Neon 80s (Electric Synthwave Suits).",
            proTip = "Equipped decks instantly transform all tableau cards and the active target card in the bottom control tray!",
            accentColor = Color(0xFFAB47BC)
        )
    }

    fun moleSkins(): ContextTooltipData {
        return ContextTooltipData(
            id = "shop_mole_skins",
            title = "Cosmetic Mole Skins",
            categoryBadge = "🎭 MOLE WARDROBE",
            iconEmoji = "🎭",
            description = "Spend earned coins to dress up popping moles in themed costumes like Pirate Scallywag, Cyber Mecha Robot, Shadow Shinobi, and Cosmic Explorer.",
            proTip = "Equipped mole skins appear live on all uncovered burrow cards across every peak in the tableau!",
            accentColor = Color(0xFF00E5FF)
        )
    }

    fun coinVault(): ContextTooltipData {
        return ContextTooltipData(
            id = "shop_coin_vault",
            title = "Real Money Microtransactions",
            categoryBadge = "💎 OFFICIAL GOOGLE PLAY",
            iconEmoji = "💎",
            description = "Instant microtransactions securely processed through Google Play Billing. Instantly awards coins, wild mallets, undo tokens, and unlocks premium card decks.",
            proTip = "The Mole King's Royal Vault permanently unlocks all premium card deck themes forever and credits 25,000 coins!",
            accentColor = GoldAccent
        )
    }

    fun dailyCalendar(): ContextTooltipData {
        return ContextTooltipData(
            id = "shop_daily_calendar",
            title = "Daily Login Streak Calendar",
            categoryBadge = "📅 REWARDS PROGRAM",
            iconEmoji = "📅",
            description = "Log in every day to claim increasing amounts of gold coins (from 50 to 500 coins). Milestone days award free Wild Mallet charges, Undos, and Peeks!",
            proTip = "Consecutive streaks give the highest multipliers. Check the Shop screen daily to keep your streak intact.",
            accentColor = Color(0xFFFFA000)
        )
    }
}
