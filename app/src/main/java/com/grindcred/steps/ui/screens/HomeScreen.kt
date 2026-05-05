package com.grindcred.steps.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grindcred.steps.utils.constants.AppConstants
import com.grindcred.steps.ui.components.AddStepsDialog
import com.grindcred.steps.ui.components.WeeklyStepsChart
import com.grindcred.steps.ui.theme.*
import com.grindcred.steps.utils.extensions.DateTimeUtils
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.grindcred.steps.viewmodel.HomeViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

// ── Color helpers ────────────────────────────────────────────────────
private fun creditColor(credits: Int): Color = when {
    credits > 50   -> Color(0xFF39FF14)   // Neon Green
    credits in 11..50 -> Color(0xFFFFD700) // Gold (Yellow)
    else   -> Color(0xFFFF4444)    // Red  (≤10 is critical)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: HomeViewModel.HomeState,
    onRefresh: () -> Unit,
    onGoToAppControl: () -> Unit,
    onGoToSettings: () -> Unit,
    onAddManualSteps: (date: String, amount: Int, isMinutes: Boolean) -> Unit,
    onClearSuccess: () -> Unit,
    onGoToRewards: () -> Unit = {},
    onClearUnseenRewards: () -> Unit = {},
    onGoToGoogleFitSetup: () -> Unit = {},
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showAddStepsDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    // ── Auto-Refresh Logic ───────────────────────────────────────
    // 1. Immediate sync on Resume (app opens or screen visible)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // 2. Periodic sync while active (every 30 seconds)
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000) // 30 second interval
            // Only trigger if not already syncing to avoid overlap
            if (!state.isSyncing) {
                onRefresh()
            }
        }
    }

    // ── Handle Success Messages ──────────────────────────────────
    LaunchedEffect(state.successMessage) {
        state.successMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            onClearSuccess()
        }
    }

    // ── Pulsing glow for low credits ─────────────────────────────
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")

    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseScale",
    )

    // ── Step ring progress ───────────────────────────────────────
    val progress = (state.todaySteps.toFloat() / AppConstants.MAX_DAILY_STEPS).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = if (state.isLoading) 0f else progress,
        animationSpec = tween(1000, easing = FastOutSlowInEasing),
        label = "ring",
    )

    val manualStepsLabel = "Add Steps"
    val manualStepsIcon = Icons.Outlined.AddCircleOutline
    val manualStepsColor = Emerald500

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = Slate900,
                drawerShape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp),
                modifier = Modifier.width(300.dp)
            ) {
                Spacer(Modifier.height(48.dp))
                Text(
                    "GrindCred",
                    modifier = Modifier.padding(24.dp),
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                HorizontalDivider(color = Slate700)
                Spacer(Modifier.height(16.dp))
                ManualStepsDrawerItem(
                    isLogged = false,
                    itemLabel = manualStepsLabel,
                    icon = manualStepsIcon,
                    color = manualStepsColor,
                    onClick = {
                        scope.launch { drawerState.close() }
                        showAddStepsDialog = true
                    }
                )

                NavigationDrawerItem(
                    label = { Text("My Rewards", color = Slate100) },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        onGoToRewards()
                    },
                    icon = { Icon(Icons.Outlined.EmojiEvents, null, tint = Color(0xFFFFD700)) },
                    modifier = Modifier.padding(horizontal = 12.dp),
                    colors = NavigationDrawerItemDefaults.colors(
                        unselectedContainerColor = Color.Transparent
                    )
                )
                NavigationDrawerItem(
                    label = { Text("Settings", color = Slate100) },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        onGoToSettings()
                    },
                    icon = { Icon(Icons.Outlined.Settings, null, tint = Color(0xFFA78BFA)) },
                    modifier = Modifier.padding(horizontal = 12.dp),
                    colors = NavigationDrawerItemDefaults.colors(
                        unselectedContainerColor = Color.Transparent
                    )
                )
            }
        },
        content = {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (state.isWatchdogEnabled) Emerald500 else ErrorRed)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (state.isWatchdogEnabled) "Watchdog Active" else "Watchdog Paused",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Slate300
                                )
                            }
                        },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Outlined.Menu, "Menu", tint = Slate100)
                        }
                    },
                    actions = {
                        IconButton(onClick = onRefresh, enabled = !state.isSyncing) {
                            if (state.isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = Emerald500,
                                )
                            } else {
                                Icon(
                                    Icons.Outlined.Refresh,
                                    contentDescription = "Refresh",
                                    tint = Slate300,
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Slate900,
                    ),
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Slate900, Color(0xFF0B1120), Slate900)
                        )
                    )
                    .padding(innerPadding)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.height(32.dp))
                    HomeScreenContent(state, onGoToGoogleFitSetup)
                }
            }
        }
    }
)

    if (showAddStepsDialog) {
        AddStepsDialog(
            onDismiss = { showAddStepsDialog = false },
            onSave = onAddManualSteps
        )
    }

    state.unseenRewards.firstOrNull()?.let { reward ->
        RewardPopup(
            reward = reward,
            onDismiss = onClearUnseenRewards
        )
    }
}

