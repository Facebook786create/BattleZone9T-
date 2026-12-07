package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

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

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val role: String = "customer",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to userId,
            "displayName" to displayName,
            "email" to email,
            "photoUrl" to photoUrl?.takeIf { it.isNotBlank() }?.take(500),
            "role" to role,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class Station(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = StationCategory.PS5.name,
    val specs: String = "",
    val hourlyRate: Long = 150L,
    val status: String = StationStatus.AVAILABLE.name,
    val currentBookingId: String = "",
    val sessionEndEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: StationCategory get() = StationCategory.fromRaw(category)
    val statusEnum: StationStatus get() = StationStatus.fromRaw(status)

    fun toCreateMap(): Map<String, Any> = mapOf(
        "name" to name,
        "category" to category,
        "specs" to specs,
        "hourlyRate" to hourlyRate,
        "status" to status,
        "currentBookingId" to currentBookingId,
        "sessionEndEpochMs" to sessionEndEpochMs,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class Booking(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerEmail: String = "",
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
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: StationCategory get() = StationCategory.fromRaw(category)
    val paymentMethodEnum: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
    val paymentStatusEnum: PaymentStatus get() = PaymentStatus.fromRaw(paymentStatus)
    val bookingStatusEnum: BookingStatus get() = BookingStatus.fromRaw(bookingStatus)

    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "customerName" to customerName,
        "customerEmail" to customerEmail,
        "stationId" to stationId,
        "stationName" to stationName,
        "category" to category,
        "slotLabel" to slotLabel,
        "durationMinutes" to durationMinutes,
        "amountInr" to amountInr,
        "paymentMethod" to paymentMethod,
        "utrReference" to utrReference,
        "paymentStatus" to paymentStatus,
        "bookingStatus" to bookingStatus,
        "sessionEndEpochMs" to sessionEndEpochMs,
        "reviewPromptShown" to reviewPromptShown,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class ActivityLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val type: String = ActivityType.ARCADE_TEKKEN3.name,
    val description: String = "",
    val coinsCount: Long = 0L,
    val matchesCount: Long = 0L,
    val amountInr: Long = 10L,
    val paymentStatus: String = PaymentStatus.PENDING_VERIFICATION.name,
    val utrReference: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: ActivityType get() = ActivityType.fromRaw(type)
    val paymentStatusEnum: PaymentStatus get() = PaymentStatus.fromRaw(paymentStatus)

    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "customerName" to customerName,
        "type" to type,
        "description" to description,
        "coinsCount" to coinsCount,
        "matchesCount" to matchesCount,
        "amountInr" to amountInr,
        "paymentStatus" to paymentStatus,
        "utrReference" to utrReference,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CafeSettings(
    @DocumentId val id: String = "cafe_config",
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
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "cafeName" to cafeName,
            "upiId" to upiId,
            "payeeName" to payeeName,
            "customQrBase64" to customQrBase64?.takeIf { it.isNotBlank() },
            "googleMapsReviewUrl" to googleMapsReviewUrl,
            "ps5HourlyRate" to ps5HourlyRate,
            "pcHourlyRate" to pcHourlyRate,
            "simHourlyRate" to simHourlyRate,
            "vrHourlyRate" to vrHourlyRate,
            "arcadePackPrice" to arcadePackPrice,
            "arcadeCoinsPerPack" to arcadeCoinsPerPack,
            "boardGamePrice" to boardGamePrice,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}
