package com.grindcred.steps.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.grindcred.steps.model.CachedState
import com.grindcred.steps.model.DaySteps
import com.grindcred.steps.model.Reward
import com.grindcred.steps.model.SyncResult
import com.grindcred.steps.data.local.LocalCacheManager
import com.grindcred.steps.data.repository.StepsRepository
import com.grindcred.steps.utils.constants.AppConstants
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

/**
 * ViewModel for the Home Screen.
 *
 * Observes the local cache (single source of truth) and exposes
 * a combined UI state. Also triggers syncs from Health Connect.
 */
class HomeViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "HomeViewModel"
        private val DAY_LABELS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    }

    private val repository = StepsRepository(application)

    // ── UI State ─────────────────────────────────────────────────────

    data class HomeState(
        // From cache (source of truth)
        val totalCredits: Int = 0,
        val todaySteps: Int = 0,
        val todayCredits: Int = 0,

        // Derived
        val remainingSteps: Int = AppConstants.MAX_DAILY_STEPS,
        val remainingCredits: Int = 0,
        val smartMessage: String = "",

        // Weekly steps chart data
        val weeklySteps: List<DaySteps> = emptyList(),

        // UI meta
        val isLoading: Boolean = true,
        val isSyncing: Boolean = false,
        val errorMessage: String? = null,
        val successMessage: String? = null,
        val isWatchdogEnabled: Boolean = false,

        val rewards: List<Reward> = emptyList(),
        val unseenRewards: List<Reward> = emptyList(),
        val isManualStepsLogged: Boolean = false,
        val spentCreditsToday: Map<String, Int> = emptyMap(),
    )

    private val _state = MutableStateFlow(HomeState())
    val state: StateFlow<HomeState> = _state.asStateFlow()

    // ── Lifecycle ────────────────────────────────────────────────────

    init {
        Log.d(TAG, "init — starting initialization")

        // 1. Initialize cache (bonus + daily reset)
        viewModelScope.launch {
            try {
                repository.initialize()
            } catch (e: Exception) {
                Log.e(TAG, "Error during repository init", e)
            }
        }

        // 2. Observe the cache and map to UI state
        viewModelScope.launch {
            repository.cacheManager.stateFlow.collect { cached ->
                Log.d(TAG, "Cache updated: $cached")
                _state.update { current ->
                    mapCacheToState(cached, current)
                }
            }
        }

        // 3. Initial sync from HC (daily + weekly)
        syncSteps()
    }

    // ── Public Actions ───────────────────────────────────────────────

    /**
     * Adds manual steps/activity for a specific date.
     */
    fun addManualSteps(date: String, amount: Int, isMinutes: Boolean) {
        viewModelScope.launch {
            _state.update { it.copy(isSyncing = true, errorMessage = null, successMessage = null) }
            when (val result = repository.addManualSteps(date, amount, isMinutes)) {
                is SyncResult.Success -> {
                    val unit = if (isMinutes) "minutes" else "steps"
                    _state.update { 
                        it.copy(
                            isSyncing = false, 
                            successMessage = "Successfully added $amount $unit for $date!"
                        )
                    }
                }
                is SyncResult.Error -> {
                    _state.update { it.copy(isSyncing = false, errorMessage = result.message) }
                }
            }
        }
    }

    /**
     * Triggers a refresh: fetch steps from HC → update cache → UI reacts.
     */
    fun syncSteps() {
        if (_state.value.isSyncing) return

        Log.d(TAG, "syncSteps — starting")
        _state.update { it.copy(isSyncing = true, errorMessage = null, successMessage = null) }

        viewModelScope.launch {
            try {
                // Sync today's steps
                when (val result = repository.syncSteps()) {
                    is SyncResult.Success -> {
                        Log.i(TAG, "Daily sync successful")
                    }
                    is SyncResult.Error -> {
                        Log.e(TAG, "Daily sync error: ${result.message}")
                        _state.update {
                            it.copy(errorMessage = result.message)
                        }
                    }
                }

                when (val weeklyResult = repository.syncWeeklySteps()) {
                    is SyncResult.Success -> {
                        Log.i(TAG, "Weekly sync successful")
                    }
                    is SyncResult.Error -> {
                        Log.w(TAG, "Weekly sync error: ${weeklyResult.message}")
                        // Don't overwrite daily error if weekly fails silently
                    }
                }

                _state.update { it.copy(isSyncing = false, isLoading = false) }
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected sync error", e)
                _state.update {
                    it.copy(
                        isSyncing = false,
                        isLoading = false,
                        errorMessage = "Sync failed: ${e.localizedMessage}",
                    )
                }
            }
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun clearSuccess() {
        _state.update { it.copy(successMessage = null) }
    }



    fun clearUnseenRewards() {
        viewModelScope.launch {
            repository.cacheManager.clearUnseenRewards()
        }
    }

    // ── Mapping ──────────────────────────────────────────────────────

    private fun mapCacheToState(cached: CachedState, current: HomeState): HomeState {
        val todayDateKey = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        
        // Today's steps = automatically tracked + manually added for today
        val todayManualSteps = cached.manualSteps[todayDateKey] ?: 0
        val totalTodaySteps = cached.todaySteps + todayManualSteps
        
        val remaining = (AppConstants.MAX_DAILY_STEPS - totalTodaySteps).coerceAtLeast(0)
        
        // Remaining credits should represent the user's current total balance (what they HAVE),
        // not how much they can still earn today.
        val remainingCredits = cached.totalCredits

        val smart = buildSmartMessage(totalTodaySteps, cached.todayCredits, remaining)

        // Build weekly steps list from cached data (already merged in repository)
        val weeklyStepsList = buildWeeklyStepsList(cached.weeklySteps, cached.manualSteps)

        return current.copy(
            totalCredits    = cached.totalCredits,
            todaySteps      = totalTodaySteps,
            todayCredits    = cached.todayCredits,
            remainingSteps  = remaining,
            remainingCredits = remainingCredits,
            smartMessage    = smart,
            weeklySteps     = weeklyStepsList,
            isWatchdogEnabled = cached.isWatchdogEnabled,

            rewards         = cached.rewards,
            unseenRewards   = cached.unseenRewards,
            isManualStepsLogged = false, // Always allow adding more steps (additive logic)
            spentCreditsToday = cached.spentCreditsToday,
        )
    }

    /**
     * Converts the cached weekly steps map (date → steps) into a sorted
     * list of [DaySteps] for Mon–Sun with proper labels and today-highlighting.
     * Note: cachedWeeklyMap already contains merged data, but we re-verify or 
     * ensure fallback if we ever want to separate them in UI.
     */
    private fun buildWeeklyStepsList(cachedMap: Map<String, Int>, manualMap: Map<String, Int>): List<DaySteps> {
        val today = LocalDate.now()
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val dateFormat = DateTimeFormatter.ISO_LOCAL_DATE

        return (0..6).map { offset ->
            val day = monday.plusDays(offset.toLong())
            val dateKey = day.format(dateFormat)
            
            // The weekly map in cache should be the source of truth for the chart
            // but we can manually ensure we have the most up-to-date merged value here too.
            val steps = cachedMap[dateKey] ?: 0
            
            DaySteps(
                dayLabel = DAY_LABELS[offset],
                dateKey = dateKey,
                steps = steps,
                isToday = day == today,
            )
        }
    }

    /**
     * Builds a contextual suggestion message based on current progress.
     */
    private fun buildSmartMessage(
        steps: Int,
        credits: Int,
        remainingSteps: Int,
    ): String {
        return when {
            steps == 0 ->
                "Start walking to earn credits today!"
            else -> {
                val nextBlockSteps = AppConstants.STEPS_PER_CREDIT_BLOCK - (steps % AppConstants.STEPS_PER_CREDIT_BLOCK)
                // Even if we've passed the "goal", we continue to show the next block
                "Walk $nextBlockSteps more steps to earn ${AppConstants.CREDITS_PER_BLOCK} more credits"
            }
        }
    }
}

