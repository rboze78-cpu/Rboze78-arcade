package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ShopManager
import com.example.model.DailyLoginRewardDay
import com.example.model.DailyLoginRewardStatus
import com.example.model.MicrotransactionPack
import com.example.model.MoleSkin
import com.example.model.PlayerInventory
import com.example.model.PowerUpBundle
import com.example.model.PowerUpShopItem
import com.example.model.PurchaseResult
import com.example.ui.theme.BombOrange
import com.example.ui.theme.BurrowDirtDark
import com.example.ui.theme.BurrowHole
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldGlow
import com.example.ui.theme.MeadowDarkGreen
import com.example.ui.theme.MeadowGrassGreen

@Composable
fun ShopScreen(
    inventory: PlayerInventory,
    dailyLoginRewardStatus: DailyLoginRewardStatus = DailyLoginRewardStatus(),
    equippedDeck: com.example.model.CardDeckTheme = com.example.model.CardDeckTheme.WOODLAND_NATURAL,
    unlockedDecks: Set<String> = setOf(com.example.model.CardDeckTheme.WOODLAND_NATURAL.id),
    equippedMoleSkin: MoleSkin = MoleSkin.CLASSIC,
    unlockedMoleSkins: Set<String> = setOf(MoleSkin.CLASSIC.id),
    isPlayStoreBillingAvailable: Boolean = false,
    initialTab: Int? = null,
    luckySpinStatus: com.example.model.LuckySpinStatus = com.example.model.LuckySpinStatus(),
    onOpenLuckySpin: (() -> Unit)? = null,
    onClaimDailyLoginReward: () -> Unit = {},
    onPurchaseOrEquipDeck: (com.example.model.CardDeckTheme) -> Unit = {},
    onPurchaseOrEquipMoleSkin: (MoleSkin) -> Unit = {},
    onPurchaseMicrotransaction: (MicrotransactionPack) -> Unit = {},
    onPurchaseBundle: (PowerUpBundle) -> Unit,
    onPurchaseSingleItem: (PowerUpShopItem) -> Unit,
    canWatchCoinsAd: Boolean = true,
    onWatchCoinsAd: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    // 0: Daily Calendar, 1: Real Money Microtransactions ($), 2: Appearance Decks, 3: Mole Skins, 4: Bundles, 5: Single Items
    var selectedTab by remember {
        mutableStateOf(initialTab ?: if (!dailyLoginRewardStatus.isClaimedToday) 0 else 1)
    }
    var activeTooltip by remember { mutableStateOf<ContextTooltipData?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.92f)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF0F2615),
                            MeadowDarkGreen,
                            BurrowDirtDark
                        )
                    )
                )
                .border(2.dp, GoldAccent.copy(alpha = 0.85f), RoundedCornerShape(24.dp))
                .padding(16.dp)
                .testTag("shop_screen")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("close_shop_screen")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Emporium & Rewards",
                                    color = GoldAccent,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("🛒", fontSize = 16.sp)
                            }
                            Text(
                                text = "Daily login streak rewards & tactical power-ups",
                                color = Color(0xFFA5D6A7),
                                fontSize = 11.sp
                            )
                        }
                    }

                    // Player Coins Pill with "+ $" quick action
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x44000000))
                            .border(1.5.dp, GoldAccent, RoundedCornerShape(12.dp))
                            .clickable { selectedTab = 1 }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("shop_coin_balance")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("🪙", fontSize = 15.sp)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${inventory.coins}",
                                color = GoldAccent,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(GoldAccent)
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text("+ $", color = BurrowDirtDark, fontSize = 10.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Context-Aware Onboarding Hint Ribbon
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0x22FFD54F))
                        .border(0.5.dp, GoldAccent.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Text("💡", fontSize = 11.sp)
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Hover or long-press any power-up or tab for tactical guide",
                            color = Color(0xFFFFECB3),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Text(
                        text = "ℹ GUIDE",
                        color = GoldAccent,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier
                            .clickable {
                                activeTooltip = when (selectedTab) {
                                    0 -> ContextTooltips.dailyCalendar()
                                    1 -> ContextTooltips.coinVault()
                                    2 -> ContextTooltips.appearanceDecks()
                                    3 -> ContextTooltips.moleSkins()
                                    4 -> ContextTooltips.wildMallet()
                                    else -> ContextTooltips.undoToken()
                                }
                            }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Inventory Stockpile Ribbon (Hover or Long-Press to inspect mechanics)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(BurrowHole.copy(alpha = 0.7f))
                        .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InventoryPill(
                        icon = "★",
                        label = "Wild Cards",
                        count = inventory.wildCards,
                        color = GoldAccent,
                        tooltip = ContextTooltips.wildMallet(),
                        onShowTooltip = { activeTooltip = it }
                    )
                    Box(modifier = Modifier.width(1.dp).height(24.dp).background(Color(0x33FFFFFF)))
                    InventoryPill(
                        icon = "↩",
                        label = "Undos",
                        count = inventory.undoTokens,
                        color = Color(0xFF64B5F6),
                        tooltip = ContextTooltips.undoToken(),
                        onShowTooltip = { activeTooltip = it }
                    )
                    Box(modifier = Modifier.width(1.dp).height(24.dp).background(Color(0x33FFFFFF)))
                    InventoryPill(
                        icon = "👁️",
                        label = "Peeks",
                        count = inventory.peekTokens,
                        color = Color(0xFF81C784),
                        tooltip = ContextTooltips.peekToken(),
                        onShowTooltip = { activeTooltip = it }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Category Tabs: Daily Calendar, Real Money Coins ($), Appearance, Bundles, Single Items
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x33000000))
                        .horizontalScroll(rememberScrollState())
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Daily Calendar Tab (0)
                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .then(
                                if (selectedTab == 0) Modifier.background(Brush.horizontalGradient(listOf(GoldAccent, Color(0xFFFFA000))))
                                else Modifier.background(Color.Transparent)
                            )
                            .withContextTooltip(
                                tooltip = ContextTooltips.dailyCalendar(),
                                onShowTooltip = { activeTooltip = it }
                            )
                            .clickable { selectedTab = 0 }
                            .padding(horizontal = 10.dp)
                            .testTag("tab_shop_daily_calendar"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("📅", fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (!dailyLoginRewardStatus.isClaimedToday) "Daily Bonus 🎁" else "Daily Bonus ✔",
                                color = if (selectedTab == 0) BurrowDirtDark else Color.LightGray,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    // Real Money Microtransaction Vault Tab (1)
                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .then(
                                if (selectedTab == 1) Modifier.background(Brush.horizontalGradient(listOf(GoldAccent, Color(0xFFFFD54F))))
                                else Modifier.background(Color(0x22FFD54F))
                            )
                            .border(1.dp, GoldAccent.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .withContextTooltip(
                                tooltip = ContextTooltips.coinVault(),
                                onShowTooltip = { activeTooltip = it }
                            )
                            .clickable { selectedTab = 1 }
                            .padding(horizontal = 10.dp)
                            .testTag("tab_shop_microtransactions"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("💎", fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Buy Coins ($)",
                                color = if (selectedTab == 1) BurrowDirtDark else GoldAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    // Appearance Decks Tab (2)
                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .then(
                                if (selectedTab == 2) Modifier.background(Brush.horizontalGradient(listOf(Color(0xFF8E24AA), Color(0xFFAB47BC))))
                                else Modifier.background(Color.Transparent)
                            )
                            .withContextTooltip(
                                tooltip = ContextTooltips.appearanceDecks(),
                                onShowTooltip = { activeTooltip = it }
                            )
                            .clickable { selectedTab = 2 }
                            .padding(horizontal = 10.dp)
                            .testTag("tab_shop_appearance"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("🎨", fontSize = 13.sp)
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Decks",
                                color = if (selectedTab == 2) Color.White else Color.LightGray,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Mole Skins Tab (3)
                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .then(
                                if (selectedTab == 3) Modifier.background(Brush.horizontalGradient(listOf(Color(0xFF00838F), Color(0xFF00ACC1))))
                                else Modifier.background(Color.Transparent)
                            )
                            .withContextTooltip(
                                tooltip = ContextTooltips.moleSkins(),
                                onShowTooltip = { activeTooltip = it }
                            )
                            .clickable { selectedTab = 3 }
                            .padding(horizontal = 10.dp)
                            .testTag("shop_tab_mole_skins"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("🎭", fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Mole Skins",
                                color = if (selectedTab == 3) Color.White else Color.LightGray,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Bundles Tab (4)
                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .then(
                                if (selectedTab == 4) Modifier.background(Brush.horizontalGradient(listOf(Color(0xFFE65100), BombOrange)))
                                else Modifier.background(Color.Transparent)
                            )
                            .clickable { selectedTab = 4 }
                            .padding(horizontal = 10.dp)
                            .testTag("tab_shop_bundles"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CardGiftcard,
                                contentDescription = null,
                                tint = if (selectedTab == 4) Color.White else Color.Gray,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Bundles",
                                color = if (selectedTab == 4) Color.White else Color.LightGray,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Single Refills Tab (5)
                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .then(
                                if (selectedTab == 5) Modifier.background(Brush.horizontalGradient(listOf(Color(0xFF2E7D32), MeadowGrassGreen)))
                                else Modifier.background(Color.Transparent)
                            )
                            .clickable { selectedTab = 5 }
                            .padding(horizontal = 10.dp)
                            .testTag("tab_shop_singles"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.ShoppingBag,
                                contentDescription = null,
                                tint = if (selectedTab == 5) Color.White else Color.Gray,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Refills",
                                color = if (selectedTab == 5) Color.White else Color.LightGray,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Scrollable Store Content
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            if (onOpenLuckySpin != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(Color(0xFF3E2723), Color(0xFF1B3B22))
                                            )
                                        )
                                        .border(1.5.dp, GoldAccent, RoundedCornerShape(16.dp))
                                        .clickable { onOpenLuckySpin() }
                                        .padding(12.dp)
                                        .testTag("shop_lucky_spin_shortcut")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("🎡", fontSize = 24.sp)
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = "Daily Lucky Spin Wheel",
                                                    color = GoldAccent,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Black
                                                )
                                                Text(
                                                    text = if (luckySpinStatus.canSpinToday) {
                                                        "Free spin ready! Win coins or rare power-ups"
                                                    } else {
                                                        luckySpinStatus.lastRewardSummary ?: "Already spun today"
                                                    },
                                                    color = Color(0xFFC8E6C9),
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (luckySpinStatus.canSpinToday) GoldAccent else Color(0x33FFFFFF))
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = if (luckySpinStatus.canSpinToday) "SPIN!" else "VIEW",
                                                color = if (luckySpinStatus.canSpinToday) BurrowDirtDark else Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                    }
                                }
                            }
                            // Daily Calendar UI
                            DailyCalendarView(
                                status = dailyLoginRewardStatus,
                                onClaim = onClaimDailyLoginReward
                            )
                        }
                        1 -> {
                            // Real Money Microtransactions View
                            CoinVaultMicrotransactionsView(
                                isPlayStoreBillingAvailable = isPlayStoreBillingAvailable,
                                canWatchCoinsAd = canWatchCoinsAd,
                                onWatchCoinsAd = onWatchCoinsAd,
                                onBuyPack = onPurchaseMicrotransaction
                            )
                        }
                        2 -> {
                            // Appearance Custom Decks View
                            AppearanceDecksView(
                                equippedDeck = equippedDeck,
                                unlockedDecks = unlockedDecks,
                                playerCoins = inventory.coins,
                                onSelectDeck = onPurchaseOrEquipDeck
                            )
                        }
                        3 -> {
                            // Mole Skins Cosmetic Shop View
                            MoleSkinsShopView(
                                equippedMoleSkin = equippedMoleSkin,
                                unlockedMoleSkins = unlockedMoleSkins,
                                playerCoins = inventory.coins,
                                onSelectMoleSkin = onPurchaseOrEquipMoleSkin
                            )
                        }
                        4 -> {
                            // Bundles List
                            ShopManager.BUNDLES.forEach { bundle ->
                                BundleCard(
                                    bundle = bundle,
                                    playerCoins = inventory.coins,
                                    onBuy = { onPurchaseBundle(bundle) }
                                )
                            }
                        }
                        else -> {
                            // Single Items List
                            ShopManager.SINGLE_ITEMS.forEach { item ->
                                SingleItemCard(
                                    item = item,
                                    playerCoins = inventory.coins,
                                    onBuy = { onPurchaseSingleItem(item) }
                                )
                            }
                        }
                    }
                }
            }

            // Context-Aware Onboarding Tooltip Dialog for Shop Mechanics & Power-Ups
            ContextTooltipDialog(
                tooltip = activeTooltip,
                onDismiss = { activeTooltip = null }
            )
        }
    }
}

