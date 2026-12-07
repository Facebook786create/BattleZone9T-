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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SportsKabaddi
import androidx.compose.material.icons.filled.Toll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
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
import com.example.data.model.PlayerGameStats
import com.example.data.model.computePlayerGameStats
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
    onBuyTekkenCoins: (packs: Int, playerName: String) -> Unit,
    onBookBoardGame: (type: ActivityType, matches: Int, playerName: String) -> Unit,
    onAddToPlayerTab: (playerName: String, type: ActivityType, count: Int) -> Unit,
    onSettlePlayerTab: (playerName: String, pendingAmountInr: Long) -> Unit
) {
    var selectedPlayerName by remember { mutableStateOf("") }
    var coinPacks by remember { mutableIntStateOf(1) }
    var carromMatches by remember { mutableIntStateOf(1) }
    var ludoMatches by remember { mutableIntStateOf(1) }

    val logs = (activityLogsState as? UiState.Success)?.data ?: emptyList()
    val playerStats = remember(logs, settings) { computePlayerGameStats(logs, settings) }
    val activeTargetName = selectedPlayerName.trim().ifBlank { "Walk-in Gamer" }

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

        // Active Player / Assign Loser Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "PLAYER / ASSIGN LOSER",
                        style = MaterialTheme.typography.titleMedium,
                        color = NeonCyan
                    )
                    Text(
                        text = "Type your name or tap another player so every Carrom, Ludo, or Arcade game counts on the right player.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = selectedPlayerName,
                        onValueChange = { if (it.length <= 40) selectedPlayerName = it },
                        label = { Text("Player Name (Who played / lost)") },
                        placeholder = { Text("e.g., Zaid, Aman") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = NeonCyan) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("arcade_player_name_input")
                    )

                    if (playerStats.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(playerStats, key = { "chip_${it.displayName.lowercase()}" }) { stats ->
                                val isSelected = selectedPlayerName.trim().equals(stats.displayName, ignoreCase = true)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedPlayerName = stats.displayName },
                                    label = {
                                        Text("${stats.displayName} (C:${stats.carromGames})")
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                                        selectedLabelColor = NeonCyan
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        // Carrom Board (Featured first for quick Carrom Lose-to-Pay logging)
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
                subtitle = "Loser pays ₹${settings.boardGamePrice}/match • Assigning to: $activeTargetName",
                icon = Icons.Default.GridOn,
                accentColor = NeonCyan,
                matches = carromMatches,
                pricePerMatch = settings.boardGamePrice,
                onDec = { if (carromMatches > 1) carromMatches-- },
                onInc = { if (carromMatches < 20) carromMatches++ },
                onAddToTab = { onAddToPlayerTab(activeTargetName, ActivityType.CARROM, carromMatches) },
                onCheckout = { onBookBoardGame(ActivityType.CARROM, carromMatches, activeTargetName) },
                addTabTag = "add_carrom_tab_button",
                payTag = "pay_carrom_button"
            )
        }

        item {
            BoardGameCard(
                title = "Ludo Arena",
                subtitle = "Loser pays ₹${settings.boardGamePrice}/match • Assigning to: $activeTargetName",
                icon = Icons.Default.Casino,
                accentColor = NeonMagenta,
                matches = ludoMatches,
                pricePerMatch = settings.boardGamePrice,
                onDec = { if (ludoMatches > 1) ludoMatches-- },
                onInc = { if (ludoMatches < 20) ludoMatches++ },
                onAddToTab = { onAddToPlayerTab(activeTargetName, ActivityType.LUDO, ludoMatches) },
                onCheckout = { onBookBoardGame(ActivityType.LUDO, ludoMatches, activeTargetName) },
                addTabTag = "add_ludo_tab_button",
                payTag = "pay_ludo_button"
            )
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
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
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
                                    "₹${settings.arcadePackPrice} = ${settings.arcadeCoinsPerPack} Coins • $activeTargetName",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ArcadeAmber,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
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
                        Text("Coin Packs", style = MaterialTheme.typography.titleMedium)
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
                                modifier = Modifier.padding(horizontal = 14.dp)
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
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { onAddToPlayerTab(activeTargetName, ActivityType.ARCADE_TEKKEN3, coinPacks) },
                            border = BorderStroke(1.dp, ArcadeAmber),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ArcadeAmber),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("add_tekken_tab_button")
                        ) {
                            Text("+ Tab ($totalCoins c)", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        Button(
                            onClick = { onBuyTekkenCoins(coinPacks, activeTargetName) },
                            colors = ButtonDefaults.buttonColors(containerColor = ArcadeAmber, contentColor = MaterialTheme.colorScheme.onPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("buy_tekken_coins_button")
                        ) {
                            Text("Pay ₹$totalPrice", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Per-Player Carrom, Ludo & Arcade Game Counts
        if (playerStats.isNotEmpty()) {
            item {
                Text(
                    text = "PLAYER GAME COUNTS (${playerStats.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = CyberLime
                )
            }
            items(playerStats, key = { "player_${it.displayName.lowercase()}" }) { stats ->
                PlayerStatsCard(
                    stats = stats,
                    onQuickAddCarrom = {
                        selectedPlayerName = stats.displayName
                        onAddToPlayerTab(stats.displayName, ActivityType.CARROM, 1)
                    },
                    onQuickAddArcade = {
                        selectedPlayerName = stats.displayName
                        onAddToPlayerTab(stats.displayName, ActivityType.ARCADE_TEKKEN3, 1)
                    },
                    onSettleTab = { onSettlePlayerTab(stats.displayName, stats.pendingAmountInr) }
                )
            }
        }

        // Recent Activity Logs
        if (logs.isNotEmpty()) {
            item {
                Text(
                    text = "RECENT COIN & MATCH HISTORY",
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
                            Text(
                                text = "${log.customerName} • ${log.description}",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "Ref: ${log.utrReference}",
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
fun PlayerStatsCard(
    stats: PlayerGameStats,
    onQuickAddCarrom: () -> Unit,
    onQuickAddArcade: () -> Unit,
    onSettleTab: () -> Unit,
    settleLabel: String = "Settle ₹${stats.pendingAmountInr}"
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            1.dp,
            if (stats.pendingAmountInr > 0) ArcadeAmber.copy(alpha = 0.55f) else CyberLime.copy(alpha = 0.4f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("player_stats_${stats.displayName.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(
                        color = NeonCyan.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(stats.displayName, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = if (stats.pendingAmountInr > 0) {
                                "Total ₹${stats.totalAmountInr} • Unpaid ₹${stats.pendingAmountInr}"
                            } else {
                                "Total ₹${stats.totalAmountInr} • All Settled"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (stats.pendingAmountInr > 0) ArcadeAmber else CyberLime
                        )
                    }
                }
                if (stats.pendingAmountInr > 0) {
                    Button(
                        onClick = onSettleTab,
                        colors = ButtonDefaults.buttonColors(containerColor = CyberLime, contentColor = MaterialTheme.colorScheme.onTertiary),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(settleLabel, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Settled", tint = CyberLime)
                }
            }

            // Game count pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CountBadge(
                    label = "Carrom",
                    value = "${stats.carromGames} ${if (stats.carromGames == 1L) "game" else "games"}",
                    accent = NeonCyan,
                    modifier = Modifier.weight(1f)
                )
                CountBadge(
                    label = "Tekken 3",
                    value = "${stats.arcadeCoins}c (${stats.arcadePacks}p)",
                    accent = ArcadeAmber,
                    modifier = Modifier.weight(1f)
                )
                CountBadge(
                    label = "Ludo",
                    value = "${stats.ludoGames} ${if (stats.ludoGames == 1L) "game" else "games"}",
                    accent = NeonMagenta,
                    modifier = Modifier.weight(1f)
                )
            }

            // Quick +1 game buttons directly for this player
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onQuickAddCarrom,
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                ) {
                    Text("+1 Carrom", fontWeight = FontWeight.Bold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onQuickAddArcade,
                    border = BorderStroke(1.dp, ArcadeAmber.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ArcadeAmber),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                ) {
                    Text("+1 Arcade Pack", fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun CountBadge(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontFamily = JetBrainsMonoFamily,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
    onAddToTab: () -> Unit,
    onCheckout: () -> Unit,
    addTabTag: String,
    payTag: String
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
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Games", style = MaterialTheme.typography.titleMedium)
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
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onAddToTab,
                    border = BorderStroke(1.dp, accentColor),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = accentColor),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag(addTabTag)
                ) {
                    Text("+$matches to Tab", fontWeight = FontWeight.Bold, maxLines = 1)
                }
                Button(
                    onClick = onCheckout,
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = MaterialTheme.colorScheme.onPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag(payTag)
                ) {
                    Text("Pay ₹$total", fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}
