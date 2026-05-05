package com.grindcred.steps.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForwardIos
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.grindcred.steps.ui.theme.*
import com.grindcred.steps.utils.constants.AppConstants
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.sp
import com.grindcred.steps.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onSendFeedback: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    
    // Battery Optimization State
    var isIgnoringBatteryOptimizations by remember { 
        mutableStateOf(
            (context.getSystemService(Context.POWER_SERVICE) as PowerManager)
                .isIgnoringBatteryOptimizations(context.packageName)
        )
    }

    // Refresh status when returning to app
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                isIgnoringBatteryOptimizations = pm.isIgnoringBatteryOptimizations(context.packageName)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val privacyUrl = "https://sites.google.com/view/grindcred/privacy-policy"
    val termsUrl = "https://sites.google.com/view/grindcred/terms-of-service"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate900)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
        ) {
            TopAppBar(
                title = { 
                    Text("Settings", style = MaterialTheme.typography.titleMedium, color = Slate200) 
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                            tint = Slate300,
                        )
                    }
                }
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
            ) {
                Spacer(Modifier.height(16.dp))

                Text(
                    text = "About",
                    style = MaterialTheme.typography.titleMedium,
                    color = Emerald500,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                Surface(
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                    color = Slate800.copy(alpha = 0.4f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Slate700.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(bottom = 4.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.app_logo),
                                contentDescription = null,
                                modifier = Modifier
                                    .size(32.dp)
                                    .padding(end = 8.dp)
                            )
                            Text(
                                text = "GrindCred",
                                style = MaterialTheme.typography.titleLarge,
                                color = Slate200,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Version 1.0",
                            style = MaterialTheme.typography.labelMedium,
                            color = Slate400
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "Turn your physical activity into digital discipline.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Slate300
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Earn credits by walking and use them to control app usage",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Slate300
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))

                Surface(
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                    color = Slate800.copy(alpha = 0.4f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Slate700.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        SettingsListItem(
                            title = "Privacy Policy",
                            icon = Icons.Outlined.Policy,
                            onClick = {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(privacyUrl)))
                            }
                        )
                        HorizontalDivider(color = Slate700.copy(alpha = 0.3f), modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsListItem(
                            title = "Terms of Service",
                            icon = Icons.Outlined.Description,
                            onClick = {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(termsUrl)))
                            }
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
                // ── Background & Battery Settings ──────────────────────────────
                Text(
                    text = "Background & Battery Settings",
                    style = MaterialTheme.typography.titleMedium,
                    color = Emerald500,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Slate800.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, Slate700.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isIgnoringBatteryOptimizations) Icons.Default.CheckCircle else Icons.Default.Warning,
                                contentDescription = null,
                                tint = if (isIgnoringBatteryOptimizations) Emerald500 else Color(0xFFFFB800),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isIgnoringBatteryOptimizations) "Optimization is OFF" else "Optimization is ON",
                                style = MaterialTheme.typography.titleSmall,
                                color = Slate200,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        
                        Spacer(Modifier.height(8.dp))
                        
                        Text(
                            text = if (isIgnoringBatteryOptimizations) 
                                "The app is allowed to run smoothly in the background without restrictions." 
                                else "Background features like app monitoring and overlays may stop working if this is enabled.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Slate400,
                            lineHeight = 20.sp
                        )
                        
                        Spacer(Modifier.height(16.dp))

                        Button(
                            onClick = {
                                try {
                                    val intent = if (!isIgnoringBatteryOptimizations) {
                                        // Request direct exclusion (Popup dialog)
                                        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                            data = Uri.parse("package:${context.packageName}")
                                        }
                                    } else {
                                        // Open general list to allow re-enabling
                                        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                    }
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    // Fallback for some OEMs or if specific intent fails
                                    val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                    context.startActivity(intent)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isIgnoringBatteryOptimizations) Slate700.copy(alpha = 0.6f) else Emerald500,
                                contentColor = if (isIgnoringBatteryOptimizations) Slate200 else Slate900
                            )
                        ) {
                            Text(
                                text = if (isIgnoringBatteryOptimizations) "On Battery Optimization" else "Disable Battery Optimization",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))
                Text(
                    text = "Feedback",
                    style = MaterialTheme.typography.titleMedium,
                    color = Emerald500,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                Surface(
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                    color = Slate800.copy(alpha = 0.4f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Slate700.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = "This is completely anonymous - we won't capture any data",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Slate400,
                            lineHeight = 20.sp,
                            modifier = Modifier.padding(16.dp)
                        )
                        HorizontalDivider(color = Slate700.copy(alpha = 0.3f), modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsListItem(
                            title = "Send Feedback",
                            icon = Icons.Outlined.Feedback,
                            onClick = onSendFeedback
                        )
                    }
                }

                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

@Composable
fun SettingsListItem(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Slate400,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = Slate200,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowForwardIos,
            contentDescription = "Open",
            tint = Slate400,
            modifier = Modifier.size(16.dp)
        )
    }
}
