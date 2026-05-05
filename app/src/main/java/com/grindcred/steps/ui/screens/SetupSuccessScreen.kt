package com.grindcred.steps.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.grindcred.steps.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.LottieProperty
import com.airbnb.lottie.compose.*
import com.grindcred.steps.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun SetupSuccessScreen(
    onContinue: () -> Unit
) {
    var showContent by remember { mutableStateOf(false) }
    var showButton by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(300)
        showContent = true
        delay(1800)
        showButton = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate900)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // App Name
            AnimatedVisibility(
                visible = showContent,
                enter = fadeIn(tween(600))
            ) {
                Text(
                    text = "GrindCred",
                    style = MaterialTheme.typography.labelLarge,
                    color = Emerald500.copy(alpha = 0.8f),
                    letterSpacing = 2.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(32.dp))

            // Main Heading
            AnimatedVisibility(
                visible = showContent,
                enter = fadeIn(tween(600)) + expandVertically(tween(600))
            ) {
                Text(
                    text = "Well Done! You are all Set! 🔥",
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(Modifier.height(52.dp))
            AnimatedVisibility(
                visible = showContent,
                enter = fadeIn(tween(800)) + scaleIn(tween(800, easing = FastOutSlowInEasing), initialScale = 0.7f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .drawBehind {
                            // Add a radial glow to blend the Lottie animation
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Emerald500.copy(alpha = 0.2f),
                                        Emerald500.copy(alpha = 0.05f),
                                        Color.Transparent
                                    ),
                                    center = center,
                                    radius = size.minDimension / 1.5f
                                ),
                                radius = size.minDimension / 1.2f,
                                center = center
                            )
                        }
                ) {
                    val composition by rememberLottieComposition(
                        LottieCompositionSpec.Asset("Gift_Box.json")
                    )
                    
                    val dynamicProperties = rememberLottieDynamicProperties(
                        rememberLottieDynamicProperty(
                            property = LottieProperty.OPACITY,
                            value = 0,
                            keyPath = arrayOf("White Solid 1")
                        ),
                        rememberLottieDynamicProperty(
                            property = LottieProperty.OPACITY,
                            value = 0,
                            keyPath = arrayOf("shadow Outlines", "**")
                        )
                    )

                    LottieAnimation(
                        composition = composition,
                        iterations = 1,
                        dynamicProperties = dynamicProperties,
                        modifier = Modifier.size(320.dp)
                    )
                }
            }

            Spacer(Modifier.height(52.dp))

            // Subtext with highlights
            AnimatedVisibility(
                visible = showContent,
                enter = fadeIn(tween(800, delayMillis = 400))
            ) {
                val subtextContent = buildAnnotatedString {
                    append("Turn ")
                    withStyle(SpanStyle(color = Emerald500, fontWeight = FontWeight.Bold)) {
                        append("fitness")
                    }
                    append(" ")
                    withStyle(SpanStyle(color = Emerald500, fontWeight = FontWeight.Bold)) {
                        append("ON")
                    }
                    append(" and ")
                    withStyle(SpanStyle(color = Emerald500, fontWeight = FontWeight.Bold)) {
                        append("distractions")
                    }
                    append(" ")
                    withStyle(SpanStyle(color = Emerald500, fontWeight = FontWeight.Bold)) {
                        append("OFF")
                    }
                    append(" with GrindCred")
                }
                Text(
                    text = subtextContent,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Slate300,
                    textAlign = TextAlign.Center,
                    lineHeight = 28.sp
                )
            }

            Spacer(Modifier.height(72.dp))

            // Bottom CTA
            val ctaAlpha by animateFloatAsState(
                targetValue = if (showButton) 1f else 0f,
                animationSpec = tween(600),
                label = "ctaAlpha"
            )

            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .alpha(ctaAlpha),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Emerald500,
                    contentColor = Slate900
                ),
                enabled = showButton
            ) {
                Text(
                    text = "Continue",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}




