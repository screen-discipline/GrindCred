package com.grindcred.steps.service.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import com.grindcred.steps.R
import com.grindcred.steps.utils.constants.AppConstants
import com.grindcred.steps.data.local.LocalCacheManager
import com.grindcred.steps.ui.theme.GrindCredTheme
import com.grindcred.steps.ui.theme.InterFontFamily
import com.grindcred.steps.utils.helpers.MyLifecycleOwner
import com.grindcred.steps.utils.helpers.PermissionUtils
import com.grindcred.steps.service.usage.WatchdogManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first

class OverlayService : Service() {

    companion object {
        private const val TAG = "OverlayService"
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "WatchdogChannel"
        const val ACTION_START_WATCHDOG = "com.grindcred.steps.ACTION_START_WATCHDOG"
    }

    private lateinit var windowManager: WindowManager
    private var composeView: ComposeView? = null
    private var myLifecycleOwner: MyLifecycleOwner? = null

    private lateinit var cacheManager: LocalCacheManager
    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.IO + serviceJob)

    private var stateCollectionJob: Job? = null
    private var watchdogLoopJob: Job? = null

    private var isOverlayVisible = false
    private var currentState = com.grindcred.steps.model.CachedState()

    // Track which app the overlay is currently shown for
    private var currentOverlayApp: String? = null
    private var overlayShowTime: Long = 0L

    // Session-level unlock cache to bridge DataStore write latency
    // Prevents overlay from re-triggering before the Flow emits the new state
    private val sessionUnlockedApps = mutableMapOf<String, Long>()

    // Cooldown: after dismissing/unlocking, don't re-trigger for the same app for 2 seconds
    // This prevents the "double overlay" flash on apps like WhatsApp that resume aggressively
    private val overlayCooldownUntil = mutableMapOf<String, Long>()

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "onCreate: Watchdog Overlay Service Created")
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        cacheManager = LocalCacheManager(applicationContext)

        createNotificationChannel()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID, 
                buildNotification(), 
                android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, buildNotification())
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "onStartCommand: action=${intent?.action}")
        
        // Safety check permissions
        if (!PermissionUtils.hasUsageStatsPermission(this) || !PermissionUtils.hasOverlayPermission(this)) {
            Log.e(TAG, "Missing permissions. Stopping service.")
            android.widget.Toast.makeText(this, "Watchdog: Missing Usage/Overlay permissions!", android.widget.Toast.LENGTH_LONG).show()
            stopSelf()
            return START_NOT_STICKY
        }

        val forceStart = intent?.action == ACTION_START_WATCHDOG
        if (forceStart) {
            WatchdogManager.reset()
        }
        startWatchdogLoop(forceStart)
        return START_STICKY
    }

    private fun startWatchdogLoop(forceStart: Boolean = false) {
        // Idempotency: Cancel existing loop jobs if they exist
        stateCollectionJob?.cancel()
        watchdogLoopJob?.cancel()

        Log.d(TAG, "Initializing Watchdog Loop Strategy... ForceStart=$forceStart")

        // Collect state in a separate job within the service scope
        stateCollectionJob = serviceScope.launch {
            cacheManager.stateFlow.collectLatest { state ->
                currentState = state
                Log.v(TAG, "STATE: monitored=${state.monitoredApps.size}, enabled=${state.isWatchdogEnabled}")
            }
        }

        // Run the detection loop
        watchdogLoopJob = serviceScope.launch {
            while (isActive) {
                try {
                    // Only run detection if enabled
                    if (currentState.isWatchdogEnabled) {
                        val fgPackage = WatchdogManager.getForegroundPackage(this@OverlayService)
                        val launcherPackage = WatchdogManager.getLauncherPackage(this@OverlayService)
                        
                        if (fgPackage != null) {
                            val isMonitored = currentState.monitoredApps.contains(fgPackage)
                            val now = System.currentTimeMillis()
                            
                            // Log heartbeat occasionally to confirm service is alive and detection is working
                            if (now % 5000 < 300) {
                                Log.d(TAG, "HEARTBEAT: fg=$fgPackage, isMonitored=$isMonitored, monitoredCount=${currentState.monitoredApps.size}")
                            }

                            if (isMonitored) {
                                val persistentExpiry = currentState.unlockedApps[fgPackage] ?: 0L
                                val sessionExpiry = sessionUnlockedApps[fgPackage] ?: 0L
                                val expiryTime = maxOf(persistentExpiry, sessionExpiry)
                                val isCurrentlyUnlocked = now < expiryTime

                                if (!isCurrentlyUnlocked && sessionExpiry > 0L) {
                                    Log.i(TAG, "TIMER-EXPIRY: $fgPackage session unlock expired.")
                                    sessionUnlockedApps.remove(fgPackage)
                                }
                                
                                if (isCurrentlyUnlocked) {
                                    if (isOverlayVisible && (now - overlayShowTime > 1500)) {
                                        Log.d(TAG, "AUTO-DISMISS: $fgPackage is unlocked.")
                                        withContext(Dispatchers.Main) { removeOverlay() }
                                    }
                                } else if (!isOverlayVisible) {
                                    val cooldownExpiry = overlayCooldownUntil[fgPackage] ?: 0L
                                    if (now >= cooldownExpiry && PermissionUtils.hasOverlayPermission(this@OverlayService)) {
                                        Log.i(TAG, "SHOW-OVERLAY: Triggered for $fgPackage")
                                        withContext(Dispatchers.Main) {
                                            showOverlay(currentState.totalCredits, fgPackage)
                                        }
                                    }
                                } else if (isOverlayVisible && currentOverlayApp != fgPackage) {
                                    // User switched from one blocked app to another
                                    val cooldownExpiry = overlayCooldownUntil[fgPackage] ?: 0L
                                    if (now >= cooldownExpiry && PermissionUtils.hasOverlayPermission(this@OverlayService)) {
                                        Log.i(TAG, "SWITCH-OVERLAY: $currentOverlayApp -> $fgPackage")
                                        withContext(Dispatchers.Main) {
                                            removeOverlay()
                                            showOverlay(currentState.totalCredits, fgPackage)
                                        }
                                    }
                                }
                            } else {
                                // Not a monitored app
                                val isSystemHome = fgPackage == launcherPackage
                                val isSystemUi = fgPackage == "com.android.systemui"
                                val isOtherApp = fgPackage != packageName && !isSystemHome && !isSystemUi
                                
                                if ((isSystemHome || isOtherApp) && isOverlayVisible && (now - overlayShowTime > 1500)) {
                                    Log.d(TAG, "AUTO-DISMISS: User navigated to $fgPackage")
                                    withContext(Dispatchers.Main) { removeOverlay() }
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Watchdog loop error", e)
                }
                delay(100) // 100ms for "instant" appearance
            }
        }
    }

    private fun showOverlay(balance: Int, triggerApp: String) {
        if (isOverlayVisible) return
        isOverlayVisible = true
        currentOverlayApp = triggerApp
        overlayShowTime = System.currentTimeMillis()
        try {
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                else
                    @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
                // No FLAG_NOT_FOCUSABLE so buttons receive touch events
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            )
            params.gravity = Gravity.CENTER

            composeView = ComposeView(this).apply {
                setContent {
                    GrindCredTheme {
                        // Real-time balance via Flow
                        val liveState by cacheManager.stateFlow.collectAsState(
                            initial = com.grindcred.steps.model.CachedState(totalCredits = balance)
                        )
                        OverlayUI(
                            credits = liveState.totalCredits,
                            onUnlock = {
                                 serviceScope.launch {
                                     if (cacheManager.deductCredits(AppConstants.UNLOCK_CREDIT_COST, triggerApp)) {
                                        // Immediately cache the unlock in session memory
                                        val expiry = System.currentTimeMillis() + (AppConstants.UNLOCK_DURATION_MINUTES * 60 * 1000L)
                                        sessionUnlockedApps[triggerApp] = expiry
                                        // Set cooldown to prevent re-trigger flash
                                        overlayCooldownUntil[triggerApp] = System.currentTimeMillis() + 2000L

                                        // Persist to DataStore (async, picked up by stateFlow)
                                        cacheManager.unlockApp(triggerApp, AppConstants.UNLOCK_DURATION_MINUTES)

                                        withContext(Dispatchers.Main) {
                                            // Delay to allow user to feel haptic
                                            delay(600)
                                            removeOverlay()
                                        }
                                        Log.i(TAG, "UNLOCK: $triggerApp for ${AppConstants.UNLOCK_DURATION_MINUTES} min. Session cache set.")
                                    }
                                }
                            },
                            onDismiss = {
                                // "Walk" button - costs 0 for now (navigates home to earn later)
                                serviceScope.launch {
                                    overlayCooldownUntil[triggerApp] = System.currentTimeMillis() + 2000L
                                    withContext(Dispatchers.Main) {
                                        gotoHome()
                                        delay(200)
                                        removeOverlay()
                                    }
                                }
                            },
                             onClose = {
                                 serviceScope.launch {
                                     // Add a generous cooldown to prevent re-triggering while transitioning home
                                     overlayCooldownUntil[triggerApp] = System.currentTimeMillis() + 3000L
                                     withContext(Dispatchers.Main) {
                                         gotoHome()
                                         // Keep overlay for a moment to hide the transition
                                         delay(500)
                                         removeOverlay()
                                     }
                                 }
                             }
                        )
                    }
                }
            }

            myLifecycleOwner = MyLifecycleOwner().apply {
                attachToView(composeView!!)
            }

            windowManager.addView(composeView, params)
            Log.i(TAG, "Overlay presented for app: $triggerApp")
        } catch (e: Exception) {
            isOverlayVisible = false
            currentOverlayApp = null
            Log.e(TAG, "Failed to show overlay", e)
        }
    }

    private fun gotoHome() {
        try {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Error returning home", e)
        }
    }

    private fun removeOverlay() {
        try {
            composeView?.let {
                if (it.isAttachedToWindow) {
                    windowManager.removeView(it)
                } else {
                    Log.w(TAG, "removeOverlay: View not attached.")
                }
            }
            myLifecycleOwner?.handleDestroy()
            composeView = null
            myLifecycleOwner = null
            isOverlayVisible = false
            currentOverlayApp = null
        } catch (e: Exception) {
            Log.e(TAG, "Failed to remove overlay", e)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "onDestroy service")
        serviceJob.cancel()
        if (isOverlayVisible) {
            removeOverlay()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Watchdog Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Runs the GrindCred app blocker."
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("GrindCred Watchdog")
            .setContentText("Monitoring applications in the background.")
            .setSmallIcon(R.mipmap.ic_launcher_foreground)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
    }
}

// ═══════════════════════════════════════════════════════════════════
// ██  OVERLAY UI  ██████████████████████████████████████████████████
// ═══════════════════════════════════════════════════════════════════

private val COLOR_BG          = Color(0xFF0A0E27)
private val COLOR_CARD        = Color(0xFF131729)
private val COLOR_PRIMARY     = Color(0xFF00D9A3)   // walk / earn
private val COLOR_WARNING     = Color(0xFFFFB800)   // credits < 10
private val COLOR_DANGER      = Color(0xFFFF3B30)   // credits ≤ 5  AND  Unlock button
private val COLOR_TEXT        = Color(0xFFFFFFFF)
private val COLOR_TEXT_MUTED  = Color(0xFF8A8FA8)
private val COLOR_DIVIDER     = Color(0xFF1E2340)

private fun creditColor(credits: Int): Color = when {
    credits <= 5  -> COLOR_DANGER
    credits <= 50 -> COLOR_WARNING
    else          -> COLOR_TEXT
}

@Composable
fun OverlayUI(
    credits: Int,
    onUnlock: () -> Unit,
    onDismiss: () -> Unit,
    onClose: () -> Unit
) {
    var isActionTaken by remember { mutableStateOf(false) }
    var prevCredits by remember { mutableIntStateOf(credits) }

    // ── Pop-in animation for "Walk" text (if credits <= 50) ──
    val showWalkPrompt = credits <= 50
    val walkPromptScale by animateFloatAsState(
        targetValue = if (showWalkPrompt) 1f else 0.8f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "walkPop"
    )
    val walkPromptAlpha by animateFloatAsState(
        targetValue = if (showWalkPrompt) 1f else 0f,
        animationSpec = tween(400),
        label = "walkAlpha"
    )

    // ── Continuous Pulse animation (credit number if <= 50) ──
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulsingScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (credits <= 5) 300 else 450, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    val pulseScale = if (credits <= 50) pulsingScale else 1f


    // ── Continuous Haptic vibration (if credits <= 50 and no action taken) ──
    val context = LocalContext.current
    LaunchedEffect(credits, isActionTaken) {
        if (credits <= 50 && !isActionTaken) {
            while (isActive) {
                HapticController.vibrate(context, durationMs = 150L, hapticEnabled = true)
                delay(1000L) // Repeat every 1 second
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(COLOR_BG),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ── Main Card ──────────────────────────────────────────
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = COLOR_CARD,
                border = BorderStroke(1.dp, COLOR_DIVIDER)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "⚠ APP DETECTED ⚠",
                        style = MaterialTheme.typography.headlineSmall,
                        color = COLOR_TEXT,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = InterFontFamily,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    // Credit balance pill
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = COLOR_CARD
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Remaining Credits",
                                style = MaterialTheme.typography.labelLarge,
                                color = COLOR_TEXT_MUTED,
                                fontWeight = FontWeight.Normal,
                                fontFamily = InterFontFamily
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$credits",
                                modifier = Modifier.graphicsLayer { scaleX = pulseScale; scaleY = pulseScale },
                                style = MaterialTheme.typography.displayMedium,
                                color = creditColor(credits),
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = InterFontFamily
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(40.dp))

            // ── Buttons Section (fixed layout — always all three) ──

            // Button 1 — Unlock (Primary)
            Button(
                onClick = { 
                    isActionTaken = true
                    onUnlock() 
                },
                enabled = credits >= 10 && !isActionTaken,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = COLOR_DANGER,
                    disabledContainerColor = COLOR_CARD
                )
            ) {
                Text(
                    text = if (credits >= 10) "Unlock  (−10 credits)" else "Not enough credits",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = InterFontFamily,
                    color = if (credits >= 10) Color.White else COLOR_TEXT_MUTED
                )
            }

            // "Walk" Text Prompt (Non-clickable)
            Spacer(modifier = Modifier.height(20.dp))
            
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = walkPromptScale
                        scaleY = walkPromptScale
                        alpha  = walkPromptAlpha
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Walk 1,000 steps to earn +10 credits",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = InterFontFamily,
                    color = COLOR_PRIMARY,
                    textAlign = TextAlign.Center
                )
            }

            // Button 3 — Close App (Tertiary)
            Spacer(modifier = Modifier.height(10.dp))

            TextButton(
                onClick = {
                    isActionTaken = true
                    onClose()
                },
                enabled = !isActionTaken,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Close App",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                    fontFamily = InterFontFamily,
                    color = COLOR_TEXT_MUTED
                )
            }
        }
    }
}
