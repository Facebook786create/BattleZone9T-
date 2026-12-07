package com.example.data

import android.content.Context
import com.example.R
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
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class BattlezoneRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    suspend fun ensureInitialCafeData(user: FirebaseUser): Result<Unit> {
        return try {
            val uid = requireUserId()
            // 1. Ensure user profile exists
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                val safeName = (user.displayName ?: user.email?.substringBefore("@") ?: "Gamer")
                    .trim()
                    .take(60)
                    .ifBlank { "Gamer" }
                val safeEmail = (user.email ?: "player@battlezone9t.app").trim().take(120)
                val profile = UserProfile(
                    userId = uid,
                    displayName = safeName,
                    email = safeEmail,
                    photoUrl = user.photoUrl?.toString(),
                    role = "customer"
                )
                userRef.set(profile.toCreateMap()).await()
            }

            // 2. Ensure default cafe settings exist
            val settingsRef = db.collection("settings").document("cafe_config")
            val settingsSnap = settingsRef.get().await()
            if (!settingsSnap.exists()) {
                settingsRef.set(CafeSettings().toCreateMap()).await()
            }

            // 3. Ensure all 7 default gaming stations exist
            val existingIds = db.collection("stations").get().await().documents.map { it.id }.toSet()
            val defaults = defaultStations()
            val missing = defaults.filter { it.first !in existingIds }
            if (missing.isNotEmpty()) {
                val batch = db.batch()
                missing.forEach { (docId, station) ->
                    batch.set(db.collection("stations").document(docId), station.toCreateMap())
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "bootstrap/$user.uid")
            Result.failure(e)
        }
    }

    fun observeStations(): Flow<List<Station>> = flow {
        requireUserId()
        val path = "stations"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Station::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy({ categoryOrder(it.categoryEnum) }, { it.name }))
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeCafeSettings(): Flow<CafeSettings> = flow {
        requireUserId()
        val path = "settings/cafe_config"
        emitAll(
            db.collection("settings").document("cafe_config")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(CafeSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: CafeSettings()
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeUserBookings(userId: String): Flow<List<Booking>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User ID mismatch" }
        val path = "bookings"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Booking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAllBookings(): Flow<List<Booking>> = flow {
        requireUserId()
        val path = "bookings"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Booking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeUserActivityLogs(userId: String): Flow<List<ActivityLog>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User ID mismatch" }
        val path = "activityLogs"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ActivityLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAllActivityLogs(): Flow<List<ActivityLog>> = flow {
        requireUserId()
        val path = "activityLogs"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ActivityLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun createBookingWithStationReservation(
        station: Station,
        customerName: String,
        customerEmail: String,
        slotLabel: String,
        durationMinutes: Long,
        amountInr: Long,
        paymentMethod: PaymentMethod,
        utrReference: String
    ): Result<Booking> {
        var path = "bookings"
        return try {
            val uid = requireUserId()
            require(station.id.isNotBlank()) { "Station ID missing" }
            require(durationMinutes in 15..720) { "Duration must be between 15 and 720 minutes" }
            require(amountInr in 1..50000) { "Amount out of bounds" }

            val bookingRef = db.collection("bookings").document()
            path = bookingRef.path
            val endEpochMs = System.currentTimeMillis() + (durationMinutes * 60_000L)

            val booking = Booking(
                id = bookingRef.id,
                userId = uid,
                customerName = customerName.trim().take(60).ifBlank { "Gamer" },
                customerEmail = customerEmail.trim().take(120).ifBlank { "player@battlezone9t.app" },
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
                reviewPromptShown = false
            )

            val stationRef = db.collection("stations").document(station.id)
            val batch = db.batch()
            batch.set(bookingRef, booking.toCreateMap())
            batch.update(
                stationRef,
                mapOf(
                    "status" to StationStatus.OCCUPIED.name,
                    "currentBookingId" to bookingRef.id,
                    "sessionEndEpochMs" to endEpochMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(booking)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun completeBookingAndReleaseStation(booking: Booking, currentStations: List<Station>): Result<Unit> {
        val bookingPath = "bookings/${booking.id}"
        return try {
            requireUserId()
            require(booking.id.isNotBlank()) { "Booking ID required" }

            val batch = db.batch()
            batch.update(
                db.collection("bookings").document(booking.id),
                mapOf(
                    "bookingStatus" to BookingStatus.COMPLETED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val matchingStation = currentStations.firstOrNull {
                it.id == booking.stationId &&
                    it.statusEnum == StationStatus.OCCUPIED &&
                    it.currentBookingId == booking.id
            }
            if (matchingStation != null) {
                batch.update(
                    db.collection("stations").document(matchingStation.id),
                    mapOf(
                        "status" to StationStatus.AVAILABLE.name,
                        "currentBookingId" to "",
                        "sessionEndEpochMs" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, bookingPath)
            Result.failure(e)
        }
    }

    suspend fun markReviewPromptShown(bookingId: String): Result<Unit> {
        val path = "bookings/$bookingId"
        return try {
            requireUserId()
            require(bookingId.isNotBlank())
            db.collection("bookings").document(bookingId)
                .update(
                    mapOf(
                        "reviewPromptShown" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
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
        var path = "activityLogs"
        return try {
            val uid = requireUserId()
            require(amountInr in 1..50000) { "Amount out of bounds" }
            val ref = db.collection("activityLogs").document()
            path = ref.path
            val log = ActivityLog(
                id = ref.id,
                userId = uid,
                customerName = customerName.trim().take(60).ifBlank { "Walk-in Gamer" },
                type = type.name,
                description = description.trim().take(100),
                coinsCount = coinsCount,
                matchesCount = matchesCount,
                amountInr = amountInr,
                paymentStatus = if (autoApproveAsAdmin) PaymentStatus.APPROVED.name else PaymentStatus.PENDING_VERIFICATION.name,
                utrReference = utrReference.trim().take(40)
            )
            ref.set(log.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- ADMIN OPERATIONS ---

    suspend fun adminUpdateBookingPayment(bookingId: String, status: PaymentStatus): Result<Unit> {
        val path = "bookings/$bookingId"
        return try {
            requireUserId()
            db.collection("bookings").document(bookingId)
                .update(
                    mapOf(
                        "paymentStatus" to status.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateActivityPayment(logId: String, status: PaymentStatus): Result<Unit> {
        val path = "activityLogs/$logId"
        return try {
            requireUserId()
            db.collection("activityLogs").document(logId)
                .update(
                    mapOf(
                        "paymentStatus" to status.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSetStationStatus(
        station: Station,
        newStatus: StationStatus,
        walkInMinutes: Long = 60L
    ): Result<Unit> {
        val path = "stations/${station.id}"
        return try {
            requireUserId()
            val newEndEpoch = when (newStatus) {
                StationStatus.OCCUPIED -> System.currentTimeMillis() + (walkInMinutes * 60_000L)
                StationStatus.AVAILABLE, StationStatus.MAINTENANCE -> 0L
            }
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "sessionEndEpochMs" to newEndEpoch,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (newStatus != StationStatus.OCCUPIED) {
                updates["currentBookingId"] = ""
            }
            val batch = db.batch()
            batch.update(db.collection("stations").document(station.id), updates)
            if (newStatus == StationStatus.AVAILABLE && station.currentBookingId.isNotBlank()) {
                batch.update(
                    db.collection("bookings").document(station.currentBookingId),
                    mapOf(
                        "bookingStatus" to BookingStatus.COMPLETED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateCafeSettings(
        settings: CafeSettings,
        stations: List<Station>
    ): Result<Unit> {
        val path = "settings/cafe_config"
        return try {
            requireUserId()
            val batch = db.batch()
            val settingsMap = mapOf(
                "cafeName" to settings.cafeName.trim().take(60).ifBlank { "Battlezone9t" },
                "upiId" to settings.upiId.trim().take(80),
                "payeeName" to settings.payeeName.trim().take(60).ifBlank { "Battlezone9t Gaming Cafe" },
                "customQrBase64" to (settings.customQrBase64 ?: ""),
                "googleMapsReviewUrl" to settings.googleMapsReviewUrl.trim().take(300),
                "ps5HourlyRate" to settings.ps5HourlyRate.coerceIn(10L, 10000L),
                "pcHourlyRate" to settings.pcHourlyRate.coerceIn(10L, 10000L),
                "simHourlyRate" to settings.simHourlyRate.coerceIn(10L, 10000L),
                "vrHourlyRate" to settings.vrHourlyRate.coerceIn(10L, 10000L),
                "arcadePackPrice" to settings.arcadePackPrice.coerceIn(1L, 1000L),
                "arcadeCoinsPerPack" to settings.arcadeCoinsPerPack.coerceIn(1L, 100L),
                "boardGamePrice" to settings.boardGamePrice.coerceIn(1L, 1000L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.update(db.collection("settings").document("cafe_config"), settingsMap)

            // Sync category hourly rates onto stations
            stations.forEach { st ->
                val newRate = when (st.categoryEnum) {
                    StationCategory.PS5 -> settings.ps5HourlyRate
                    StationCategory.PC -> settings.pcHourlyRate
                    StationCategory.SIM -> settings.simHourlyRate
                    StationCategory.VR -> settings.vrHourlyRate
                }.coerceIn(10L, 10000L)
                if (newRate != st.hourlyRate) {
                    batch.update(
                        db.collection("stations").document(st.id),
                        mapOf(
                            "hourlyRate" to newRate,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun logStreamError(error: Throwable, op: OperationType, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val toLog = firestoreError ?: (error as? Exception)
        if (toLog != null && auth.currentUser != null) {
            handleFirestoreError(toLog, op, path)
        }
    }

    private fun categoryOrder(cat: StationCategory): Int = when (cat) {
        StationCategory.PS5 -> 0
        StationCategory.PC -> 1
        StationCategory.SIM -> 2
        StationCategory.VR -> 3
    }

    private fun defaultStations(): List<Pair<String, Station>> = listOf(
        "ps5-1" to Station(
            name = "PS5-1",
            category = StationCategory.PS5.name,
            specs = "PlayStation 5 • 4K 120Hz OLED • DualSense",
            hourlyRate = 150L,
            status = StationStatus.AVAILABLE.name
        ),
        "ps5-2" to Station(
            name = "PS5-2",
            category = StationCategory.PS5.name,
            specs = "PlayStation 5 • 4K 120Hz OLED • DualSense",
            hourlyRate = 150L,
            status = StationStatus.AVAILABLE.name
        ),
        "ps5-3" to Station(
            name = "PS5-3",
            category = StationCategory.PS5.name,
            specs = "PlayStation 5 • 4K 120Hz OLED • Co-op Ready",
            hourlyRate = 150L,
            status = StationStatus.AVAILABLE.name
        ),
        "pc-1" to Station(
            name = "PC-1",
            category = StationCategory.PC.name,
            specs = "RTX 4070 Ti • 240Hz Esports Monitor • Mechanical",
            hourlyRate = 120L,
            status = StationStatus.AVAILABLE.name
        ),
        "g29-1" to Station(
            name = "G29-1",
            category = StationCategory.SIM.name,
            specs = "Logitech G29 Force Feedback Wheel + Racing Rig",
            hourlyRate = 200L,
            status = StationStatus.AVAILABLE.name
        ),
        "vr-1" to Station(
            name = "VR-1",
            category = StationCategory.VR.name,
            specs = "Meta Quest 3 • Mixed Reality & Beat Saber Arena",
            hourlyRate = 250L,
            status = StationStatus.AVAILABLE.name
        ),
        "vr-2" to Station(
            name = "VR-2",
            category = StationCategory.VR.name,
            specs = "Meta Quest 3 • Wireless PCVR Link Ready",
            hourlyRate = 250L,
            status = StationStatus.AVAILABLE.name
        )
    )
}
