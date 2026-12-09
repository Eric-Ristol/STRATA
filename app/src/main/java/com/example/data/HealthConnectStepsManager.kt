package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.CancellationException

enum class HealthConnectAvailability {
    AVAILABLE,
    UPDATE_REQUIRED,
    UNAVAILABLE
}

data class HealthConnectStepsReadResult(
    val steps: Int,
    val aggregatedSteps: Int,
    val rawBestSourceSteps: Int,
    val recordCount: Int,
    val sourceLabels: List<String>
)

data class HealthConnectStepsUiState(
    val availability: HealthConnectAvailability = HealthConnectAvailability.UNAVAILABLE,
    val hasPermission: Boolean = false,
    val isSyncing: Boolean = false,
    val lastSyncedTimeLabel: String? = null,
    val lastSyncedDateIso: String? = null,
    val lastSyncedSteps: Int? = null,
    val lastRecordCount: Int? = null,
    val lastSourceLabels: List<String> = emptyList()
)

/**
 * Pure local-day time window calculation for Health Connect queries.
 *
 * Uses the FULL local calendar day [00:00:00, nextDay 00:00:00) even for "today".
 * Why: Samsung Health writes a single full-day StepsRecord spanning 00:00–23:59 and updates it
 * continuously. Querying [00:00, now] causes Health Connect to linearly time-prorate or drop
 * full-day records, returning artificially low or 0 step counts mid-day. Querying the full
 * local day [00:00, nextDay 00:00) returns the exact cumulative total while still resetting
 * cleanly to 0 at midnight when the calendar date advances.
 */
