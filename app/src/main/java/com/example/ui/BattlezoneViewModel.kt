package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BattlezoneRepository
import com.example.data.model.ActivityLog
import com.example.data.model.ActivityType
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.CafeSettings
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.Station
import com.example.data.model.StationCategory
import com.example.data.model.StationStatus
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class CheckoutDraft(
    val title: String,
    val subtitle: String,
    val amountInr: Long,
    val station: Station? = null,
    val slotLabel: String = "",
    val durationMinutes: Long = 60L,
    val activityType: ActivityType? = null,
    val coinsCount: Long = 0L,
    val matchesCount: Long = 0L
)

data class CategoryRevenue(
    val label: String,
    val dailyInr: Long,
    val weeklyInr: Long
)

class BattlezoneViewModel(
    private val repository: BattlezoneRepository,
    val currentUserId: String,
    val userDisplayName: String,
    val userEmail: String,
    val isOwnerAdmin: Boolean
) : ViewModel() {

    private val _isAdminMode = MutableStateFlow(false)
    val isAdminMode: StateFlow<Boolean> = _isAdminMode.asStateFlow()

    private val _checkoutDraft = MutableStateFlow<CheckoutDraft?>(null)
    val checkoutDraft: StateFlow<CheckoutDraft?> = _checkoutDraft.asStateFlow()

    private val _reviewPromptBooking = MutableStateFlow<Booking?>(null)
    val reviewPromptBooking: StateFlow<Booking?> = _reviewPromptBooking.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    val currentTimeMs: StateFlow<Long> = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1000L)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = System.currentTimeMillis()
    )

    val stationsState: StateFlow<UiState<List<Station>>> = repository.observeStations()
        .toUiState("stations")

    val settingsState: StateFlow<UiState<CafeSettings>> = repository.observeCafeSettings()
        .toUiState("settings")

    val myBookingsState: StateFlow<UiState<List<Booking>>> = repository.observeUserBookings(currentUserId)
        .toUiState("myBookings")

    val myActivityLogsState: StateFlow<UiState<List<ActivityLog>>> = repository.observeUserActivityLogs(currentUserId)
        .toUiState("myActivityLogs")

    val allBookingsState: StateFlow<UiState<List<Booking>>> =
        if (isOwnerAdmin) {
            repository.observeAllBookings().toUiState("allBookings")
        } else {
            myBookingsState
        }

    val allActivityLogsState: StateFlow<UiState<List<ActivityLog>>> =
        if (isOwnerAdmin) {
            repository.observeAllActivityLogs().toUiState("allActivityLogs")
        } else {
            myActivityLogsState
        }

    fun bootstrapCafe(user: FirebaseUser) {
        viewModelScope.launch {
            repository.ensureInitialCafeData(user)
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Failed to sync cafe data"
                }
        }
    }

    fun setAdminMode(enabled: Boolean) {
        if (enabled && !isOwnerAdmin) {
            _snackbarMessage.value = "Owner Dashboard requires authorized Gmail ($OWNER_EMAIL)"
            return
        }
        _isAdminMode.value = enabled
    }

    fun openStationCheckout(station: Station, slotLabel: String, durationMinutes: Long) {
        val totalInr = ((station.hourlyRate * durationMinutes) / 60L).coerceAtLeast(1L)
        _checkoutDraft.value = CheckoutDraft(
            title = "Book ${station.name}",
            subtitle = "$slotLabel • ${durationMinutes} min",
            amountInr = totalInr,
            station = station,
            slotLabel = slotLabel,
            durationMinutes = durationMinutes
        )
    }

    fun openArcadeCheckout(packs: Int, settings: CafeSettings) {
        val safePacks = packs.coerceIn(1, 20)
        val coins = safePacks * settings.arcadeCoinsPerPack
        val amount = safePacks * settings.arcadePackPrice
        _checkoutDraft.value = CheckoutDraft(
            title = "Tekken 3 Arcade Coins",
            subtitle = "$coins Coins ($safePacks pack${if (safePacks > 1) "s" else ""})",
            amountInr = amount,
            activityType = ActivityType.ARCADE_TEKKEN3,
            coinsCount = coins,
            matchesCount = 0L
        )
    }

    fun openBoardGameCheckout(type: ActivityType, matches: Int, settings: CafeSettings) {
        val safeMatches = matches.coerceIn(1, 20)
        val amount = safeMatches * settings.boardGamePrice
        _checkoutDraft.value = CheckoutDraft(
            title = "${type.label} (Lose to Pay)",
            subtitle = "$safeMatches match${if (safeMatches > 1) "es" else ""} @ ₹${settings.boardGamePrice}/match",
            amountInr = amount,
            activityType = type,
            coinsCount = 0L,
            matchesCount = safeMatches.toLong()
        )
    }

    fun dismissCheckout() {
        _checkoutDraft.value = null
    }

    fun submitCheckout(paymentMethod: PaymentMethod, utrReference: String) {
        val draft = _checkoutDraft.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result: Result<Unit> = if (draft.station != null) {
                repository.createBookingWithStationReservation(
                    station = draft.station,
                    customerName = userDisplayName,
                    customerEmail = userEmail,
                    slotLabel = draft.slotLabel,
                    durationMinutes = draft.durationMinutes,
                    amountInr = draft.amountInr,
                    paymentMethod = paymentMethod,
                    utrReference = utrReference
                ).fold(onSuccess = { Result.success(Unit) }, onFailure = { Result.failure(it) })
            } else if (draft.activityType != null) {
                repository.logActivity(
                    customerName = userDisplayName,
                    type = draft.activityType,
                    description = "${draft.title} • ${draft.subtitle}",
                    coinsCount = draft.coinsCount,
                    matchesCount = draft.matchesCount,
                    amountInr = draft.amountInr,
                    utrReference = utrReference,
                    autoApproveAsAdmin = isOwnerAdmin
                )
            } else {
                Result.failure(IllegalStateException("Invalid checkout draft"))
            }
            _isBusy.value = false
            result.onSuccess {
                _checkoutDraft.value = null
                _snackbarMessage.value = if (draft.station != null) {
                    "${draft.station.name} booked! Live timer started."
                } else {
                    "Payment submitted & logged!"
                }
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Checkout failed"
            }
        }
    }

    fun completeBooking(booking: Booking) {
        val stations = (stationsState.value as? UiState.Success)?.data ?: emptyList()
        viewModelScope.launch {
            _isBusy.value = true
            repository.completeBookingAndReleaseStation(booking, stations)
                .onSuccess {
                    if (!booking.reviewPromptShown) {
                        _reviewPromptBooking.value = booking
                    }
                    _snackbarMessage.value = "${booking.stationName} session completed!"
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Could not complete session"
                }
            _isBusy.value = false
        }
    }

    fun dismissReviewPrompt(booking: Booking) {
        _reviewPromptBooking.value = null
        viewModelScope.launch {
            repository.markReviewPromptShown(booking.id)
        }
    }

    // --- ADMIN ACTIONS ---

    fun adminApproveBookingPayment(bookingId: String, status: PaymentStatus) {
        viewModelScope.launch {
            repository.adminUpdateBookingPayment(bookingId, status)
                .onSuccess { _snackbarMessage.value = "Booking marked ${status.label}" }
                .onFailure { err -> _snackbarMessage.value = err.localizedMessage ?: "Update failed" }
        }
    }

    fun adminApproveActivityPayment(logId: String, status: PaymentStatus) {
        viewModelScope.launch {
            repository.adminUpdateActivityPayment(logId, status)
                .onSuccess { _snackbarMessage.value = "Log marked ${status.label}" }
                .onFailure { err -> _snackbarMessage.value = err.localizedMessage ?: "Update failed" }
        }
    }

    fun adminSetStationStatus(station: Station, newStatus: StationStatus, walkInMinutes: Long = 60L) {
        viewModelScope.launch {
            repository.adminSetStationStatus(station, newStatus, walkInMinutes)
                .onSuccess { _snackbarMessage.value = "${station.name} set to ${newStatus.label}" }
                .onFailure { err -> _snackbarMessage.value = err.localizedMessage ?: "Failed to update station" }
        }
    }

    fun adminQuickLogActivity(
        playerName: String,
        type: ActivityType,
        packsOrMatches: Int,
        settings: CafeSettings
    ) {
        val count = packsOrMatches.coerceIn(1, 50)
        val coins = if (type == ActivityType.ARCADE_TEKKEN3) count * settings.arcadeCoinsPerPack else 0L
        val matches = if (type != ActivityType.ARCADE_TEKKEN3) count.toLong() else 0L
        val amount = if (type == ActivityType.ARCADE_TEKKEN3) count * settings.arcadePackPrice else count * settings.boardGamePrice
        val desc = when (type) {
            ActivityType.ARCADE_TEKKEN3 -> "Tekken 3 • $coins Coins ($count pack${if (count > 1) "s" else ""})"
            ActivityType.CARROM -> "Carrom Lose-to-Pay • $count match${if (count > 1) "es" else ""}"
            ActivityType.LUDO -> "Ludo Lose-to-Pay • $count match${if (count > 1) "es" else ""}"
        }
        viewModelScope.launch {
            repository.logActivity(
                customerName = playerName.ifBlank { "Walk-in Gamer" },
                type = type,
                description = desc,
                coinsCount = coins,
                matchesCount = matches,
                amountInr = amount,
                utrReference = "COUNTER",
                autoApproveAsAdmin = true
            ).onSuccess {
                _snackbarMessage.value = "Logged ₹$amount ($desc)"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Log failed"
            }
        }
    }

    fun adminSaveSettings(updated: CafeSettings) {
        val stations = (stationsState.value as? UiState.Success)?.data ?: emptyList()
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminUpdateCafeSettings(updated, stations)
                .onSuccess { _snackbarMessage.value = "Cafe settings & rates saved" }
                .onFailure { err -> _snackbarMessage.value = err.localizedMessage ?: "Save failed" }
            _isBusy.value = false
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    private fun <T> Flow<T>.toUiState(tagName: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $tagName", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load $tagName"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    companion object {
        private const val TAG = "BattlezoneVM"
        const val OWNER_EMAIL = "xaiddar340@gmail.com"
    }
}