@Composable
private fun ManualStepsDrawerItem(
    isLogged: Boolean,
    itemLabel: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    onClick: () -> Unit
) {
    NavigationDrawerItem(
        label = {
            Text(
                text = itemLabel,
                color = if (isLogged) Slate400 else Slate100
            )
        },
        selected = false,
        onClick = { if (!isLogged) onClick() },
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color
            )
        },
        modifier = Modifier.padding(horizontal = 12.dp),
        colors = NavigationDrawerItemDefaults.colors(
            unselectedContainerColor = Color.Transparent
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RewardPopup(reward: com.grindcred.steps.model.Reward, onDismiss: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "reward")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    val rotate by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rotate"
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        ConfettiEffect()
        
        BasicAlertDialog(
            onDismissRequest = onDismiss,
            modifier = Modifier
                .clip(RoundedCornerShape(28.dp))
                .background(Slate800)
                .border(2.dp, Brush.linearGradient(listOf(Emerald400, Teal400, Violet400)), RoundedCornerShape(28.dp))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Determine icon and color based on award tier
                val (icon, color, label) = when (reward.type) {
                    "TROPHY_GOLD" -> Triple(Icons.Outlined.EmojiEvents, Color(0xFFFFD700), "GOLD TROPHY")
                    "TROPHY_SILVER" -> Triple(Icons.Outlined.MilitaryTech, Color(0xFFC0C0C0), "SILVER TROPHY")
                    else -> Triple(Icons.Outlined.WorkspacePremium, Color(0xFFCD7F32), "BRONZE TROPHY")
                }
                
                Spacer(Modifier.height(16.dp))
                
                // Celebratory Icon with animations
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(100.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            rotationZ = rotate
                        }
                        .drawBehind {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(color.copy(alpha = 0.4f), Color.Transparent)
                                ),
                                radius = size.width * 0.8f
                            )
                        }
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = color
                    )
                }
                
                Spacer(Modifier.height(16.dp))
                
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = color.copy(alpha = 0.8f),
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
                
                Spacer(Modifier.height(8.dp))
                
                Text(
                    "Milestone Reached!",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Black
                )
                
                Spacer(Modifier.height(12.dp))
                
                Text(
                    text = "\uD83C\uDFC6 Champion move! You just crossed ${NumberFormat.getIntegerInstance().format(reward.milestone)} steps. Keep walking, keep winning!",
                    color = Slate300,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 20.sp
                )
                
                Spacer(Modifier.height(24.dp))
                
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = color),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "AWESOME!",
                        color = Slate900,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
                
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

/**
 * A one-shot confetti burst effect for reward celebrations.
 * Particles burst from center and above, drift outward and downward, then fade away.
 */
@Composable
private fun ConfettiEffect() {
    data class Particle(
        val startX: Float,
        val startY: Float,
        val driftX: Float,
        val driftY: Float,
        val color: Color,
        val rotation: Float,
        val sizeW: Float,
        val sizeH: Float,
        val delay: Float
    )

    val particles = remember {
        val colors = listOf(Emerald400, Teal400, Violet400, Color.Yellow, Color.Cyan, Color.White, Amber400)
        List(65) { i ->
            // First 25 particles spawn above the popup (upper portion of screen)
            val isUpper = i < 25
            Particle(
                startX = 0.05f + (Math.random().toFloat() * 0.9f),          // full width spread
                startY = if (isUpper) {
                    0.02f + (Math.random().toFloat() * 0.2f)                // top area (2%-22%)
                } else {
                    0.2f + (Math.random().toFloat() * 0.2f)                 // mid area (20%-40%)
                },
                driftX = -0.4f + (Math.random().toFloat() * 0.8f),          // spread left/right
                driftY = 0.2f + (Math.random().toFloat() * 0.5f),           // drift downward
                color = colors.random(),
                rotation = (Math.random() * 40f).toFloat() - 20f,           // gentle tilt
                sizeW = (7 + (Math.random() * 10).toInt()).toFloat(),
                sizeH = (3 + (Math.random() * 6).toInt()).toFloat(),
                delay = (Math.random() * 0.18f).toFloat()
            )
        }
    }

    // One-shot animation: 0 → 1 over 2500ms, no repeat
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2500, easing = LinearOutSlowInEasing)
        )
    }

    val currentProgress = progress.value

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        particles.forEach { p ->
            val adjustedProgress = ((currentProgress - p.delay) / (1f - p.delay)).coerceIn(0f, 1f)
            if (adjustedProgress <= 0f) return@forEach

            val x = (p.startX + p.driftX * adjustedProgress) * w
            val y = (p.startY + p.driftY * adjustedProgress) * h

            // Fade out in the last 40%
            val alpha = if (adjustedProgress > 0.6f) {
                1f - ((adjustedProgress - 0.6f) / 0.4f)
            } else 1f

            // Subtle scale-up then shrink
            val scale = if (adjustedProgress < 0.3f) {
                0.5f + (adjustedProgress / 0.3f) * 0.5f
            } else {
                1f - ((adjustedProgress - 0.3f) / 0.7f) * 0.4f
            }

            if (alpha > 0f && x in 0f..w && y in 0f..h) {
                rotate(degrees = p.rotation, pivot = androidx.compose.ui.geometry.Offset(x, y)) {
                    val pw = p.sizeW.dp.toPx() * scale
                    val ph = p.sizeH.dp.toPx() * scale
                    drawRect(
                        color = p.color.copy(alpha = alpha.coerceIn(0f, 1f)),
                        topLeft = androidx.compose.ui.geometry.Offset(x - pw / 2, y - ph / 2),
                        size = androidx.compose.ui.geometry.Size(pw, ph)
                    )
                }
            }
        }
    }
}



