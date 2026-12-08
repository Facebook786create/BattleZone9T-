package com.example.ui

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BattlezoneRepository
import com.example.data.backup.LocalBackupMeta
import com.example.data.backup.PhoneBackupStorage
import com.example.data.model.ActivityLog
import com.example.data.model.ActivityType
import com.example.data.model.Booking
import com.example.data.model.CafeSettings
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.Station
import com.example.data.model.StationStatus
import com.example.ui.screens.AdminSubTab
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
    val matchesCount: Long = 0L,
    val initialCustomerName: String = "",
    val settlePlayerName: String? = null
)

data class CategoryRevenue(
    val label: String,
    val dailyInr: Long,
    val weeklyInr: Long
)

class BattlezoneViewModel(
    private val repository: BattlezoneRepository,
    private val phoneBackupStorage: PhoneBackupStorage
) : ViewModel() {

    private val _isAdminMode = MutableStateFlow(false)
    val isAdminMode: StateFlow<Boolean> = _isAdminMode.asStateFlow()

    private val _selectedAdminTab = MutableStateFlow(AdminSubTab.BOOKINGS)
    val selectedAdminTab: StateFlow<AdminSubTab> = _selectedAdminTab.asStateFlow()

    private val _checkoutDraft = MutableStateFlow<CheckoutDraft?>(null)
    val checkoutDraft: StateFlow<CheckoutDraft?> = _checkoutDraft.asStateFlow()

    private val _reviewPromptBooking = MutableStateFlow<Booking?>(null)
    val reviewPromptBooking: StateFlow<Booking?> = _reviewPromptBooking.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _localBackupMeta = MutableStateFlow(LocalBackupMeta())
    val localBackupMeta: StateFlow<LocalBackupMeta> = _localBackupMeta.asStateFlow()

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

    val bookingsState: StateFlow<UiState<List<Booking>>> = repository.observeBookings()
        .toUiState("bookings")

    val activityLogsState: StateFlow<UiState<List<ActivityLog>>> = repository.observeActivityLogs()
        .toUiState("activityLogs")

    init {
        viewModelScope.launch {
            repository.ensureInitialCafeData()
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Failed to initialize cafe data"
                }
            refreshLocalBackupMeta()
        }
    }

    private suspend fun refreshLocalBackupMeta() {
        _localBackupMeta.value = phoneBackupStorage.readInternalSnapshotMeta()
    }

    fun setAdminMode(enabled: Boolean) {
        _isAdminMode.value = enabled
    }

    fun setSelectedAdminTab(tab: AdminSubTab) {
        _selectedAdminTab.value = tab
    }

    fun openBackupPanel() {
        _selectedAdminTab.value = AdminSubTab.BACKUP
        _isAdminMode.value = true
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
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

    fun openArcadeCheckout(packs: Int, settings: CafeSettings, playerName: String = "") {
        val safePacks = packs.coerceIn(1, 20)
        val coins = safePacks * settings.arcadeCoinsPerPack
        val amount = safePacks * settings.arcadePackPrice
        _checkoutDraft.value = CheckoutDraft(
            title = "Tekken 3 Arcade Coins",
            subtitle = "$coins Coins ($safePacks pack${if (safePacks > 1) "s" else ""})",
            amountInr = amount,
            activityType = ActivityType.ARCADE_TEKKEN3,
            coinsCount = coins,
            matchesCount = 0L,
            initialCustomerName = playerName.trim()
        )
    }

    fun openBoardGameCheckout(
        type: ActivityType,
        matches: Int,
        settings: CafeSettings,
        playerName: String = ""
    ) {
        val safeMatches = matches.coerceIn(1, 20)
        val amount = safeMatches * settings.boardGamePrice
        _checkoutDraft.value = CheckoutDraft(
            title = "${type.label} (Lose to Pay)",
            subtitle = "$safeMatches match${if (safeMatches > 1) "es" else ""} @ ₹${settings.boardGamePrice}/match",
            amountInr = amount,
            activityType = type,
            coinsCount = 0L,
            matchesCount = safeMatches.toLong(),
            initialCustomerName = playerName.trim()
        )
    }

    fun openSettlePlayerTabCheckout(playerName: String, pendingAmountInr: Long) {
        val cleanName = playerName.trim().ifBlank { "Walk-in Gamer" }
        _checkoutDraft.value = CheckoutDraft(
            title = "Settle $cleanName's Tab",
            subtitle = "Clear unpaid Carrom, Ludo & Arcade balance",
            amountInr = pendingAmountInr.coerceAtLeast(1L),
            initialCustomerName = cleanName,
            settlePlayerName = cleanName
        )
    }

    fun logPlayerActivityToTab(
        playerName: String,
        type: ActivityType,
        packsOrMatches: Int,
        settings: CafeSettings
    ) {
        val cleanName = playerName.trim().ifBlank { "Walk-in Gamer" }
        val count = packsOrMatches.coerceIn(1, 20)
        val coins = if (type == ActivityType.ARCADE_TEKKEN3) count * settings.arcadeCoinsPerPack else 0L
        val matches = if (type != ActivityType.ARCADE_TEKKEN3) count.toLong() else 0L
        val amount = if (type == ActivityType.ARCADE_TEKKEN3) {
            count * settings.arcadePackPrice
        } else {
            count * settings.boardGamePrice
        }
        val desc = when (type) {
            ActivityType.ARCADE_TEKKEN3 -> "Tekken 3 • $coins Coins ($count pack${if (count > 1) "s" else ""})"
            ActivityType.CARROM -> "Carrom Lose-to-Pay • $count game${if (count > 1) "s" else ""}"
            ActivityType.LUDO -> "Ludo Lose-to-Pay • $count match${if (count > 1) "es" else ""}"
        }
        viewModelScope.launch {
            repository.logActivity(
                customerName = cleanName,
                type = type,
                description = desc,
                coinsCount = coins,
                matchesCount = matches,
                amountInr = amount,
                utrReference = "PLAYER_TAB",
                autoApproveAsAdmin = false
            ).onSuccess {
                _snackbarMessage.value = "Added $desc to $cleanName"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to add to $cleanName's tab"
            }
        }
    }

    fun dismissCheckout() {
        _checkoutDraft.value = null
    }

    fun submitCheckout(
        paymentMethod: PaymentMethod,
        utrReference: String,
        customerName: String,
        customerPhone: String
    ) {
        val draft = _checkoutDraft.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result: Result<Unit> = if (draft.settlePlayerName != null) {
                repository.settlePlayerPendingLogs(
                    customerName = draft.settlePlayerName,
                    utrReference = utrReference
                )
            } else if (draft.station != null) {
                repository.createBookingWithStationReservation(
                    station = draft.station,
                    customerName = customerName,
                    customerPhone = customerPhone,
                    slotLabel = draft.slotLabel,
                    durationMinutes = draft.durationMinutes,
                    amountInr = draft.amountInr,
                    paymentMethod = paymentMethod,
                    utrReference = utrReference
                ).fold(onSuccess = { Result.success(Unit) }, onFailure = { Result.failure(it) })
            } else if (draft.activityType != null) {
                repository.logActivity(
                    customerName = customerName,
                    type = draft.activityType,
                    description = "${draft.title} • ${draft.subtitle}",
                    coinsCount = draft.coinsCount,
                    matchesCount = draft.matchesCount,
                    amountInr = draft.amountInr,
                    utrReference = utrReference,
                    autoApproveAsAdmin = _isAdminMode.value
                )
            } else {
                Result.failure(IllegalStateException("Invalid checkout draft"))
            }
            _isBusy.value = false
            result.onSuccess {
                _checkoutDraft.value = null
                _snackbarMessage.value = when {
                    draft.settlePlayerName != null -> "${draft.settlePlayerName}'s tab settled!"
                    draft.station != null -> "${draft.station.name} booked! Live timer started."
                    else -> "Added to ${customerName.ifBlank { "Walk-in Gamer" }} & logged!"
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

    // --- BACKUP & RESTORE (PHONE STORAGE + SERVER CLOUD) ---

    fun savePhoneSnapshot() {
        viewModelScope.launch {
            _isBusy.value = true
            repository.exportBackupSnapshot()
                .fold(
                    onSuccess = { snapshot -> phoneBackupStorage.saveInternalSnapshot(snapshot) },
                    onFailure = { Result.failure(it) }
                )
                .onSuccess { meta ->
                    _localBackupMeta.value = meta
                    _snackbarMessage.value = "Phone snapshot saved (${meta.bookingsCount} bookings, ${meta.logsCount} logs)"
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Phone snapshot failed"
                }
            _isBusy.value = false
        }
    }

    fun restorePhoneSnapshot() {
        viewModelScope.launch {
            _isBusy.value = true
            phoneBackupStorage.readInternalSnapshotJson()
                .fold(
                    onSuccess = { json -> repository.restoreFromBackupJson(json) },
                    onFailure = { Result.failure(it) }
                )
                .onSuccess { snap ->
                    _snackbarMessage.value = "Restored phone snapshot (${snap.bookings.size} bookings, ${snap.activityLogs.size} logs)"
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Could not restore phone snapshot"
                }
            _isBusy.value = false
        }
    }

    fun exportBackupToPhoneUri(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.exportBackupSnapshot()
                .fold(
                    onSuccess = { snapshot ->
                        phoneBackupStorage.saveInternalSnapshot(snapshot).onSuccess { _localBackupMeta.value = it }
                        phoneBackupStorage.writeToUri(uri, snapshot.json).map { snapshot }
                    },
                    onFailure = { Result.failure(it) }
                )
                .onSuccess { snap ->
                    _snackbarMessage.value = "Backup exported to phone storage (${snap.bookings.size} bookings, ${snap.activityLogs.size} logs)"
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Export to phone storage failed"
                }
            _isBusy.value = false
        }
    }

    fun importBackupFromPhoneUri(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            phoneBackupStorage.readFromUri(uri)
                .fold(
                    onSuccess = { json -> repository.restoreFromBackupJson(json) },
                    onFailure = { Result.failure(it) }
                )
                .onSuccess { snap ->
                    phoneBackupStorage.saveInternalSnapshot(snap).onSuccess { _localBackupMeta.value = it }
                    _snackbarMessage.value = "Restored from file (${snap.bookings.size} bookings, ${snap.activityLogs.size} logs)"
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Invalid or unreadable backup file"
                }
            _isBusy.value = false
        }
    }

    fun prepareCloudShareBackup(onShareUriReady: (Uri) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.exportBackupSnapshot()
                .fold(
                    onSuccess = { snapshot ->
                        phoneBackupStorage.saveInternalSnapshot(snapshot).onSuccess { _localBackupMeta.value = it }
                        phoneBackupStorage.createShareableCloudFileUri(snapshot)
                    },
                    onFailure = { Result.failure(it) }
                )
                .onSuccess { uri ->
                    _snackbarMessage.value = "Cloud backup ready — pick Google Drive or any cloud app"
                    onShareUriReady(uri)
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Could not prepare cloud backup"
                }
            _isBusy.value = false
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

    fun adminSettlePlayerTab(playerName: String) {
        viewModelScope.launch {
            repository.settlePlayerPendingLogs(playerName, "COUNTER")
                .onSuccess { _snackbarMessage.value = "Marked $playerName's tab as Paid" }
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
            ActivityType.CARROM -> "Carrom Lose-to-Pay • $count game${if (count > 1) "s" else ""}"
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
                if (error is CancellationException) throw error
                Log.w(TAG, "Error observing $tagName", error)
                emit(UiState.Error(error.message ?: "Failed to load $tagName"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    companion object {
        private const val TAG = "BattlezoneVM"
    }
}
