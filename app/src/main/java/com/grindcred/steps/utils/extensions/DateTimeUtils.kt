package com.grindcred.steps.utils.extensions

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

import com.grindcred.steps.utils.constants.AppConstants

/**
 * Utility class for date/time operations used across the app.
 * All methods are null-safe and handle edge cases.
 */
object DateTimeUtils {

    /**
     * Returns the [Instant] representing the start of today (midnight)
     * in the device's local time zone.
     */
    fun startOfToday(): Instant {
        return try {
            LocalDate.now()
                .atStartOfDay(ZoneId.systemDefault())
                .toInstant()
        } catch (e: Exception) {
            android.util.Log.e("DateTimeUtils", "Error getting start of today", e)
            // Fallback: approximate start of today in UTC
            Instant.now().atZone(ZoneOffset.UTC)
                .toLocalDate()
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
        }
    }

    /**
     * Returns the current [Instant].
     */
    fun now(): Instant = Instant.now()

    /**
     * Returns a human-readable "last updated" string.
     * Example: "Updated at 2:34 PM"
     */
    fun lastUpdatedString(): String {
        return try {
            val formatter = DateTimeFormatter.ofPattern("h:mm a")
            val localTime = LocalDateTime.now()
            "Updated at ${localTime.format(formatter)}"
        } catch (e: Exception) {
            android.util.Log.e("DateTimeUtils", "Error formatting time", e)
            "Updated just now"
        }
    }

    /**
     * Returns today's date formatted nicely.
     * Example: "Sunday, April 6"
     */
    fun todayFormatted(): String {
        return try {
            val formatter = DateTimeFormatter.ofPattern("EEEE, MMMM d")
            LocalDate.now().format(formatter)
        } catch (e: Exception) {
            android.util.Log.e("DateTimeUtils", "Error formatting date", e)
            "Today"
        }
    }

    /**
     * Converts credits into a human-readable usage time string.
     * Formula: Uses AppConstants UNLOCK_CREDIT_COST and UNLOCK_DURATION_MINUTES
     */
    fun formatCreditsToUsageTime(credits: Int): String {
        val totalMinutes = (credits.toFloat() / AppConstants.UNLOCK_CREDIT_COST * AppConstants.UNLOCK_DURATION_MINUTES).toInt()
        val hours = totalMinutes / 60
        val mins = totalMinutes % 60
        
        return when {
            hours > 0 -> "${hours} hr ${mins} min"
            else -> "${mins} min"
        }
    }
}
