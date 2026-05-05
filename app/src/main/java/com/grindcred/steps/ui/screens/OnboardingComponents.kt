package com.grindcred.steps.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grindcred.steps.ui.theme.*
import kotlin.random.Random

/**
 * A beautiful background with subtle floating particles.
 */
@Composable
fun ParticleBackground(modifier: Modifier = Modifier) {
    val particles = remember {
        mutableStateListOf<ParticleState>().apply {
            repeat(15) {
                add(
                    ParticleState(
                        x = Random.nextFloat(),
                        y = Random.nextFloat(),
                        size = Random.nextFloat() * 4f + 2f,
                        speed = Random.nextFloat() * 0.12f + 0.08f, // Slightly faster speed
                        drift = (Random.nextFloat() - 0.5f) * 0.04f  // Subtle horizontal drift
                    )
                )
            }
        }
    }

    LaunchedEffect(Unit) {
        var lastTimeNanos = System.nanoTime()
        while (true) {
            withFrameNanos { frameTimeNanos ->
                val timeDeltaSeconds = (frameTimeNanos - lastTimeNanos) / 1_000_000_000f
                lastTimeNanos = frameTimeNanos
                
                for (i in particles.indices) {
                    val p = particles[i]
                    var newY = p.y - p.speed * timeDeltaSeconds
                    var newX = p.x + p.drift * timeDeltaSeconds
                    
                    // Seamless wrap-around: Bottom to Top
                    if (newY < -0.05f) {
                        newY = 1.05f
                        newX = Random.nextFloat() // Refresh X on respawn for variety
                    }
                    
                    // Simple X wrap-around
                    if (newX < 0f) newX += 1f
                    if (newX > 1f) newX -= 1f
                    
                    particles[i] = p.copy(x = newX, y = newY)
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DarkGreenBg, NatureForest)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            particles.forEach { p ->
                drawCircle(
                    color = NatureGlow.copy(alpha = 0.3f * p.size / 6f),
                    radius = p.size.dp.toPx(),
                    center = Offset(p.x * size.width, p.y * size.height)
                )
            }
        }
    }
}

private data class ParticleState(
    val x: Float,
    val y: Float,
    val size: Float,
    val speed: Float,
    val drift: Float
)

/**
 * A large premium rounded button with a neon glow effect.
 */
@Composable
fun NeonGlowButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(32.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Emerald500
        )
    ) {
        Text(
            text = text,
            color = Slate900,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(vertical = 4.dp)
        )
    }
}
