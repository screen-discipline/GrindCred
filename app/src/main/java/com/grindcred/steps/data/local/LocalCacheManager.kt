package com.grindcred.steps.data.local

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.grindcred.steps.model.Reward

import com.grindcred.steps.model.CachedState
import com.grindcred.steps.utils.constants.AppConstants

/**
 * Manages all persistent local state using Jetpack DataStore.
 *
 * This is the SINGLE SOURCE OF TRUTH for credits, steps, and daily progress.
 * The UI observes [stateFlow] and never reads directly from the network/API.
 *
 * Responsibilities:
 * - Persist total credits, today's steps/credits, last update date
 * - Handle first-launch bonus (60 credits, runs ONLY once)
 * - Handle daily reset (steps & earned credits reset at midnight)
 * - Provide a reactive [Flow] for the UI to collect
 */
class LocalCacheManager(private val context: Context) {

    companion object {
        private const val TAG = "LocalCacheManager"

        /**
         * Extension to create a singleton DataStore instance tied to this Context.
         */
        private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
            name = "grindcred_cache"
        )

        // ── DataStore Keys ───────────────────────────────────────
        private val KEY_TOTAL_CREDITS    = intPreferencesKey("total_credits")
        private val KEY_TODAY_STEPS      = intPreferencesKey("today_steps")
        private val KEY_TODAY_CREDITS    = intPreferencesKey("today_credits")
        private val KEY_LAST_UPDATED     = stringPreferencesKey("last_updated_date")
        private val KEY_IS_FIRST_LAUNCH  = booleanPreferencesKey("is_first_launch")
        private val KEY_MONITORED_APPS   = stringSetPreferencesKey("monitored_apps")
        private val KEY_WATCHDOG_ENABLED = booleanPreferencesKey("watchdog_enabled")
        private val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        private val KEY_ONBOARDING_SCREEN_INDEX = intPreferencesKey("onboarding_screen_index")
        private val KEY_HAS_SHOWN_WELCOME_NOTE = booleanPreferencesKey("has_shown_welcome_note")
        private val KEY_IS_LEGAL_ACCEPTED = booleanPreferencesKey("is_legal_accepted")
        private val KEY_WEEKLY_STEPS = stringPreferencesKey("weekly_steps")
        private val KEY_MANUAL_STEPS = stringPreferencesKey("manual_steps")
        private val KEY_DAILY_CREDITS = stringPreferencesKey("daily_credits")
        private val KEY_UNLOCKED_APPS = stringPreferencesKey("unlocked_apps")
        private val KEY_REWARDS = stringPreferencesKey("rewards")
        private val KEY_UNSEEN_REWARDS = stringPreferencesKey("unseen_rewards")
        private val KEY_HAS_SEEN_APP_CONTROL_HINT = booleanPreferencesKey("has_seen_app_control_hint")
        private val KEY_HAS_SEEN_WATCHDOG_HINT = booleanPreferencesKey("has_seen_watchdog_hint")
        private val KEY_HAS_SEEN_SETUP_SUCCESS_SCREEN = booleanPreferencesKey("has_seen_setup_success_screen")
        private val KEY_HAS_SENT_WELCOME_NOTIFICATION = booleanPreferencesKey("has_sent_welcome_notification")
        private val KEY_LAST_FEEDBACK_PROMPT_TIME = longPreferencesKey("last_feedback_prompt_time")
        private val KEY_LAST_FEEDBACK_CHECK_DATE = stringPreferencesKey("last_feedback_check_date")
        private val KEY_HAS_SUBMITTED_FEEDBACK_V1 = booleanPreferencesKey("has_submitted_feedback_v1")
        private val KEY_SPENT_CREDITS_TODAY = stringPreferencesKey("spent_credits_today")
        private val KEY_HAS_COMPLETED_GOOGLE_FIT_GUIDE = booleanPreferencesKey("has_completed_google_fit_guide")
        private val KEY_HAS_SEEN_SETTINGS_HINT = booleanPreferencesKey("has_seen_settings_hint")

