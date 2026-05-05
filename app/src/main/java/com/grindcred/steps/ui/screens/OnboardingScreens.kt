package com.grindcred.steps.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grindcred.steps.ui.theme.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.grindcred.steps.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds

@Composable
fun OnboardingScreen1(onNext: () -> Unit) {
    var headingVisible by remember { mutableStateOf(false) }
    var subtextVisible by remember { mutableStateOf(false) }
    var buttonVisible by remember { mutableStateOf(false) }

    val blurAnim = remember { Animatable(8f) }
    val alphaAnim = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            alphaAnim.animateTo(1f, tween(600, easing = LinearEasing))
        }
        launch {
            blurAnim.animateTo(0f, tween(600, easing = LinearEasing))
        }
        delay(500)
        headingVisible = true
        delay(500)
        subtextVisible = true
        delay(500)
        buttonVisible = true
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ParticleBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Section (Image) - 40-45% height
            Box(
                modifier = Modifier
                    .height(300.dp)
                    .fillMaxWidth()
                    .clipToBounds(),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.onboarding_nature),
                    contentDescription = "Couple walking in nature",
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = alphaAnim.value
                            scaleX = 1f
                            scaleY = 1f
                        }
                        .blur(radius = blurAnim.value.dp)
                        .clipToBounds(),
                    contentScale = ContentScale.Fit
                )

            }

            // Middle Section (Text Content)
            Column(
                modifier = Modifier
                    .weight(0.4f)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                AnimatedVisibility(
                    visible = headingVisible,
                    enter = fadeIn(tween(800)) + slideInVertically(tween(800)) { it / 2 }
                ) {
                    Text(
                        text = "Earn your screen time.",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            lineHeight = 40.sp,
                            letterSpacing = (-0.5).sp
                        ),
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                AnimatedVisibility(
                    visible = subtextVisible,
                    enter = fadeIn(tween(800)) + slideInVertically(tween(800)) { it / 2 }
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Your time isn’t free.\nTurn your movement into control.",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 18.sp,
                                lineHeight = 26.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = Color.White.copy(alpha = 0.75f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Bottom Section (CTA)
            AnimatedVisibility(
                visible = buttonVisible,
                modifier = Modifier
                    .weight(0.2f)
                    .fillMaxWidth(),
                enter = fadeIn(tween(800)) + slideInVertically(tween(800)) { it }
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    NeonGlowButton(
                        text = "Let’s Go",
                        onClick = onNext,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun OnboardingScreen2(onNext: () -> Unit, onBack: () -> Unit) {
    var headingVisible by remember { mutableStateOf(false) }
    var subtextVisible by remember { mutableStateOf(false) }
    var buttonsVisible by remember { mutableStateOf(false) }

    val blurAnim = remember { Animatable(8f) }
    val alphaAnim = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            alphaAnim.animateTo(1f, tween(600, easing = LinearEasing))
        }
        launch {
            blurAnim.animateTo(0f, tween(600, easing = LinearEasing))
        }
        delay(400)
        headingVisible = true
        delay(400)
        subtextVisible = true
        delay(400)
        buttonsVisible = true
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ParticleBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Section (Illustration) - 40% height
            Box(
                modifier = Modifier
                    .height(300.dp)
                    .fillMaxWidth()
                    .clipToBounds(),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.onboarding_discipline),
                    contentDescription = "Discipline illustration",
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = alphaAnim.value
                            scaleX = 1f
                            scaleY = 1f
                        }
                        .blur(radius = blurAnim.value.dp)
                        .clipToBounds(),
                    contentScale = ContentScale.Fit
                )
            }

            // Middle Section (Text Content)
            Column(
                modifier = Modifier
                    .weight(0.4f)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                AnimatedVisibility(
                    visible = headingVisible,
                    enter = fadeIn(tween(800)) + slideInVertically(tween(800)) { it / 2 }
                ) {
                    Text(
                        text = "No steps. No scrolling.",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp
                        ),
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                AnimatedVisibility(
                    visible = subtextVisible,
                    enter = fadeIn(tween(800)) + slideInVertically(tween(800)) { it / 2 }
                ) {
                    Text(
                        text = "Break the habit.\nBuild the discipline.",
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 18.sp,
                            lineHeight = 26.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = Color.White.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Bottom Section (Horizontal Buttons)
            AnimatedVisibility(
                visible = buttonsVisible,
                modifier = Modifier
                    .weight(0.2f)
                    .fillMaxWidth(),
                enter = fadeIn(tween(800)) + slideInVertically(tween(800)) { it / 2 }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Back Button
                    Button(
                        onClick = onBack,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        shape = RoundedCornerShape(32.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500)
                    ) {
                        Text(
                            text = "Back",
                            color = Slate900,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                    
                    // Next Pill Button
                    NeonGlowButton(
                        text = "Next",
                        onClick = onNext,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun OnboardingScreen3(onNext: () -> Unit, onBack: () -> Unit) {
    var headingVisible by remember { mutableStateOf(false) }
    var subtextVisible by remember { mutableStateOf(false) }
    var buttonsVisible by remember { mutableStateOf(false) }

    val blurAnim = remember { Animatable(8f) }
    val alphaAnim = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            alphaAnim.animateTo(1f, tween(600, easing = LinearEasing))
        }
        launch {
            blurAnim.animateTo(0f, tween(600, easing = LinearEasing))
        }
        delay(400)
        headingVisible = true
        delay(400)
        subtextVisible = true
        delay(400)
        buttonsVisible = true
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ParticleBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Section (Illustration) - 40% height
            Box(
                modifier = Modifier
                    .height(300.dp)
                    .fillMaxWidth()
                    .clipToBounds(),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.onboarding_activation),
                    contentDescription = "Activation illustration",
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = alphaAnim.value
                            scaleX = 1f
                            scaleY = 1f
                        }
                        .blur(radius = blurAnim.value.dp)
                        .clipToBounds(),
                    contentScale = ContentScale.Fit
                )
            }

            // Middle Section (Text Content)
            Column(
                modifier = Modifier
                    .weight(0.4f)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                AnimatedVisibility(
                    visible = headingVisible,
                    enter = fadeIn(tween(800)) + slideInVertically(tween(800)) { it / 2 }
                ) {
                    Text(
                        text = "Ready to take control?",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp
                        ),
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                AnimatedVisibility(
                    visible = subtextVisible,
                    enter = fadeIn(tween(800)) + slideInVertically(tween(800)) { it / 2 }
                ) {
                    Text(
                        text = "Connect your steps.\nStart earning today.",
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 18.sp,
                            lineHeight = 26.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = Color.White.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Bottom Section (Horizontal Buttons)
            AnimatedVisibility(
                visible = buttonsVisible,
                modifier = Modifier
                    .weight(0.2f)
                    .fillMaxWidth(),
                enter = fadeIn(tween(800)) + slideInVertically(tween(800)) { it / 2 }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Back Button
                    Button(
                        onClick = onBack,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        shape = RoundedCornerShape(32.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald500)
                    ) {
                        Text(
                            text = "Back",
                            color = Slate900,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }

                    // Get Started Pill Button
                    NeonGlowButton(
                        text = "Get Started",
                        onClick = onNext,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                    )
                }
            }
        }
    }
}

