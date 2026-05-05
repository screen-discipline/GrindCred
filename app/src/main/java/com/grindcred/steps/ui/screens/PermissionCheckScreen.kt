package com.grindcred.steps.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.NavigateNext
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grindcred.steps.ui.theme.*
import com.grindcred.steps.viewmodel.SystemPermissionState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionCheckScreen(
    state: SystemPermissionState,
    onContinue: () -> Unit
) {
    val context = LocalContext.current

    val requestUsageStats = remember {
        {
            try {
                val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                context.startActivity(intent)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    val requestOverlay = remember {
        {
            try {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                )
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                context.startActivity(intent)
            } catch (e: Exception) {
                 try {
                     val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
                     intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                     context.startActivity(intent)
                 } catch (e2: Exception) {
                     e2.printStackTrace()
                 }
            }
        }
    }

    val requestNotifications = remember {
        {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                try {
                    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    context.startActivity(intent)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    // Animated gradient shimmer
    val infiniteTransition = rememberInfiniteTransition(label = "bgShimmer")
    val gradientOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "offset",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Slate900,
                        Slate800.copy(alpha = 0.7f + 0.3f * gradientOffset),
                        Slate900,
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(24.dp))

            // ── Hero Icon ────────────────────────────────────────
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(Emerald500, Teal400))
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Security,
                    contentDescription = null,
                    tint = Slate900,
                    modifier = Modifier.size(48.dp),
                )
            }

            Spacer(Modifier.height(24.dp))

            // ── Title ────────────────────────────────────────────
            Text(
                text = "System Permissions",
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(12.dp))

            Text(
                text = "To track and enforce app limits, GrindCred needs access to your usage stats and permission to display over other apps.",
                style = MaterialTheme.typography.bodyMedium,
                color = Slate400,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp,
            )

            Spacer(Modifier.height(32.dp))

            // ── Setup Steps ─────────────────────────────────────

            // Step 1: Usage Stats
            PermissionStepCard(
                stepNumber = 1,
                title = "Usage Access",
                description = "Allows the app to see which apps you use and for how long.",
                icon = Icons.Outlined.Lock,
                isCompleted = state.hasUsageStats,
                buttonLabel = if (state.hasUsageStats) "Granted ✓" else "Grant Access",
                buttonEnabled = !state.hasUsageStats,
                onButtonClick = requestUsageStats,
                accentColor = Emerald500,
            )

            Spacer(Modifier.height(16.dp))

            // Step 2: Overlay
            PermissionStepCard(
                stepNumber = 2,
                title = "Display Over Other Apps",
                description = "Allows the app to show block screens when you exceed limits.",
                icon = Icons.Outlined.Layers,
                isCompleted = state.hasOverlay,
                buttonLabel = if (state.hasOverlay) "Granted ✓" else "Grant Overlay",
                buttonEnabled = !state.hasOverlay,
                onButtonClick = requestOverlay,
                accentColor = Teal400,
            )

            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                Spacer(Modifier.height(16.dp))
                
                // Step 3: Notifications
                PermissionStepCard(
                    stepNumber = 3,
                    title = "Push Notifications (Optional)",
                    description = "Get motivational messages and see the watchdog status. GrindCred works fine without it.",
                    icon = Icons.Outlined.Notifications,
                    isCompleted = state.hasNotifications,
                    buttonLabel = if (state.hasNotifications) "Granted ✓" else "Enable Notifications",
                    buttonEnabled = !state.hasNotifications,
                    onButtonClick = requestNotifications,
                    accentColor = Violet400,
                )
            }

            Spacer(Modifier.height(32.dp))

            // ── Continue Button ──────────────────────────────────
            Button(
                onClick = onContinue,
                enabled = state.allGranted,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Emerald500,
                    contentColor = Slate900,
                    disabledContainerColor = Slate700,
                    disabledContentColor = Slate400,
                ),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 0.dp,
                    pressedElevation = 0.dp,
                ),
            ) {
                Text(
                    "Continue",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Outlined.NavigateNext, contentDescription = null)
            }
            
            Spacer(Modifier.height(32.dp))
        }
    }
}

// ── Reusable Setup Step Card ─────────────────────────────────────────

@Composable
private fun PermissionStepCard(
    stepNumber: Int,
    title: String,
    description: String,
    icon: ImageVector,
    isCompleted: Boolean,
    buttonLabel: String,
    buttonEnabled: Boolean,
    onButtonClick: () -> Unit,
    accentColor: Color,
) {
    val containerColor by animateColorAsState(
        targetValue = if (isCompleted) accentColor.copy(alpha = 0.08f) else Slate800,
        animationSpec = tween(400),
        label = "cardBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isCompleted) accentColor.copy(alpha = 0.3f) else Slate700,
        animationSpec = tween(400),
        label = "cardBorder",
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(20.dp)),
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Number badge
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (isCompleted) accentColor.copy(alpha = 0.2f)
                        else Slate700
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (isCompleted) {
                    Icon(
                        Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(24.dp),
                    )
                } else {
                    Text(
                        text = "$stepNumber",
                        style = MaterialTheme.typography.titleMedium,
                        color = Slate300,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Spacer(Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate400,
                )
                Spacer(Modifier.height(12.dp))

                FilledTonalButton(
                    onClick = onButtonClick,
                    enabled = buttonEnabled,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (isCompleted) accentColor.copy(alpha = 0.15f) else accentColor.copy(alpha = 0.2f),
                        contentColor = if (isCompleted) accentColor else accentColor,
                        disabledContainerColor = Slate700.copy(alpha = 0.5f),
                        disabledContentColor = Slate600,
                    ),
                    modifier = Modifier.height(40.dp),
                ) {
                    Icon(
                        imageVector = if (isCompleted) Icons.Outlined.CheckCircle else icon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        buttonLabel,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}