        private val DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE  // yyyy-MM-dd
        
        private val gson = Gson()
    }

    // ── Reactive State ───────────────────────────────────────────────

    /**
     * Observable flow of the full cached state.
     * The UI collects this via `collectAsState()`.
     */
    val stateFlow: Flow<CachedState> = context.dataStore.data
        .catch { e ->
            Log.e(TAG, "Error reading DataStore", e)
            emit(emptyPreferences())
        }
        .map { prefs ->
            CachedState(
                totalCredits    = prefs[KEY_TOTAL_CREDITS]   ?: 0,
                todaySteps      = prefs[KEY_TODAY_STEPS]     ?: 0,
                todayCredits    = prefs[KEY_TODAY_CREDITS]   ?: 0,
                lastUpdatedDate = prefs[KEY_LAST_UPDATED]    ?: "",
                isFirstLaunch   = prefs[KEY_IS_FIRST_LAUNCH] ?: true,
                monitoredApps   = prefs[KEY_MONITORED_APPS]  ?: emptySet(),
                isWatchdogEnabled = prefs[KEY_WATCHDOG_ENABLED] ?: false,
                onboardingCompleted = prefs[KEY_ONBOARDING_COMPLETED] ?: false,
                onboardingScreenIndex = prefs[KEY_ONBOARDING_SCREEN_INDEX] ?: 0,
                weeklySteps = parseWeeklySteps(prefs[KEY_WEEKLY_STEPS] ?: ""),
                manualSteps = parseWeeklySteps(prefs[KEY_MANUAL_STEPS] ?: ""),
                dailyCredits = parseWeeklySteps(prefs[KEY_DAILY_CREDITS] ?: ""),
                unlockedApps = parseUnlockedApps(prefs[KEY_UNLOCKED_APPS] ?: ""),
                hasShownWelcomeNote = prefs[KEY_HAS_SHOWN_WELCOME_NOTE] ?: false,
                isLegalAccepted = prefs[KEY_IS_LEGAL_ACCEPTED] ?: false,
                rewards = parseRewards(prefs[KEY_REWARDS] ?: ""),
                unseenRewards = parseRewards(prefs[KEY_UNSEEN_REWARDS] ?: ""),
                hasSeenAppControlHint = prefs[KEY_HAS_SEEN_APP_CONTROL_HINT] ?: false,
                hasSeenWatchdogHint = prefs[KEY_HAS_SEEN_WATCHDOG_HINT] ?: false,
                hasSeenSetupSuccessScreen = prefs[KEY_HAS_SEEN_SETUP_SUCCESS_SCREEN] ?: false,
                hasSentWelcomeNotification = prefs[KEY_HAS_SENT_WELCOME_NOTIFICATION] ?: false,
                lastFeedbackPromptTime = prefs[KEY_LAST_FEEDBACK_PROMPT_TIME] ?: 0L,
                lastFeedbackCheckDate = prefs[KEY_LAST_FEEDBACK_CHECK_DATE] ?: "",
                hasSubmittedFeedbackV1 = prefs[KEY_HAS_SUBMITTED_FEEDBACK_V1] ?: false,
                spentCreditsToday = parseWeeklySteps(prefs[KEY_SPENT_CREDITS_TODAY] ?: ""),
                hasCompletedGoogleFitGuide = prefs[KEY_HAS_COMPLETED_GOOGLE_FIT_GUIDE] ?: false,
                hasSeenSettingsHint = prefs[KEY_HAS_SEEN_SETTINGS_HINT] ?: false
            )
        }

    // ── Initialization ───────────────────────────────────────────────

    /**
     * Called once at app startup. Handles:
     * 1. First-launch bonus (60 credits)
     * 2. Daily reset if the date has changed
     *
     * Safe to call multiple times — bonus runs only once.
     */
    suspend fun initialize() {
        try {
            val current = context.dataStore.data.first()
            val isFirst = current[KEY_IS_FIRST_LAUNCH] ?: true

            // ── First-launch bonus ───────────────────────────────
            if (isFirst) {
                Log.i(TAG, "First launch detected — granting ${AppConstants.FIRST_LAUNCH_BONUS} bonus credits")
                context.dataStore.edit { prefs ->
                    val existing = prefs[KEY_TOTAL_CREDITS] ?: 0
                    prefs[KEY_TOTAL_CREDITS]   = existing + AppConstants.FIRST_LAUNCH_BONUS
                    prefs[KEY_IS_FIRST_LAUNCH] = false
                    prefs[KEY_LAST_UPDATED]    = todayString()
                }
            }

            // ── Onboarding reset ────────────────────────────────
            context.dataStore.edit { prefs ->
                val isCompleted = prefs[KEY_ONBOARDING_COMPLETED] ?: false
                if (!isCompleted) {
                    Log.i(TAG, "Onboarding not completed — resetting screen index to 0 for fresh start")
                    prefs[KEY_ONBOARDING_SCREEN_INDEX] = 0
                }
            }

            // ── Daily reset ──────────────────────────────────────
            checkAndResetDaily()
        } catch (e: Exception) {
            Log.e(TAG, "Error during initialization", e)
        }
    }

    // ── Daily Reset ──────────────────────────────────────────────────

    /**
     * If today's date differs from [KEY_LAST_UPDATED], reset today's
     * steps and earned credits to zero. Total balance is preserved.
     */
    private suspend fun checkAndResetDaily() {
        try {
            val current = context.dataStore.data.first()
            val lastDate = current[KEY_LAST_UPDATED] ?: ""
            val today = todayString()

            if (lastDate != today) {
                Log.i(TAG, "Date changed ($lastDate → $today) — resetting daily values")
                context.dataStore.edit { prefs ->
                    prefs[KEY_TODAY_STEPS]   = 0
                    prefs[KEY_TODAY_CREDITS] = 0
                    prefs[KEY_SPENT_CREDITS_TODAY] = ""
                    prefs[KEY_LAST_UPDATED]  = today
                }
            } else {
                Log.d(TAG, "Same day ($today) — no reset needed")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error during daily reset check", e)
        }
    }

    // ── Step & Credit Update ─────────────────────────────────────────

    /**
     * Called when new step data is fetched from Health Connect.
     */
    suspend fun updateSteps(rawSteps: Long) {
        try {
            // Ensure daily reset first
            checkAndResetDaily()

            val today = todayString()
            Log.d(TAG, "updateSteps: rawHC=$rawSteps for $today")

            context.dataStore.edit { prefs ->
                val manualStepsMap = parseWeeklySteps(prefs[KEY_MANUAL_STEPS] ?: "")
                val todayManual = manualStepsMap[today] ?: 0
                val totalSteps = (rawSteps + todayManual).coerceAtLeast(0)

                // Update steps tracking
                prefs[KEY_TODAY_STEPS] = rawSteps.coerceAtLeast(0).toInt()
                
                // Recalculate credits
                recalculateCreditsForDate(prefs, today, totalSteps.toInt())

                prefs[KEY_LAST_UPDATED] = today
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error updating steps in cache", e)
        }
    }

    /**
     * Internal helper to calculate earned credits for a specific date (based on total steps)
     * and update the total balance accordingly.
     * Uses [KEY_DAILY_CREDITS] map as a reference to calculate the delta correctly.
     */
    private fun recalculateCreditsForDate(prefs: MutablePreferences, date: String, totalSteps: Int) {
        val earnedSteps = totalSteps.coerceAtLeast(0)
        val newEarnedCredits = (earnedSteps / AppConstants.STEPS_PER_CREDIT_BLOCK) * AppConstants.CREDITS_PER_BLOCK
        
        val dailyCreditsMap = parseWeeklySteps(prefs[KEY_DAILY_CREDITS] ?: "").toMutableMap()
        val prevEarnedForDate = dailyCreditsMap[date] ?: 0
        
        // Delta must be positive (we never take away credits if steps decrease due to sync issues)
        val delta = (newEarnedCredits - prevEarnedForDate).coerceAtLeast(0)
        
        if (delta > 0) {
            val totalCredits = prefs[KEY_TOTAL_CREDITS] ?: 0
            prefs[KEY_TOTAL_CREDITS] = totalCredits + delta
            Log.i(TAG, "Awarded $delta credits for $date. New total: ${totalCredits + delta}")
        }
        
        // Update the daily credits tracking map
        dailyCreditsMap[date] = newEarnedCredits
        prefs[KEY_DAILY_CREDITS] = serializeWeeklySteps(dailyCreditsMap)
        
        // If it's today, we also update the dedicated today_credits key for fast UI feedback
        if (date == todayString()) {
            prefs[KEY_TODAY_CREDITS] = newEarnedCredits
        }
        
        checkAndAwardMilestones(prefs, date, totalSteps)
    }

    /**
     * Checks if the total steps for the given date have crossed any milestones.
     * Milestones: Bronze (2500), Silver (5000), Gold (10000)
     */
    private fun checkAndAwardMilestones(prefs: MutablePreferences, date: String, totalSteps: Int) {
        val currentRewardsStr = prefs[KEY_REWARDS] ?: ""
        val rewardsList = parseRewards(currentRewardsStr).toMutableList()
        
        val currentUnseenStr = prefs[KEY_UNSEEN_REWARDS] ?: ""
        val unseenList = parseRewards(currentUnseenStr).toMutableList()

        var newRewardsAdded = false
        for ((milestone, tier) in AppConstants.REWARD_MILESTONES) {
            if (totalSteps >= milestone) {
                val rewardId = "${date}_$milestone"
                val alreadyAwarded = rewardsList.any { it.id == rewardId }
                
                if (!alreadyAwarded) {
                    val newReward = Reward(rewardId, milestone, System.currentTimeMillis(), tier)
                    rewardsList.add(newReward)
                    unseenList.add(newReward)
                    newRewardsAdded = true
                    Log.i(TAG, "Awarded new milestone: $rewardId ($tier)")
                }
            }
        }
        
        if (newRewardsAdded) {
            prefs[KEY_REWARDS] = serializeRewards(rewardsList)
            prefs[KEY_UNSEEN_REWARDS] = serializeRewards(unseenList)
        }
    }

    // ── Monitored Apps ───────────────────────────────────────────────

    /**
     * Adds a package name to the set of monitored apps.
     */
    suspend fun addMonitoredApp(packageName: String) {
        try {
            context.dataStore.edit { prefs ->
                val currentSet = prefs[KEY_MONITORED_APPS] ?: emptySet()
                prefs[KEY_MONITORED_APPS] = currentSet + packageName
                Log.i(TAG, "Added monitored app: $packageName")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to add monitored app $packageName", e)
        }
    }

    /**
     * Removes a package name from the set of monitored apps.
     */
    suspend fun removeMonitoredApp(packageName: String) {
        try {
            context.dataStore.edit { prefs ->
                val currentSet = prefs[KEY_MONITORED_APPS] ?: emptySet()
                prefs[KEY_MONITORED_APPS] = currentSet - packageName
                Log.i(TAG, "Removed monitored app: $packageName")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to remove monitored app $packageName", e)
        }
    }

    // ── Watchdog & Credits Control ───────────────────────────────────────────────

    /**
     * Deducts credits from the total balance atomically.
     * Returns true if successful, false if insufficient funds.
     */
    suspend fun deductCredits(amount: Int, packageName: String? = null): Boolean {
        var success = false
        try {
            context.dataStore.edit { prefs ->
                val currentTotal = prefs[KEY_TOTAL_CREDITS] ?: 0
                if (currentTotal >= amount) {
                    prefs[KEY_TOTAL_CREDITS] = currentTotal - amount
                    
                    // Track spending per app if packageName provided
                    if (packageName != null) {
                        val spentMap = parseWeeklySteps(prefs[KEY_SPENT_CREDITS_TODAY] ?: "").toMutableMap()
                        val currentSpent = spentMap[packageName] ?: 0
                        spentMap[packageName] = currentSpent + amount
                        prefs[KEY_SPENT_CREDITS_TODAY] = serializeWeeklySteps(spentMap)
                    }
                    
                    success = true
                    Log.i(TAG, "Deducted $amount credits. New balance: ${currentTotal - amount}")
                } else {
                    Log.w(TAG, "Insufficient credits to deduct $amount. Current: $currentTotal")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to deduct credits", e)
        }
        return success
    }

    /**
     * Sets the Watchdog ON/OFF state.
     */
    suspend fun setWatchdogState(enabled: Boolean) {
        try {
            context.dataStore.edit { prefs ->
                prefs[KEY_WATCHDOG_ENABLED] = enabled
                Log.i(TAG, "Watchdog enabled set to: $enabled")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update watchdog state", e)
        }
    }

    /**
     * Unlocks an app for a specific duration.
     * @param packageName The package name of the app to unlock.
     * @param durationMinutes The duration in minutes to allow access.
     */
    suspend fun unlockApp(packageName: String, durationMinutes: Int) {
        try {
            context.dataStore.edit { prefs ->
                val currentUnlocked = parseUnlockedApps(prefs[KEY_UNLOCKED_APPS] ?: "").toMutableMap()
                val expiryTime = System.currentTimeMillis() + (durationMinutes * 60 * 1000)
                currentUnlocked[packageName] = expiryTime
                prefs[KEY_UNLOCKED_APPS] = serializeUnlockedApps(currentUnlocked)
                Log.i(TAG, "Unlocked app $packageName until $expiryTime ($durationMinutes minutes)")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to unlock app $packageName", e)
        }
    }

    // ── Onboarding ───────────────────────────────────────────────────

    /**
     * Updates the current onboarding screen index.
     */
    suspend fun updateOnboardingScreen(index: Int) {
        try {
            context.dataStore.edit { prefs ->
                prefs[KEY_ONBOARDING_SCREEN_INDEX] = index
                Log.i(TAG, "Onboarding screen updated to index: $index")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update onboarding screen index", e)
        }
    }

    /**
     * Marks onboarding as completed.
     */
    suspend fun completeOnboarding() {
        try {
            context.dataStore.edit { prefs ->
                prefs[KEY_ONBOARDING_COMPLETED] = true
                Log.i(TAG, "Onboarding marked as completed")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to complete onboarding", e)
        }
    }

    /**
     * Marks the first-time welcome note as shown so it won't appear again.
     */
    suspend fun markWelcomeNoteShown() {
        try {
            context.dataStore.edit { prefs ->
                prefs[KEY_HAS_SHOWN_WELCOME_NOTE] = true
                Log.i(TAG, "Welcome note marked as shown")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to mark welcome note as shown", e)
        }
    }

    /**
     * Marks the App Control discovery hint as shown.
     */
    suspend fun markAppControlHintShown() {
        try {
            context.dataStore.edit { prefs ->
                prefs[KEY_HAS_SEEN_APP_CONTROL_HINT] = true
                Log.i(TAG, "App Control hint marked as shown")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to mark App Control hint as shown", e)
        }
    }

    /**
     * Marks the Watchdog toggle discovery hint as shown.
     */
    suspend fun markWatchdogHintShown() {
        try {
            context.dataStore.edit { prefs ->
                prefs[KEY_HAS_SEEN_WATCHDOG_HINT] = true
                Log.i(TAG, "Watchdog hint marked as shown")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to mark Watchdog hint as shown", e)
        }
    }

    /**
     * Marks the Settings side-bar discovery hint as shown.
     */
    suspend fun markSettingsHintShown() {
        try {
            context.dataStore.edit { prefs ->
                prefs[KEY_HAS_SEEN_SETTINGS_HINT] = true
                Log.i(TAG, "Settings hint marked as shown")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to mark Settings hint as shown", e)
        }
    }

    /**
     * Marks the Setup Success Screen as shown.
     */
    suspend fun markSetupSuccessScreenShown() {
        try {
            context.dataStore.edit { prefs ->
                prefs[KEY_HAS_SEEN_SETUP_SUCCESS_SCREEN] = true
                Log.i(TAG, "Setup Success screen marked as shown")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to mark Setup Success screen as shown", e)
        }
    }

    /**
     * Marks the Google Fit Guide as completed.
     */
    suspend fun markGoogleFitGuideCompleted() {
        try {
            context.dataStore.edit { prefs ->
                prefs[KEY_HAS_COMPLETED_GOOGLE_FIT_GUIDE] = true
                Log.i(TAG, "Google Fit Guide marked as completed")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to mark Google Fit Guide as completed", e)
        }
    }

    /**
     * Marks the one-time welcome notification as sent.
     */
    suspend fun markWelcomeNotificationSent() {
        try {
            context.dataStore.edit { prefs ->
                prefs[KEY_HAS_SENT_WELCOME_NOTIFICATION] = true
                Log.i(TAG, "Welcome notification marked as sent")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to mark Welcome notification as sent", e)
        }
    }

    /**
     * Marks legal terms as accepted.
     */
    suspend fun acceptLegal() {
        try {
            context.dataStore.edit { prefs ->
                prefs[KEY_IS_LEGAL_ACCEPTED] = true
                Log.i(TAG, "Legal terms marked as accepted")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to mark legal terms as accepted", e)
        }
    }

    // ── Feedback ─────────────────────────────────────────────────────

    /**
     * Updates the timestamp of the last feedback prompt.
     */
    suspend fun updateLastFeedbackPromptTime(timestamp: Long) {
        try {
            context.dataStore.edit { prefs ->
                prefs[KEY_LAST_FEEDBACK_PROMPT_TIME] = timestamp
                Log.i(TAG, "Last feedback prompt time updated: $timestamp")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update last feedback prompt time", e)
        }
    }

    /**
     * Updates the date of the last feedback prompt check.
     */
    suspend fun updateLastFeedbackCheckDate(date: String) {
        try {
            context.dataStore.edit { prefs ->
                prefs[KEY_LAST_FEEDBACK_CHECK_DATE] = date
                Log.i(TAG, "Last feedback check date updated: $date")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update last feedback check date", e)
        }
    }

    /**
     * Marks feedback as submitted for version 1.0.
     */
    suspend fun markFeedbackSubmittedV1() {
        try {
            context.dataStore.edit { prefs ->
                prefs[KEY_HAS_SUBMITTED_FEEDBACK_V1] = true
                Log.i(TAG, "Feedback marked as submitted for V1")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to mark feedback submitted", e)
        }
    }

    // ── Weekly Steps ─────────────────────────────────────────────────

    /**
     * Saves weekly steps data. The map keys are date strings (yyyy-MM-dd),
     * values are step counts.
     */
    suspend fun saveWeeklySteps(data: Map<String, Int>) {
        try {
            val serialized = serializeWeeklySteps(data)
            context.dataStore.edit { prefs ->
                prefs[KEY_WEEKLY_STEPS] = serialized
            }
            Log.d(TAG, "Saved weekly steps: $serialized")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save weekly steps", e)
        }
    }

    // ── Manual Steps ─────────────────────────────────────────────────

    /**
     * Saves manual step entry for the given date and adds it to the existing total.
     * @param date Date string in yyyy-MM-dd format
     * @param steps Step count to add
     */
    suspend fun saveManualSteps(date: String, steps: Int) {
        try {
            context.dataStore.edit { prefs ->
                // 1. Get existing manual steps
                val manualStepsMap = parseWeeklySteps(prefs[KEY_MANUAL_STEPS] ?: "").toMutableMap()
                val existingForDate = manualStepsMap[date] ?: 0
                
                // 2. Add to existing total (Pure Additive Logic)
                val newManualTotal = existingForDate + steps
                manualStepsMap[date] = newManualTotal
                prefs[KEY_MANUAL_STEPS] = serializeWeeklySteps(manualStepsMap)
                
                // 3. Calculate new credits for this date (Latest Aggregated Manual + HC)
                val today = todayString()
                val hcStepsForDate = if (date == today) {
                    prefs[KEY_TODAY_STEPS] ?: 0
                } else {
                    val weeklyHC = parseWeeklySteps(prefs[KEY_WEEKLY_STEPS] ?: "")
                    weeklyHC[date] ?: 0
                }
                
                val totalSteps = (hcStepsForDate + newManualTotal).coerceAtLeast(0)
                recalculateCreditsForDate(prefs, date, totalSteps)
                
                Log.i(TAG, "Added manual steps: rawInput=$steps, currentManualTotal=$newManualTotal, hc=$hcStepsForDate")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save manual steps", e)
        }
    }

    suspend fun clearUnseenRewards() {
        try {
            context.dataStore.edit { prefs ->
                prefs[KEY_UNSEEN_REWARDS] = ""
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to clear unseen rewards", e)
        }
    }

    /**
     * Reads the current manual steps map synchronously.
     */
    suspend fun getManualSteps(): Map<String, Int> {
        return try {
            val prefs = context.dataStore.data.first()
            parseWeeklySteps(prefs[KEY_MANUAL_STEPS] ?: "")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read manual steps", e)
            emptyMap()
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────

    private fun todayString(): String {
        return try {
            LocalDate.now().format(DATE_FORMAT)
        } catch (e: Exception) {
            Log.e(TAG, "Error formatting today's date", e)
            ""
        }
    }

    /**
     * Parses a serialized weekly steps string ("2026-04-07:1234,2026-04-08:5678")
     * back into a Map<String, Int>.
     */
    private fun parseWeeklySteps(raw: String): Map<String, Int> {
        if (raw.isBlank()) return emptyMap()
        return try {
            raw.split(",").associate { entry ->
                val (date, steps) = entry.split(":")
                date.trim() to steps.trim().toInt()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing weekly steps: $raw", e)
            emptyMap()
        }
    }

    private fun serializeWeeklySteps(data: Map<String, Int>): String {
        return data.entries.joinToString(",") { "${it.key}:${it.value}" }
    }

    private fun parseUnlockedApps(raw: String): Map<String, Long> {
        if (raw.isBlank()) return emptyMap()
        return try {
            raw.split(",").associate { entry ->
                val parts = entry.split(":")
                if (parts.size == 2) {
                    parts[0].trim() to parts[1].trim().toLong()
                } else {
                    "" to 0L
                }
            }.filter { it.key.isNotEmpty() }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing unlocked apps: $raw", e)
            emptyMap()
        }
    }

    private fun serializeUnlockedApps(data: Map<String, Long>): String {
        return data.entries.joinToString(",") { "${it.key}:${it.value}" }
    }
    
    private fun parseRewards(raw: String): List<Reward> {
        if (raw.isBlank()) return emptyList()
        return try {
            val type = object : TypeToken<List<Reward>>() {}.type
            gson.fromJson(raw, type)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse rewards: $raw", e)
            emptyList()
        }
    }

    private fun serializeRewards(list: List<Reward>): String {
        return try {
            gson.toJson(list)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to serialize rewards", e)
            ""
        }
    }
}
