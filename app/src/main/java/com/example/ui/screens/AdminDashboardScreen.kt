package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Toll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ActivityLog
import com.example.data.model.ActivityType
import com.example.data.model.Booking
import com.example.data.model.CafeSettings
import com.example.data.model.PaymentStatus
import com.example.data.model.Station
import com.example.data.model.StationCategory
import com.example.data.model.StationStatus
import com.example.ui.CategoryRevenue
import com.example.ui.UiState
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCountdown
import com.example.ui.theme.ArcadeAmber
import com.example.ui.theme.CyberLime
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.util.QrCodeUtils

import com.example.data.backup.LocalBackupMeta

enum class AdminSubTab(val label: String) {
    BOOKINGS("Bookings"),
    STATIONS("Stations"),
    LOGGER("Coin & Board"),
    REVENUE("Revenue"),
    SETTINGS("Settings"),
    BACKUP("Backup")
}

@Composable
fun AdminDashboardScreen(
    stationsState: UiState<List<Station>>,
    bookingsState: UiState<List<Booking>>,
    activityLogsState: UiState<List<ActivityLog>>,
    settings: CafeSettings,
    nowEpochMs: Long,
    isBusy: Boolean,
    selectedTab: AdminSubTab,
    onSelectTab: (AdminSubTab) -> Unit,
    localBackupMeta: LocalBackupMeta,
    onApproveBooking: (String, PaymentStatus) -> Unit,
    onApproveActivity: (String, PaymentStatus) -> Unit,
    onSetStationStatus: (Station, StationStatus, Long) -> Unit,
    onQuickLogActivity: (playerName: String, type: ActivityType, count: Int) -> Unit,
    onSettlePlayerTab: (playerName: String) -> Unit,
    onSaveSettings: (CafeSettings) -> Unit,
    onSavePhoneSnapshot: () -> Unit,
    onRestorePhoneSnapshot: () -> Unit,
    onExportPhoneUri: (android.net.Uri) -> Unit,
    onImportPhoneUri: (android.net.Uri) -> Unit,
    onPrepareCloudShare: ((android.net.Uri) -> Unit) -> Unit,
    onBackupFeedback: (String) -> Unit
) {
    val stations = (stationsState as? UiState.Success)?.data ?: emptyList()
    val bookings = (bookingsState as? UiState.Success)?.data ?: emptyList()
    val activityLogs = (activityLogsState as? UiState.Success)?.data ?: emptyList()

    Column(modifier = Modifier.fillMaxSize()) {
        // Sub-navigation strip
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(AdminSubTab.entries) { tab ->
                FilterChip(
                    selected = selectedTab == tab,
                    onClick = { onSelectTab(tab) },
                    leadingIcon = {
                        val icon = when (tab) {
                            AdminSubTab.BOOKINGS -> Icons.AutoMirrored.Filled.ListAlt
                            AdminSubTab.STATIONS -> Icons.Default.SportsEsports
                            AdminSubTab.LOGGER -> Icons.Default.Toll
                            AdminSubTab.REVENUE -> Icons.Default.BarChart
                            AdminSubTab.SETTINGS -> Icons.Default.Settings
                            AdminSubTab.BACKUP -> Icons.Default.Backup
                        }
                        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text(tab.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonMagenta.copy(alpha = 0.22f),
                        selectedLabelColor = NeonMagenta,
                        selectedLeadingIconColor = NeonMagenta
                    ),
                    modifier = Modifier.testTag("admin_tab_${tab.name.lowercase()}")
                )
            }
        }

        when (selectedTab) {
            AdminSubTab.BOOKINGS -> AdminBookingsTab(
                bookings = bookings,
                activityLogs = activityLogs,
                onApproveBooking = onApproveBooking,
                onApproveActivity = onApproveActivity
            )
            AdminSubTab.STATIONS -> AdminStationsTab(
                stations = stations,
                nowEpochMs = nowEpochMs,
                onSetStationStatus = onSetStationStatus
            )
            AdminSubTab.LOGGER -> AdminLoggerTab(
                settings = settings,
                activityLogs = activityLogs,
                onQuickLogActivity = onQuickLogActivity,
                onSettlePlayerTab = onSettlePlayerTab
            )
            AdminSubTab.REVENUE -> AdminRevenueTab(
                bookings = bookings,
                activityLogs = activityLogs,
                nowEpochMs = nowEpochMs
            )
            AdminSubTab.SETTINGS -> AdminSettingsTab(
                settings = settings,
                isBusy = isBusy,
                onSaveSettings = onSaveSettings
            )
            AdminSubTab.BACKUP -> AdminBackupTab(
                stationsCount = stations.size,
                bookingsCount = bookings.size,
                logsCount = activityLogs.size,
                localBackupMeta = localBackupMeta,
                isBusy = isBusy,
                onSavePhoneSnapshot = onSavePhoneSnapshot,
                onRestorePhoneSnapshot = onRestorePhoneSnapshot,
                onExportPhoneUri = onExportPhoneUri,
                onImportPhoneUri = onImportPhoneUri,
                onPrepareCloudShare = onPrepareCloudShare,
                onBackupFeedback = onBackupFeedback
            )
        }
    }
}

