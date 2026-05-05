package com.grindcred.steps.model

/**
 * Represents a single day's step data for the weekly chart.
 */
data class DaySteps(
    val dayLabel: String,      // "M", "T", "W", etc.
    val dateKey: String,       // "2026-04-07" (yyyy-MM-dd)
    val steps: Int,
    val isToday: Boolean,
)