/**
 * 7-Day Daily Calendar UI displaying consecutive login streak and increasing coin rewards.
 */
@Composable
fun DailyCalendarView(
    status: DailyLoginRewardStatus,
    onClaim: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        BurrowHole.copy(alpha = 0.95f),
                        Color(0xFF1B2B1E)
                    )
                )
            )
            .border(1.5.dp, GoldAccent.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
            .padding(14.dp)
            .testTag("daily_login_calendar_container")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header: Streak badge and summary
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🗓️", fontSize = 22.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Daily Login Calendar",
                            color = GoldAccent,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "Login every day for progressively larger rewards!",
                            color = Color(0xFFA5D6A7),
                            fontSize = 11.sp
                        )
                    }
                }

                // Streak Counter Pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0x33FFB300))
                        .border(1.dp, GoldAccent, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("consecutive_login_days_badge")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🔥", fontSize = 12.sp)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${status.consecutiveDays} Days Streak",
                            color = GoldAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Calendar Grid Days 1 to 6 in two rows of 3, Day 7 as full-width grand milestone
            val days1to6 = status.days.filter { it.dayNumber <= 6 }
            val day7 = status.days.firstOrNull { it.dayNumber == 7 }

            // Row 1: Days 1, 2, 3
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                days1to6.take(3).forEach { day ->
                    DailyRewardCell(
                        day = day,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Row 2: Days 4, 5, 6
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                days1to6.drop(3).take(3).forEach { day ->
                    DailyRewardCell(
                        day = day,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Day 7 Grand Reward Box
            if (day7 != null) {
                Day7GrandMilestoneCard(day = day7)
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Big Interactive Claim Button
            Button(
                onClick = onClaim,
                enabled = !status.isClaimedToday,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldAccent,
                    contentColor = BurrowDirtDark,
                    disabledContainerColor = Color(0x334CAF50),
                    disabledContentColor = Color(0xFFA5D6A7)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("claim_daily_login_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (status.isClaimedToday) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF81C784),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "TODAY'S REWARD CLAIMED (COME BACK TOMORROW)",
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp
                        )
                    } else {
                        Text("🎁", fontSize = 18.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "CLAIM TODAY'S REWARD (+${status.nextRewardCoins} COINS)",
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyRewardCell(
    day: DailyLoginRewardDay,
    modifier: Modifier = Modifier
) {
    val borderColor = when {
        day.isCurrentDay -> GoldAccent
        day.isClaimed -> Color(0xFF4CAF50)
        else -> Color(0x33FFFFFF)
    }

    val backgroundColor = when {
        day.isCurrentDay -> Color(0x33FFD54F)
        day.isClaimed -> Color(0x224CAF50)
        else -> Color(0x22000000)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor)
            .border(
                width = if (day.isCurrentDay) 2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(8.dp)
            .testTag("daily_reward_day_${day.dayNumber}")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Day label & Status Icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Day ${day.dayNumber}",
                    color = if (day.isCurrentDay) GoldAccent else Color(0xFFC8E6C9),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )

                if (day.isClaimed) {
                    Text("✔", color = Color(0xFF81C784), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                } else if (day.isLocked) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Locked",
                        tint = Color.Gray,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Coin Icon
            Text(text = "🪙", fontSize = 18.sp)

            Spacer(modifier = Modifier.height(2.dp))

            // Coins Amount
            Text(
                text = "+${day.coinsReward}",
                color = GoldAccent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Black
            )

            // Optional bonus chip
            if (day.bonusPowerUp != null) {
                Text(
                    text = day.bonusPowerUp,
                    color = Color(0xFF81C784),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun Day7GrandMilestoneCard(
    day: DailyLoginRewardDay
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse_day7")
    val borderPulse by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "day7_pulse"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color(0xFF332005),
                        Color(0xFF4A320A),
                        Color(0xFF332005)
                    )
                )
            )
            .border(
                width = 2.dp,
                color = GoldAccent.copy(alpha = if (day.isCurrentDay) borderPulse else 0.8f),
                shape = RoundedCornerShape(14.dp)
            )
            .padding(12.dp)
            .testTag("daily_reward_day_7")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Color(0x33FFB300))
                        .border(1.dp, GoldAccent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("👑", fontSize = 24.sp)
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "DAY 7 GRAND JACKPOT",
                            color = GoldAccent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(BombOrange)
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "EPIC",
                                color = Color.White,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                    Text(
                        text = "+${day.coinsReward} Coins + ★ Wild Mallet Card",
                        color = Color(0xFFA5D6A7),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (day.isClaimed) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF2E7D32))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("CLAIMED ✔", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            } else if (day.isCurrentDay) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(GoldAccent)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("READY! 🎁", color = BurrowDirtDark, fontSize = 10.sp, fontWeight = FontWeight.Black)
                }
            } else {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Locked",
                    tint = Color.Gray,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Custom Card Decks Appearance Shop View
 */
@Composable
fun AppearanceDecksView(
    equippedDeck: com.example.model.CardDeckTheme,
    unlockedDecks: Set<String>,
    playerCoins: Int,
    onSelectDeck: (com.example.model.CardDeckTheme) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("appearance_decks_container"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Banner explaining custom suits and decks
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF311B92),
                            Color(0xFF4A148C),
                            Color(0xFF1A237E)
                        )
                    )
                )
                .border(1.5.dp, GoldAccent.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("🎨", fontSize = 28.sp)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Custom Deck Emporium",
                        color = GoldAccent,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "Equip custom card suits, retro arcade themes, and royalty backs!",
                        color = Color(0xFFE1BEE7),
                        fontSize = 11.sp
                    )
                }
            }
        }

        // List of All Card Decks
        com.example.model.CardDeckTheme.values().forEach { deck ->
            val isEquipped = deck.id == equippedDeck.id
            val isUnlocked = unlockedDecks.contains(deck.id) || deck.costCoins == 0
            val canAfford = playerCoins >= deck.costCoins

            DeckAppearanceCard(
                deck = deck,
                isEquipped = isEquipped,
                isUnlocked = isUnlocked,
                canAfford = canAfford,
                onSelect = { onSelectDeck(deck) }
            )
        }
    }
}

@Composable
private fun DeckAppearanceCard(
    deck: com.example.model.CardDeckTheme,
    isEquipped: Boolean,
    isUnlocked: Boolean,
    canAfford: Boolean,
    onSelect: () -> Unit
) {
    val cardBackgroundBrush = when (deck) {
        com.example.model.CardDeckTheme.ARCADE_NEON -> Brush.verticalGradient(listOf(Color(0xFF0D1B2A), Color(0xFF1B263B), Color(0xFF000814)))
        com.example.model.CardDeckTheme.GOLDEN_ROYALTY -> Brush.verticalGradient(listOf(Color(0xFF332005), Color(0xFF261502), Color(0xFF170C01)))
        com.example.model.CardDeckTheme.BURROW_CRYSTAL -> Brush.verticalGradient(listOf(Color(0xFF240046), Color(0xFF10002B), Color(0xFF0A0017)))
        com.example.model.CardDeckTheme.WOODLAND_NATURAL -> Brush.verticalGradient(listOf(BurrowHole.copy(alpha = 0.95f), Color(0xFF1B2B1E)))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(cardBackgroundBrush)
            .border(
                width = if (isEquipped) 2.5.dp else 1.dp,
                color = if (isEquipped) GoldAccent else Color(0x33FFFFFF),
                shape = RoundedCornerShape(18.dp)
            )
            .padding(14.dp)
            .testTag("deck_card_${deck.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header Row: Emoji, Title, Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color(0x33000000))
                            .border(1.dp, GoldAccent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(deck.iconEmoji, fontSize = 24.sp)
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = deck.title,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = deck.subtitle,
                            color = Color(0xFFA5D6A7),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isEquipped) GoldAccent else Color(0x33000000))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (isEquipped) "EQUIPPED ✔" else deck.badge,
                        color = if (isEquipped) BurrowDirtDark else GoldAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Suit Preview Pills (Spade, Club, Heart, Diamond)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0x33000000))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SuitPreviewPill("Spades", deck.spadeSymbol, Color(0xFF90CAF9))
                SuitPreviewPill("Clubs", deck.clubSymbol, Color(0xFFA5D6A7))
                SuitPreviewPill("Hearts", deck.heartSymbol, Color(0xFFFF8A80))
                SuitPreviewPill("Diamonds", deck.diamondSymbol, Color(0xFFFFD54F))
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = deck.description,
                color = Color(0xFFC8E6C9),
                fontSize = 11.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Bottom action row: Price/Status + Equip/Purchase Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isUnlocked) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🔓", fontSize = 14.sp)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isEquipped) "Active In Game" else "Unlocked & Owned",
                            color = Color(0xFF81C784),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🪙", fontSize = 16.sp)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${deck.costCoins}",
                            color = GoldAccent,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                Button(
                    onClick = onSelect,
                    enabled = isUnlocked || canAfford,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("deck_action_button_${deck.id}"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isEquipped) Color(0xFF2E7D32) else GoldAccent,
                        contentColor = if (isEquipped) Color.White else BurrowDirtDark,
                        disabledContainerColor = Color(0x33FFFFFF),
                        disabledContentColor = Color.Gray
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = when {
                            isEquipped -> "CURRENT DECK"
                            isUnlocked -> "EQUIP DECK"
                            canAfford -> "BUY & EQUIP"
                            else -> "NEED COINS"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

@Composable
private fun SuitPreviewPill(name: String, symbol: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(symbol, fontSize = 15.sp)
        Spacer(modifier = Modifier.width(4.dp))
        Text(name, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun InventoryPill(
    icon: String,
    label: String,
    count: Int,
    color: Color,
    tooltip: ContextTooltipData? = null,
    onShowTooltip: ((ContextTooltipData) -> Unit)? = null
) {
    val pillModifier = if (tooltip != null && onShowTooltip != null) {
        Modifier
            .withContextTooltip(tooltip, onShowTooltip)
            .clickable { onShowTooltip(tooltip) }
            .padding(horizontal = 4.dp, vertical = 2.dp)
    } else Modifier

    Row(
        modifier = pillModifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(icon, fontSize = 14.sp)
        Spacer(modifier = Modifier.width(4.dp))
        Column {
            Text(
                text = "$count",
                color = color,
                fontSize = 13.sp,
                fontWeight = FontWeight.Black
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = label,
                    color = Color(0xFFA5D6A7),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
                if (tooltip != null) {
                    Spacer(modifier = Modifier.width(2.dp))
                    Text("ℹ", color = GoldAccent, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun BundleCard(
    bundle: PowerUpBundle,
    playerCoins: Int,
    onBuy: () -> Unit
) {
    val canAfford = playerCoins >= bundle.costCoins

    val infiniteTransition = rememberInfiniteTransition(label = "pulse_card")
    val pulseScale by if (canAfford && bundle.id == "bundle_grand_tri_peak") {
        infiniteTransition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.02f,
            animationSpec = infiniteRepeatable(
                animation = tween(700, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_scale"
        )
    } else {
        remember { mutableStateOf(1.0f) }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .scale(pulseScale)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        BurrowHole.copy(alpha = 0.95f),
                        Color(0xFF1B2B1E)
                    )
                )
            )
            .border(
                width = if (bundle.id == "bundle_grand_tri_peak") 2.dp else 1.dp,
                color = if (canAfford) GoldAccent else Color(0x33FFFFFF),
                shape = RoundedCornerShape(18.dp)
            )
            .padding(14.dp)
            .testTag("bundle_card_${bundle.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top Row: Emoji Icon + Title + Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(GoldAccent.copy(alpha = 0.35f), Color(0x22FFFFFF))
                                )
                            )
                            .border(1.dp, GoldAccent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(bundle.iconEmoji, fontSize = 24.sp)
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = bundle.title,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = bundle.subtitle,
                            color = Color(0xFFA5D6A7),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Highlight Badge (e.g. "POPULAR 🔥", "BEST VALUE 👑")
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (bundle.badge.contains("BEST VALUE")) Brush.horizontalGradient(listOf(GoldAccent, Color(0xFFFFA000)))
                            else Brush.horizontalGradient(listOf(BombOrange, Color(0xFFD84315)))
                        )
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = bundle.badge,
                        color = if (bundle.badge.contains("BEST VALUE")) BurrowDirtDark else Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // What's in the bundle (Breakdown pills)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (bundle.wildCardsCount > 0) {
                    ContentPill("★", "${bundle.wildCardsCount}x Wilds", GoldAccent)
                }
                if (bundle.undoTokensCount > 0) {
                    ContentPill("↩", "${bundle.undoTokensCount}x Undos", Color(0xFF64B5F6))
                }
                if (bundle.peekTokensCount > 0) {
                    ContentPill("👁️", "${bundle.peekTokensCount}x Peeks", Color(0xFF81C784))
                }
                if (bundle.extraLivesCount > 0) {
                    ContentPill("❤️", "+${bundle.extraLivesCount} Life", Color(0xFFEF5350))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = bundle.description,
                color = Color(0xFFC8E6C9),
                fontSize = 11.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Price Row & Buy Action
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Price & Savings
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🪙", fontSize = 16.sp)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${bundle.costCoins}",
                        color = GoldAccent,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${bundle.originalCostCoins}",
                        color = Color.Gray,
                        fontSize = 12.sp,
                        textDecoration = TextDecoration.LineThrough
                    )
                    if (bundle.savingsPercent > 0) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0x334CAF50))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "SAVE ${bundle.savingsPercent}%",
                                color = Color(0xFFA5D6A7),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Buy Button
                Button(
                    onClick = onBuy,
                    enabled = canAfford,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("buy_bundle_${bundle.id}"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldAccent,
                        contentColor = BurrowDirtDark,
                        disabledContainerColor = Color(0x33FFFFFF),
                        disabledContentColor = Color.Gray
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (canAfford) "PURCHASE" else "NEED COINS",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

@Composable
private fun ContentPill(icon: String, label: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0x33000000))
            .border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(icon, fontSize = 11.sp)
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = label,
                color = color,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun SingleItemCard(
    item: PowerUpShopItem,
    playerCoins: Int,
    onBuy: () -> Unit
) {
    val canAfford = playerCoins >= item.costCoins

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(BurrowHole.copy(alpha = 0.85f))
            .border(
                width = 1.dp,
                color = if (canAfford) GoldAccent.copy(alpha = 0.6f) else Color(0x33FFFFFF),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(12.dp)
            .testTag("single_item_${item.rewardType.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(if (canAfford) Color(0x33FFB300) else Color(0x22FFFFFF))
                    .border(1.dp, if (canAfford) GoldAccent else Color(0x33FFFFFF), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(item.icon, fontSize = 20.sp)
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = item.description,
                    color = Color(0xFFA5D6A7),
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = onBuy,
                enabled = canAfford,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("buy_single_${item.rewardType.name.lowercase()}"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (canAfford) BombOrange else Color.DarkGray,
                    contentColor = Color.White,
                    disabledContainerColor = Color(0x33FFFFFF),
                    disabledContentColor = Color.Gray
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🪙", fontSize = 11.sp)
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "${item.costCoins}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

@Composable
fun CoinVaultMicrotransactionsView(
    isPlayStoreBillingAvailable: Boolean,
    canWatchCoinsAd: Boolean = true,
    onWatchCoinsAd: (() -> Unit)? = null,
    onBuyPack: (MicrotransactionPack) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Vault Header Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF2E1A47),
                            Color(0xFF1B0C2E),
                            BurrowDirtDark
                        )
                    )
                )
                .border(1.5.dp, GoldAccent, RoundedCornerShape(16.dp))
                .padding(14.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("👑", fontSize = 22.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "KING DIGSBY'S TREASURY",
                                color = GoldAccent,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "Google Play In-App Microtransactions",
                                color = Color(0xFFE1BEE7),
                                fontSize = 11.sp
                            )
                        }
                    }

                    // Billing status pill
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isPlayStoreBillingAvailable) Color(0x334CAF50) else Color(0x33FFB300))
                            .border(1.dp, if (isPlayStoreBillingAvailable) Color(0xFF4CAF50) else GoldAccent, RoundedCornerShape(8.dp))
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (isPlayStoreBillingAvailable) "● Google Play Ready" else "🧪 Instant Sandbox Mode",
                            color = if (isPlayStoreBillingAvailable) Color(0xFFA5D6A7) else GoldAccent,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Stock up on gold coins, tactical tools, and unlock premium card decks instantly! All transactions are securely handled with instant delivery.",
                    color = Color.LightGray,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
        }

        // Rewarded Ad Free Coins Card
        if (onWatchCoinsAd != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFF1B3B2B),
                                Color(0xFF132A1F)
                            )
                        )
                    )
                    .border(1.5.dp, MeadowGrassGreen, RoundedCornerShape(16.dp))
                    .clickable(enabled = canWatchCoinsAd) { onWatchCoinsAd() }
                    .padding(14.dp)
                    .testTag("watch_ad_coins_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("📺", fontSize = 24.sp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "FREE COIN STASH",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 13.sp,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(MeadowGrassGreen.copy(alpha = 0.2f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "+150 COINS",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        color = MeadowGrassGreen
                                    )
                                }
                            }
                            Text(
                                text = if (canWatchCoinsAd) "Watch a short sponsored video to claim free coins!" else "Cooldown active • Refreshes shortly",
                                fontSize = 11.sp,
                                color = if (canWatchCoinsAd) Color.LightGray else Color.Gray
                            )
                        }
                    }

                    Button(
                        onClick = { onWatchCoinsAd() },
                        enabled = canWatchCoinsAd,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MeadowGrassGreen,
                            disabledContainerColor = Color.White.copy(alpha = 0.1f)
                        ),
                        modifier = Modifier.testTag("watch_ad_coins_button")
                    ) {
                        Text(
                            text = if (canWatchCoinsAd) "WATCH AD" else "COOLDOWN",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (canWatchCoinsAd) BurrowDirtDark else Color.White.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }

        // List of all microtransaction packs
        MicrotransactionPack.values().forEach { pack ->
            MicrotransactionPackCard(
                pack = pack,
                onBuy = { onBuyPack(pack) }
            )
        }
    }
}

