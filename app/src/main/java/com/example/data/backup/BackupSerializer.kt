package com.example.data.backup

import android.app.backup.BackupManager
import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.model.ActivityLog
import com.example.data.model.Booking
import com.example.data.model.CafeSettings
import com.example.data.model.Station
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackupSnapshot(
    val exportedAtMs: Long,
    val stations: List<Station>,
    val bookings: List<Booking>,
    val activityLogs: List<ActivityLog>,
    val settings: CafeSettings,
    val json: String
)

data class LocalBackupMeta(
    val exists: Boolean = false,
    val savedAtMs: Long = 0L,
    val stationsCount: Int = 0,
    val bookingsCount: Int = 0,
    val logsCount: Int = 0,
    val sizeBytes: Long = 0L
)

object BackupSerializer {
    private const val BACKUP_VERSION = 1

    fun serialize(
        stations: List<Station>,
        bookings: List<Booking>,
        activityLogs: List<ActivityLog>,
        settings: CafeSettings,
        exportedAtMs: Long = System.currentTimeMillis()
    ): BackupSnapshot {
        val root = JSONObject().apply {
            put("version", BACKUP_VERSION)
            put("app", "Battlezone9t")
            put("exportedAtMs", exportedAtMs)
            put("stations", JSONArray().apply {
                stations.forEach { st ->
                    put(JSONObject().apply {
                        put("id", st.id)
                        put("name", st.name)
                        put("category", st.category)
                        put("specs", st.specs)
                        put("hourlyRate", st.hourlyRate)
                        put("status", st.status)
                        put("currentBookingId", st.currentBookingId)
                        put("sessionEndEpochMs", st.sessionEndEpochMs)
                        put("createdAtMs", st.createdAtMs)
                        put("updatedAtMs", st.updatedAtMs)
                    })
                }
            })
            put("bookings", JSONArray().apply {
                bookings.forEach { b ->
                    put(JSONObject().apply {
                        put("id", b.id)
                        put("customerName", b.customerName)
                        put("customerPhone", b.customerPhone ?: "")
                        put("stationId", b.stationId)
                        put("stationName", b.stationName)
                        put("category", b.category)
                        put("slotLabel", b.slotLabel)
                        put("durationMinutes", b.durationMinutes)
                        put("amountInr", b.amountInr)
                        put("paymentMethod", b.paymentMethod)
                        put("utrReference", b.utrReference)
                        put("paymentStatus", b.paymentStatus)
                        put("bookingStatus", b.bookingStatus)
                        put("sessionEndEpochMs", b.sessionEndEpochMs)
                        put("reviewPromptShown", b.reviewPromptShown)
                        put("createdAtMs", b.createdAtMs)
                        put("updatedAtMs", b.updatedAtMs)
                    })
                }
            })
            put("activityLogs", JSONArray().apply {
                activityLogs.forEach { log ->
                    put(JSONObject().apply {
                        put("id", log.id)
                        put("customerName", log.customerName)
                        put("type", log.type)
                        put("description", log.description)
                        put("coinsCount", log.coinsCount)
                        put("matchesCount", log.matchesCount)
                        put("amountInr", log.amountInr)
                        put("paymentStatus", log.paymentStatus)
                        put("utrReference", log.utrReference)
                        put("createdAtMs", log.createdAtMs)
                        put("updatedAtMs", log.updatedAtMs)
                    })
                }
            })
            put("settings", JSONObject().apply {
                put("id", settings.id)
                put("cafeName", settings.cafeName)
                put("upiId", settings.upiId)
                put("payeeName", settings.payeeName)
                put("customQrBase64", settings.customQrBase64 ?: "")
                put("googleMapsReviewUrl", settings.googleMapsReviewUrl)
                put("ps5HourlyRate", settings.ps5HourlyRate)
                put("pcHourlyRate", settings.pcHourlyRate)
                put("simHourlyRate", settings.simHourlyRate)
                put("vrHourlyRate", settings.vrHourlyRate)
                put("arcadePackPrice", settings.arcadePackPrice)
                put("arcadeCoinsPerPack", settings.arcadeCoinsPerPack)
                put("boardGamePrice", settings.boardGamePrice)
                put("createdAtMs", settings.createdAtMs)
                put("updatedAtMs", settings.updatedAtMs)
            })
        }
        return BackupSnapshot(
            exportedAtMs = exportedAtMs,
            stations = stations,
            bookings = bookings,
            activityLogs = activityLogs,
            settings = settings,
            json = root.toString()
        )
    }

