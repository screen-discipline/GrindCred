package com.grindcred.steps.ui.screens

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
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Error
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NavigateNext
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grindcred.steps.data.health.HealthConnectManager.AvailabilityStatus
import com.grindcred.steps.ui.theme.*
import com.grindcred.steps.viewmodel.SetupViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupScreen(
    state: SetupViewModel.SetupState,
    onInstallHealthConnect: () -> Unit,
    onInstallGoogleFit: () -> Unit,
    onRequestPermission: () -> Unit,
    onContinue: () -> Unit,
    onRefresh: () -> Unit,
) {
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
                    imageVector = Icons.Outlined.DirectionsWalk,
                    contentDescription = null,
                    tint = Slate900,
                    modifier = Modifier.size(48.dp),
                )
            }

            Spacer(Modifier.height(24.dp))

            // ── Title ────────────────────────────────────────────
            Text(
                text = "Connect Your Steps",
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(12.dp))

            Text(
                text = "GrindCred reads your steps from Health Connect.\n" +
                        "It doesn't track steps itself — you need a fitness app\n" +
                        "like Google Fit to record your activity.",
                style = MaterialTheme.typography.bodyMedium,
                color = Slate400,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp,
            )

            Spacer(Modifier.height(32.dp))

            // ── Error banner ─────────────────────────────────────
            AnimatedVisibility(
                visible = state.errorMessage != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                state.errorMessage?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ErrorRedDark.copy(alpha = 0.15f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                            .border(1.dp, ErrorRed.copy(alpha = 0.3f), RoundedCornerShape(16.dp)),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Outlined.Error,
                                contentDescription = null,
                                tint = ErrorRed,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ErrorRed,
                            )
                        }
                    }
                }
            }

            // ── Setup Steps ─────────────────────────────────────

            // Step 1: Health Connect
            SetupStepCard(
                stepNumber = 1,
                title = "Health Connect",
                description = if (state.isHealthConnectAvailable)
                    "Health Connect is ready"
                else
                    "Install Health Connect to continue",
                icon = Icons.Outlined.HealthAndSafety,
                isCompleted = state.isHealthConnectAvailable,
                buttonLabel = if (state.isHealthConnectAvailable) "Installed ✓" else "Install / Open",
                buttonEnabled = !state.isHealthConnectAvailable,
                onButtonClick = onInstallHealthConnect,
                accentColor = Emerald500,
            )

            Spacer(Modifier.height(16.dp))

            // Step 2: Google Fit
            SetupStepCard(
                stepNumber = 2,
                title = "Fitness App",
                description = if (state.isGoogleFitInstalled)
                    "Google Fit is installed"
                else
                    "Install a fitness app to record steps",
                icon = Icons.Outlined.FitnessCenter,
                isCompleted = state.isGoogleFitInstalled,
                buttonLabel = if (state.isGoogleFitInstalled) "Installed ✓" else "Install Google Fit",
                buttonEnabled = !state.isGoogleFitInstalled,
                onButtonClick = onInstallGoogleFit,
                accentColor = Teal400,
            )

            Spacer(Modifier.height(16.dp))

            // Step 3: Permissions
            SetupStepCard(
                stepNumber = 3,
                title = "Grant Permission",
                description = if (state.isPermissionGranted)
                    "Step reading permission granted"
                else
                    "Allow GrindCred to read your step data",
                icon = Icons.Outlined.Lock,
                isCompleted = state.isPermissionGranted,
                buttonLabel = if (state.isPermissionGranted) "Granted ✓" else "Grant Permissions",
                buttonEnabled = state.isHealthConnectAvailable && !state.isPermissionGranted,
                onButtonClick = onRequestPermission,
                accentColor = Violet400,
                isLoading = state.isCheckingPermissions,
            )

            Spacer(Modifier.height(32.dp))

            // ── Continue Button ──────────────────────────────────
            Button(
                onClick = onContinue,
                enabled = state.canContinue,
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

            // Data safety note
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.HealthAndSafety,
                    contentDescription = null,
                    tint = Slate400,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Your data is safe and never misused. We respect your privacy.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(12.dp))

            // Refresh hint
            TextButton(onClick = onRefresh) {
                Text(
                    "Refresh status",
                    style = MaterialTheme.typography.labelMedium,
                    color = Slate400,
                )
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}

// ── Reusable Setup Step Card ─────────────────────────────────────────

@Composable
private fun SetupStepCard(
    stepNumber: Int,
    title: String,
    description: String,
    icon: ImageVector,
    isCompleted: Boolean,
    buttonLabel: String,
    buttonEnabled: Boolean,
    onButtonClick: () -> Unit,
    accentColor: Color,
    isLoading: Boolean = false,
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

                if (isLoading) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = accentColor,
                        trackColor = Slate700,
                    )
                } else {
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
}
