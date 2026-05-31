package com.grindcred.step

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.grindcred.step.data.health.HealthConnectManager
import com.grindcred.step.ui.screens.HomeScreen
import com.grindcred.step.ui.screens.AppControlScreen
import com.grindcred.step.ui.screens.SetupScreen
import com.grindcred.step.ui.screens.PermissionCheckScreen
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import com.grindcred.step.ui.theme.GrindCredTheme
import com.grindcred.step.ui.theme.Slate800
import com.grindcred.step.ui.theme.Slate100
import com.grindcred.step.ui.theme.Slate900
import com.grindcred.step.ui.theme.Emerald500
import com.grindcred.step.viewmodel.HomeViewModel
import com.grindcred.step.viewmodel.SettingsViewModel
import com.grindcred.step.viewmodel.SetupViewModel
import com.grindcred.step.viewmodel.PermissionViewModel
import com.grindcred.step.viewmodel.OnboardingViewModel
import com.grindcred.step.ui.screens.OnboardingScreen1
import com.grindcred.step.ui.screens.OnboardingScreen2
import com.grindcred.step.ui.screens.OnboardingScreen3
import com.grindcred.step.ui.theme.Slate400
import com.grindcred.step.ui.navigation.AppNavigation

import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first

/**
 * Single Activity that hosts all screens via Jetpack Navigation Compose.
 * Handles the Health Connect permission request launcher at the Activity level
 * (as required by the ActivityResult API).
 */
class MainActivity : ComponentActivity() {

    companion object {
        private const val TAG = "MainActivity"
    }

    private lateinit var setupViewModel: SetupViewModel
    private lateinit var permissionViewModel: PermissionViewModel
    private lateinit var onboardingViewModel: OnboardingViewModel
    private lateinit var permissionLauncher: ActivityResultLauncher<Set<String>>

    /**
     * Tracks whether we already tried the contract-based permission request.
     * If the contract returned empty (dialog suppressed), next tap goes
     * straight to Health Connect Settings.
     */
    private var permissionContractFailed = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        Log.d(TAG, "onCreate")

        // ── ViewModel ────────────────────────────────────────────
        setupViewModel = ViewModelProvider(this)[SetupViewModel::class.java]
        permissionViewModel = ViewModelProvider(this)[PermissionViewModel::class.java]
        onboardingViewModel = ViewModelProvider(this)[OnboardingViewModel::class.java]

        // ── Permission Launcher ──────────────────────────────────
        // Must be registered in onCreate (before STARTED state).
        permissionLauncher = registerForActivityResult(
            setupViewModel.manager.createPermissionContract()
        ) { granted ->
            Log.d(TAG, "Permission result callback: $granted")
            if (granted.isEmpty()) {
                Log.w(TAG, "Contract returned empty — will fallback to HC Settings on next attempt")
                permissionContractFailed = true
                openHealthConnectSettings()
            }
            setupViewModel.onPermissionResult(granted)
        }

        // ── WorkManager Initialization ───────────────────────────
        scheduleBackgroundNotifications()