@Composable
fun MicrotransactionPackCard(
    pack: MicrotransactionPack,
    onBuy: () -> Unit
) {
    val isFeatured = pack == MicrotransactionPack.TREASURE_CHEST || pack == MicrotransactionPack.MOLE_KING_ROYAL_VAULT

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.horizontalGradient(
                    if (isFeatured) {
                        listOf(Color(0xFF2A163B), BurrowHole, Color(0xFF1B2418))
                    } else {
                        listOf(BurrowHole, Color(0xFF1F1A12))
                    }
                )
            )
            .border(
                width = if (isFeatured) 2.dp else 1.dp,
                color = if (isFeatured) GoldAccent else Color(0x44FFFFFF),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(12.dp)
            .testTag("pack_card_${pack.name.lowercase()}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Pack Icon
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0x33000000))
                        .border(1.dp, GoldAccent.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(pack.iconEmoji, fontSize = 28.sp)
                }

                Spacer(modifier = Modifier.width(10.dp))

                // Title & Subtitle
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = pack.title,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black
                        )
                        if (pack.badge.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isFeatured) GoldAccent else BombOrange)
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = pack.badge,
                                    color = BurrowDirtDark,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }

                    Text(
                        text = pack.subtitle,
                        color = GoldAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Buy Button (min 48dp height touch target)
                Button(
                    onClick = onBuy,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("buy_pack_${pack.name.lowercase()}"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isFeatured) GoldAccent else Color(0xFF2E7D32),
                        contentColor = if (isFeatured) BurrowDirtDark else Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = pack.formattedPrice,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "Buy",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Description
            Text(
                text = pack.description,
                color = Color(0xFFA5D6A7),
                fontSize = 11.sp,
                lineHeight = 15.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Included Item Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Coins Chip
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0x33FFD54F))
                        .border(1.dp, GoldAccent.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Text("🪙 +${pack.coins} Coins", color = GoldAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }

                if (pack.wildCards > 0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x33FFA726))
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text("★ +${pack.wildCards} Wilds", color = BombOrange, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (pack.undoTokens > 0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x3342A5F5))
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text("↩ +${pack.undoTokens} Undos", color = Color(0xFF64B5F6), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (pack.peekTokens > 0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x3366BB6A))
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text("👁️ +${pack.peekTokens} Peeks", color = Color(0xFF81C784), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (pack.unlocksAllDecks) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF8E24AA))
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text("🎨 ALL DECKS UNLOCKED!", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}

