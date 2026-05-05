package com.grindcred.steps.utils.constants

object AppConstants {
    // ── Business Constants ───────────────────────────────────
    const val MAX_DAILY_STEPS: Int = 5000
    const val FIRST_LAUNCH_BONUS: Int = 60
    const val STEPS_PER_CREDIT_BLOCK: Int = 1000
    const val CREDITS_PER_BLOCK: Int = 10
    const val STEPS_PER_MINUTE: Int = 100
    const val REWARD_MILESTONE_THRESHOLD: Int = 2500
    
    // ── Specific Trophy Milestones ───────────────────────────────
    const val BRONZE_MILESTONE: Int = 2500
    const val SILVER_MILESTONE: Int = 5000
    const val GOLD_MILESTONE: Int = 10000

    val REWARD_MILESTONES: List<Pair<Int, String>> = listOf(
        BRONZE_MILESTONE to "TROPHY_BRONZE",
        SILVER_MILESTONE to "TROPHY_SILVER",
        GOLD_MILESTONE to "TROPHY_GOLD"
    )

    // ── Overlay Service Constants ───────────────────────────────────
    const val UNLOCK_DURATION_MINUTES: Int = 10
    const val UNLOCK_CREDIT_COST: Int = 10
    const val DISMISS_CREDIT_COST: Int = 5
    
    // ── Notification Constants ──────────────────────────────────────
    const val OVERLAY_NOTIFICATION_ID: Int = 1001
    const val WATCHDOG_CHANNEL_ID: String = "WatchdogChannel"
    const val ACTION_START_WATCHDOG: String = "com.grindcred.steps.ACTION_START_WATCHDOG"

    // ── Feedback Constants ──────────────────────────────────────────
    const val FEEDBACK_FORM_URL: String = "https://docs.google.com/forms/d/e/1FAIpQLSfQLsyCPOyk7L84AbdDeOoORqlVZxPiH_YGayy3QvtYWgLGaw/"
    
    // Google Form Entry IDs
    const val ENTRY_NAME: String = "entry.70223721"
    const val ENTRY_CHECKBOXES: String = "entry.487609059"
    const val ENTRY_MESSAGE: String = "entry.748723699"
    const val ENTRY_RATING: String = "entry.968748119"
    const val ENTRY_APP_VERSION: String = "entry.868685400"
    const val ENTRY_DEVICE: String = "entry.838180774"
    
    const val SUPPORT_EMAIL: String = "your_email@example.com"
    const val FEEDBACK_SUBJECT: String = "GrindCred App Feedback"
}
