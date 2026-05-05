package com.grindcred.steps.data.health

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.grindcred.steps.utils.extensions.DateTimeUtils
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

/**
 * Centralized manager for all Health Connect interactions.
 * Handles availability checks, permission management, and data retrieval.
 * All public methods are designed to never throw — they return sealed results instead.
 */
class HealthConnectManager(private val context: Context) {

    companion object {
        private const val TAG = "HealthConnectManager"

        // Health Connect package names
        private const val HEALTH_CONNECT_PACKAGE = "com.google.android.apps.healthdata"
        private const val GOOGLE_FIT_PACKAGE = "com.google.android.apps.fitness"

        // Play Store base URI
        private const val PLAY_STORE_URI = "https://play.google.com/store/apps/details?id="

        /** The set of permissions this app requires. */
        val REQUIRED_PERMISSIONS = setOf(
            HealthPermission.getReadPermission(StepsRecord::class)
        )
    }

    // ─── Availability ────────────────────────────────────────────────

    /**
     * Sealed class representing Health Connect availability states.
     */
    sealed class AvailabilityStatus {
        /** HC is installed and ready to use. */
        data object Available : AvailabilityStatus()

        /** HC is not installed but can be installed from Play Store. */
        data object NotInstalled : AvailabilityStatus()

        /** HC is not supported on this device at all. */
        data class NotSupported(val reason: String) : AvailabilityStatus()
    }