@Composable
fun PurchaseCelebrationDialog(
    celebration: PurchaseResult.Success,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF2E1A47),
                            Color(0xFF1B0C2E),
                            BurrowDirtDark
                        )
                    )
                )
                .border(2.dp, GoldAccent, RoundedCornerShape(24.dp))
                .padding(20.dp)
                .testTag("purchase_celebration_dialog"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(celebration.pack.iconEmoji, fontSize = 48.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "🎉 PURCHASE COMPLETE!",
                    color = GoldAccent,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = celebration.pack.title,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x33000000))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (celebration.isSandbox) "🧪 Sandbox Test Order" else "✅ Google Play Verified Order",
                            color = if (celebration.isSandbox) GoldAccent else Color(0xFFA5D6A7),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Order: ${celebration.orderId}",
                            color = Color.Gray,
                            fontSize = 9.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Delivered rewards breakdown
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(BurrowHole.copy(alpha = 0.8f))
                        .border(1.dp, GoldAccent.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "ITEMS ADDED TO INVENTORY:",
                        color = Color.LightGray,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text("🪙 +${celebration.pack.coins} Gold Coins", color = GoldAccent, fontSize = 13.sp, fontWeight = FontWeight.Black)
                    if (celebration.pack.wildCards > 0) {
                        Text("★ +${celebration.pack.wildCards} Wild Mallet Cards", color = Color.White, fontSize = 12.sp)
                    }
                    if (celebration.pack.undoTokens > 0) {
                        Text("↩ +${celebration.pack.undoTokens} Free Undos", color = Color.White, fontSize = 12.sp)
                    }
                    if (celebration.pack.peekTokens > 0) {
                        Text("👁️ +${celebration.pack.peekTokens} Stock Peeks", color = Color.White, fontSize = 12.sp)
                    }
                    if (celebration.pack.unlocksAllDecks) {
                        Text("🎨 ALL PREMIUM CARD DECKS UNLOCKED!", color = Color(0xFFE1BEE7), fontSize = 12.sp, fontWeight = FontWeight.Black)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("dismiss_purchase_celebration"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldAccent,
                        contentColor = BurrowDirtDark
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("COLLECT & CONTINUE 🎮", fontSize = 14.sp, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

/**
 * Cosmetic Mole Skins Wardrobe shop view allowing players to spend coins
 * to unlock and equip Pirate, Robot, Ninja, Astronaut, and Classic mole skins.
 */
@Composable
fun MoleSkinsShopView(
    equippedMoleSkin: MoleSkin,
    unlockedMoleSkins: Set<String>,
    playerCoins: Int,
    onSelectMoleSkin: (MoleSkin) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mole_skins_container"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Banner explaining cosmetic mole skins
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF004D40),
                            Color(0xFF006064),
                            Color(0xFF01579B)
                        )
                    )
                )
                .border(1.5.dp, Color(0xFF00E5FF).copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("🎭", fontSize = 28.sp)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Cosmetic Mole Wardrobe",
                        color = Color(0xFF80D8FF),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "Spend coins to unlock Pirate, Robot, Ninja & Astronaut skins for all popping moles!",
                        color = Color(0xFFE0F7FA),
                        fontSize = 11.sp
                    )
                }
            }
        }

        // List of all Mole Skins
        MoleSkin.values().forEach { skin ->
            val isEquipped = skin.id == equippedMoleSkin.id
            val isUnlocked = unlockedMoleSkins.contains(skin.id) || skin.costCoins == 0
            val canAfford = playerCoins >= skin.costCoins

            MoleSkinShopCard(
                skin = skin,
                isEquipped = isEquipped,
                isUnlocked = isUnlocked,
                canAfford = canAfford,
                onSelect = { onSelectMoleSkin(skin) }
            )
        }
    }
}

