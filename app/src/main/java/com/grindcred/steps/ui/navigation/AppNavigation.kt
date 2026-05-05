package com.grindcred.steps.ui.navigation

import android.content.Intent
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.grindcred.steps.ui.screens.*
import com.grindcred.steps.ui.theme.*
import com.grindcred.steps.viewmodel.*

sealed class BottomNavItem(
    val route: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    object Home : BottomNavItem("home", "Home", androidx.compose.material.icons.Icons.Outlined.Home)
    object AppControl : BottomNavItem("app_control", "App Control", androidx.compose.material.icons.Icons.Outlined.Apps)

    companion object {
        val items = listOf(Home, AppControl)
    }
}

@Composable
fun AppNavigation(
    setupViewModel: SetupViewModel,
    permissionViewModel: PermissionViewModel,
    onboardingViewModel: OnboardingViewModel,
    onRequestPermission: () -> Unit,
    onInstallHealthConnect: () -> Unit,
    onInstallGoogleFit: () -> Unit,
    feedbackViewModel: FeedbackViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
) {
    val navController = rememberNavController()
    val permissionState by permissionViewModel.state.collectAsState()
    val onboardingState by onboardingViewModel.state.collectAsState()
    val setupState by setupViewModel.state.collectAsState()
    val feedbackState by feedbackViewModel.uiState.collectAsState()

    val initialStart = remember(onboardingState.isLoaded, permissionState.isLoaded, setupState.isLoaded) {
        if (!onboardingState.isLoaded || !permissionState.isLoaded || !setupState.isLoaded) {
            return@remember null
        }

        if (!onboardingState.isCompleted) {
            "onboarding_${onboardingState.currentScreenIndex + 1}"
        } else if (!onboardingState.isLegalAccepted) {
            "legal_consent"
        } else if (!permissionState.allGranted) {
            "permission_check"
        } else if (!setupState.canContinue) {
            "setup"
        } else if (!onboardingState.hasCompletedGoogleFitGuide) {
            "google_fit_setup"
        } else if (!onboardingState.hasSeenSetupSuccessScreen) {
            "setup_success"
        } else {
            "home"
        }
    }

    if (initialStart == null) {
        // Full-screen loading gate to prevent flicker
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Slate900)
        )
        return
    }

    // Navigation logic for onboarding, permissions, and setup
    LaunchedEffect(onboardingState.isCompleted, onboardingState.currentScreenIndex) {
        val currentRoute = navController.currentBackStackEntry?.destination?.route ?: ""
        
        if (!onboardingState.isCompleted) {
            val targetRoute = "onboarding_${onboardingState.currentScreenIndex + 1}"
            if (currentRoute != targetRoute && currentRoute.startsWith("onboarding")) {
                navController.navigate(targetRoute) {
                    popUpTo(navController.graph.id) { inclusive = false }
                    launchSingleTop = true
                }
            }
        } else if (currentRoute.startsWith("onboarding")) {
            // After onboarding, determine where to go next
            val nextDest = if (!onboardingState.isLegalAccepted) {
                "legal_consent"
            } else if (!permissionState.allGranted) {
                "permission_check"
            } else if (!setupState.canContinue) {
                "setup"
            } else {
                "home"
            }
            
            navController.navigate(nextDest) {
                popUpTo(navController.graph.id) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    // Handle system permissions and setup state changes (Redirection logic)
    LaunchedEffect(permissionState.allGranted, setupState.canContinue, onboardingState.isCompleted, onboardingState.isLegalAccepted) {
        if (!onboardingState.isCompleted) return@LaunchedEffect

        val currentRoute = navController.currentBackStackEntry?.destination?.route ?: ""
        
        // Priority 1: Legal Consent missing
        if (!onboardingState.isLegalAccepted) {
            if (currentRoute != "legal_consent" && !currentRoute.startsWith("onboarding")) {
                navController.navigate("legal_consent") {
                    popUpTo(navController.graph.id) { inclusive = true }
                    launchSingleTop = true
                }
            }
        }
        // Priority 2: System Permissions missing
        else if (!permissionState.allGranted) {
            if (currentRoute != "permission_check" && currentRoute != "legal_consent" && !currentRoute.startsWith("onboarding")) {
                navController.navigate("permission_check") {
                    popUpTo(navController.graph.id) { inclusive = true }
                    launchSingleTop = true
                }
            }
        } 
        // Priority 3: Setup/HC requirements missing
        else if (!setupState.canContinue) {
            if (currentRoute != "setup" && currentRoute != "permission_check" && currentRoute != "legal_consent" && !currentRoute.startsWith("onboarding")) {
                navController.navigate("setup") {
                    popUpTo(navController.graph.id) { inclusive = true }
                    launchSingleTop = true
                }
            }
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    // Determine if we should show the bottom bar
    val showBottomBar = currentDestination?.route in listOf("home", "app_control")
    
    // Determine if we should show the App Control discovery hint
    val showAppControlHint = currentDestination?.route == "home" && 
                             onboardingState.isCompleted && 
                             !onboardingState.hasSeenAppControlHint

    // Determine if we should show the Watchdog discovery hint
    val showWatchdogHint = currentDestination?.route == "app_control" && 
                           onboardingState.isCompleted && 
                           !onboardingState.hasSeenWatchdogHint

    // Determine if we should show the Settings discovery hint
    val showSettingsHint = currentDestination?.route == "home" && 
                           onboardingState.isCompleted && 
                           onboardingState.hasSeenAppControlHint &&
                           !onboardingState.hasSeenSettingsHint

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar(
                        containerColor = Slate900,
                        tonalElevation = 8.dp,
                    ) {
                        BottomNavItem.items.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationBarItem(
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label) },
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = Color.White,
                                    unselectedIconColor = Slate400,
                                    unselectedTextColor = Slate400,
                                    indicatorColor = Emerald500.copy(alpha = 0.2f)
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = initialStart,
            modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()),
            enterTransition = {
                fadeIn(tween(300))
            },
            exitTransition = {
                fadeOut(tween(250))
            },
            popEnterTransition = {
                fadeIn(tween(300))
            },
            popExitTransition = {
                fadeOut(tween(250))
            },
        ) {
            // ── Onboarding Flow ──────────────────────────────────
            composable("onboarding_1") {
                OnboardingScreen1(
                    onNext = { onboardingViewModel.nextScreen() }
                )
            }
            composable("onboarding_2") {
                OnboardingScreen2(
                    onNext = { onboardingViewModel.nextScreen() },
                    onBack = { onboardingViewModel.previousScreen() }
                )
            }
            composable("onboarding_3") {
                OnboardingScreen3(
                    onNext = { onboardingViewModel.nextScreen() },
                    onBack = { onboardingViewModel.previousScreen() }
                )
            }

            // ── Screen 0: Permission Check ─────────────────────────
            composable("permission_check") {
                val state by permissionViewModel.state.collectAsState()
                PermissionCheckScreen(
                    state = state,
                    onContinue = {
                        if (state.allGranted) {
                            val nextDest = if (!setupState.canContinue) "setup" else if (!onboardingState.hasCompletedGoogleFitGuide) "google_fit_setup" else "setup_success"
                            navController.navigate(nextDest) {
                                popUpTo("permission_check") { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    }
                )
            }

            // ── Screen 1: Setup / Onboarding ─────────────────────────
            composable("setup") {
                val state by setupViewModel.state.collectAsState()
                // Removed LegalConsentDialog logic from here as it's now a full screen route

                SetupScreen(
                    state = state,
                    onInstallHealthConnect = onInstallHealthConnect,
                    onInstallGoogleFit = onInstallGoogleFit,
                    onRequestPermission = onRequestPermission,
                    onContinue = {
                        if (state.canContinue) {
                            if (!onboardingState.hasCompletedGoogleFitGuide) {
                                navController.navigate("google_fit_setup") {
                                    popUpTo("setup") { inclusive = true }
                                    launchSingleTop = true
                                }
                            } else {
                                val nextRoute = if (!onboardingState.hasSeenSetupSuccessScreen) "setup_success" else "home"
                                navController.navigate(nextRoute) {
                                    popUpTo("setup") { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        }
                    },
                    onRefresh = { setupViewModel.refreshStatus() },
                )
            }

            // ── Screen 1.1: Google Fit Guide ──────────────────────────
            composable("google_fit_setup") {
                GoogleFitSetupScreen(
                    onContinue = {
                        onboardingViewModel.markGoogleFitGuideCompleted()
                        val nextRoute = if (!onboardingState.hasSeenSetupSuccessScreen) "setup_success" else "home"
                        navController.navigate(nextRoute) {
                            popUpTo("google_fit_setup") { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            // ── Screen 1.2: Legal Consent (Full Screen) ────────────────
            composable("legal_consent") {
                PrivacyPolicyScreen(
                    onAccept = {
                        onboardingViewModel.acceptLegal()
                        val nextDest = if (!permissionState.allGranted) "permission_check" else if (!setupState.canContinue) "setup" else if (!onboardingState.hasCompletedGoogleFitGuide) "google_fit_setup" else "setup_success"
                        navController.navigate(nextDest) {
                            popUpTo("legal_consent") { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            // ── Screen 1.5: Setup Success (One-time) ──────────────────
            composable("setup_success") {
                SetupSuccessScreen(
                    onContinue = {
                        onboardingViewModel.markSetupSuccessScreenSeen()
                        navController.navigate("home") {
                            popUpTo("setup_success") { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            // ── Screen 2: Home (Credits + Steps) ─────────────────────
            composable("home") { backStackEntry ->
                val homeViewModel = ViewModelProvider(
                    backStackEntry
                )[HomeViewModel::class.java]

                val homeState by homeViewModel.state.collectAsState()

                HomeScreen(
                    state = homeState,
                    onRefresh = { homeViewModel.syncSteps() },
                    onGoToAppControl = {
                        navController.navigate("app_control") {
                            launchSingleTop = true
                        }
                    },
                    onGoToSettings = {
                        navController.navigate("settings") {
                            launchSingleTop = true
                        }
                    },
                    onAddManualSteps = { date, amount, isMinutes -> homeViewModel.addManualSteps(date, amount, isMinutes) },
                    onClearSuccess = { homeViewModel.clearSuccess() },
                    onGoToRewards = {
                        navController.navigate("rewards") {
                            launchSingleTop = true
                        }
                    },
                    onClearUnseenRewards = { homeViewModel.clearUnseenRewards() },
                    onGoToGoogleFitSetup = {
                        navController.navigate("google_fit_setup") {
                            launchSingleTop = true
                        }
                    }
                )
            }

            // ── Screen 3: App Control ───────────────────────────────────
            composable("app_control") { backStackEntry ->
                val settingsViewModel = ViewModelProvider(
                    backStackEntry
                )[SettingsViewModel::class.java]

                val settingsState by settingsViewModel.state.collectAsState()
                val permissionState by permissionViewModel.state.collectAsState()
                val context = LocalContext.current

                AppControlScreen(
                    state = settingsState,
                    permissionState = permissionState,
                    onToggleApp = { packageName -> settingsViewModel.toggleAppSelection(packageName) },
                    onClearError = { settingsViewModel.clearError() },
                    onWatchdogToggle = { enabled -> 
                        settingsViewModel.setWatchdogState(enabled)
                        if (enabled) {
                            if (com.grindcred.steps.utils.helpers.PermissionUtils.hasUsageStatsPermission(context) && 
                                com.grindcred.steps.utils.helpers.PermissionUtils.hasOverlayPermission(context)
                            ) {
                                val serviceIntent = Intent(context, com.grindcred.steps.service.overlay.OverlayService::class.java).apply {
                                    action = com.grindcred.steps.utils.constants.AppConstants.ACTION_START_WATCHDOG
                                }
                                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                                    context.startForegroundService(serviceIntent)
                                } else {
                                    context.startService(serviceIntent)
                                }
                            } else {
                                android.widget.Toast.makeText(
                                    context,
                                    "Missing critical permissions (Usage/Overlay). Please fix permissions first.",
                                    android.widget.Toast.LENGTH_LONG
                                ).show()
                                settingsViewModel.setWatchdogState(false)
                            }
                        } else {
                            val serviceIntent = Intent(context, com.grindcred.steps.service.overlay.OverlayService::class.java)
                            context.stopService(serviceIntent)
                        }
                    },
                    onFixPermissions = { navController.navigate("permission_check") },
                    onBack = { navController.popBackStack() },
                    showBackButton = false,
                )
            }

            // ── Screen 4: Settings (Legal) ──────────────────────────────
            composable("settings") { backStackEntry ->
                val settingsViewModel = ViewModelProvider(
                    backStackEntry
                )[SettingsViewModel::class.java]

                val settingsState by settingsViewModel.state.collectAsState()

                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onSendFeedback = { feedbackViewModel.onSendFeedbackClick() }
                )
            }
            
            // ── Screen 5: Rewards ──────────────────────────────────────
            composable("rewards") { backStackEntry ->
                val homeViewModel = ViewModelProvider(
                    backStackEntry
                )[HomeViewModel::class.java]
                val homeState by homeViewModel.state.collectAsState()
                
                RewardsScreen(
                    rewards = homeState.rewards,
                    todaySteps = homeState.todaySteps,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }

    // ── First-time App Control discovery hint ─────────────────────
    if (showAppControlHint) {
        com.grindcred.steps.ui.components.AppControlDiscoveryHint(
            onDismiss = { 
                // This marks both the hint and the welcome note as shown
                onboardingViewModel.dismissAppControlHint() 
            }
        )
    }

    // ── First-time Settings discovery hint ────────────────────────
    if (showSettingsHint) {
        com.grindcred.steps.ui.components.SettingsDiscoveryHint(
            onDismiss = { onboardingViewModel.dismissSettingsHint() }
        )
    }

    // ── First-time Watchdog discovery hint ────────────────────────
    if (showWatchdogHint) {
        com.grindcred.steps.ui.components.WatchdogDiscoveryHint(
            onDismiss = { onboardingViewModel.dismissWatchdogHint() }
        )
    }

    // ── Feedback Popup ──────────────────────────────────────────
    if (feedbackState.showPopup) {
        com.grindcred.steps.ui.components.FeedbackPopupDialog(
            onSendFeedback = { feedbackViewModel.onSendFeedbackClick() },
            onMaybeLater = { feedbackViewModel.onMaybeLaterClick() }
        )
    }

    // ── Feedback Bottom Sheet ───────────────────────────────────
    if (feedbackState.showBottomSheet) {
        com.grindcred.steps.ui.components.FeedbackBottomSheet(
            selectedExperiences = feedbackState.selectedExperiences,
            message = feedbackState.message,
            rating = feedbackState.rating,
            isSubmitting = feedbackState.isSubmitting,
            submissionSuccess = feedbackState.submissionSuccess,
            submissionError = feedbackState.submissionError,
            onExperienceToggle = { feedbackViewModel.toggleExperience(it) },
            onMessageChange = { feedbackViewModel.onMessageChange(it) },
            onRatingChange = { feedbackViewModel.onRatingChange(it) },
            onSubmit = { feedbackViewModel.submitFeedback() },
            onDismiss = { feedbackViewModel.onDismissBottomSheet() }
        )
    }

    }
}