        // ── UI ───────────────────────────────────────────────────
        setContent {
            GrindCredTheme {
                AppNavigation(
                    setupViewModel = setupViewModel,
                    permissionViewModel = permissionViewModel,
                    onboardingViewModel = onboardingViewModel,
                    onRequestPermission = { requestPermissions() },
                    onInstallHealthConnect = {
                        try {
                            startActivity(setupViewModel.manager.healthConnectInstallIntent())
                        } catch (e: Exception) {
                            Log.e(TAG, "Error opening Play Store for HC", e)
                        }
                    },
                    onInstallGoogleFit = {
                        try {
                            startActivity(setupViewModel.manager.googleFitInstallIntent())
                        } catch (e: Exception) {
                            Log.e(TAG, "Error opening Play Store for GFit", e)
                        }
                    },
                )
            }
        }
    }

    /**
     * Dual-strategy permission request:
     * 1. First attempt → use the HC permission contract (shows system dialog)
     * 2. If the contract was previously suppressed → open HC Settings directly
     */
    private fun requestPermissions() {
        if (permissionContractFailed) {
            Log.d(TAG, ">>> Contract previously failed — opening HC Settings directly")
            openHealthConnectSettings()
        } else {
            try {
                Log.d(TAG, ">>> Launching permission contract for: ${HealthConnectManager.REQUIRED_PERMISSIONS}")
                permissionLauncher.launch(HealthConnectManager.REQUIRED_PERMISSIONS)
                Log.d(TAG, ">>> Permission launcher fired successfully")
            } catch (e: Exception) {
                Log.e(TAG, ">>> ERROR launching permission contract — falling back to HC Settings", e)
                openHealthConnectSettings()
            }
        }
    }

    /**
     * Opens the Health Connect permission management screen for this app.
     * Tries multiple intent actions in order.
     */
    private fun openHealthConnectSettings() {
        Log.d(TAG, ">>> Opening Health Connect Settings for permission management")

        val intents = listOf(
            Intent("android.health.connect.action.MANAGE_HEALTH_PERMISSIONS").apply {
                putExtra(Intent.EXTRA_PACKAGE_NAME, packageName)
            },
            Intent("androidx.health.ACTION_MANAGE_HEALTH_PERMISSIONS").apply {
                putExtra(Intent.EXTRA_PACKAGE_NAME, packageName)
            },
            packageManager.getLaunchIntentForPackage("com.google.android.apps.healthdata"),
            Intent(android.provider.Settings.ACTION_SETTINGS),
        )

        for (intent in intents) {
            if (intent == null) continue
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(intent)
                Log.d(TAG, ">>> Successfully launched: ${intent.action ?: intent.`package`}")
                return
            } catch (e: Exception) {
                Log.w(TAG, ">>> Intent failed (${intent.action}): ${e.message}")
            }
        }

        Log.e(TAG, ">>> All HC Settings intents failed")
        setupViewModel.showError(
            "Could not open Health Connect settings. " +
            "Please go to Settings → Apps → Health Connect → Permissions manually."
        )
    }

    override fun onResume() {
        super.onResume()
        Log.d(TAG, "onResume — refreshing status")
        setupViewModel.refreshStatus()
        permissionViewModel.refreshPermissions()
        
        checkAndSendWelcomeNotification()
    }

    private fun checkAndSendWelcomeNotification() {
        lifecycleScope.launch {
            val cacheManager = com.grindcred.step.data.local.LocalCacheManager(applicationContext)
            val currentState = cacheManager.stateFlow.first()
            if (currentState.onboardingCompleted && !currentState.hasSentWelcomeNotification) {
                if (com.grindcred.step.utils.helpers.PermissionUtils.hasNotificationsPermission(applicationContext)) {
                    com.grindcred.step.utils.helpers.NotificationHelper.sendNotification(
                        context = applicationContext,
                        id = com.grindcred.step.utils.helpers.NotificationHelper.NOTIFICATION_ID_WELCOME,
                        title = "Welcome to GrindCred!",
                        message = "Ready to level up your focus and fitness? Let's go!"
                    )
                    cacheManager.markWelcomeNotificationSent()
                }
            }
        }
    }

    private fun scheduleBackgroundNotifications() {
        val constraints = androidx.work.Constraints.Builder()
            .setRequiresBatteryNotLow(true)
            .build()
            
        val workRequest = androidx.work.PeriodicWorkRequestBuilder<com.grindcred.step.service.NotificationWorker>(
            24, java.util.concurrent.TimeUnit.HOURS,
            1, java.util.concurrent.TimeUnit.HOURS
        )
        .setConstraints(constraints)
        .build()
        
        androidx.work.WorkManager.getInstance(applicationContext).enqueueUniquePeriodicWork(
            "grindcred_notification_work",
            androidx.work.ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )
    }
}