@Composable
private fun MoleSkinShopCard(
    skin: MoleSkin,
    isEquipped: Boolean,
    isUnlocked: Boolean,
    canAfford: Boolean,
    onSelect: () -> Unit
) {
    val cardBackgroundBrush = when (skin) {
        MoleSkin.PIRATE -> Brush.verticalGradient(listOf(Color(0xFF261502), Color(0xFF1B0D05), Color(0xFF0F0803)))
        MoleSkin.ROBOT -> Brush.verticalGradient(listOf(Color(0xFF1A262C), Color(0xFF0D1B22), Color(0xFF050E13)))
        MoleSkin.NINJA -> Brush.verticalGradient(listOf(Color(0xFF1F1F1F), Color(0xFF121212), Color(0xFF0A0A0A)))
        MoleSkin.ASTRONAUT -> Brush.verticalGradient(listOf(Color(0xFF0C1929), Color(0xFF08101C), Color(0xFF03070E)))
        MoleSkin.CLASSIC -> Brush.verticalGradient(listOf(BurrowHole.copy(alpha = 0.95f), Color(0xFF1B2B1E)))
    }

    val accentBorderColor = when (skin) {
        MoleSkin.ROBOT -> Color(0xFF00E5FF)
        MoleSkin.ASTRONAUT -> Color(0xFFFFD54F)
        MoleSkin.NINJA -> Color(0xFFFFD700)
        MoleSkin.PIRATE -> Color(0xFFFF9100)
        MoleSkin.CLASSIC -> GoldAccent
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(cardBackgroundBrush)
            .border(
                width = if (isEquipped) 2.5.dp else 1.dp,
                color = if (isEquipped) GoldAccent else Color(0x33FFFFFF),
                shape = RoundedCornerShape(18.dp)
            )
            .padding(14.dp)
            .testTag("mole_skin_card_${skin.name.lowercase()}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Circular Live Preview Container
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1E3A24))
                            .border(1.5.dp, accentBorderColor, CircleShape)
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        MoleSkinPreviewCanvas(
                            skin = skin,
                            modifier = Modifier.size(46.dp, 30.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${skin.iconEmoji} ${skin.title}",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                        Text(
                            text = skin.subtitle,
                            color = Color(0xFFA5D6A7),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Status Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isEquipped) GoldAccent else Color(0x33000000))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = when {
                            isEquipped -> "EQUIPPED ✔"
                            isUnlocked -> "UNLOCKED"
                            skin.costCoins == 0 -> "FREE"
                            else -> "${skin.costCoins} 🪙"
                        },
                        color = if (isEquipped) BurrowDirtDark else GoldAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Description
            Text(
                text = skin.description,
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 11.sp,
                lineHeight = 15.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Action Button: Equip or Unlock
            when {
                isEquipped -> {
                    Button(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("equip_mole_skin_button_${skin.name.lowercase()}"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            disabledContainerColor = GoldAccent.copy(alpha = 0.85f),
                            disabledContentColor = BurrowDirtDark
                        )
                    ) {
                        Text("EQUIPPED 👑", fontSize = 12.sp, fontWeight = FontWeight.Black)
                    }
                }
                isUnlocked -> {
                    Button(
                        onClick = onSelect,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("equip_mole_skin_button_${skin.name.lowercase()}"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF00E676),
                            contentColor = Color(0xFF0A2E12)
                        )
                    ) {
                        Text("EQUIP SKIN 👕", fontSize = 12.sp, fontWeight = FontWeight.Black)
                    }
                }
                canAfford -> {
                    Button(
                        onClick = onSelect,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("purchase_mole_skin_button_${skin.name.lowercase()}"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldAccent,
                            contentColor = BurrowDirtDark
                        )
                    ) {
                        Text(
                            text = "UNLOCK FOR ${skin.costCoins} COINS 🪙",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
                else -> {
                    Button(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("purchase_mole_skin_button_${skin.name.lowercase()}"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            disabledContainerColor = Color(0x33FFFFFF),
                            disabledContentColor = Color.LightGray
                        )
                    ) {
                        Text(
                            text = "LOCKED (${skin.costCoins} 🪙 NEEDED)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}


