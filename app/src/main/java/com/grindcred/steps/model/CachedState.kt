package com.grindcred.steps.model

/**
 * Data class representing the complete cached state.
 * This is the single source of truth for the UI.
 */
data class CachedState(
    val totalCredits: Int = 0,
    val todaySteps: Int = 0,
    val todayCredits: Int = 0,
    val lastUpdatedDate: String = "",
    val isFirstLaunch: Boolean = true,
    val monitoredApps: Set<String> = emptySet(),
    val isWatchdogEnabled: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val onboardingScreenIndex: Int = 0,
    val weeklySteps: Map<String, Int> = emptyMap(),
    val manualSteps: Map<String, Int> = emptyMap(),
    val dailyCredits: Map<String, Int> = emptyMap(),
    val unlockedApps: Map<String, Long> = emptyMap(),
    val hasShownWelcomeNote: Boolean = false,
    val isLegalAccepted: Boolean = false,
    val rewards: List<Reward> = emptyList(),
    val unseenRewards: List<Reward> = emptyList(),
    val hasSeenAppControlHint: Boolean = false,
    val hasSeenWatchdogHint: Boolean = false,
    val hasSeenSetupSuccessScreen: Boolean = false,
    val hasSentWelcomeNotification: Boolean = false,
    val lastFeedbackPromptTime: Long = 0L,
    val lastFeedbackCheckDate: String = "",
    val hasSubmittedFeedbackV1: Boolean = false,
    val spentCreditsToday: Map<String, Int> = emptyMap(),
    val hasCompletedGoogleFitGuide: Boolean = false,
    val hasSeenSettingsHint: Boolean = false
)
