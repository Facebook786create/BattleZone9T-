package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import com.example.data.model.ActivityLog
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.CafeSettings
import com.example.data.model.Station
import com.example.data.model.StationStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface BattlezoneDao {

    @Query("SELECT * FROM stations")
    fun observeStations(): Flow<List<Station>>

    @Query("SELECT * FROM stations")
    suspend fun getStationsOnce(): List<Station>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissingStations(stations: List<Station>)

    @Query(
        """
        UPDATE stations 
        SET status = :status, currentBookingId = :bookingId, sessionEndEpochMs = :endEpochMs, updatedAtMs = :updatedAtMs 
        WHERE id = :stationId
        """
    )
    suspend fun updateStationState(
        stationId: String,
        status: String,
        bookingId: String,
        endEpochMs: Long,
        updatedAtMs: Long
    )

    @Query("UPDATE stations SET hourlyRate = :hourlyRate, updatedAtMs = :updatedAtMs WHERE id = :stationId")
    suspend fun updateStationRate(stationId: String, hourlyRate: Long, updatedAtMs: Long)

    @Query("SELECT * FROM cafe_settings WHERE id = 'cafe_config' LIMIT 1")
    fun observeCafeSettings(): Flow<CafeSettings?>

    @Query("SELECT * FROM cafe_settings WHERE id = 'cafe_config' LIMIT 1")
    suspend fun getCafeSettingsOnce(): CafeSettings?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCafeSettings(settings: CafeSettings)

    @Query("SELECT * FROM bookings ORDER BY createdAtMs DESC")
    fun observeBookings(): Flow<List<Booking>>

    @Query("SELECT * FROM bookings ORDER BY createdAtMs DESC")
    suspend fun getBookingsOnce(): List<Booking>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooking(booking: Booking)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookings(bookings: List<Booking>)

    @Query("DELETE FROM bookings")
    suspend fun deleteAllBookings()

    @Query("DELETE FROM stations")
    suspend fun deleteAllStations()

    @Query("UPDATE bookings SET paymentStatus = :paymentStatus, updatedAtMs = :updatedAtMs WHERE id = :bookingId")
    suspend fun updateBookingPaymentStatus(bookingId: String, paymentStatus: String, updatedAtMs: Long)

    @Query("UPDATE bookings SET bookingStatus = :bookingStatus, updatedAtMs = :updatedAtMs WHERE id = :bookingId")
    suspend fun updateBookingStatus(bookingId: String, bookingStatus: String, updatedAtMs: Long)

    @Query("UPDATE bookings SET reviewPromptShown = 1, updatedAtMs = :updatedAtMs WHERE id = :bookingId")
    suspend fun markReviewPromptShown(bookingId: String, updatedAtMs: Long)

    @Query("SELECT * FROM activity_logs ORDER BY createdAtMs DESC")
    fun observeActivityLogs(): Flow<List<ActivityLog>>

    @Query("SELECT * FROM activity_logs ORDER BY createdAtMs DESC")
    suspend fun getActivityLogsOnce(): List<ActivityLog>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivityLog(log: ActivityLog)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivityLogs(logs: List<ActivityLog>)

    @Query("DELETE FROM activity_logs")
    suspend fun deleteAllActivityLogs()

    @Query("UPDATE activity_logs SET paymentStatus = :paymentStatus, updatedAtMs = :updatedAtMs WHERE id = :logId")
    suspend fun updateActivityPaymentStatus(logId: String, paymentStatus: String, updatedAtMs: Long)

    @Query(
        """
        UPDATE activity_logs
        SET paymentStatus = :approvedStatus, utrReference = :utrReference, updatedAtMs = :updatedAtMs
        WHERE LOWER(TRIM(customerName)) = LOWER(TRIM(:customerName))
          AND paymentStatus = :pendingStatus
        """
    )
    suspend fun settlePendingLogsForCustomer(
        customerName: String,
        utrReference: String,
        approvedStatus: String,
        pendingStatus: String,
        updatedAtMs: Long
    )

    @Transaction
    suspend fun reserveStationAndCreateBooking(booking: Booking) {
        insertBooking(booking)
        updateStationState(
            stationId = booking.stationId,
            status = StationStatus.OCCUPIED.name,
            bookingId = booking.id,
            endEpochMs = booking.sessionEndEpochMs,
            updatedAtMs = booking.updatedAtMs
        )
    }

    @Transaction
    suspend fun completeBookingAndReleaseStation(
        bookingId: String,
        stationId: String,
        releaseStation: Boolean,
        nowMs: Long
    ) {
        updateBookingStatus(bookingId, BookingStatus.COMPLETED.name, nowMs)
        if (releaseStation) {
            updateStationState(
                stationId = stationId,
                status = StationStatus.AVAILABLE.name,
                bookingId = "",
                endEpochMs = 0L,
                updatedAtMs = nowMs
            )
        }
    }

    @Transaction
    suspend fun setStationStatusAndCloseActiveBooking(
        station: Station,
        newStatus: StationStatus,
        newEndEpochMs: Long,
        nowMs: Long
    ) {
        val nextBookingId = if (newStatus == StationStatus.OCCUPIED) station.currentBookingId else ""
        updateStationState(
            stationId = station.id,
            status = newStatus.name,
            bookingId = nextBookingId,
            endEpochMs = newEndEpochMs,
            updatedAtMs = nowMs
        )
        if (newStatus == StationStatus.AVAILABLE && station.currentBookingId.isNotBlank()) {
            updateBookingStatus(station.currentBookingId, BookingStatus.COMPLETED.name, nowMs)
        }
    }

    @Transaction
    suspend fun saveSettingsAndSyncRates(settings: CafeSettings, stationRateUpdates: Map<String, Long>, nowMs: Long) {
        upsertCafeSettings(settings)
        stationRateUpdates.forEach { (stationId, rate) ->
            updateStationRate(stationId, rate, nowMs)
        }
    }

    @Transaction
    suspend fun restoreFullBackup(
        stations: List<Station>,
        bookings: List<Booking>,
        logs: List<ActivityLog>,
        settings: CafeSettings?
    ) {
        deleteAllStations()
        deleteAllBookings()
        deleteAllActivityLogs()
        if (stations.isNotEmpty()) insertMissingStations(stations)
        if (bookings.isNotEmpty()) insertBookings(bookings)
        if (logs.isNotEmpty()) insertActivityLogs(logs)
        if (settings != null) upsertCafeSettings(settings)
    }
}

@Database(
    entities = [Station::class, Booking::class, ActivityLog::class, CafeSettings::class],
    version = 1,
    exportSchema = false
)
abstract class BattlezoneDatabase : RoomDatabase() {
    abstract fun dao(): BattlezoneDao

    companion object {
        @Volatile
        private var INSTANCE: BattlezoneDatabase? = null

        fun getInstance(context: Context): BattlezoneDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BattlezoneDatabase::class.java,
                    "battlezone9t.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