object HealthConnectDayWindow {
    fun localBoundsForDate(
        dateIso: String,
        now: Instant = Instant.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Pair<LocalDateTime, LocalDateTime>? {
        val targetDate = runCatching { LocalDate.parse(dateIso) }.getOrNull() ?: return null
        val today = now.atZone(zoneId).toLocalDate()
        if (targetDate.isAfter(today)) {
            return null
        }
        val startOfDay = targetDate.atStartOfDay()
        val startOfNextDay = targetDate.plusDays(1).atStartOfDay()
        return startOfDay to startOfNextDay
    }

    fun instantBoundsForDate(
        dateIso: String,
        now: Instant = Instant.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Pair<Instant, Instant>? {
        val (startLocal, endLocal) = localBoundsForDate(dateIso, now, zoneId) ?: return null
        return startLocal.atZone(zoneId).toInstant() to endLocal.atZone(zoneId).toInstant()
    }

    fun friendlySourceName(packageName: String): String {
        val lower = packageName.lowercase()
        return when {
            lower.contains("shealth") || lower.contains("samsung") -> "Samsung Health"
            lower.contains("apps.fitness") -> "Google Fit"
            lower.contains("fitbit") -> "Fitbit"
            lower.contains("garmin") -> "Garmin"
            lower.contains("strava") -> "Strava"
            lower.contains("withings") -> "Withings"
            lower.contains("mi.health") || lower.contains("xiaomi") -> "Mi Fitness"
            lower == "android" || lower.contains("healthdata") -> "Phone Sensor"
            else -> packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }
    }
}

/**
 * Integrates IronMetric with Android Health Connect to pull deduplicated daily step counts
 * from Samsung Health, Google Fit, wearables, and on-device step sensors.
 */
class HealthConnectStepsManager(context: Context) {
    private val appContext = context.applicationContext

    fun checkAvailability(): HealthConnectAvailability {
        return when (HealthConnectClient.getSdkStatus(appContext, PROVIDER_PACKAGE_NAME)) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthConnectAvailability.UPDATE_REQUIRED
            else -> HealthConnectAvailability.UNAVAILABLE
        }
    }

    private fun clientOrNull(): HealthConnectClient? {
        if (checkAvailability() != HealthConnectAvailability.AVAILABLE) return null
        return runCatching { HealthConnectClient.getOrCreate(appContext) }.getOrNull()
    }

    suspend fun hasReadStepsPermission(): Boolean {
        val client = clientOrNull() ?: return false
        return try {
            val granted = client.permissionController.getGrantedPermissions()
            granted.containsAll(REQUIRED_PERMISSIONS)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Unable to query Health Connect permissions", e)
            false
        }
    }

    /**
     * Reads today's (or any past date's) step total using full local-day boundaries:
     * 1. Queries `aggregate(StepsRecord.COUNT_TOTAL)` over the full local day `[00:00, nextDay 00:00)`
     *    so Samsung Health's day-spanning records (`00:00–23:59`) are never prorated or dropped.
     * 2. Also reads raw `StepsRecord`s for the same day and computes the highest single-source total
     *    (deduplicated by `dataOrigin.packageName`) as a fallback if `aggregate()` returns 0/null
     *    or prorates due to OEM record timestamp quirks.
     */
    suspend fun readStepsForDate(
        dateIso: String,
        now: Instant = Instant.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Result<HealthConnectStepsReadResult> {
        val client = clientOrNull()
            ?: return Result.failure(IllegalStateException("Health Connect is not available on this device."))

        val localBounds = HealthConnectDayWindow.localBoundsForDate(dateIso, now, zoneId)
            ?: return Result.success(
                HealthConnectStepsReadResult(
                    steps = 0,
                    aggregatedSteps = 0,
                    rawBestSourceSteps = 0,
                    recordCount = 0,
                    sourceLabels = emptyList()
                )
            )
        val instantBounds = HealthConnectDayWindow.instantBoundsForDate(dateIso, now, zoneId)!!
        val targetDate = LocalDate.parse(dateIso)

        return try {
            val granted = client.permissionController.getGrantedPermissions()
            if (!granted.containsAll(REQUIRED_PERMISSIONS)) {
                return Result.failure(SecurityException("Health Connect Steps permission not granted."))
            }

            // 1) Full-day LocalDateTime aggregate (handles Samsung Health 00:00–23:59 records without proration)
            val localAggResponse = client.aggregate(
                AggregateRequest(
                    metrics = setOf(StepsRecord.COUNT_TOTAL),
                    timeRangeFilter = TimeRangeFilter.between(localBounds.first, localBounds.second)
                )
            )
            val localAggSteps = (localAggResponse[StepsRecord.COUNT_TOTAL] ?: 0L).coerceAtLeast(0L)

            // 2) Full-day Instant aggregate fallback (catches records written without local zone offsets)
            val instantAggSteps = if (localAggSteps > 0L) {
                localAggSteps
            } else {
                val instantAggResponse = client.aggregate(
                    AggregateRequest(
                        metrics = setOf(StepsRecord.COUNT_TOTAL),
                        timeRangeFilter = TimeRangeFilter.between(instantBounds.first, instantBounds.second)
                    )
                )
                (instantAggResponse[StepsRecord.COUNT_TOTAL] ?: 0L).coerceAtLeast(0L)
            }

            // 3) Read raw StepsRecords for diagnostics + fallback deduplicated per source package
            val rawRecords = mutableListOf<StepsRecord>()
            var pageToken: String? = null
            var pagesRead = 0
            do {
                val page = client.readRecords(
                    ReadRecordsRequest(
                        recordType = StepsRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(instantBounds.first, instantBounds.second),
                        pageToken = pageToken
                    )
                )
                rawRecords.addAll(page.records)
                pageToken = page.pageToken
                pagesRead++
            } while (pageToken != null && pagesRead < 10)

            // Keep only records whose local date matches targetDate (prevents yesterday's spillover)
            val matchingDayRecords = rawRecords.filter { rec ->
                val startZone = rec.startZoneOffset ?: zoneId
                val endZone = rec.endZoneOffset ?: zoneId
                val startDate = rec.startTime.atZone(startZone).toLocalDate()
                val endDate = rec.endTime.minusNanos(1).atZone(endZone).toLocalDate()
                startDate == targetDate || endDate == targetDate
            }

            val bySource = matchingDayRecords.groupBy { it.metadata.dataOrigin.packageName }
            val rawBestSourceSteps = bySource.values
                .maxOfOrNull { recs -> recs.sumOf { it.count.coerceAtLeast(0L) } }
                ?: 0L

            val sourceLabels = bySource.keys
                .map { HealthConnectDayWindow.friendlySourceName(it) }
                .distinct()

            val aggregatedSteps = maxOf(localAggSteps, instantAggSteps)
            val finalSteps = maxOf(aggregatedSteps, rawBestSourceSteps)
                .coerceIn(0L, 150_000L)
                .toInt()

            Log.d(
                TAG,
                "Steps sync $dateIso -> final=$finalSteps (localAgg=$localAggSteps, instantAgg=$instantAggSteps, rawBest=$rawBestSourceSteps, records=${matchingDayRecords.size}, sources=$sourceLabels)"
            )

            Result.success(
                HealthConnectStepsReadResult(
                    steps = finalSteps,
                    aggregatedSteps = aggregatedSteps.coerceIn(0L, 150_000L).toInt(),
                    rawBestSourceSteps = rawBestSourceSteps.coerceIn(0L, 150_000L).toInt(),
                    recordCount = matchingDayRecords.size,
                    sourceLabels = sourceLabels
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Failed reading steps from Health Connect for $dateIso", e)
            Result.failure(e)
        }
    }

    fun buildInstallOrUpdateIntent(): Intent {
        val uriString = "market://details?id=$PROVIDER_PACKAGE_NAME&url=healthconnect%3A%2F%2Fonboarding"
        return Intent(Intent.ACTION_VIEW).apply {
            setPackage("com.android.vending")
            data = Uri.parse(uriString)
            putExtra("overlay", true)
            putExtra("callerId", appContext.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildHealthConnectSettingsIntent(): Intent {
        return Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    companion object {
        private const val TAG = "HealthConnectSteps"
        const val PROVIDER_PACKAGE_NAME = "com.google.android.apps.healthdata"
        val REQUIRED_PERMISSIONS: Set<String> = setOf(
            HealthPermission.getReadPermission(StepsRecord::class)
        )
    }
}