@Composable
private fun HomeScreenContent(state: HomeViewModel.HomeState, onGoToGoogleFitSetup: () -> Unit) {
    val progress = (state.todaySteps.toFloat() / AppConstants.MAX_DAILY_STEPS).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = if (state.isLoading) 0f else progress,
        animationSpec = tween(1000, easing = FastOutSlowInEasing),
        label = "ring",
    )

    val cColor = creditColor(state.totalCredits)
    val isLowCredits = state.totalCredits <= 10

    // Pulsing glow for low credits
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseAlpha",
    )
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseScale",
    )

    // ══════════════════════════════════════════════════
    // ██  MAIN CREDIT BALANCE  ████████████████████████
    // ══════════════════════════════════════════════════

    Text(
        text = "Your Credits",
        style = MaterialTheme.typography.titleMedium,
        color = Slate400,
    )

    Spacer(Modifier.height(8.dp))

    // Animated credit counter
    val displayCredits by animateIntAsState(
        targetValue = state.totalCredits,
        animationSpec = tween(800, easing = FastOutSlowInEasing),
        label = "credits",
    )

    Box(contentAlignment = Alignment.Center) {
        // Pulsing glow background when low credits
        if (isLowCredits && !state.isLoading) {
            Box(
                modifier = Modifier
                    .size((120 * pulseScale).dp)
                    .clip(CircleShape)
                    .background(
                        cColor.copy(alpha = pulseAlpha * 0.15f)
                    )
            )
        }

        Text(
            text = NumberFormat.getNumberInstance(Locale.getDefault())
                .format(displayCredits),
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 80.sp,
                letterSpacing = (-3).sp,
            ),
            color = if (state.isLoading) Slate600
            else if (isLowCredits) cColor.copy(alpha = pulseAlpha)
            else cColor,
            fontWeight = FontWeight.Black,
        )
    }

    Spacer(Modifier.height(8.dp))

    // Credit tier badge
    if (!state.isLoading) {
        val (tierLabel, tierIcon) = when {
            state.totalCredits > 50   -> "Healthy Balance" to Icons.Outlined.CheckCircle
            state.totalCredits in 11..50 -> "Getting Low" to Icons.Outlined.Warning
            else -> "Critical — Walk More!" to Icons.Outlined.ErrorOutline
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(cColor.copy(alpha = 0.1f))
                .border(1.dp, cColor.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
                .padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
            Icon(tierIcon, null, tint = cColor, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(tierLabel, style = MaterialTheme.typography.labelMedium, color = cColor)
        }
    }
    
    
    Spacer(Modifier.height(12.dp))
    
    // ── Conversion Help Note ─────────────────────────────────────────
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Slate800.copy(alpha = 0.2f),
        modifier = Modifier.padding(horizontal = 16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Icon(
                Icons.Outlined.Info,
                contentDescription = null,
                tint = Slate400,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "10 Credits = 10 Minutes of App Usage",
                style = MaterialTheme.typography.labelSmall,
                color = Slate400,
                fontWeight = FontWeight.Normal
            )
        }
    }

    Spacer(Modifier.height(24.dp))

    // ══════════════════════════════════════════════════
    // ██  STEP PROGRESS RING  █████████████████████████
    // ══════════════════════════════════════════════════

    val ringColor = when {
        progress >= 1f   -> SuccessGreen
        progress >= 0.5f -> Emerald500
        else             -> Teal400
    }

    Box(
        modifier = Modifier
            .size(200.dp)
            .drawBehind {
                val sw = 12.dp.toPx()
                val inset = sw / 2

                // Track
                drawCircle(
                    color = Slate700,
                    radius = (size.minDimension / 2) - inset,
                    style = Stroke(width = sw, cap = StrokeCap.Round),
                )

                // Arc
                drawArc(
                    brush = Brush.sweepGradient(
                        0f to ringColor.copy(alpha = 0.5f),
                        animatedProgress to ringColor,
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    style = Stroke(width = sw, cap = StrokeCap.Round),
                    topLeft = Offset(inset, inset),
                    size = androidx.compose.ui.geometry.Offset(sw, sw).let { 
                        androidx.compose.ui.geometry.Size(size.width - sw, size.height - sw)
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        if (state.isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(36.dp),
                color = Emerald500,
                strokeWidth = 3.dp,
            )
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val displaySteps by animateIntAsState(
                    targetValue = state.todaySteps,
                    animationSpec = tween(800, easing = FastOutSlowInEasing),
                    label = "steps",
                )
                Text(
                    text = NumberFormat.getNumberInstance(Locale.getDefault())
                        .format(displaySteps),
                    style = MaterialTheme.typography.displayMedium.copy(fontSize = 36.sp),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "steps today",
                    style = MaterialTheme.typography.labelMedium,
                    color = Slate400,
                )
            }
        }
    }
    
    Spacer(Modifier.height(8.dp))
    
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onGoToGoogleFitSetup() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = null,
            tint = Slate400,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = "Steps not syncing?",
            style = MaterialTheme.typography.bodySmall,
            color = Slate400,
            fontWeight = FontWeight.Medium
        )
    }

    Spacer(Modifier.height(20.dp))

    // ══════════════════════════════════════════════════
    // ██  DAILY STATS CARDS  ██████████████████████████
    // ══════════════════════════════════════════════════

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StatCard(
            modifier = Modifier.weight(1f),
            label = " Credit Earned Today",
            value = "${state.todayCredits}",
            icon = Icons.Outlined.Stars,
            color = Emerald500,
        )
        StatCard(
            modifier = Modifier.weight(1f),
            label = "Est. Usage Left",
            value = DateTimeUtils.formatCreditsToUsageTime(state.totalCredits),
            icon = Icons.Outlined.Timer,
            color = Teal400,
        )
    }

    Spacer(Modifier.height(20.dp))

    // ══════════════════════════════════════════════════
    // ██  SMART MESSAGE  ██████████████████████████████
    // ══════════════════════════════════════════════════

    if (state.smartMessage.isNotBlank() && !state.isLoading) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Violet400.copy(alpha = 0.08f),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Violet400.copy(alpha = 0.2f), RoundedCornerShape(16.dp)),
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Outlined.Lightbulb,
                    null,
                    tint = Violet400,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = state.smartMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate300,
                )
            }
        }
    }

    Spacer(Modifier.height(12.dp))

    // ── Error banner ─────────────────────────────────
    AnimatedVisibility(
        visible = state.errorMessage != null,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        state.errorMessage?.let { msg ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ErrorRedDark.copy(alpha = 0.12f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ErrorRed.copy(alpha = 0.25f), RoundedCornerShape(16.dp)),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Outlined.ErrorOutline,
                        null,
                        tint = ErrorRed,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate300,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    Spacer(Modifier.height(32.dp))

    WeeklyStepsChart(
        weeklySteps = state.weeklySteps,
        modifier = Modifier
            .fillMaxWidth()
    )

    Spacer(Modifier.height(24.dp))

    // ── Usage Summary Section ─────────────────────────────────────
    UsageSummaryCard(spentCreditsToday = state.spentCreditsToday)

    Spacer(Modifier.height(48.dp))
}

@Composable
private fun UsageSummaryCard(spentCreditsToday: Map<String, Int>) {
    val totalSpent = spentCreditsToday.values.sum()
    val context = LocalContext.current
    val pm = remember { context.packageManager }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Slate800.copy(alpha = 0.4f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Slate700.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Today's Usage Summary",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "$totalSpent credits used",
                style = MaterialTheme.typography.bodyMedium,
                color = Slate300
            )

            if (spentCreditsToday.isEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "No credits used today",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate400
                )
            } else {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Used On:",
                    style = MaterialTheme.typography.labelMedium,
                    color = Emerald500,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))

                spentCreditsToday.forEach { (packageName, credits) ->
                    val appName = remember(packageName) {
                        try {
                            val info = pm.getApplicationInfo(packageName, 0)
                            pm.getApplicationLabel(info).toString()
                        } catch (e: Exception) {
                            packageName
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "•",
                            color = Emerald500,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = appName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Slate200,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "$credits credits",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Slate300,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Slate800.copy(alpha = 0.4f),
        modifier = modifier.border(1.dp, Slate700.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Slate400,
                textAlign = TextAlign.Center
            )
        }
    }
}
