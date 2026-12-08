package com.example.data

import android.content.Context
import com.example.data.local.BattlezoneDao
import com.example.data.local.BattlezoneDatabase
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class BattlezoneRepository(private val dao: BattlezoneDao) {

    constructor(context: Context) : this(BattlezoneDatabase.getInstance(context).dao())

    suspend fun ensureInitialCafeData(): Result<Unit> {
        return try {
            val now = System.currentTimeMillis()
            if (dao.getCafeSettingsOnce() == null) {
                dao.upsertCafeSettings(CafeSettings(createdAtMs = now, updatedAtMs = now))
            }
            val existingIds = dao.getStationsOnce().map { it.id }.toSet()
            val missing = defaultStations(now).filter { it.id !in existingIds }
            if (missing.isNotEmpty()) {
                dao.insertMissingStations(missing)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeStations(): Flow<List<Station>> =
        dao.observeStations().map { list ->
            list.sortedWith(compareBy({ categoryOrder(it.categoryEnum) }, { it.name }))
        }

    fun observeCafeSettings(): Flow<CafeSettings> =
        dao.observeCafeSettings().map { it ?: CafeSettings() }

    fun observeBookings(): Flow<List<Booking>> =
        dao.observeBookings()

    fun observeActivityLogs(): Flow<List<ActivityLog>> =
        dao.observeActivityLogs()

    suspend fun createBookingWithStationReservation(
        station: Station,
        customerName: String,
        customerPhone: String,
        slotLabel: String,
        durationMinutes: Long,
        amountInr: Long,
        paymentMethod: PaymentMethod,
        utrReference: String
    ): Result<Booking> {
        return try {
            require(station.id.isNotBlank()) { "Station ID missing" }
            require(durationMinutes in 15..720) { "Duration must be between 15 and 720 minutes" }
            require(amountInr in 1..50000) { "Amount out of bounds" }

            val now = System.currentTimeMillis()
            val endEpochMs = now + (durationMinutes * 60_000L)
            val booking = Booking(
                id = UUID.randomUUID().toString(),
                customerName = customerName.trim().take(60).ifBlank { "Walk-in Gamer" },
                customerPhone = customerPhone.trim().take(20).ifBlank { null },
                stationId = station.id,
                stationName = station.name.take(40),
                category = station.category,
                slotLabel = slotLabel.trim().take(60),
                durationMinutes = durationMinutes,
                amountInr = amountInr,
                paymentMethod = paymentMethod.name,
                utrReference = utrReference.trim().take(40),
                paymentStatus = PaymentStatus.PENDING_VERIFICATION.name,
                bookingStatus = BookingStatus.ACTIVE.name,
                sessionEndEpochMs = endEpochMs,
                reviewPromptShown = false,
                createdAtMs = now,
                updatedAtMs = now
            )
            dao.reserveStationAndCreateBooking(booking)
            Result.success(booking)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun completeBookingAndReleaseStation(
        booking: Booking,
        currentStations: List<Station>
    ): Result<Unit> {
        return try {
            require(booking.id.isNotBlank()) { "Booking ID required" }
            val matchingStation = currentStations.firstOrNull {
                it.id == booking.stationId &&
                    it.statusEnum == StationStatus.OCCUPIED &&
                    it.currentBookingId == booking.id
            }
            dao.completeBookingAndReleaseStation(
                bookingId = booking.id,
                stationId = booking.stationId,
                releaseStation = matchingStation != null,
                nowMs = System.currentTimeMillis()
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markReviewPromptShown(bookingId: String): Result<Unit> {
        return try {
            require(bookingId.isNotBlank())
            dao.markReviewPromptShown(bookingId, System.currentTimeMillis())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun logActivity(
        customerName: String,
        type: ActivityType,
        description: String,
        coinsCount: Long,
        matchesCount: Long,
        amountInr: Long,
        utrReference: String,
        autoApproveAsAdmin: Boolean
    ): Result<Unit> {
        return try {
            require(amountInr in 1..50000) { "Amount out of bounds" }
            val now = System.currentTimeMillis()
            val log = ActivityLog(
                id = UUID.randomUUID().toString(),
                customerName = customerName.trim().take(60).ifBlank { "Walk-in Gamer" },
                type = type.name,
                description = description.trim().take(100),
                coinsCount = coinsCount,
                matchesCount = matchesCount,
                amountInr = amountInr,
                paymentStatus = if (autoApproveAsAdmin) PaymentStatus.APPROVED.name else PaymentStatus.PENDING_VERIFICATION.name,
                utrReference = utrReference.trim().take(40),
                createdAtMs = now,
                updatedAtMs = now
            )
            dao.insertActivityLog(log)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- ADMIN OPERATIONS ---

    suspend fun adminUpdateBookingPayment(bookingId: String, status: PaymentStatus): Result<Unit> {
        return try {
            dao.updateBookingPaymentStatus(bookingId, status.name, System.currentTimeMillis())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun adminUpdateActivityPayment(logId: String, status: PaymentStatus): Result<Unit> {
        return try {
            dao.updateActivityPaymentStatus(logId, status.name, System.currentTimeMillis())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun settlePlayerPendingLogs(
        customerName: String,
        utrReference: String
    ): Result<Unit> {
        return try {
            val cleanName = customerName.trim()
            require(cleanName.isNotBlank()) { "Player name required" }
            dao.settlePendingLogsForCustomer(
                customerName = cleanName,
                utrReference = utrReference.trim().take(40).ifBlank { "COUNTER" },
                approvedStatus = PaymentStatus.APPROVED.name,
                pendingStatus = PaymentStatus.PENDING_VERIFICATION.name,
                updatedAtMs = System.currentTimeMillis()
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun adminSetStationStatus(
        station: Station,
        newStatus: StationStatus,
        walkInMinutes: Long = 60L
    ): Result<Unit> {
        return try {
            val now = System.currentTimeMillis()
            val newEndEpoch = when (newStatus) {
                StationStatus.OCCUPIED -> now + (walkInMinutes * 60_000L)
                StationStatus.AVAILABLE, StationStatus.MAINTENANCE -> 0L
            }
            dao.setStationStatusAndCloseActiveBooking(station, newStatus, newEndEpoch, now)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun adminUpdateCafeSettings(
        settings: CafeSettings,
        stations: List<Station>
    ): Result<Unit> {
        return try {
            val now = System.currentTimeMillis()
            val cleanSettings = settings.copy(
                id = "cafe_config",
                cafeName = settings.cafeName.trim().take(60).ifBlank { "Battlezone9t" },
                upiId = settings.upiId.trim().take(80),
                payeeName = settings.payeeName.trim().take(60).ifBlank { "Battlezone9t Gaming Cafe" },
                customQrBase64 = settings.customQrBase64?.takeIf { it.isNotBlank() },
                googleMapsReviewUrl = settings.googleMapsReviewUrl.trim().take(300),
                ps5HourlyRate = settings.ps5HourlyRate.coerceIn(10L, 10000L),
                pcHourlyRate = settings.pcHourlyRate.coerceIn(10L, 10000L),
                simHourlyRate = settings.simHourlyRate.coerceIn(10L, 10000L),
                vrHourlyRate = settings.vrHourlyRate.coerceIn(10L, 10000L),
                arcadePackPrice = settings.arcadePackPrice.coerceIn(1L, 1000L),
                arcadeCoinsPerPack = settings.arcadeCoinsPerPack.coerceIn(1L, 100L),
                boardGamePrice = settings.boardGamePrice.coerceIn(1L, 1000L),
                updatedAtMs = now
            )
            val rateUpdates = buildMap {
                stations.forEach { st ->
                    val newRate = when (st.categoryEnum) {
                        StationCategory.PS5 -> cleanSettings.ps5HourlyRate
                        StationCategory.PC -> cleanSettings.pcHourlyRate
                        StationCategory.SIM -> cleanSettings.simHourlyRate
                        StationCategory.VR -> cleanSettings.vrHourlyRate
                    }
                    if (newRate != st.hourlyRate) {
                        put(st.id, newRate)
                    }
                }
            }
            dao.saveSettingsAndSyncRates(cleanSettings, rateUpdates, now)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun exportBackupSnapshot(): Result<com.example.data.backup.BackupSnapshot> {
        return try {
            val stations = dao.getStationsOnce()
            val bookings = dao.getBookingsOnce()
            val logs = dao.getActivityLogsOnce()
            val settings = dao.getCafeSettingsOnce() ?: CafeSettings()
            Result.success(
                com.example.data.backup.BackupSerializer.serialize(
                    stations = stations,
                    bookings = bookings,
                    activityLogs = logs,
                    settings = settings
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun restoreFromBackupJson(rawJson: String): Result<com.example.data.backup.BackupSnapshot> {
        return try {
            val parsed = com.example.data.backup.BackupSerializer.deserialize(rawJson)
            val stationsToRestore = if (parsed.stations.isNotEmpty()) {
                parsed.stations
            } else {
                defaultStations(System.currentTimeMillis())
            }
            dao.restoreFullBackup(
                stations = stationsToRestore,
                bookings = parsed.bookings,
                logs = parsed.activityLogs,
                settings = parsed.settings
            )
            Result.success(parsed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun categoryOrder(cat: StationCategory): Int = when (cat) {
        StationCategory.PS5 -> 0
        StationCategory.PC -> 1
        StationCategory.SIM -> 2
        StationCategory.VR -> 3
    }

    private fun defaultStations(now: Long): List<Station> = listOf(
        Station(
            id = "ps5-1",
            name = "PS5-1",
            category = StationCategory.PS5.name,
            specs = "PlayStation 5 • 4K 120Hz OLED • DualSense",
            hourlyRate = 150L,
            status = StationStatus.AVAILABLE.name,
            createdAtMs = now,
            updatedAtMs = now
        ),
        Station(
            id = "ps5-2",
            name = "PS5-2",
            category = StationCategory.PS5.name,
            specs = "PlayStation 5 • 4K 120Hz OLED • DualSense",
            hourlyRate = 150L,
            status = StationStatus.AVAILABLE.name,
            createdAtMs = now,
            updatedAtMs = now
        ),
        Station(
            id = "ps5-3",
            name = "PS5-3",
            category = StationCategory.PS5.name,
            specs = "PlayStation 5 • 4K 120Hz OLED • Co-op Ready",
            hourlyRate = 150L,
            status = StationStatus.AVAILABLE.name,
            createdAtMs = now,
            updatedAtMs = now
        ),
        Station(
            id = "pc-1",
            name = "PC-1",
            category = StationCategory.PC.name,
            specs = "RTX 4070 Ti • 240Hz Esports Monitor • Mechanical",
            hourlyRate = 120L,
            status = StationStatus.AVAILABLE.name,
            createdAtMs = now,
            updatedAtMs = now
        ),
        Station(
            id = "g29-1",
            name = "G29-1",
            category = StationCategory.SIM.name,
            specs = "Logitech G29 Force Feedback Wheel + Racing Rig",
            hourlyRate = 200L,
            status = StationStatus.AVAILABLE.name,
            createdAtMs = now,
            updatedAtMs = now
        ),
        Station(
            id = "vr-1",
            name = "VR-1",
            category = StationCategory.VR.name,
            specs = "Meta Quest 3 • Mixed Reality & Beat Saber Arena",
            hourlyRate = 250L,
            status = StationStatus.AVAILABLE.name,
            createdAtMs = now,
            updatedAtMs = now
        ),
        Station(
            id = "vr-2",
            name = "VR-2",
            category = StationCategory.VR.name,
            specs = "Meta Quest 3 • Wireless PCVR Link Ready",
            hourlyRate = 250L,
            status = StationStatus.AVAILABLE.name,
            createdAtMs = now,
            updatedAtMs = now
        )
    )
}
