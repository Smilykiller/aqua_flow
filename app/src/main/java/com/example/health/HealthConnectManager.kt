package com.example.health

import android.content.Context
import android.os.Build
import android.util.Log
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Volume
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

object HealthConnectManager {
    private const val TAG = "HealthConnectManager"

    val PERMISSIONS = setOf(
        HealthPermission.getReadPermission(HydrationRecord::class),
        HealthPermission.getWritePermission(HydrationRecord::class)
    )

    fun isSupported(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
    }

    fun getAvailabilityStatus(context: Context): Int {
        if (!isSupported()) return HealthConnectClient.SDK_UNAVAILABLE
        return try {
            HealthConnectClient.getSdkStatus(context)
        } catch (_: Exception) {
            HealthConnectClient.SDK_UNAVAILABLE
        }
    }

    fun isAvailable(context: Context): Boolean {
        return getAvailabilityStatus(context) == HealthConnectClient.SDK_AVAILABLE
    }

    private fun getClient(context: Context): HealthConnectClient? {
        if (!isAvailable(context)) return null
        return try {
            HealthConnectClient.getOrCreate(context)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create HealthConnectClient", e)
            null
        }
    }

    suspend fun hasPermissions(context: Context): Boolean {
        val client = getClient(context) ?: return false
        return try {
            val granted = client.permissionController.getGrantedPermissions()
            granted.containsAll(PERMISSIONS)
        } catch (e: Exception) {
            Log.e(TAG, "Error checking Health Connect permissions", e)
            false
        }
    }

    suspend fun writeHydrationRecord(
        context: Context,
        amountMl: Int,
        timestamp: Long = System.currentTimeMillis()
    ): Boolean {
        if (amountMl <= 0) return false
        val client = getClient(context) ?: return false

        return try {
            if (!hasPermissions(context)) {
                Log.d(TAG, "Health Connect permissions missing. Record not written.")
                return false
            }

            val zoneOffset = ZoneId.systemDefault().rules.getOffset(Instant.ofEpochMilli(timestamp))
            val startTime = Instant.ofEpochMilli(timestamp)
            val endTime = startTime.plus(1, ChronoUnit.SECONDS)

            val record = HydrationRecord(
                startTime = startTime,
                startZoneOffset = zoneOffset,
                endTime = endTime,
                endZoneOffset = zoneOffset,
                volume = Volume.milliliters(amountMl.toDouble())
            )

            client.insertRecords(listOf(record))
            Log.d(TAG, "Successfully wrote $amountMl mL hydration record to Health Connect.")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to write hydration record to Health Connect", e)
            false
        }
    }

    suspend fun readTodayHydrationTotalMl(context: Context): Int {
        val client = getClient(context) ?: return 0

        return try {
            if (!hasPermissions(context)) return 0

            val zoneId = ZoneId.systemDefault()
            val startOfDay = LocalDate.now().atStartOfDay(zoneId).toInstant()
            val endOfDay = Instant.now()

            val request = ReadRecordsRequest(
                recordType = HydrationRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startOfDay, endOfDay)
            )

            val response = client.readRecords(request)
            val totalMl = response.records.sumOf { it.volume.inMilliliters }.toInt()
            Log.d(TAG, "Read $totalMl mL hydration from Health Connect today across ${response.records.size} records.")
            totalMl
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read hydration records from Health Connect", e)
            0
        }
    }
}
