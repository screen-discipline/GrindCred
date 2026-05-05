package com.grindcred.steps.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.grindcred.steps.ui.theme.*
import com.grindcred.steps.viewmodel.AppInfoUiModel
import com.grindcred.steps.viewmodel.SettingsViewModel
import com.grindcred.steps.viewmodel.SystemPermissionState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppControlScreen(
    state: SettingsViewModel.SettingsState,
    permissionState: SystemPermissionState,
    onToggleApp: (String) -> Unit,
    onClearError: () -> Unit,
    onWatchdogToggle: (Boolean) -> Unit,
    onFixPermissions: () -> Unit,
    onBack: () -> Unit,
    showBackButton: Boolean = true,
) {
    var searchQuery by remember { mutableStateOf("") }
    var showWatchdogOffDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0F172A), Slate900, Color(0xFF020617))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // ── Top Bar ──────────────────────────────────────────
            TopAppBar(
                title = { 
                    Text("App Control", style = MaterialTheme.typography.titleMedium, color = Slate200) 
                },
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Back",
                                tint = Slate300,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                ),
            )

            // Main Layout Constraints
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
            ) {
                Spacer(Modifier.height(16.dp))


                // ══════════════════════════════════════════════════
                // ██  WATCHDOG  ██████████████████████████████████
                // ══════════════════════════════════════════════════

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Slate800.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, Slate700.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Watchdog ON/OFF",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Switch(
                                checked = state.isWatchdogEnabled,
                                onCheckedChange = { newValue ->
                                    if (!newValue) {
                                        // Show confirmation before turning OFF
                                        showWatchdogOffDialog = true
                                    } else {
                                        // Turning ON — no confirmation needed
                                        onWatchdogToggle(true)
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = Emerald500
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text("Permissions Status:", style = MaterialTheme.typography.labelMedium, color = Slate400)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Usage Access: ", style = MaterialTheme.typography.bodySmall, color = Slate300)
                            Text(if (permissionState.hasUsageStats) "✅" else "❌", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Overlay Permission: ", style = MaterialTheme.typography.bodySmall, color = Slate300)
                            Text(if (permissionState.hasOverlay) "✅" else "❌", style = MaterialTheme.typography.bodySmall)
                        }

                        if (!permissionState.allGranted) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = onFixPermissions,
                                colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Fix Permissions")
                            }
                        }
                    }
                }

                Spacer(Modifier.height(32.dp))

                // ══════════════════════════════════════════════════
                // ██  MONITORED APPS SECTION  █████████████████████
                // ══════════════════════════════════════════════════

                Text(
                    text = "Monitored Apps",
                    style = MaterialTheme.typography.titleMedium,
                    color = Slate200,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Toggle the switches to monitor specific apps.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate400,
                )

                Spacer(Modifier.height(16.dp))

                // ── Search Apps ────────────────────────────────────
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search apps...", color = Slate400) },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Outlined.Search, null, tint = Slate400) },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Slate800,
                        unfocusedContainerColor = Slate800.copy(alpha = 0.5f),
                        focusedBorderColor = Emerald500,
                        unfocusedBorderColor = Slate700,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Slate300,
                    ),
                )

                Spacer(Modifier.height(16.dp))

                // ── Error Banner ─────────────────────────────────
                AnimatedVisibility(
                    visible = state.errorMessage != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    state.errorMessage?.let { msg ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ErrorRedDark.copy(alpha = 0.12f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                                .border(1.dp, ErrorRed.copy(alpha = 0.25f), RoundedCornerShape(12.dp)),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Outlined.ErrorOutline, null, tint = ErrorRed, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(msg, style = MaterialTheme.typography.bodySmall, color = Slate300)
                            }
                        }
                    }
                }

                // ── List of Apps ─────────────────────────────────
                val filteredApps = if (searchQuery.isBlank()) {
                    state.installedApps
                } else {
                    state.installedApps.filter { it.appName.contains(searchQuery, ignoreCase = true) }
                }

                if (state.isLoading) {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Emerald500)
                    }
                } else if (filteredApps.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text("No apps found.", color = Slate400)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(filteredApps, key = { it.packageName }) { app ->
                            AppSelectItemRow(
                                app = app,
                                onToggle = { onToggleApp(app.packageName) }
                            )
                        }
                    }
                }
            }
        }
    }

    // ── Watchdog Disable Confirmation Dialog ─────────────────────────
    if (showWatchdogOffDialog) {
        AlertDialog(
            onDismissRequest = { showWatchdogOffDialog = false },
            icon = {
                Icon(
                    Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    tint = WarningAmber
                )
            },
            title = {
                Text(
                    text = "Turn Off Watchdog?",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Text(
                    text = "You've been so amazing till now - being disciplined towards achieving your goals! Keep tracking to become a better you :)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate300,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showWatchdogOffDialog = false
                        onWatchdogToggle(false)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)
                ) {
                    Text("Turn Off", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showWatchdogOffDialog = false },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Slate300)
                ) {
                    Text("Cancel")
                }
            },
            containerColor = Slate800,
            shape = RoundedCornerShape(20.dp)
        )
    }
}

@Composable
private fun AppSelectItemRow(
    app: AppInfoUiModel,
    onToggle: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() },
        shape = RoundedCornerShape(12.dp),
        color = if (app.isSelected) Emerald500.copy(alpha = 0.1f) else Slate800.copy(alpha = 0.4f),
        border = BorderStroke(
            width = 1.dp,
            color = if (app.isSelected) Emerald500.copy(alpha = 0.4f) else Slate700.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val iconBitmap = remember(app.packageName) {
                app.icon.toBitmap().asImageBitmap()
            }

            Image(
                bitmap = iconBitmap,
                contentDescription = null,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
            )

            Spacer(Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appName,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Slate200,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = formatUsageTime(app.usageTimeToday),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (app.usageTimeToday > 0) Emerald400 else Slate400,
                )
            }

            Checkbox(
                checked = app.isSelected,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = Emerald500,
                    uncheckedColor = Slate400,
                    checkmarkColor = Slate900
                )
            )
        }
    }
}
@Composable
private fun formatUsageTime(timeMillis: Long): String {
    if (timeMillis <= 0) return "Not used today"
    
    val hours = java.util.concurrent.TimeUnit.MILLISECONDS.toHours(timeMillis)
    val minutes = java.util.concurrent.TimeUnit.MILLISECONDS.toMinutes(timeMillis) % 60
    val seconds = java.util.concurrent.TimeUnit.MILLISECONDS.toSeconds(timeMillis) % 60
    
    return when {
        hours > 0 -> "${hours}h ${minutes}m"
        minutes > 0 -> "${minutes}m ${seconds}s"
        else -> "${seconds}s"
    }
}