    fun deserialize(rawJson: String): BackupSnapshot {
        val root = JSONObject(rawJson)
        val exportedAtMs = root.optLong("exportedAtMs", System.currentTimeMillis())

        val stations = mutableListOf<Station>()
        val stationsArr = root.optJSONArray("stations") ?: JSONArray()
        for (i in 0 until stationsArr.length()) {
            val obj = stationsArr.getJSONObject(i)
            val id = obj.optString("id").trim()
            if (id.isNotBlank()) {
                stations += Station(
                    id = id,
                    name = obj.optString("name", id),
                    category = obj.optString("category", "PS5"),
                    specs = obj.optString("specs", ""),
                    hourlyRate = obj.optLong("hourlyRate", 150L),
                    status = obj.optString("status", "AVAILABLE"),
                    currentBookingId = obj.optString("currentBookingId", ""),
                    sessionEndEpochMs = obj.optLong("sessionEndEpochMs", 0L),
                    createdAtMs = obj.optLong("createdAtMs", exportedAtMs),
                    updatedAtMs = obj.optLong("updatedAtMs", exportedAtMs)
                )
            }
        }

        val bookings = mutableListOf<Booking>()
        val bookingsArr = root.optJSONArray("bookings") ?: JSONArray()
        for (i in 0 until bookingsArr.length()) {
            val obj = bookingsArr.getJSONObject(i)
            val id = obj.optString("id").trim()
            if (id.isNotBlank()) {
                bookings += Booking(
                    id = id,
                    customerName = obj.optString("customerName", "Walk-in Gamer"),
                    customerPhone = obj.optString("customerPhone", "").ifBlank { null },
                    stationId = obj.optString("stationId", ""),
                    stationName = obj.optString("stationName", ""),
                    category = obj.optString("category", "PS5"),
                    slotLabel = obj.optString("slotLabel", ""),
                    durationMinutes = obj.optLong("durationMinutes", 60L),
                    amountInr = obj.optLong("amountInr", 150L),
                    paymentMethod = obj.optString("paymentMethod", "GPAY"),
                    utrReference = obj.optString("utrReference", ""),
                    paymentStatus = obj.optString("paymentStatus", "PENDING_VERIFICATION"),
                    bookingStatus = obj.optString("bookingStatus", "ACTIVE"),
                    sessionEndEpochMs = obj.optLong("sessionEndEpochMs", 0L),
                    reviewPromptShown = obj.optBoolean("reviewPromptShown", false),
                    createdAtMs = obj.optLong("createdAtMs", exportedAtMs),
                    updatedAtMs = obj.optLong("updatedAtMs", exportedAtMs)
                )
            }
        }

        val activityLogs = mutableListOf<ActivityLog>()
        val logsArr = root.optJSONArray("activityLogs") ?: JSONArray()
        for (i in 0 until logsArr.length()) {
            val obj = logsArr.getJSONObject(i)
            val id = obj.optString("id").trim()
            if (id.isNotBlank()) {
                activityLogs += ActivityLog(
                    id = id,
                    customerName = obj.optString("customerName", "Walk-in Gamer"),
                    type = obj.optString("type", "ARCADE_TEKKEN3"),
                    description = obj.optString("description", ""),
                    coinsCount = obj.optLong("coinsCount", 0L),
                    matchesCount = obj.optLong("matchesCount", 0L),
                    amountInr = obj.optLong("amountInr", 10L),
                    paymentStatus = obj.optString("paymentStatus", "PENDING_VERIFICATION"),
                    utrReference = obj.optString("utrReference", ""),
                    createdAtMs = obj.optLong("createdAtMs", exportedAtMs),
                    updatedAtMs = obj.optLong("updatedAtMs", exportedAtMs)
                )
            }
        }

        val sObj = root.optJSONObject("settings")
        val settings = if (sObj != null) {
            CafeSettings(
                id = "cafe_config",
                cafeName = sObj.optString("cafeName", "Battlezone9t"),
                upiId = sObj.optString("upiId", "battlezone9t@okaxis"),
                payeeName = sObj.optString("payeeName", "Battlezone9t Gaming Cafe"),
                customQrBase64 = sObj.optString("customQrBase64", "").ifBlank { null },
                googleMapsReviewUrl = sObj.optString(
                    "googleMapsReviewUrl",
                    "https://www.google.com/maps/search/?api=1&query=Battlezone9t+Gaming+Cafe"
                ),
                ps5HourlyRate = sObj.optLong("ps5HourlyRate", 150L),
                pcHourlyRate = sObj.optLong("pcHourlyRate", 120L),
                simHourlyRate = sObj.optLong("simHourlyRate", 200L),
                vrHourlyRate = sObj.optLong("vrHourlyRate", 250L),
                arcadePackPrice = sObj.optLong("arcadePackPrice", 10L),
                arcadeCoinsPerPack = sObj.optLong("arcadeCoinsPerPack", 4L),
                boardGamePrice = sObj.optLong("boardGamePrice", 20L),
                createdAtMs = sObj.optLong("createdAtMs", exportedAtMs),
                updatedAtMs = sObj.optLong("updatedAtMs", exportedAtMs)
            )
        } else {
            CafeSettings()
        }

        return BackupSnapshot(
            exportedAtMs = exportedAtMs,
            stations = stations,
            bookings = bookings,
            activityLogs = activityLogs,
            settings = settings,
            json = rawJson
        )
    }
}

