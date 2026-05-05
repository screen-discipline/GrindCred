package com.grindcred.steps.service.usage

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log

object WatchdogManager {
    private const val TAG = "WatchdogManager"

    private var lastForegroundPackage: String? = null
    private var lastQueryTime: Long = 0L

    /**
     * Gets the current foreground package reliably using UsageEvents.
     * Uses a time cursor to ensure no events are dropped between polling cycles.
     */
    fun getForegroundPackage(context: Context): String? {
        try {
            val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                ?: return lastForegroundPackage

            val endTime = System.currentTimeMillis()
            var beginTime = lastQueryTime
            
            // If it's the first run or we haven't checked in over 10 minutes, look back 5 minutes
            if (beginTime == 0L || (endTime - beginTime) > 1000 * 60 * 10) {
                beginTime = endTime - 1000 * 60 * 5
            } else {
                // Look back with a 1000ms overlap to prevent missing edge events during CPU jitter
                beginTime -= 1000
            }

            val usageEvents = usageStatsManager.queryEvents(beginTime, endTime)
            val event = UsageEvents.Event()
            var lastEventTime = 0L
            var foundRecentResume = false

            while (usageEvents.hasNextEvent()) {
                usageEvents.getNextEvent(event)
                if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) {
                    if (event.timeStamp >= lastEventTime) {
                        lastForegroundPackage = event.packageName
                        lastEventTime = event.timeStamp
                        foundRecentResume = true
                    }
                } else if (event.eventType == UsageEvents.Event.ACTIVITY_PAUSED) {
                    if (event.timeStamp > lastEventTime) {
                        // Don't update lastForegroundPackage on pause, just track time
                        lastEventTime = event.timeStamp
                    }
                }
            }

            // FALLBACK: Query usage stats for the last 5 seconds to catch active apps
            // that might not have triggered a fresh RESUME event in the logs yet.
            val stats = usageStatsManager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                endTime - 5000, 
                endTime
            )
            
            if (stats != null && stats.isNotEmpty()) {
                var mostRecentStats: android.app.usage.UsageStats? = null
                for (usageStats in stats) {
                    if (mostRecentStats == null || usageStats.lastTimeUsed > mostRecentStats.lastTimeUsed) {
                        mostRecentStats = usageStats
                    }
                }
                
                mostRecentStats?.let {
                    // Only update if this is truly more recent than what we found in events
                    if (it.lastTimeUsed > lastEventTime) {
                        lastForegroundPackage = it.packageName
                    }
                }
            }

            lastQueryTime = endTime
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching foreground package", e)
        }
        return lastForegroundPackage
    }

    /**
     * Reliably identifies the current default home launcher package.
     */
    fun getLauncherPackage(context: Context): String? {
        return try {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
            }
            val resolveInfo = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.resolveActivity(
                    intent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            }
            resolveInfo?.activityInfo?.packageName
        } catch (e: Exception) {
            Log.e(TAG, "Failed to resolve launcher package", e)
            null
        }
    }

    /**
     * Resets the internal state to ensure fresh detection on next call.
     */
    fun reset() {
        Log.d(TAG, "Resetting watchdog state")
        lastForegroundPackage = null
        lastQueryTime = 0L
    }
}
