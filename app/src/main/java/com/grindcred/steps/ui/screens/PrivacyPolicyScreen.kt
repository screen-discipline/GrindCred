package com.grindcred.steps.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NavigateNext
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grindcred.steps.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyPolicyScreen(
    onAccept: () -> Unit
) {
    val context = LocalContext.current
    val privacyUrl = "https://sites.google.com/view/grindcred/privacy-policy"
    val termsUrl = "https://sites.google.com/view/grindcred/terms-of-service"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Slate900, Color(0xFF0F172A), Slate900)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(32.dp))

            // ── Header ───────────────────────────────────────────
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Emerald500.copy(alpha = 0.1f))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Policy,
                    contentDescription = null,
                    tint = Emerald500,
                    modifier = Modifier.size(40.dp)
                )
            }

            Spacer(Modifier.height(24.dp))

            Text(
                text = "We respect your privacy — your data stays yours, always.",
                style = MaterialTheme.typography.headlineSmall,
                color = Emerald400,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(12.dp))

            Text(
                text = "Please review our policies to continue using GrindCred.",
                style = MaterialTheme.typography.bodyMedium,
                color = Slate400,
                textAlign = TextAlign.Center
            )


            Spacer(Modifier.height(40.dp))

            // ── Center Content: Policy Links ─────────────────────
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // ── Do NOT Collect Section ───────────────────────
                Surface(
                    color = Slate800.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(20.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Slate700.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "We Do NOT Collect",
                            style = MaterialTheme.typography.titleMedium,
                            color = Emerald400,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "GrindCred does NOT:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Slate200,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(8.dp))
                        
                        val bulletPoints = listOf(
                            "Sell your data to third parties",
                            "Track your location",
                            "Access your messages or calls",
                            "Share your step count with anyone"
                        )
                        
                        bulletPoints.forEach { point ->
                            Row(modifier = Modifier.padding(vertical = 4.dp)) {
                                Text("•", color = Emerald500, modifier = Modifier.padding(end = 8.dp))
                                Text(text = point, style = MaterialTheme.typography.bodySmall, color = Slate300)
                            }
                        }
                        
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Your fitness data stays on your device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))

                PolicyLinkItem(
                    text = "Privacy Policy",
                    onClick = {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(privacyUrl)))
                    }
                )

                Spacer(Modifier.height(16.dp))

                PolicyLinkItem(
                    text = "Terms of Service",
                    onClick = {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(termsUrl)))
                    }
                )
                
                Spacer(Modifier.height(16.dp))
            }

            Spacer(Modifier.height(24.dp))

            // ── Action Button ────────────────────────────────────
            Button(
                onClick = onAccept,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Emerald500,
                    contentColor = Slate900
                )
            ) {
                Text(
                    "Agree & Continue",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Outlined.NavigateNext, contentDescription = null)
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun PolicyLinkItem(text: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = Slate700.copy(alpha = 0.2f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
        border = androidx.compose.foundation.BorderStroke(1.dp, Slate700.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = Emerald400,
                fontWeight = FontWeight.SemiBold
            )
            Icon(
                imageVector = Icons.Outlined.NavigateNext,
                contentDescription = null,
                tint = Slate400,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
