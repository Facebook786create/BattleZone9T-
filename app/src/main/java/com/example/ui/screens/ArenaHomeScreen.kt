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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.CafeSettings
import com.example.data.model.PaymentStatus
import com.example.data.model.Station
import com.example.data.model.StationCategory
import com.example.data.model.StationStatus
import com.example.ui.UiState
import com.example.ui.components.SlotBookingDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCountdown
import com.example.ui.theme.ArcadeAmber
import com.example.ui.theme.CyberLime
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.util.ExternalIntentUtils

@Composable
fun ArenaHomeScreen(
    stationsState: UiState<List<Station>>,
    bookingsState: UiState<List<Booking>>,
    settings: CafeSettings,
    nowEpochMs: Long,
    userDisplayName: String,
    onBookSlot: (Station, String, Long) -> Unit,
    onCompleteBooking: (Booking) -> Unit
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf<StationCategory?>(null) }
    var stationForDialog by remember { mutableStateOf<Station?>(null) }

    val stations = (stationsState as? UiState.Success)?.data ?: emptyList()
    val bookings = (bookingsState as? UiState.Success)?.data ?: emptyList()
    val activeBookings = bookings.filter { it.bookingStatusEnum == BookingStatus.ACTIVE }
    val filteredStations = if (selectedCategory == null) stations else stations.filter { it.categoryEnum == selectedCategory }
    val availableCount = stations.count { it.statusEnum == StationStatus.AVAILABLE }

    if (stationForDialog != null) {
        SlotBookingDialog(
            station = stationForDialog!!,
            onDismiss = { stationForDialog = null },
            onProceedToCheckout = { slotLabel, duration ->
                val target = stationForDialog!!
                stationForDialog = null
                onBookSlot(target, slotLabel, duration)
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Banner + Rate Us on Google Maps CTA
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, NeonCyan.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_cafe_hero),
                    contentDescription = "Battlezone9t Arena Floor",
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
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.45f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Welcome, $userDisplayName",
                                style = MaterialTheme.typography.labelLarge,
                                color = NeonCyan
                            )
                            Text(
                                text = "LIVE ARENA FLOOR",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Surface(
                            color = CyberLime.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, CyberLime.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "$availableCount/${stations.size} FREE",
                                style = MaterialTheme.typography.labelMedium,
                                color = CyberLime,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Button(
                        onClick = { ExternalIntentUtils.launchGoogleMapsReview(context, settings.googleMapsReviewUrl) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ArcadeAmber,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_rate_google_maps_button")
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Rate Us on Google Maps", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Active user sessions banner
        if (activeBookings.isNotEmpty()) {
            item {
                Text(
                    text = "YOUR ACTIVE SESSIONS",
                    style = MaterialTheme.typography.titleLarge,
                    color = NeonMagenta
                )
            }
            items(activeBookings, key = { "active_${it.id}" }) { booking ->
                ActiveBookingCard(
                    booking = booking,
                    nowEpochMs = nowEpochMs,
                    onComplete = { onCompleteBooking(booking) }
                )
            }
        }

        // Category filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "BOOK A GAMING STATION",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("All (${stations.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                                selectedLabelColor = NeonCyan
                            )
                        )
                    }
                    items(StationCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text(cat.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                                selectedLabelColor = NeonCyan
                            )
                        )
                    }
                }
            }
        }

        // Stations loading / error / list
        when (stationsState) {
            is UiState.Loading -> {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = NeonCyan)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stationsState.message,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            is UiState.Success -> {
                items(filteredStations, key = { it.id }) { station ->
                    StationCard(
                        station = station,
                        nowEpochMs = nowEpochMs,
                        onBookClick = { stationForDialog = station }
                    )
                }
            }
        }

        // Recent completed bookings
        val pastBookings = bookings.filter { it.bookingStatusEnum != BookingStatus.ACTIVE }.take(5)
        if (pastBookings.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "RECENT BOOKINGS",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(pastBookings, key = { "past_${it.id}" }) { booking ->
                PastBookingRow(booking)
            }
        }
    }
}

@Composable
private fun StationCard(
    station: Station,
    nowEpochMs: Long,
    onBookClick: () -> Unit
) {
    val icon: ImageVector = when (station.categoryEnum) {
        StationCategory.PS5 -> Icons.Default.Gamepad
        StationCategory.PC -> Icons.Default.Computer
        StationCategory.SIM -> Icons.Default.DirectionsCar
        StationCategory.VR -> Icons.Default.ViewInAr
    }
    val status = station.statusEnum
    val borderColor = when (status) {
        StationStatus.AVAILABLE -> NeonCyan.copy(alpha = 0.35f)
        StationStatus.OCCUPIED -> NeonMagenta.copy(alpha = 0.45f)
        StationStatus.MAINTENANCE -> ArcadeAmber.copy(alpha = 0.45f)
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("station_card_${station.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = station.categoryEnum.displayName,
                                tint = NeonCyan,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = station.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "₹${station.hourlyRate}/hr",
                                style = MaterialTheme.typography.labelMedium,
                                color = CyberLime
                            )
                        }
                        Text(
                            text = station.specs,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                StatusPill(status = status)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (status == StationStatus.OCCUPIED && station.sessionEndEpochMs > 0L) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Schedule,
                            contentDescription = null,
                            tint = NeonMagenta,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Ends in ${formatCountdown(station.sessionEndEpochMs, nowEpochMs)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonMagenta,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else if (status == StationStatus.MAINTENANCE) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Build, contentDescription = null, tint = ArcadeAmber, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Under servicing", style = MaterialTheme.typography.bodyMedium, color = ArcadeAmber)
                    }
                } else {
                    Text("Ready for instant play", style = MaterialTheme.typography.bodyMedium, color = CyberLime)
                }

                Button(
                    onClick = onBookClick,
                    enabled = status == StationStatus.AVAILABLE,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonCyan,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("book_station_${station.id}")
                ) {
                    Text(
                        text = if (status == StationStatus.AVAILABLE) "Book Slot" else status.label,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveBookingCard(
    booking: Booking,
    nowEpochMs: Long,
    onComplete: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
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
                Column {
                    Text(
                        text = "${booking.stationName} • ${booking.slotLabel}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "₹${booking.amountInr} • ${booking.paymentMethodEnum.label} • ${booking.paymentStatusEnum.label}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = formatCountdown(booking.sessionEndEpochMs, nowEpochMs),
                    style = MaterialTheme.typography.headlineMedium,
                    fontFamily = JetBrainsMonoFamily,
                    color = NeonCyan
                )
            }
            OutlinedButton(
                onClick = onComplete,
                border = BorderStroke(1.dp, CyberLime),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberLime),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("complete_booking_${booking.id}")
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Complete Session & Release Station", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PastBookingRow(booking: Booking) {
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
                    text = "${booking.stationName} (${booking.durationMinutes} min)",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "${booking.slotLabel} • UTR: ${booking.utrReference}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "₹${booking.amountInr}",
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = JetBrainsMonoFamily,
                    color = CyberLime
                )
                val badgeColor = when (booking.paymentStatusEnum) {
                    PaymentStatus.APPROVED -> CyberLime
                    PaymentStatus.PENDING_VERIFICATION -> ArcadeAmber
                    PaymentStatus.REJECTED -> MaterialTheme.colorScheme.error
                }
                Text(
                    text = booking.paymentStatusEnum.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeColor
                )
            }
        }
    }
}
