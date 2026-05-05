package com.grindcred.steps.data.repository

import android.content.Context
import android.util.Log
import com.grindcred.steps.data.health.HealthConnectManager
import com.grindcred.steps.data.local.LocalCacheManager
import com.grindcred.steps.model.SyncResult
import com.grindcred.steps.utils.constants.AppConstants

/**
 * Repository that bridges Health Connect (remote data source) and
 * LocalCacheManager (local single source of truth).
 *
 * All step data flows through here:
 *   Health Connect → StepsRepository → LocalCacheManager → UI
 */
class StepsRepository(context: Context) {

    companion object {
        private const val TAG = "StepsRepository"
    }

    val healthConnectManager = HealthConnectManager(context)
    val cacheManager = LocalCacheManager(context)

    /**
     * Initializes the cache: first-launch bonus + daily reset.
     * Safe to call multiple times.
     */
    suspend fun initialize() {
        try {
            cacheManager.initialize()
            Log.d(TAG, "Repository initialized")
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing repository", e)
        }
    }

    /**
     * Fetches today's steps from Health Connect and pushes
     * the result into the local cache.
     *
     * Returns a [SyncResult] indicating success or a user-facing error message.
     */
    suspend fun syncSteps(): SyncResult {
        return try {
            Log.d(TAG, "Syncing steps from Health Connect…")

            when (val result = healthConnectManager.fetchTodaySteps()) {
                is HealthConnectManager.StepsResult.Success -> {
                    Log.i(TAG, "HC returned ${result.count} steps — updating cache")
                    cacheManager.updateSteps(result.count)
                    SyncResult.Success
                }
                is HealthConnectManager.StepsResult.Error -> {
                    Log.e(TAG, "HC error: ${result.message}")
                    SyncResult.Error(result.message)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error during sync", e)
            SyncResult.Error("Sync failed: ${e.localizedMessage ?: "Unknown error"}")
        }
    }

    /**
     * Adds manual activity.
     * @param date The date for the entry
     * @param amount Minutes if isMinutes is true, otherwise raw steps
     * @param isMinutes If true, amount is converted using STEPS_PER_MINUTE
     */
    suspend fun addManualSteps(date: String, amount: Int, isMinutes: Boolean): SyncResult {
        return try {
            val steps = if (isMinutes) {
                amount * AppConstants.STEPS_PER_MINUTE
            } else {
                amount
            }
            
            Log.i(TAG, "Adding manual activity: input=$amount, isMinutes=$isMinutes -> steps=$steps for $date")
            
            cacheManager.saveManualSteps(date, steps)
            
            // Re-sync/merge weekly to reflect the new manual data
            mergeAndSaveWeeklySteps()
            
            SyncResult.Success
        } catch (e: Exception) {
            Log.e(TAG, "Error adding manual steps", e)
            SyncResult.Error("Failed to add manual activity: ${e.localizedMessage}")
        }
    }

    /**
     * Fetches this week's daily steps from Health Connect and pushes
     * the result into the local cache.
     *
     * Returns a [SyncResult] indicating success or a user-facing error message.
     */
    suspend fun syncWeeklySteps(): SyncResult {
        return mergeAndSaveWeeklySteps()
    }

    /**
     * Core logic to merge HC steps + manual steps and save to the weekly cache.
     */
    private suspend fun mergeAndSaveWeeklySteps(): SyncResult {
        return try {
            Log.d(TAG, "Merging HC data with manual steps…")

            // 1. Fetch from HC (current source)
            val hcResult = healthConnectManager.fetchWeeklySteps()
            val hcMap = if (hcResult is HealthConnectManager.WeeklyStepsResult.Success) {
                hcResult.dailySteps.mapValues { it.value.toInt() }
            } else {
                Log.w(TAG, "HC weekly fetch failed, using empty map for merge")
                emptyMap()
            }

            // 2. Read manual entries
            val manualMap = cacheManager.getManualSteps()

            // 3. Merge (additive)
            val allDates = (hcMap.keys + manualMap.keys).toSet()
            val mergedMap = allDates.associateWith { date ->
                (hcMap[date] ?: 0) + (manualMap[date] ?: 0)
            }

            Log.i(TAG, "Merged weekly data: $mergedMap")
            cacheManager.saveWeeklySteps(mergedMap)
            SyncResult.Success
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error during weekly merge", e)
            SyncResult.Error("Weekly update failed: ${e.localizedMessage ?: "Unknown error"}")
        }
    }
}
