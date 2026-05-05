package com.grindcred.steps.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.NavigateNext
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grindcred.steps.R
import com.grindcred.steps.ui.theme.*

/**
 * A guidance screen that helps users enable required settings in Google Fit.
 * Inserted into the onboarding flow to improve step tracking accuracy.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun GoogleFitSetupScreen(
    onContinue: () -> Unit
) {
    val context = LocalContext.current
    val guides = listOf(
        R.drawable.guide1,
        R.drawable.guide2,
        R.drawable.guide3,
        R.drawable.guide4,
        R.drawable.guide5,
        R.drawable.guide6,
        R.drawable.guide7
    )
    // Removed old pagerState declaration to move it inside the scope where guides is used

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Slate900, Color(0xFF0B1120), Slate900)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(16.dp))

            // ── Hero Icon ─────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Emerald500.copy(alpha = 0.15f))
                    .border(1.dp, Emerald500.copy(alpha = 0.3f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.FitnessCenter,
                    contentDescription = null,
                    tint = Emerald500,
                    modifier = Modifier.size(32.dp)
                )
            }

            Spacer(Modifier.height(24.dp))

            // ── Title ────────────────────────────────────────────
            Text(
                text = "Enable Activity Tracking",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(16.dp))

            // ── Description ──────────────────────────────────────
            Text(
                text = "To track your steps accurately, we need to ensure activity tracking is enabled in your Google Fit settings. This allows us to sync your data and provide real-time insights.",
                style = MaterialTheme.typography.bodyMedium,
                color = Slate400,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp
            )

            Spacer(Modifier.height(32.dp))

            // ── Guide Pager ──────────────────────────────────────
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp)
                    .border(1.dp, Slate700.copy(alpha = 0.5f), RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                color = Slate800.copy(alpha = 0.3f)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val totalPages = guides.size + 1
                    val pagerState = rememberPagerState(pageCount = { totalPages })

                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) { page ->
                        when (page) {
                            3 -> {
                                // Special Instruction Page between guide3 and guide4
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ErrorOutline,
                                        contentDescription = null,
                                        tint = Amber400,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Spacer(Modifier.height(20.dp))
                                    Text(
                                        text = "Important",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = Amber400,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(16.dp))
                                    Text(
                                        text = buildAnnotatedString {
                                            append("To ensure activity tracking works correctly, please allow access in Health permissions.\n\n")
                                            append("Select either:\n• ")
                                            withStyle(style = androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold, color = Color.White)) {
                                                append("Allow all data")
                                            }
                                            append("\nOR\n• Enable at least ")
                                            withStyle(style = androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold, color = Color.White)) {
                                                append("Steps (Read & Write)")
                                            }
                                            append("\n\nWithout this, the app may not be able to track your activity properly.")
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Slate300,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 22.sp
                                    )
                                }
                            }
                            else -> {
                                val guideIndex = if (page < 3) page else page - 1
                                Image(
                                    painter = painterResource(id = guides[guideIndex]),
                                    contentDescription = "Step ${guideIndex + 1}",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(16.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                    contentScale = ContentScale.Fit
                                )
                            }
                        }
                    }

                    // Pager Indicators
                    Row(
                        modifier = Modifier
                            .padding(bottom = 20.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(totalPages) { iteration ->
                            val color = if (pagerState.currentPage == iteration) {
                                if (iteration == 3) Amber400 else Emerald500
                            } else Slate600
                            val size = if (pagerState.currentPage == iteration) 8.dp else 6.dp
                            Box(
                                modifier = Modifier
                                    .padding(4.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .size(size)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(40.dp))

            // ── Buttons ──────────────────────────────────────────
            Button(
                onClick = {
                    val intent = context.packageManager.getLaunchIntentForPackage("com.google.android.apps.fitness")
                    if (intent != null) {
                        context.startActivity(intent)
                    } else {
                        // Play store fallback if Google Fit is not found
                        try {
                            val playStoreIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=com.google.android.apps.fitness"))
                            context.startActivity(playStoreIntent)
                        } catch (e: Exception) {
                            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=com.google.android.apps.fitness"))
                            context.startActivity(webIntent)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Slate800,
                    contentColor = Color.White
                ),
                border = BorderStroke(1.dp, Slate700)
            ) {
                Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(12.dp))
                Text("Open Google Fit", fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = { onContinue() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Emerald500,
                    contentColor = Slate900
                )
            ) {
                Text("Continue", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Outlined.NavigateNext, contentDescription = null)
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}
