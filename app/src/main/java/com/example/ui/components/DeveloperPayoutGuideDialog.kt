package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.MicrotransactionPack
import com.example.ui.theme.BombOrange
import com.example.ui.theme.BurrowDirtDark
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldGlow
import com.example.ui.theme.MeadowDarkGreen
import com.example.ui.theme.MeadowGrassGreen

@Composable
fun DeveloperPayoutGuideDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val completedSteps = remember {
        mutableStateMapOf(
            1 to false,
            2 to false,
            3 to false,
            4 to false
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF1C2833),
                            Color(0xFF111820)
                        )
                    )
                )
                .border(2.dp, Brush.horizontalGradient(listOf(GoldAccent, Color(0xFF2980B9))), RoundedCornerShape(24.dp))
                .padding(20.dp)
                .testTag("developer_payout_guide_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF2980B9).copy(alpha = 0.25f))
                                .border(1.5.dp, Color(0xFF2980B9), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalance,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Developer Bank Setup",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Google Play Merchant & Payout Guide",
                                fontSize = 12.sp,
                                color = Color.LightGray
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Guide",
                            tint = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Scrollable Steps & Product SKUs
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    item {
                        // Overview Card
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF243342))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "In Android apps, bank accounts are never hardcoded inside app code. Instead, payouts from user microtransactions and ads are deposited directly to your bank account via the Google Play Console & Google Payments Merchant Center.",
                                fontSize = 12.5.sp,
                                color = Color(0xFFE2E8F0),
                                lineHeight = 18.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    // Step 1
                    item {
                        PayoutStepCard(
                            stepNumber = 1,
                            title = "Create Payments Merchant Profile",
                            description = "Log into Google Play Console > Settings > Developer Account > Payments profile. Click 'Set up a payments profile' and enter your legal entity/business name and address.",
                            isDone = completedSteps[1] == true,
                            onToggle = { completedSteps[1] = !(completedSteps[1] ?: false) }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    // Step 2
                    item {
                        PayoutStepCard(
                            stepNumber = 2,
                            title = "Link Your Bank Account (Direct Deposit)",
                            description = "Under Payments profile > How you get paid > 'Add payment method'. Enter your Routing Number, Checking Account Number, or IBAN/SWIFT. Google will send a small test deposit ($0.xx) in 2-3 business days to verify ownership.",
                            isDone = completedSteps[2] == true,
                            onToggle = { completedSteps[2] = !(completedSteps[2] ?: false) }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    // Step 3
                    item {
                        PayoutStepCard(
                            stepNumber = 3,
                            title = "Submit Tax Information (W-9 / W-8BEN)",
                            description = "Complete the tax interview in your Payments profile to ensure proper withholding tax rates. Once verified, Google automatically deposits monthly earnings on the 15th of each month for balances over $100.",
                            isDone = completedSteps[3] == true,
                            onToggle = { completedSteps[3] = !(completedSteps[3] ?: false) }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    // Step 4
                    item {
                        PayoutStepCard(
                            stepNumber = 4,
                            title = "Register In-App Product SKUs",
                            description = "In Google Play Console > Monetize > In-app products > 'Create product', enter each SKU below with its matching price so real player purchases fund your merchant account.",
                            isDone = completedSteps[4] == true,
                            onToggle = { completedSteps[4] = !(completedSteps[4] ?: false) }
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    // In-App Product SKUs Table
                    item {
                        Text(
                            text = "Game Microtransaction SKUs:",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = GoldAccent,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }

                    items(MicrotransactionPack.values().size) { index ->
                        val pack = MicrotransactionPack.values()[index]
                        SkuItemRow(pack = pack, context = context)
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    item {
                        Spacer(modifier = Modifier.height(14.dp))
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Bottom actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://play.google.com/console/developers")
                            )
                            try {
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                Toast.makeText(context, "Open https://play.google.com/console", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = GoldAccent
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open Play Console", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MeadowGrassGreen
                        )
                    ) {
                        Text("Done", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = BurrowDirtDark)
                    }
                }
            }
        }
    }
}

@Composable
private fun PayoutStepCard(
    stepNumber: Int,
    title: String,
    description: String,
    isDone: Boolean,
    onToggle: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF1E293B))
            .border(
                1.dp,
                if (isDone) MeadowGrassGreen else Color.White.copy(alpha = 0.1f),
                RoundedCornerShape(12.dp)
            )
            .clickable { onToggle() }
            .padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = if (isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (isDone) MeadowGrassGreen else Color.LightGray,
                modifier = Modifier
                    .size(24.dp)
                    .padding(top = 2.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Step $stepNumber: $title",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDone) MeadowGrassGreen else Color.White
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = description,
                    fontSize = 12.sp,
                    color = Color(0xFFCBD5E1),
                    lineHeight = 16.sp
                )
            }
        }
    }
}

@Composable
private fun SkuItemRow(
    pack: MicrotransactionPack,
    context: Context
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0F172A))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = pack.iconEmoji, fontSize = 14.sp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = pack.title,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = pack.formattedPrice,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = GoldAccent
                    )
                }
                Text(
                    text = pack.productId,
                    fontSize = 11.sp,
                    color = Color.LightGray.copy(alpha = 0.8f)
                )
            }

            IconButton(
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clip = ClipData.newPlainText("Google Play SKU", pack.productId)
                    clipboard.setPrimaryClip(clip)
                    Toast.makeText(context, "Copied: ${pack.productId}", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = "Copy Product ID",
                    tint = GoldAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
