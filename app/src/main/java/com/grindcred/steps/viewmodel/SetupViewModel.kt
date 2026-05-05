package com.grindcred.steps.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.grindcred.steps.data.health.HealthConnectManager
import com.grindcred.steps.data.health.HealthConnectManager.AvailabilityStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel for the Setup / Onboarding screen.
 * Tracks Health Connect availability, permission state, and user-facing messages.
 */
class SetupViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "SetupViewModel"
    }

    private val healthManager = HealthConnectManager(application)

    // ── UI State ─────────────────────────────────────────────────────

    data class SetupState(
        val availabilityStatus: AvailabilityStatus = AvailabilityStatus.NotInstalled,
        val isHealthConnectAvailable: Boolean = false,
        val isPermissionGranted: Boolean = false,
        val isGoogleFitInstalled: Boolean = false,
        val isCheckingPermissions: Boolean = false,
        val errorMessage: String? = null,
        val canContinue: Boolean = false,
        val isLoaded: Boolean = false,
    )

    private val _state = MutableStateFlow(SetupState())
    val state: StateFlow<SetupState> = _state.asStateFlow()

    val manager: HealthConnectManager get() = healthManager

    // ── Lifecycle ────────────────────────────────────────────────────

    init {
        refreshStatus()
    }

    /**
     * Re-checks both HC availability and permission status.
     * Called on init, on resume, and after the user returns from external apps.
     */
    fun refreshStatus() {
        Log.d(TAG, "Refreshing status…")

        // 1. Availability (synchronous, no I/O)
        val availability = healthManager.checkAvailability()
        val isAvailable = availability is AvailabilityStatus.Available
        val isFitInstalled = healthManager.isGoogleFitInstalled()

        Log.d(TAG, "Availability=$availability  GoogleFit=$isFitInstalled")

        _state.update {
            it.copy(
                availabilityStatus = availability,
                isHealthConnectAvailable = isAvailable,
                isGoogleFitInstalled = isFitInstalled,
                isCheckingPermissions = isAvailable,  // show loading if we'll check perms
                errorMessage = when (availability) {
                    is AvailabilityStatus.NotSupported ->
                        "Health Connect is not supported on this device: ${availability.reason}"
                    else -> null
                },
            )
        }

        // 2. Permissions (suspend — needs coroutine)
        if (isAvailable) {
            viewModelScope.launch {
                try {
                    val granted = healthManager.hasAllPermissions()
                    Log.d(TAG, "Permissions granted = $granted")
                    _state.update {
                        it.copy(
                            isPermissionGranted = granted,
                            isCheckingPermissions = false,
                            canContinue = granted && it.isHealthConnectAvailable && it.isGoogleFitInstalled,
                            errorMessage = null,
                            isLoaded = true,
                        )
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error checking permissions", e)
                    _state.update {
                        it.copy(
                            isCheckingPermissions = false,
                            errorMessage = "Could not verify permissions.",
                            isLoaded = true,
                        )
                    }
                }
            }
        } else {
            // Even if not available, we are "loaded" (status check complete)
            _state.update { it.copy(isLoaded = true) }
        }
    }

    /**
     * Called after the permission request returns.
     */
    fun onPermissionResult(granted: Set<String>) {
        val allGranted = HealthConnectManager.REQUIRED_PERMISSIONS.all { it in granted }
        Log.d(TAG, "Permission result: granted=$granted  allGranted=$allGranted")

        _state.update {
            val allStepsDone = allGranted && it.isHealthConnectAvailable && it.isGoogleFitInstalled
            it.copy(
                isPermissionGranted = allGranted,
                canContinue = allStepsDone,
                errorMessage = if (!allGranted)
                    "Permission not granted. Make sure you have a screen lock enabled, " +
                    "then try again. If the permission dialog doesn't appear, go to " +
                    "Settings → search \"Health Connect\" → App permissions → GrindCred."
                else null,
            )
        }
    }

    /**
     * Clears the current error banner.
     */
    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    /**
     * Shows an error message on the UI.
     */
    fun showError(message: String) {
        _state.update { it.copy(errorMessage = message) }
    }
}