class PhoneBackupStorage(private val context: Context) {
    private val appContext = context.applicationContext

    private fun snapshotFile(): File {
        val dir = File(appContext.filesDir, "backups")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "battlezone9t_phone_snapshot.json")
    }

    suspend fun saveInternalSnapshot(snapshot: BackupSnapshot): Result<LocalBackupMeta> =
        withContext(Dispatchers.IO) {
            try {
                val file = snapshotFile()
                file.writeText(snapshot.json, Charsets.UTF_8)
                BackupManager.dataChanged(appContext.packageName)
                Result.success(
                    LocalBackupMeta(
                        exists = true,
                        savedAtMs = snapshot.exportedAtMs,
                        stationsCount = snapshot.stations.size,
                        bookingsCount = snapshot.bookings.size,
                        logsCount = snapshot.activityLogs.size,
                        sizeBytes = file.length()
                    )
                )
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun readInternalSnapshotMeta(): LocalBackupMeta =
        withContext(Dispatchers.IO) {
            try {
                val file = snapshotFile()
                if (!file.exists()) return@withContext LocalBackupMeta()
                val parsed = BackupSerializer.deserialize(file.readText(Charsets.UTF_8))
                LocalBackupMeta(
                    exists = true,
                    savedAtMs = parsed.exportedAtMs,
                    stationsCount = parsed.stations.size,
                    bookingsCount = parsed.bookings.size,
                    logsCount = parsed.activityLogs.size,
                    sizeBytes = file.length()
                )
            } catch (_: Exception) {
                LocalBackupMeta()
            }
        }

    suspend fun readInternalSnapshotJson(): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val file = snapshotFile()
                if (!file.exists()) {
                    return@withContext Result.failure(IllegalStateException("No phone snapshot saved yet."))
                }
                Result.success(file.readText(Charsets.UTF_8))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun writeToUri(uri: Uri, json: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                appContext.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                } ?: return@withContext Result.failure(IllegalStateException("Could not open destination file"))
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun readFromUri(uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val content = appContext.contentResolver.openInputStream(uri)?.use { input ->
                    input.bufferedReader(Charsets.UTF_8).readText()
                } ?: return@withContext Result.failure(IllegalStateException("Could not read selected file"))
                Result.success(content)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun createShareableCloudFileUri(snapshot: BackupSnapshot): Result<Uri> =
        withContext(Dispatchers.IO) {
            try {
                val dir = File(appContext.filesDir, "backups")
                if (!dir.exists()) dir.mkdirs()
                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date(snapshot.exportedAtMs))
                val shareFile = File(dir, "battlezone9t_cloud_backup_$stamp.json")
                // Keep snapshot folder clean by removing older share copies
                dir.listFiles { f -> f.name.startsWith("battlezone9t_cloud_backup_") && f.name != shareFile.name }
                    ?.forEach { it.delete() }
                shareFile.writeText(snapshot.json, Charsets.UTF_8)
                BackupManager.dataChanged(appContext.packageName)
                val contentUri = FileProvider.getUriForFile(
                    appContext,
                    "${appContext.packageName}.fileprovider",
                    shareFile
                )
                Result.success(contentUri)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
