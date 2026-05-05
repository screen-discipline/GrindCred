package com.grindcred.steps.viewmodel

import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.drawable.Drawable
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.grindcred.steps.data.local.LocalCacheManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Represents an app that can be monitored.
 */
data class AppInfoUiModel(
    val packageName: String,
    val appName: String,
    val icon: Drawable,
    val isSelected: Boolean,
    val usageTimeToday: Long = 0L,
)

/**
 * ViewModel for the Settings Screen.
 * 
 * Handles:
 * - Fetching all launchable apps installed on the device
 * - Toggling the monitoring state for each app
 * - Reading/Writing monitored apps from/to the LocalCacheManager
 * - Exposing totalCredits for display
 */
class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "SettingsViewModel"
    }

    private val cacheManager = LocalCacheManager(application)
    private val packageManager: PackageManager = application.packageManager
    private val usageStatsManager = application.getSystemService(android.content.Context.USAGE_STATS_SERVICE) as android.app.usage.UsageStatsManager

    data class SettingsState(
        val totalCredits: Int = 0,
        val installedApps: List<AppInfoUiModel> = emptyList(),
        val isLoading: Boolean = true,
        val errorMessage: String? = null,
        val isWatchdogEnabled: Boolean = false
    )

    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    // Persistent set of package names currently monitored
    private val monitoredPackages = MutableStateFlow<Set<String>>(emptySet())

    init {
        // 1. Observe the DataStore state globally
        viewModelScope.launch {
            cacheManager.stateFlow.collect { cached ->
                Log.d(TAG, "Cache updated: ${cached.monitoredApps.size} monitored apps")
                monitoredPackages.value = cached.monitoredApps
                _state.update { 
                    it.copy(
                        totalCredits = cached.totalCredits,
                        isWatchdogEnabled = cached.isWatchdogEnabled
                    )
                }
            }
        }

        // 2. Load installed apps once and combine with monitored state + usage stats
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            
            val stats = withContext(Dispatchers.IO) { fetchUsageStatsToday() }
            val allApps = withContext(Dispatchers.IO) { loadInstalledApps() }
            
            combine(monitoredPackages, flowOf(allApps)) { monitored, apps ->
                apps.map { app ->
                    val usage = stats[app.packageName]?.totalTimeInForeground ?: 0L
                    app.copy(
                        isSelected = monitored.contains(app.packageName),
                        usageTimeToday = usage
                    )
                }.sortedWith(
                    compareByDescending<AppInfoUiModel> { it.usageTimeToday }
                        .thenBy { it.appName.lowercase() }
                )
            }.collect { updatedApps ->
                _state.update { 
                    it.copy(
                        installedApps = updatedApps,
                        isLoading = false
                    )
                }
            }
        }
    }

    // ── Actions ────────────────────────────────────────────────────────

    /**
     * Toggles the monitoring state for a specific app.
     */
    fun toggleAppSelection(packageName: String) {
        viewModelScope.launch {
            val currentSelected = monitoredPackages.value
            if (currentSelected.contains(packageName)) {
                cacheManager.removeMonitoredApp(packageName)
            } else {
                cacheManager.addMonitoredApp(packageName)
            }
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun setWatchdogState(enabled: Boolean) {
        viewModelScope.launch {
            cacheManager.setWatchdogState(enabled)
        }
    }

    private fun showError(msg: String) {
        _state.update { it.copy(errorMessage = msg) }
    }

    private fun fetchUsageStatsToday(): Map<String, android.app.usage.UsageStats> {
        val calendar = java.util.Calendar.getInstance()
        calendar.set(java.util.Calendar.HOUR_OF_DAY, 0)
        calendar.set(java.util.Calendar.MINUTE, 0)
        calendar.set(java.util.Calendar.SECOND, 0)
        calendar.set(java.util.Calendar.MILLISECOND, 0)
        
        val start = calendar.timeInMillis
        val end = System.currentTimeMillis()
        
        return try {
            usageStatsManager.queryAndAggregateUsageStats(start, end)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to query usage stats", e)
            emptyMap()
        }
    }

    /**
     * Loads all apps that have a launcher intent (i.e. apps the user can interact with).
     */
    private fun loadInstalledApps(): List<AppInfoUiModel> {
        val launcherIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        
        val resolveInfos: List<ResolveInfo> = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(launcherIntent, 0)
        }

        val myPackageName = getApplication<Application>().packageName

        return resolveInfos.mapNotNull { info ->
            val pkg = info.activityInfo.packageName
            // Filter out our own app
            if (pkg == myPackageName) return@mapNotNull null

            val name = info.loadLabel(packageManager).toString()
            val icon = info.loadIcon(packageManager)
            
            AppInfoUiModel(
                packageName = pkg,
                appName = name,
                icon = icon,
                isSelected = false // Will be mapped later
            )
        }.distinctBy { it.packageName }
    }
}
