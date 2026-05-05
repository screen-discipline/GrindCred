package com.grindcred.steps.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grindcred.steps.ui.theme.*
import com.grindcred.steps.model.DaySteps
import java.text.NumberFormat
import java.util.Locale

// ── Helpers ─────────────────────────────────────────────────────────
private fun formatStepCount(steps: Int): String {
    return if (steps >= 1000) {
        String.format(Locale.getDefault(), "%.1fk", steps / 1000f)
    } else {
        steps.toString()
    }
}

/**
 * A clean, minimal weekly steps bar chart.
 * Fixed alignment, zero-step visibility fix, and date context.
 */
@Composable
fun WeeklyStepsChart(
    weeklySteps: List<DaySteps>,
    modifier: Modifier = Modifier,
) {
    if (weeklySteps.isEmpty()) return

    val totalSteps = weeklySteps.sumOf { it.steps }
    val maxSteps = weeklySteps.maxOf { it.steps }.coerceAtLeast(1)
    val bestDayIndex = weeklySteps.indexOfFirst { it.steps == weeklySteps.maxOf { s -> s.steps } }.coerceAtLeast(0)

    var animationTriggered by remember { mutableStateOf(false) }
    LaunchedEffect(weeklySteps) {
        animationTriggered = true
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, Slate700.copy(alpha = 0.3f), RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        color = Slate800.copy(alpha = 0.25f),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 16.dp),
        ) {
            // ── Header ──────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column {
                    Text(
                        text = "This Week",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(2.dp))
                    if (weeklySteps[bestDayIndex].steps > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .background(Emerald400, CircleShape)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = run {
                                    val bestDay = weeklySteps[bestDayIndex]
                                    val dateStr = try {
                                        val parts = bestDay.dateKey.split("-")
                                        val date = java.time.LocalDate.of(parts[0].toInt(), parts[1].toInt(), parts[2].toInt())
                                        val monthName = date.month.getDisplayName(java.time.format.TextStyle.SHORT, Locale.getDefault())
                                        " (${parts[2]} $monthName)"
                                    } catch (e: Exception) { "" }
                                    "Best: ${bestDay.dayLabel}$dateStr · ${formatStepCount(bestDay.steps)}"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = Emerald400,
                            )
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = NumberFormat.getNumberInstance(Locale.getDefault()).format(totalSteps),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Black
                        ),
                        color = Color.White,
                    )
                    Text(
                        text = "total steps",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = Slate400,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // ── Bar Chart ───────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom,
            ) {
                weeklySteps.forEachIndexed { index, daySteps ->
                    val targetFraction = if (animationTriggered && daySteps.steps > 0) {
                        (daySteps.steps.toFloat() / maxSteps.toFloat()).coerceIn(0.03f, 1f)
                    } else {
                        0f
                    }

                    val animatedFraction by animateFloatAsState(
                        targetValue = targetFraction,
                        animationSpec = tween(
                            durationMillis = 800,
                            delayMillis = index * 60,
                            easing = FastOutSlowInEasing,
                        ),
                        label = "bar_$index",
                    )

                    MinimalBar(
                        daySteps = daySteps,
                        fraction = animatedFraction,
                        isBest = index == bestDayIndex && daySteps.steps > 0,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════
// ██  INDIVIDUAL BAR  ████████████████████████████████████████████
// ═══════════════════════════════════════════════════════════════════

@Composable
private fun MinimalBar(
    daySteps: DaySteps,
    fraction: Float,
    isBest: Boolean,
    modifier: Modifier = Modifier,
) {
    val barBrush = when {
        daySteps.isToday -> Brush.verticalGradient(listOf(Emerald400, Emerald600))
        isBest -> Brush.verticalGradient(listOf(Teal400, Teal600))
        daySteps.steps > 0 -> Brush.verticalGradient(listOf(Slate500, Slate600))
        else -> Brush.verticalGradient(listOf(Slate700, Slate700))
    }

    val labelColor = when {
        daySteps.isToday -> Emerald400
        isBest -> Teal400
        else -> Slate400
    }

    // Format the date (e.g. "12 Feb")
    val dateDisplay = remember(daySteps.dateKey) {
        try {
            val parts = daySteps.dateKey.split("-")
            val year = parts[0].toInt()
            val month = parts[1].toInt()
            val day = parts[2].toInt()
            val date = java.time.LocalDate.of(year, month, day)
            val monthName = date.month.getDisplayName(java.time.format.TextStyle.SHORT, Locale.getDefault())
            "$day $monthName"
        } catch (e: Exception) {
            ""
        }
    }

    Column(
        modifier = modifier.padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // ── Bar Container (Fixed Height to prevent shifting labels) ──
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(115.dp), // Fixed height area for the bars
            contentAlignment = Alignment.BottomCenter
        ) {
            if (daySteps.steps > 0 && fraction > 0.01f) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // Step count tooltip
                    Text(
                        text = formatStepCount(daySteps.steps),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (daySteps.isToday) Emerald400 else Slate400,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(4.dp))
                    
                    // The actual bar
                    Box(
                        modifier = Modifier
                            .width(8.dp)
                            .fillMaxHeight(fraction)
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(barBrush)
                    )
                }
            }
            // If steps = 0, we show NO bar (Option A)
        }

        Spacer(Modifier.height(8.dp)) // Reduced from 14.dp to give more room for labels

        // ── Labels Area (Fixed Baseline) ──────────────────────────
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top,
            modifier = Modifier.height(56.dp) // Increased height to prevent vertical clipping
        ) {
            // Day Name (e.g. MON)
            Text(
                text = daySteps.dayLabel.take(3).uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp, // Slightly smaller
                    fontWeight = if (daySteps.isToday) FontWeight.Black else FontWeight.Bold,
                    letterSpacing = 0.5.sp
                ),
                color = labelColor,
                maxLines = 1,
            )
            
            Spacer(Modifier.height(2.dp)) // Added small gap
            
            // Date (e.g. 12 Feb)
            if (dateDisplay.isNotEmpty()) {
                Text(
                    text = dateDisplay,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = if (daySteps.isToday) Slate200 else Slate500,
                    textAlign = TextAlign.Center,
                    maxLines = 1 // Ensure it stays on one line
                )
            }

            // Today dot indicator
            if (daySteps.isToday) {
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .background(Emerald400, CircleShape)
                )
            }
        }
    }
}