    /**
     * Checks whether Health Connect is available on this device.
     * Never throws.
     */
    fun checkAvailability(): AvailabilityStatus {
        return try {
            val status = HealthConnectClient.getSdkStatus(context)
            Log.d(TAG, "Health Connect SDK status: $status")

            when (status) {
                HealthConnectClient.SDK_AVAILABLE -> {
                    Log.i(TAG, "Health Connect is available")
                    AvailabilityStatus.Available
                }
                HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> {
                    Log.w(TAG, "Health Connect provider update required")
                    AvailabilityStatus.NotInstalled
                }
                HealthConnectClient.SDK_UNAVAILABLE -> {
                    // On Android 14+, HC is built-in; this shouldn't happen
                    if (Build.VERSION.SDK_INT >= 34) {
                        Log.w(TAG, "HC reports unavailable on API 34+ — treating as needs update")
                        AvailabilityStatus.NotInstalled
                    } else {
                        Log.w(TAG, "Health Connect is not installed")
                        AvailabilityStatus.NotInstalled
                    }
                }
                else -> {
                    Log.e(TAG, "Unknown SDK status: $status")
                    AvailabilityStatus.NotSupported("Unknown status ($status)")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error checking Health Connect availability", e)
            AvailabilityStatus.NotSupported(e.localizedMessage ?: "Unknown error")
        }
    }

    /**
     * Returns a Health Connect client instance, or null if unavailable.
     * Explicitly passes the provider package name for OEM compatibility.
     */
    private fun getClient(): HealthConnectClient? {
        return try {
            HealthConnectClient.getOrCreate(context, HEALTH_CONNECT_PACKAGE)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create HealthConnectClient with explicit provider, trying default", e)
            try {
                HealthConnectClient.getOrCreate(context)
            } catch (e2: Exception) {
                Log.e(TAG, "Failed to create HealthConnectClient with default provider", e2)
                null
            }
        }
    }

    // ─── Permissions ─────────────────────────────────────────────────

    /**
     * Checks if all required permissions are already granted.
     * Returns false on any error (safe fallback).
     */
    suspend fun hasAllPermissions(): Boolean {
        return try {
            val client = getClient() ?: return false
            val granted = client.permissionController.getGrantedPermissions()
            val hasAll = REQUIRED_PERMISSIONS.all { it in granted }
            Log.d(TAG, "Permissions check — required: $REQUIRED_PERMISSIONS, granted: $granted, hasAll: $hasAll")
            hasAll
        } catch (e: Exception) {
            Log.e(TAG, "Error checking permissions", e)
            false
        }
    }

    /**
     * Creates the permission request contract for use with ActivityResultLauncher.
     * Explicitly passes the provider package name for Samsung / OEM compatibility.
     */
    fun createPermissionContract() =
        PermissionController.createRequestPermissionResultContract(HEALTH_CONNECT_PACKAGE)

    // ─── Step Data ───────────────────────────────────────────────────

    /**
     * Sealed class for step fetch results.
     */
    sealed class StepsResult {
        data class Success(val count: Long, val lastUpdated: String) : StepsResult()
        data class Error(val message: String) : StepsResult()
    }

    /**
     * Fetches today's aggregated step count.
     * Uses [AggregateRequest] to avoid double-counting across overlapping records.
     * Never throws — wraps all errors in [StepsResult.Error].
     */
    suspend fun fetchTodaySteps(): StepsResult {
        return try {
            val client = getClient()
                ?: return StepsResult.Error("Health Connect is not available on this device.")

            // Verify permissions first
            if (!hasAllPermissions()) {
                return StepsResult.Error("Step reading permission has not been granted.")
            }

            val startOfDay = DateTimeUtils.startOfToday()
            val now = DateTimeUtils.now()

            Log.d(TAG, "Fetching steps from $startOfDay to $now")

            val response = client.aggregate(
                AggregateRequest(
                    metrics = setOf(StepsRecord.COUNT_TOTAL),
                    timeRangeFilter = TimeRangeFilter.between(startOfDay, now)
                )
            )

            val totalSteps = response[StepsRecord.COUNT_TOTAL] ?: 0L
            val lastUpdated = DateTimeUtils.lastUpdatedString()

            Log.i(TAG, "Steps fetched successfully: $totalSteps")
            StepsResult.Success(count = totalSteps, lastUpdated = lastUpdated)
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException fetching steps — permissions may have been revoked", e)
            StepsResult.Error("Permission was revoked. Please grant step-reading permission again.")
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching steps", e)
            StepsResult.Error("Could not read steps: ${e.localizedMessage ?: "Unknown error"}")
        }
    }

    // ─── Weekly Step Data ────────────────────────────────────────────

    /**
     * Sealed class for weekly step fetch results.
     */
    sealed class WeeklyStepsResult {
        data class Success(val dailySteps: Map<String, Long>) : WeeklyStepsResult()
        data class Error(val message: String) : WeeklyStepsResult()
    }

    /**
     * Fetches aggregated step counts for each day of the current ISO week (Mon–Sun).
     * Returns a map of date strings (yyyy-MM-dd) to step counts.
     * Never throws — wraps all errors in [WeeklyStepsResult.Error].
     */
    suspend fun fetchWeeklySteps(): WeeklyStepsResult {
        return try {
            val client = getClient()
                ?: return WeeklyStepsResult.Error("Health Connect is not available on this device.")

            if (!hasAllPermissions()) {
                return WeeklyStepsResult.Error("Step reading permission has not been granted.")
            }

            val today = LocalDate.now()
            val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val zone = ZoneId.systemDefault()
            val dateFormat = DateTimeFormatter.ISO_LOCAL_DATE

            val dailySteps = mutableMapOf<String, Long>()

            for (dayOffset in 0..6) {
                val day = monday.plusDays(dayOffset.toLong())
                // Don't query future days
                if (day.isAfter(today)) {
                    dailySteps[day.format(dateFormat)] = 0L
                    continue
                }

                val dayStart = day.atStartOfDay(zone).toInstant()
                val dayEnd = if (day == today) {
                    DateTimeUtils.now()
                } else {
                    day.plusDays(1).atStartOfDay(zone).toInstant()
                }

                try {
                    val response = client.aggregate(
                        AggregateRequest(
                            metrics = setOf(StepsRecord.COUNT_TOTAL),
                            timeRangeFilter = TimeRangeFilter.between(dayStart, dayEnd)
                        )
                    )
                    val steps = response[StepsRecord.COUNT_TOTAL] ?: 0L
                    dailySteps[day.format(dateFormat)] = steps
                    Log.d(TAG, "Weekly steps for ${day.format(dateFormat)}: $steps")
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to fetch steps for ${day.format(dateFormat)}", e)
                    dailySteps[day.format(dateFormat)] = 0L
                }
            }

            Log.i(TAG, "Weekly steps fetched: $dailySteps")
            WeeklyStepsResult.Success(dailySteps = dailySteps)
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException fetching weekly steps", e)
            WeeklyStepsResult.Error("Permission was revoked. Please grant step-reading permission again.")
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching weekly steps", e)
            WeeklyStepsResult.Error("Could not read weekly steps: ${e.localizedMessage ?: "Unknown error"}")
        }
    }

    // ─── Intents ─────────────────────────────────────────────────────

    /**
     * Returns an intent to open or install Health Connect from Play Store.
     */
    fun healthConnectInstallIntent(): Intent {
        return playStoreIntent(HEALTH_CONNECT_PACKAGE)
    }

    /**
     * Returns an intent to open or install Google Fit from Play Store.
     */
    fun googleFitInstallIntent(): Intent {
        return playStoreIntent(GOOGLE_FIT_PACKAGE)
    }

    /**
     * Returns true if Google Fit is installed.
     */
    fun isGoogleFitInstalled(): Boolean {
        return try {
            context.packageManager.getPackageInfo(GOOGLE_FIT_PACKAGE, 0)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun playStoreIntent(packageName: String): Intent {
        return try {
            // Try the Play Store app first
            Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } catch (_: Exception) {
            // Fallback to browser
            Intent(Intent.ACTION_VIEW, Uri.parse("$PLAY_STORE_URI$packageName")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    /**
     * Returns an intent that opens Health Connect's permission management screen
     * for THIS app. Works on both Android 14+ (framework HC) and older (APK HC).
     * This is the reliable fallback when the contract-based permission request
     * returns empty (e.g., user denied previously, or OEM quirks).
     */
    fun manageHealthPermissionsIntent(): Intent {
        val action = if (Build.VERSION.SDK_INT >= 34) {
            "android.health.connect.action.MANAGE_HEALTH_PERMISSIONS"
        } else {
            "androidx.health.ACTION_MANAGE_HEALTH_PERMISSIONS"
        }
        return Intent(action).apply {
            putExtra(Intent.EXTRA_PACKAGE_NAME, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
