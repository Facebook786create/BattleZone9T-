package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SportsKabaddi
import androidx.compose.material.icons.filled.Toll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ActivityLog
import com.example.data.model.ActivityType
import com.example.data.model.CafeSettings
import com.example.data.model.PaymentStatus
import com.example.ui.UiState
import com.example.ui.theme.ArcadeAmber
import com.example.ui.theme.CyberLime
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta

@Composable
fun ArcadeBoardScreen(
    settings: CafeSettings,
    activityLogsState: UiState<List<ActivityLog>>,
    onBuyTekkenCoins: (packs: Int) -> Unit,
    onBookBoardGame: (type: ActivityType, matches: Int) -> Unit
) {
    var coinPacks by remember { mutableIntStateOf(1) }
    var carromMatches by remember { mutableIntStateOf(1) }
    var ludoMatches by remember { mutableIntStateOf(1) }

    val logs = (activityLogsState as? UiState.Success)?.data ?: emptyList()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, NeonMagenta.copy(alpha = 0.4f), RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_vr_arcade),
                    contentDescription = "Arcade and Board Games Lounge",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.94f),
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.35f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp)
                ) {
                    Text(
                        text = "ARCADE & BOARD ARENA",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Tekken 3 Coin Packs • Carrom & Ludo Lose-to-Pay",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ArcadeAmber
                    )
                }
            }
        }

        // Tekken 3 Arcade Card
        item {
            val totalCoins = coinPacks * settings.arcadeCoinsPerPack
            val totalPrice = coinPacks * settings.arcadePackPrice
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, ArcadeAmber.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = ArcadeAmber.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.SportsKabaddi, contentDescription = null, tint = ArcadeAmber)
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Tekken 3 Arcade", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "₹${settings.arcadePackPrice} = ${settings.arcadeCoinsPerPack} Coins",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ArcadeAmber
                                )
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Toll, contentDescription = null, tint = ArcadeAmber, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    "$totalCoins Coins",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = ArcadeAmber
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (coinPacks > 1) coinPacks-- },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Decrease coin packs")
                            }
                            Text(
                                text = "$coinPacks Pack${if (coinPacks > 1) "s" else ""}",
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = JetBrainsMonoFamily,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            IconButton(
                                onClick = { if (coinPacks < 20) coinPacks++ },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Increase coin packs")
                            }
                        }

                        Button(
                            onClick = { onBuyTekkenCoins(coinPacks) },
                            colors = ButtonDefaults.buttonColors(containerColor = ArcadeAmber, contentColor = MaterialTheme.colorScheme.onPrimary),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("buy_tekken_coins_button")
                        ) {
                            Text("Buy Coins • ₹$totalPrice", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Board Games: Lose to Pay
        item {
            Text(
                text = "BOARD GAMES • LOSE TO PAY (₹${settings.boardGamePrice}/MATCH)",
                style = MaterialTheme.typography.titleLarge,
                color = NeonCyan
            )
        }

        item {
            BoardGameCard(
                title = "Carrom Board",
                subtitle = "Tournament striker board • Loser pays ₹${settings.boardGamePrice}/match",
                icon = Icons.Default.GridOn,
                accentColor = NeonCyan,
                matches = carromMatches,
                pricePerMatch = settings.boardGamePrice,
                onDec = { if (carromMatches > 1) carromMatches-- },
                onInc = { if (carromMatches < 20) carromMatches++ },
                onCheckout = { onBookBoardGame(ActivityType.CARROM, carromMatches) },
                testTag = "pay_carrom_button"
            )
        }

        item {
            BoardGameCard(
                title = "Ludo Arena",
                subtitle = "4-Player classic board • Loser pays ₹${settings.boardGamePrice}/match",
                icon = Icons.Default.Casino,
                accentColor = NeonMagenta,
                matches = ludoMatches,
                pricePerMatch = settings.boardGamePrice,
                onDec = { if (ludoMatches > 1) ludoMatches-- },
                onInc = { if (ludoMatches < 20) ludoMatches++ },
                onCheckout = { onBookBoardGame(ActivityType.LUDO, ludoMatches) },
                testTag = "pay_ludo_button"
            )
        }

        // Recent Activity Logs
        if (logs.isNotEmpty()) {
            item {
                Text(
                    text = "YOUR COIN & MATCH HISTORY",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(logs.take(10), key = { it.id }) { log ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(log.description, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "UTR: ${log.utrReference}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("₹${log.amountInr}", fontFamily = JetBrainsMonoFamily, color = CyberLime, fontWeight = FontWeight.Bold)
                            Text(
                                log.paymentStatusEnum.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (log.paymentStatusEnum == PaymentStatus.APPROVED) CyberLime else ArcadeAmber
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BoardGameCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    matches: Int,
    pricePerMatch: Long,
    onDec: () -> Unit,
    onInc: () -> Unit,
    onCheckout: () -> Unit,
    testTag: String
) {
    val total = matches * pricePerMatch
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = accentColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = accentColor)
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(title, style = MaterialTheme.typography.titleLarge)
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onDec,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Decrease matches")
                    }
                    Text(
                        text = "$matches Match${if (matches > 1) "es" else ""}",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = JetBrainsMonoFamily,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                    IconButton(
                        onClick = onInc,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Increase matches")
                    }
                }

                Button(
                    onClick = onCheckout,
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = MaterialTheme.colorScheme.onPrimary),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag(testTag)
                ) {
                    Text("Settle ₹$total", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
