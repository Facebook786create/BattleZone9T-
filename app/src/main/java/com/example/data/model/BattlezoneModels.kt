package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class StationCategory(val displayName: String, val badge: String) {
    PS5("PlayStation 5", "PS5"),
    PC("Gaming PC", "PC"),
    SIM("Racing Sim G29", "SIM"),
    VR("Meta Quest 3 VR", "VR");

    companion object {
        fun fromRaw(raw: String): StationCategory =
            entries.firstOrNull { it.name == raw } ?: PS5
    }
}

enum class StationStatus(val label: String) {
    AVAILABLE("Available"),
    OCCUPIED("Occupied"),
    MAINTENANCE("Maintenance");

    companion object {
        fun fromRaw(raw: String): StationStatus =
            entries.firstOrNull { it.name == raw } ?: AVAILABLE
    }
}

enum class PaymentMethod(val label: String) {
    GPAY("Google Pay"),
    PAYTM("Paytm"),
    UPI_QR("UPI QR"),
    COUNTER("Pay at Counter");

    companion object {
        fun fromRaw(raw: String): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: GPAY
    }
}

enum class PaymentStatus(val label: String) {
    PENDING_VERIFICATION("Pending Review"),
    APPROVED("Approved"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING_VERIFICATION
    }
}

enum class BookingStatus(val label: String) {
    ACTIVE("Active"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String): BookingStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class ActivityType(val label: String) {
    ARCADE_TEKKEN3("Tekken 3 Arcade"),
    CARROM("Carrom Board"),
    LUDO("Ludo Match");

    companion object {
        fun fromRaw(raw: String): ActivityType =
            entries.firstOrNull { it.name == raw } ?: ARCADE_TEKKEN3
    }
}

@Entity(tableName = "stations")
data class Station(
    @PrimaryKey val id: String = "",
    val name: String = "",
    val category: String = StationCategory.PS5.name,
    val specs: String = "",
    val hourlyRate: Long = 150L,
    val status: String = StationStatus.AVAILABLE.name,
    val currentBookingId: String = "",
    val sessionEndEpochMs: Long = 0L,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val categoryEnum: StationCategory get() = StationCategory.fromRaw(category)
    val statusEnum: StationStatus get() = StationStatus.fromRaw(status)
}

@Entity(tableName = "bookings")
data class Booking(
    @PrimaryKey val id: String = "",
    val customerName: String = "Walk-in Gamer",
    val customerPhone: String? = null,
    val stationId: String = "",
    val stationName: String = "",
    val category: String = StationCategory.PS5.name,
    val slotLabel: String = "",
    val durationMinutes: Long = 60L,
    val amountInr: Long = 150L,
    val paymentMethod: String = PaymentMethod.GPAY.name,
    val utrReference: String = "",
    val paymentStatus: String = PaymentStatus.PENDING_VERIFICATION.name,
    val bookingStatus: String = BookingStatus.ACTIVE.name,
    val sessionEndEpochMs: Long = 0L,
    val reviewPromptShown: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val categoryEnum: StationCategory get() = StationCategory.fromRaw(category)
    val paymentMethodEnum: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
    val paymentStatusEnum: PaymentStatus get() = PaymentStatus.fromRaw(paymentStatus)
    val bookingStatusEnum: BookingStatus get() = BookingStatus.fromRaw(bookingStatus)
}

@Entity(tableName = "activity_logs")
data class ActivityLog(
    @PrimaryKey val id: String = "",
    val customerName: String = "Walk-in Gamer",
    val type: String = ActivityType.ARCADE_TEKKEN3.name,
    val description: String = "",
    val coinsCount: Long = 0L,
    val matchesCount: Long = 0L,
    val amountInr: Long = 10L,
    val paymentStatus: String = PaymentStatus.PENDING_VERIFICATION.name,
    val utrReference: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val typeEnum: ActivityType get() = ActivityType.fromRaw(type)
    val paymentStatusEnum: PaymentStatus get() = PaymentStatus.fromRaw(paymentStatus)
}

@Entity(tableName = "cafe_settings")
data class CafeSettings(
    @PrimaryKey val id: String = "cafe_config",
    val cafeName: String = "Battlezone9t",
    val upiId: String = "battlezone9t@okaxis",
    val payeeName: String = "Battlezone9t Gaming Cafe",
    val customQrBase64: String? = null,
    val googleMapsReviewUrl: String = "https://www.google.com/maps/search/?api=1&query=Battlezone9t+Gaming+Cafe",
    val ps5HourlyRate: Long = 150L,
    val pcHourlyRate: Long = 120L,
    val simHourlyRate: Long = 200L,
    val vrHourlyRate: Long = 250L,
    val arcadePackPrice: Long = 10L,
    val arcadeCoinsPerPack: Long = 4L,
    val boardGamePrice: Long = 20L,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class PlayerGameStats(
    val displayName: String,
    val carromGames: Long,
    val ludoGames: Long,
    val arcadeCoins: Long,
    val arcadePacks: Long,
    val totalAmountInr: Long,
    val pendingAmountInr: Long
)

fun computePlayerGameStats(
    logs: List<ActivityLog>,
    settings: CafeSettings
): List<PlayerGameStats> {
    if (logs.isEmpty()) return emptyList()
    val coinsPerPack = settings.arcadeCoinsPerPack.coerceAtLeast(1L)
    return logs
        .groupBy { it.customerName.trim().ifBlank { "Walk-in Gamer" }.lowercase() }
        .values
        .map { playerLogs ->
            val displayName = playerLogs.first().customerName.trim().ifBlank { "Walk-in Gamer" }
            val carromGames = playerLogs
                .filter { it.typeEnum == ActivityType.CARROM }
                .sumOf { it.matchesCount }
            val ludoGames = playerLogs
                .filter { it.typeEnum == ActivityType.LUDO }
                .sumOf { it.matchesCount }
            val arcadeCoins = playerLogs
                .filter { it.typeEnum == ActivityType.ARCADE_TEKKEN3 }
                .sumOf { it.coinsCount }
            val totalAmountInr = playerLogs
                .filter { it.paymentStatusEnum != PaymentStatus.REJECTED }
                .sumOf { it.amountInr }
            val pendingAmountInr = playerLogs
                .filter { it.paymentStatusEnum == PaymentStatus.PENDING_VERIFICATION }
                .sumOf { it.amountInr }
            PlayerGameStats(
                displayName = displayName,
                carromGames = carromGames,
                ludoGames = ludoGames,
                arcadeCoins = arcadeCoins,
                arcadePacks = arcadeCoins / coinsPerPack,
                totalAmountInr = totalAmountInr,
                pendingAmountInr = pendingAmountInr
            )
        }
        .sortedWith(
            compareByDescending<PlayerGameStats> { it.pendingAmountInr }
                .thenByDescending { it.carromGames + it.ludoGames + it.arcadePacks }
                .thenBy { it.displayName.lowercase() }
        )
}
