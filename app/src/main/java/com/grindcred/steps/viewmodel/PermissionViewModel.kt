package com.grindcred.steps.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.grindcred.steps.utils.helpers.PermissionUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * State holding required system permissions
 */
data class SystemPermissionState(
    val hasUsageStats: Boolean = false,
    val hasOverlay: Boolean = false,
    val hasNotifications: Boolean = false,
    val isLoaded: Boolean = false,
) {
    val allGranted: Boolean
        get() = hasUsageStats && hasOverlay // Notifications are optional
}

class PermissionViewModel(application: Application) : AndroidViewModel(application) {

    private val _state = MutableStateFlow(SystemPermissionState())
    val state: StateFlow<SystemPermissionState> = _state.asStateFlow()

    init {
        refreshPermissions()
    }

    /**
     * Call this inside onResume or whenever the user returns from settings
     */
    fun refreshPermissions() {
        val app = getApplication<Application>()
        _state.update {
            it.copy(
                hasUsageStats = PermissionUtils.hasUsageStatsPermission(app),
                hasOverlay = PermissionUtils.hasOverlayPermission(app),
                hasNotifications = PermissionUtils.hasNotificationsPermission(app),
                isLoaded = true,
            )
        }
    }
}
