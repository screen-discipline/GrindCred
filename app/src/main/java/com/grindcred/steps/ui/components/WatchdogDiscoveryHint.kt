package com.grindcred.steps.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.grindcred.steps.ui.theme.*

@Composable
fun WatchdogDiscoveryHint(
    onDismiss: () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    
    LaunchedEffect(Unit) {
        visible = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(100f)
    ) {
        // Semi-transparent overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.7f))
        )

        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 196.dp, end = 0.dp) // Pushed down so Arrow starts exactly under switch
                .width(280.dp),
            horizontalAlignment = Alignment.End
        ) {
            // Floating Arrow pointing UP to the switch
            val infiniteTransition = rememberInfiniteTransition(label = "arrow")
            val arrowOffset by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 12f,
                animationSpec = infiniteRepeatable(
                    animation = tween(800, easing = EaseInOutCirc),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "arrowFloat"
            )

            Icon(
                Icons.Outlined.ArrowUpward,
                contentDescription = null,
                tint = Emerald400,
                modifier = Modifier
                    .padding(end = 44.dp, bottom = 8.dp) // Exact calculation: 24dp(screen margin) + 16dp(card padding) + 26dp(half switch) - 22dp(half icon) = 44dp
                    .size(44.dp)
                    .offset(y = (-arrowOffset).dp)
            )

            // Tooltip / Sticky Note
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(600)) + slideInVertically(tween(600)) { -20 },
                exit = fadeOut(tween(400))
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFFFFF9C4), // Light Yellow sticky note
                    shadowElevation = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.Start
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
                                "Watchdog Setup",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF616161),
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(Modifier.height(8.dp))

                        Text(
                            "When ON, selected apps will be blocked with an overlay. Turn OFF to allow normal access.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF424242),
                            lineHeight = 18.sp,
                            textAlign = TextAlign.Start
                        )

                        Spacer(Modifier.height(16.dp))

                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Emerald500
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text(
                                "Got it!",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}