@Composable
private fun AdminBookingsTab(
    bookings: List<Booking>,
    activityLogs: List<ActivityLog>,
    onApproveBooking: (String, PaymentStatus) -> Unit,
    onApproveActivity: (String, PaymentStatus) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            val pendingCount = bookings.count { it.paymentStatusEnum == PaymentStatus.PENDING_VERIFICATION }
            Text(
                text = "LIVE BOOKINGS (${bookings.size}) • $pendingCount PENDING",
                style = MaterialTheme.typography.titleLarge,
                color = NeonCyan
            )
        }

        if (bookings.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No station bookings yet. Incoming gamer reservations will appear here in real-time.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(bookings, key = { it.id }) { booking ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        1.dp,
                        when (booking.paymentStatusEnum) {
                            PaymentStatus.APPROVED -> CyberLime.copy(alpha = 0.4f)
                            PaymentStatus.PENDING_VERIFICATION -> ArcadeAmber.copy(alpha = 0.5f)
                            PaymentStatus.REJECTED -> MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(booking.customerName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    booking.customerPhone?.takeIf { it.isNotBlank() } ?: "Walk-in Counter",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "₹${booking.amountInr}",
                                style = MaterialTheme.typography.titleLarge,
                                fontFamily = JetBrainsMonoFamily,
                                color = CyberLime
                            )
                        }

                        Text(
                            text = "${booking.stationName} • ${booking.slotLabel} • ${booking.bookingStatusEnum.label}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "${booking.paymentMethodEnum.label} • UTR: ${booking.utrReference} • ${booking.paymentStatusEnum.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onApproveBooking(booking.id, PaymentStatus.APPROVED) },
                                enabled = booking.paymentStatusEnum != PaymentStatus.APPROVED,
                                colors = ButtonDefaults.buttonColors(containerColor = CyberLime, contentColor = MaterialTheme.colorScheme.onTertiary),
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Approve")
                            }
                            OutlinedButton(
                                onClick = { onApproveBooking(booking.id, PaymentStatus.REJECTED) },
                                enabled = booking.paymentStatusEnum != PaymentStatus.REJECTED,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Reject")
                            }
                        }
                    }
                }
            }
        }

        val pendingLogs = activityLogs.filter { it.paymentStatusEnum == PaymentStatus.PENDING_VERIFICATION }
        if (pendingLogs.isNotEmpty()) {
            item {
                Text(
                    text = "PENDING ARCADE / BOARD PAYMENTS",
                    style = MaterialTheme.typography.titleLarge,
                    color = ArcadeAmber
                )
            }
            items(pendingLogs, key = { "pend_log_${it.id}" }) { log ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ArcadeAmber.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${log.customerName} • ₹${log.amountInr}", style = MaterialTheme.typography.titleMedium)
                            Text("${log.description} • UTR: ${log.utrReference}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Button(
                            onClick = { onApproveActivity(log.id, PaymentStatus.APPROVED) },
                            colors = ButtonDefaults.buttonColors(containerColor = CyberLime, contentColor = MaterialTheme.colorScheme.onTertiary),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Verify")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminStationsTab(
    stations: List<Station>,
    nowEpochMs: Long,
    onSetStationStatus: (Station, StationStatus, Long) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "STATION CONTROL & LIVE TIMERS",
                style = MaterialTheme.typography.titleLarge,
                color = NeonCyan
            )
        }
        items(stations, key = { it.id }) { station ->
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("${station.name} • ₹${station.hourlyRate}/hr", style = MaterialTheme.typography.titleLarge)
                            if (station.statusEnum == StationStatus.OCCUPIED && station.sessionEndEpochMs > 0L) {
                                Text(
                                    text = "Timer: ${formatCountdown(station.sessionEndEpochMs, nowEpochMs)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NeonMagenta
                                )
                            } else {
                                Text(station.specs, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        StatusPill(status = station.statusEnum)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onSetStationStatus(station, StationStatus.AVAILABLE, 0L) },
                            enabled = station.statusEnum != StationStatus.AVAILABLE,
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Free", maxLines = 1)
                        }
                        Button(
                            onClick = { onSetStationStatus(station, StationStatus.OCCUPIED, 60L) },
                            enabled = station.statusEnum == StationStatus.AVAILABLE,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta),
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Start 1h", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onSetStationStatus(station, StationStatus.MAINTENANCE, 0L) },
                            enabled = station.statusEnum != StationStatus.MAINTENANCE,
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) {
                            Text("Maint.", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminLoggerTab(
    settings: CafeSettings,
    activityLogs: List<ActivityLog>,
    onQuickLogActivity: (playerName: String, type: ActivityType, count: Int) -> Unit,
    onSettlePlayerTab: (playerName: String) -> Unit
) {
    var playerName by remember { mutableStateOf("") }
    var packsOrMatches by remember { mutableIntStateOf(1) }
    val playerStats = remember(activityLogs, settings) {
        com.example.data.model.computePlayerGameStats(activityLogs, settings)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "QUICK COUNTER LOGGER",
                style = MaterialTheme.typography.titleLarge,
                color = ArcadeAmber
            )
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, ArcadeAmber.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = playerName,
                        onValueChange = { if (it.length <= 40) playerName = it },
                        label = { Text("Player / Group Name (Optional)") },
                        placeholder = { Text("Walk-in Gamer") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Quantity (Packs / Matches)", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1, 2, 3, 5).forEach { q ->
                                FilterChip(
                                    selected = packsOrMatches == q,
                                    onClick = { packsOrMatches = q },
                                    label = { Text("${q}x", fontFamily = JetBrainsMonoFamily) }
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { onQuickLogActivity(playerName, ActivityType.ARCADE_TEKKEN3, packsOrMatches) },
                        colors = ButtonDefaults.buttonColors(containerColor = ArcadeAmber, contentColor = MaterialTheme.colorScheme.onPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("admin_log_tekken_button")
                    ) {
                        val coins = packsOrMatches * settings.arcadeCoinsPerPack
                        val inr = packsOrMatches * settings.arcadePackPrice
                        Text("Log Tekken 3: $coins Coins (₹$inr)", fontWeight = FontWeight.Bold)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onQuickLogActivity(playerName, ActivityType.CARROM, packsOrMatches) },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = MaterialTheme.colorScheme.onPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("admin_log_carrom_button")
                        ) {
                            Text("Carrom ₹${packsOrMatches * settings.boardGamePrice}", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { onQuickLogActivity(playerName, ActivityType.LUDO, packsOrMatches) },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("admin_log_ludo_button")
                        ) {
                            Text("Ludo ₹${packsOrMatches * settings.boardGamePrice}", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (playerStats.isNotEmpty()) {
            item {
                Text(
                    text = "PLAYER GAME COUNTS (CARROM • ARCADE • LUDO)",
                    style = MaterialTheme.typography.titleLarge,
                    color = CyberLime
                )
            }
            items(playerStats, key = { "admin_player_${it.displayName.lowercase()}" }) { stats ->
                PlayerStatsCard(
                    stats = stats,
                    onQuickAddCarrom = { onQuickLogActivity(stats.displayName, ActivityType.CARROM, 1) },
                    onQuickAddArcade = { onQuickLogActivity(stats.displayName, ActivityType.ARCADE_TEKKEN3, 1) },
                    onSettleTab = { onSettlePlayerTab(stats.displayName) },
                    settleLabel = "Mark Paid ₹${stats.pendingAmountInr}"
                )
            }
        }

        item {
            Text(
                text = "RECENT COUNTER LOGS (${activityLogs.size})",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(activityLogs.take(15), key = { it.id }) { log ->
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
                        Text(log.customerName, style = MaterialTheme.typography.titleMedium)
                        Text(log.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("₹${log.amountInr}", fontFamily = JetBrainsMonoFamily, color = CyberLime, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun AdminRevenueTab(
    bookings: List<Booking>,
    activityLogs: List<ActivityLog>,
    nowEpochMs: Long
) {
    val oneDayAgo = nowEpochMs - 24L * 3600_000L
    val sevenDaysAgo = nowEpochMs - 7L * 24L * 3600_000L

    val validBookings = bookings.filter { it.paymentStatusEnum != PaymentStatus.REJECTED }
    val validLogs = activityLogs

    fun bookingSumSince(category: StationCategory, sinceMs: Long): Long =
        validBookings
            .filter { it.categoryEnum == category && it.createdAtMs >= sinceMs }
            .sumOf { it.amountInr }

    fun logSumSince(filter: (ActivityType) -> Boolean, sinceMs: Long): Long =
        validLogs
            .filter { filter(it.typeEnum) && it.createdAtMs >= sinceMs }
            .sumOf { it.amountInr }

    val breakdown = listOf(
        CategoryRevenue("PlayStation 5", bookingSumSince(StationCategory.PS5, oneDayAgo), bookingSumSince(StationCategory.PS5, sevenDaysAgo)),
        CategoryRevenue("Gaming PC", bookingSumSince(StationCategory.PC, oneDayAgo), bookingSumSince(StationCategory.PC, sevenDaysAgo)),
        CategoryRevenue("G29 Racing Sim", bookingSumSince(StationCategory.SIM, oneDayAgo), bookingSumSince(StationCategory.SIM, sevenDaysAgo)),
        CategoryRevenue("Meta Quest 3 VR", bookingSumSince(StationCategory.VR, oneDayAgo), bookingSumSince(StationCategory.VR, sevenDaysAgo)),
        CategoryRevenue("Tekken 3 Arcade", logSumSince({ it == ActivityType.ARCADE_TEKKEN3 }, oneDayAgo), logSumSince({ it == ActivityType.ARCADE_TEKKEN3 }, sevenDaysAgo)),
        CategoryRevenue("Carrom & Ludo", logSumSince({ it != ActivityType.ARCADE_TEKKEN3 }, oneDayAgo), logSumSince({ it != ActivityType.ARCADE_TEKKEN3 }, sevenDaysAgo))
    )

    val totalDaily = breakdown.sumOf { it.dailyInr }
    val totalWeekly = breakdown.sumOf { it.weeklyInr }
    val maxWeekly = breakdown.maxOfOrNull { it.weeklyInr }.coerceAtLeast(1L)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RevenueSummaryTile(
                    title = "TODAY (24H)",
                    amountInr = totalDaily,
                    accent = CyberLime,
                    modifier = Modifier.weight(1f)
                )
                RevenueSummaryTile(
                    title = "7-DAY TOTAL",
                    amountInr = totalWeekly,
                    accent = NeonCyan,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Text(
                text = "CATEGORY BREAKDOWN",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        items(breakdown) { row ->
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(row.label, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Today ₹${row.dailyInr} • Week ₹${row.weeklyInr}",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMonoFamily,
                            color = CyberLime
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (row.weeklyInr.toFloat() / maxWeekly.toFloat()).coerceIn(0f, 1f) },
                        color = NeonCyan,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }
        }
    }
}

private fun Long?.coerceAtLeast(min: Long): Long = if (this == null || this < min) min else this

@Composable
private fun RevenueSummaryTile(
    title: String,
    amountInr: Long,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = accent)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "₹$amountInr",
                style = MaterialTheme.typography.displayLarge,
                fontFamily = JetBrainsMonoFamily,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun AdminSettingsTab(
    settings: CafeSettings,
    isBusy: Boolean,
    onSaveSettings: (CafeSettings) -> Unit
) {
    val context = LocalContext.current

    var upiId by remember(settings.upiId) { mutableStateOf(settings.upiId) }
    var payeeName by remember(settings.payeeName) { mutableStateOf(settings.payeeName) }
    var mapsUrl by remember(settings.googleMapsReviewUrl) { mutableStateOf(settings.googleMapsReviewUrl) }
    var ps5Rate by remember(settings.ps5HourlyRate) { mutableStateOf(settings.ps5HourlyRate.toString()) }
    var pcRate by remember(settings.pcHourlyRate) { mutableStateOf(settings.pcHourlyRate.toString()) }
    var simRate by remember(settings.simHourlyRate) { mutableStateOf(settings.simHourlyRate.toString()) }
    var vrRate by remember(settings.vrHourlyRate) { mutableStateOf(settings.vrHourlyRate.toString()) }
    var arcadePrice by remember(settings.arcadePackPrice) { mutableStateOf(settings.arcadePackPrice.toString()) }
    var boardPrice by remember(settings.boardGamePrice) { mutableStateOf(settings.boardGamePrice.toString()) }
    var customQrBase64 by remember(settings.customQrBase64) { mutableStateOf(settings.customQrBase64 ?: "") }

    val qrPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = QrCodeUtils.encodeImageUriToBase64(context, uri)
            if (encoded != null) {
                customQrBase64 = encoded
            }
        }
    }

    val decodedQr = remember(customQrBase64) {
        QrCodeUtils.decodeBase64ToImageBitmap(customQrBase64)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("UPI & CUSTOM QR SETTINGS", style = MaterialTheme.typography.titleLarge, color = NeonCyan)
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = upiId,
                        onValueChange = { if (it.length <= 80) upiId = it },
                        label = { Text("Merchant UPI ID (GPay / Paytm)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_upi_id_input")
                    )
                    OutlinedTextField(
                        value = payeeName,
                        onValueChange = { if (it.length <= 60) payeeName = it },
                        label = { Text("Payee Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                qrPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("upload_qr_button")
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (decodedQr != null) "Replace QR" else "Upload GPay/Paytm QR")
                        }
                        if (decodedQr != null) {
                            OutlinedButton(
                                onClick = { customQrBase64 = "" },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Clear QR")
                            }
                        }
                    }

                    if (decodedQr != null) {
                        Box(
                            modifier = Modifier
                                .size(130.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White)
                                .padding(8.dp)
                                .align(Alignment.CenterHorizontally)
                        ) {
                            Image(
                                bitmap = decodedQr,
                                contentDescription = "Uploaded Merchant QR",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                        }
                    }
                }
            }
        }

        item {
            Text("GOOGLE MAPS REVIEW LINK", style = MaterialTheme.typography.titleLarge, color = ArcadeAmber)
        }

        item {
            OutlinedTextField(
                value = mapsUrl,
                onValueChange = { if (it.length <= 300) mapsUrl = it },
                label = { Text("Google Maps Review URL") },
                placeholder = { Text("https://g.page/r/.../review") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("settings_maps_url_input")
            )
        }

        item {
            Text("HOURLY RATES & GAME PRICING (₹)", style = MaterialTheme.typography.titleLarge, color = CyberLime)
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        RateField("PS5 / hr", ps5Rate, { ps5Rate = it }, Modifier.weight(1f))
                        RateField("PC / hr", pcRate, { pcRate = it }, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        RateField("G29 Sim / hr", simRate, { simRate = it }, Modifier.weight(1f))
                        RateField("Quest 3 VR / hr", vrRate, { vrRate = it }, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        RateField("Tekken 4-Coin", arcadePrice, { arcadePrice = it }, Modifier.weight(1f))
                        RateField("Board Match", boardPrice, { boardPrice = it }, Modifier.weight(1f))
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Button(
                        onClick = {
                            onSaveSettings(
                                settings.copy(
                                    upiId = upiId.trim().ifBlank { "battlezone9t@okaxis" },
                                    payeeName = payeeName.trim().ifBlank { "Battlezone9t Gaming Cafe" },
                                    googleMapsReviewUrl = mapsUrl.trim().ifBlank { "https://www.google.com/maps/search/?api=1&query=Battlezone9t+Gaming+Cafe" },
                                    customQrBase64 = customQrBase64,
                                    ps5HourlyRate = ps5Rate.toLongOrNull() ?: settings.ps5HourlyRate,
                                    pcHourlyRate = pcRate.toLongOrNull() ?: settings.pcHourlyRate,
                                    simHourlyRate = simRate.toLongOrNull() ?: settings.simHourlyRate,
                                    vrHourlyRate = vrRate.toLongOrNull() ?: settings.vrHourlyRate,
                                    arcadePackPrice = arcadePrice.toLongOrNull() ?: settings.arcadePackPrice,
                                    boardGamePrice = boardPrice.toLongOrNull() ?: settings.boardGamePrice
                                )
                            )
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = CyberLime, contentColor = MaterialTheme.colorScheme.onTertiary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("save_admin_settings_button")
                    ) {
                        Text("Save All Settings & Sync Prices", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun RateField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.all { ch -> ch.isDigit() } && it.length <= 5) onChange(it) },
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = modifier
    )
}
