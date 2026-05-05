package com.grindcred.steps.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.grindcred.steps.ui.theme.*

// ── Phase states for the guided flow ────────────────────────────────
private enum class HintPhase { HINT, WELCOME_BONUS, DONE }

@Composable
fun AppControlDiscoveryHint(
    onDismiss: () -> Unit   // called only after both phases are done
) {
    var phase by remember { mutableStateOf(HintPhase.HINT) }
    var hintVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { hintVisible = true }

    when (phase) {
        HintPhase.HINT -> {
            DiscoveryHintOverlay(
                visible = hintVisible,
                onGotIt = { phase = HintPhase.WELCOME_BONUS }
            )
        }
        HintPhase.WELCOME_BONUS -> {
            WelcomeBonusOverlay(
                onDismiss = {
                    phase = HintPhase.DONE
                    onDismiss()
                }
            )
        }
        HintPhase.DONE -> { /* nothing */ }
    }
}

// ── Discovery Hint (arrow + tooltip) ────────────────────────────────

@Composable
private fun DiscoveryHintOverlay(
    visible: Boolean,
    onGotIt: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenWidthDp = configuration.screenWidthDp.dp

    // BottomNavBar has 2 equal slots. App Control is the RIGHT slot.
    // Center of the right slot = screenWidth * 3/4
    // Arrow is 44dp wide, so offset from end = screenWidth/4 - 22dp
    val arrowEndPadding = (screenWidthDp / 4) - 22.dp

    val infiniteTransition = rememberInfiniteTransition(label = "arrow")
    val arrowOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "arrowFloat"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(100f)
    ) {
        // Dim overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
        )

        // Tooltip + arrow — anchored to bottom
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(start = 16.dp, bottom = 80.dp)  // Removed end = 16.dp to allow absolute positioning of arrow
                .width(280.dp),
            horizontalAlignment = Alignment.End
        ) {
            // Tooltip card
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(500)) + slideInVertically(tween(500)) { 24 },
                exit = fadeOut(tween(300))
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFFFFF9C4),
                    shadowElevation = 16.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 16.dp) // Maintain margin from edge for the card
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                Icons.Outlined.Lightbulb,
                                contentDescription = null,
                                tint = Color(0xFFFBC02D),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Quick Tip",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF616161),
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        Text(
                            "Go here to select apps to block and enable Watchdog to start protection.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF424242),
                            lineHeight = 20.sp,
                            textAlign = TextAlign.Start
                        )

                        Spacer(Modifier.height(20.dp))

                        Button(
                            onClick = onGotIt,
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald500),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Got it!",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Bouncing arrow — aligned exactly to center of right nav slot
            Icon(
                Icons.Outlined.ArrowDownward,
                contentDescription = null,
                tint = Emerald400,
                modifier = Modifier
                    .padding(end = arrowEndPadding)
                    .size(44.dp)
                    .offset(y = arrowOffset.dp)
            )
        }
    }
}

// ── Welcome Bonus overlay (shown after Got It) ───────────────────────

@Composable
private fun WelcomeBonusOverlay(onDismiss: () -> Unit) {
    var confettiDone by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(200f),
        contentAlignment = Alignment.Center
    ) {
        // Dim background
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.75f))
        )

        // One-shot confetti underneath the card
        if (!confettiDone) {
            OneShotConfetti(onFinished = { confettiDone = true })
        }

        // The card
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(tween(400)) + scaleIn(tween(400, easing = FastOutSlowInEasing), initialScale = 0.85f)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF1A2744).copy(alpha = 0.97f),
                shadowElevation = 20.dp,
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                Emerald500.copy(alpha = 0.5f),
                                Teal400.copy(alpha = 0.25f),
                                Violet400.copy(alpha = 0.35f)
                            )
                        ),
                        shape = RoundedCornerShape(24.dp)
                    )
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Close button row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = "Dismiss",
                                tint = Slate400,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // Gift icon with glow ring
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Emerald500.copy(alpha = 0.22f),
                                        Color.Transparent
                                    )
                                )
                            )
                    ) {
                        Icon(
                            Icons.Outlined.CardGiftcard,
                            contentDescription = null,
                            tint = Emerald400,
                            modifier = Modifier.size(38.dp)
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    Text(
                        "Welcome Bonus!",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp
                    )

                    Spacer(Modifier.height(10.dp))

                    Text(
                        "You've received 60 free credits to start your journey. Walk more to earn extra credits and unlock apps!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Slate300,
                        lineHeight = 22.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(24.dp))

                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text(
                            "Awesome, Let's Go!",
                            color = Slate900,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

// ── One-shot confetti — runs once and stops ──────────────────────────

@Composable
private fun OneShotConfetti(onFinished: () -> Unit) {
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
        val colors = listOf(
            Color(0xFFFBBF24), // Amber
            Color(0xFFF472B6), // Pink
            Color(0xFFA78BFA), // Purple
            Color(0xFF60A5FA), // Blue
            Color(0xFF34D399), // Emerald
            Color(0xFFFFFFFF), // White
        )
        List(55) { i ->
            val isUpper = i < 22
            Particle(
                startX = 0.05f + (Math.random().toFloat() * 0.9f),
                startY = if (isUpper) {
                    0.02f + (Math.random().toFloat() * 0.2f)
                } else {
                    0.2f + (Math.random().toFloat() * 0.2f)
                },
                driftX = -0.4f + (Math.random().toFloat() * 0.8f),
                driftY = 0.2f + (Math.random().toFloat() * 0.5f),
                color = colors.random(),
                rotation = (Math.random() * 40f).toFloat() - 20f,
                sizeW = (7 + (Math.random() * 10).toInt()).toFloat(),
                sizeH = (3 + (Math.random() * 6).toInt()).toFloat(),
                delay = (Math.random() * 0.18f).toFloat()
            )
        }
    }

    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2500, easing = LinearOutSlowInEasing)
        )
        onFinished()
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

            val alpha = if (adjustedProgress > 0.6f) {
                1f - ((adjustedProgress - 0.6f) / 0.4f)
            } else 1f

            val scale = if (adjustedProgress < 0.3f) {
                0.5f + (adjustedProgress / 0.3f) * 0.5f
            } else {
                1f - ((adjustedProgress - 0.3f) / 0.7f) * 0.4f
            }

            if (alpha > 0f && x in 0f..w && y in 0f..h) {
                rotate(degrees = p.rotation, pivot = Offset(x, y)) {
                    val pw = p.sizeW.dp.toPx() * scale
                    val ph = p.sizeH.dp.toPx() * scale
                    drawRect(
                        color = p.color.copy(alpha = alpha.coerceIn(0f, 1f)),
                        topLeft = Offset(x - pw / 2, y - ph / 2),
                        size = Size(pw, ph)
                    )
                }
            }
        }
    }
}
