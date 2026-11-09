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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalOffer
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ShopManager
import com.example.model.PlayerInventory
import com.example.model.PowerUpBundle
import com.example.model.PowerUpShopItem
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
    onPurchaseBundle: (PowerUpBundle) -> Unit,
    onPurchaseSingleItem: (PowerUpShopItem) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) } // 0: Bundles, 1: Single Items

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
                                .size(40.dp)
                                .testTag("close_shop_screen")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Power-Up Emporium",
                                    color = GoldAccent,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("🛒", fontSize = 16.sp)
                            }
                            Text(
                                text = "Purchase tactical bundles & refills with coins",
                                color = Color(0xFFA5D6A7),
                                fontSize = 11.sp
                            )
                        }
                    }

                    // Player Coins Pill
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x44000000))
                            .border(1.5.dp, GoldAccent, RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("shop_coin_balance")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("🪙", fontSize = 15.sp)
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "${inventory.coins}",
                                color = GoldAccent,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Inventory Stockpile Ribbon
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
                    InventoryPill(icon = "★", label = "Wild Cards", count = inventory.wildCards, color = GoldAccent)
                    Box(modifier = Modifier.width(1.dp).height(24.dp).background(Color(0x33FFFFFF)))
                    InventoryPill(icon = "↩", label = "Undos", count = inventory.undoTokens, color = Color(0xFF64B5F6))
                    Box(modifier = Modifier.width(1.dp).height(24.dp).background(Color(0x33FFFFFF)))
                    InventoryPill(icon = "👁️", label = "Peeks", count = inventory.peekTokens, color = Color(0xFF81C784))
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Category Tabs: Bundles vs Single Items
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x33000000))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Bundles Tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .then(
                                if (selectedTab == 0) Modifier.background(Brush.horizontalGradient(listOf(Color(0xFFE65100), BombOrange)))
                                else Modifier
                            )
                            .clickable { selectedTab = 0 }
                            .padding(vertical = 8.dp)
                            .testTag("tab_shop_bundles"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CardGiftcard,
                                contentDescription = null,
                                tint = if (selectedTab == 0) Color.White else Color.Gray,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "🎁 Power-Up Bundles",
                                color = if (selectedTab == 0) Color.White else Color.LightGray,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Single Refills Tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .then(
                                if (selectedTab == 1) Modifier.background(Brush.horizontalGradient(listOf(Color(0xFF2E7D32), MeadowGrassGreen)))
                                else Modifier
                            )
                            .clickable { selectedTab = 1 }
                            .padding(vertical = 8.dp)
                            .testTag("tab_shop_singles"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.ShoppingBag,
                                contentDescription = null,
                                tint = if (selectedTab == 1) Color.White else Color.Gray,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "✨ Single Refills",
                                color = if (selectedTab == 1) Color.White else Color.LightGray,
                                fontSize = 12.sp,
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
                    if (selectedTab == 0) {
                        // Bundles List
                        ShopManager.BUNDLES.forEach { bundle ->
                            BundleCard(
                                bundle = bundle,
                                playerCoins = inventory.coins,
                                onBuy = { onPurchaseBundle(bundle) }
                            )
                        }
                    } else {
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
    }
}

@Composable
private fun InventoryPill(
    icon: String,
    label: String,
    count: Int,
    color: Color
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(icon, fontSize = 14.sp)
        Spacer(modifier = Modifier.width(4.dp))
        Column {
            Text(
                text = "$count",
                color = color,
                fontSize = 13.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = label,
                color = Color(0xFFA5D6A7),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            )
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
                        .height(40.dp)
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
                    .height(38.dp)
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
