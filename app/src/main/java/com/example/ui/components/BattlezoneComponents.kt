package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Booking
import com.example.data.model.CafeSettings
import com.example.data.model.PaymentMethod
import com.example.data.model.Station
import com.example.data.model.StationStatus
import com.example.ui.CheckoutDraft
import com.example.ui.theme.ArcadeAmber
import com.example.ui.theme.CyberLime
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.util.ExternalIntentUtils
import com.example.util.QrCodeUtils
import java.util.Locale

fun formatCountdown(endEpochMs: Long, nowEpochMs: Long): String {
    val diffMs = (endEpochMs - nowEpochMs).coerceAtLeast(0L)
    if (diffMs == 0L) return "00:00"
    val totalSec = diffMs / 1000L
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hours > 0) {
        String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

@Composable
fun StatusPill(
    status: StationStatus,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (status) {
        StationStatus.AVAILABLE -> CyberLime.copy(alpha = 0.16f) to CyberLime
        StationStatus.OCCUPIED -> NeonMagenta.copy(alpha = 0.18f) to NeonMagenta
        StationStatus.MAINTENANCE -> ArcadeAmber.copy(alpha = 0.18f) to ArcadeAmber
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = status.label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SlotBookingDialog(
    station: Station,
    onDismiss: () -> Unit,
    onProceedToCheckout: (slotLabel: String, durationMinutes: Long) -> Unit
) {
    val durationOptions = listOf(30L to "30 min", 60L to "1 hr", 120L to "2 hrs", 180L to "3 hrs")
    val slotOptions = listOf("Walk-in Now", "Next Slot (+15m)", "Evening 6:00 PM", "Night 9:00 PM")
    var selectedDuration by remember { mutableLongStateOf(60L) }
    var selectedSlot by remember { mutableStateOf(slotOptions.first()) }
    val estimatedTotal = ((station.hourlyRate * selectedDuration) / 60L).coerceAtLeast(1L)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column {
                Text(
                    text = "Reserve ${station.name}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = station.specs,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Select Time Slot",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    slotOptions.forEach { slot ->
                        FilterChip(
                            selected = selectedSlot == slot,
                            onClick = { selectedSlot = slot },
                            label = { Text(slot, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                                selectedLabelColor = NeonCyan
                            )
                        )
                    }
                }

                Text(
                    text = "Duration (₹${station.hourlyRate}/hr)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    durationOptions.forEach { (mins, label) ->
                        FilterChip(
                            selected = selectedDuration == mins,
                            onClick = { selectedDuration = mins },
                            label = { Text(label, fontFamily = JetBrainsMonoFamily) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonMagenta.copy(alpha = 0.22f),
                                selectedLabelColor = NeonMagenta
                            )
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Total Payable", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "$selectedSlot • $selectedDuration min",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "₹$estimatedTotal",
                            style = MaterialTheme.typography.headlineMedium,
                            fontFamily = JetBrainsMonoFamily,
                            color = CyberLime,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onProceedToCheckout(selectedSlot, selectedDuration) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("proceed_checkout_button")
            ) {
                Text("Pay via UPI • ₹$estimatedTotal")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpiCheckoutSheet(
    draft: CheckoutDraft,
    settings: CafeSettings,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirmPayment: (method: PaymentMethod, utr: String, customerName: String, customerPhone: String) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedMethod by remember { mutableStateOf(PaymentMethod.GPAY) }
    var customerName by remember(draft) { mutableStateOf(draft.initialCustomerName) }
    var customerPhone by remember { mutableStateOf("") }
    var utrReference by remember { mutableStateOf("") }
    var intentFeedback by remember { mutableStateOf<String?>(null) }

    val upiUri = remember(settings.upiId, settings.payeeName, draft.amountInr, draft.title) {
        QrCodeUtils.buildUpiDeepLink(
            upiId = settings.upiId,
            payeeName = settings.payeeName,
            amountInr = draft.amountInr,
            note = draft.title
        )
    }

    val customQrBitmap = remember(settings.customQrBase64) {
        QrCodeUtils.decodeBase64ToImageBitmap(settings.customQrBase64)
    }
    val generatedQrBitmap = remember(upiUri) {
        QrCodeUtils.generateUpiQrBitmap(upiUri)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "UPI CHECKOUT",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonCyan
                    )
                    Text(
                        text = draft.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = draft.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close checkout")
                }
            }

            // Amount banner
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Payable to ${settings.payeeName}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "UPI: ${settings.upiId}",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan
                        )
                    }
                    Text(
                        text = "₹${draft.amountInr}",
                        style = MaterialTheme.typography.displayLarge,
                        fontFamily = JetBrainsMonoFamily,
                        color = CyberLime
                    )
                }
            }

            // Payment channel selector (GPay / Paytm / UPI QR)
            Text("Choose Payment App", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(PaymentMethod.GPAY, PaymentMethod.PAYTM, PaymentMethod.UPI_QR).forEach { method ->
                    val selected = selectedMethod == method
                    Surface(
                        color = if (selected) NeonCyan.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) NeonCyan else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedMethod = method }
                            .testTag("payment_method_${method.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = if (method == PaymentMethod.UPI_QR) Icons.Default.QrCode2 else Icons.Default.AccountBalanceWallet,
                                contentDescription = method.label,
                                tint = if (selected) NeonCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = method.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) NeonCyan else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Direct UPI Deep Link CTA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        val pkg = when (selectedMethod) {
                            PaymentMethod.GPAY -> ExternalIntentUtils.GPAY_PACKAGE
                            PaymentMethod.PAYTM -> ExternalIntentUtils.PAYTM_PACKAGE
                            else -> null
                        }
                        val launched = ExternalIntentUtils.launchUpiPayment(context, upiUri, pkg)
                        intentFeedback = if (!launched) {
                            "No UPI app found on this device. Scan QR below or enter UTR to submit."
                        } else null
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("upi_deep_link_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = MaterialTheme.colorScheme.onPrimary)
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pay via ${selectedMethod.label} App")
                }
            }

            if (intentFeedback != null) {
                Text(
                    text = intentFeedback!!,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ArcadeAmber
                )
            }

            // QR Code display (Custom uploaded QR OR Dynamic generated UPI QR)
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (customQrBitmap != null) "Merchant GPay / Paytm QR" else "Instant UPI QR (Scan with GPay / Paytm)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val qrToRender = customQrBitmap ?: generatedQrBitmap
                    if (qrToRender != null) {
                        Box(
                            modifier = Modifier
                                .size(190.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White)
                                .padding(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = qrToRender,
                                contentDescription = "UPI Payment QR Code",
                                modifier = Modifier.size(170.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                    }
                    Text(
                        text = upiUri,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Optional Player Details & UTR Input
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = customerName,
                    onValueChange = { if (it.length <= 40) customerName = it },
                    label = { Text("Player Name (Opt.)") },
                    placeholder = { Text("Walk-in Gamer") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("checkout_name_input")
                )
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { input -> customerPhone = input.filter { it.isDigit() || it == '+' }.take(15) },
                    label = { Text("Phone (Opt.)") },
                    placeholder = { Text("9876543210") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("checkout_phone_input")
                )
            }

            OutlinedTextField(
                value = utrReference,
                onValueChange = { if (it.length <= 40) utrReference = it },
                label = { Text("UTR / UPI Reference Number (Optional for Cash)") },
                placeholder = { Text("e.g., 434218990123") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("utr_input")
            )

            Button(
                onClick = {
                    onConfirmPayment(
                        selectedMethod,
                        utrReference.trim().ifBlank { "AWAITING_UTR" },
                        customerName.trim().ifBlank { "Walk-in Gamer" },
                        customerPhone.trim()
                    )
                },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_booking_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyberLime,
                    contentColor = MaterialTheme.colorScheme.onTertiary
                )
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Confirm Payment & Start Session", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun GoogleMapsReviewDialog(
    booking: Booking,
    reviewUrl: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        icon = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(5) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = ArcadeAmber,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        },
        title = {
            Text(
                text = "GG! Enjoyed ${booking.stationName}?",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Text(
                text = "Your session at Battlezone9t is complete! Drop a quick 5-star review on Google Maps to help fellow gamers find our arena.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    ExternalIntentUtils.launchGoogleMapsReview(context, reviewUrl)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = ArcadeAmber, contentColor = MaterialTheme.colorScheme.onPrimary),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("modal_rate_google_maps_button")
            ) {
                Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Rate Us on Google Maps", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Maybe Later")
            }
        }
    )
}
