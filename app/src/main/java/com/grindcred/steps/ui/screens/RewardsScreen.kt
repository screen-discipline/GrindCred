package com.grindcred.steps.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grindcred.steps.model.Reward
import com.grindcred.steps.ui.theme.*
import com.grindcred.steps.utils.constants.AppConstants
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

// ── Trophy Tier Definition ──────────────────────────────────────────
private data class TrophyTier(
    val milestone: Int,
    val type: String,
    val label: String,
    val icon: ImageVector,
    val color: Color,
    val hintText: String
)

private val TROPHY_TIERS = listOf(
    TrophyTier(
        milestone = AppConstants.BRONZE_MILESTONE,
        type = "TROPHY_BRONZE",
        label = "Bronze",
        icon = Icons.Outlined.WorkspacePremium,
        color = Color(0xFFCD7F32),
        hintText = "Reach ${NumberFormat.getIntegerInstance().format(AppConstants.BRONZE_MILESTONE)} steps to unlock this reward"
    ),
    TrophyTier(
        milestone = AppConstants.SILVER_MILESTONE,
        type = "TROPHY_SILVER",
        label = "Silver",
        icon = Icons.Outlined.MilitaryTech,
        color = Color(0xFFC0C0C0),
        hintText = "Reach ${NumberFormat.getIntegerInstance().format(AppConstants.SILVER_MILESTONE)} steps to unlock this reward"
    ),
    TrophyTier(
        milestone = AppConstants.GOLD_MILESTONE,
        type = "TROPHY_GOLD",
        label = "Gold",
        icon = Icons.Outlined.EmojiEvents,
        color = Color(0xFFFFD700),
        hintText = "Reach ${NumberFormat.getIntegerInstance().format(AppConstants.GOLD_MILESTONE)} steps to unlock this reward"
    )
)

// ── Day Section Data ────────────────────────────────────────────────
private data class DaySection(
    val date: LocalDate,
    val dateFormatted: String,
    val dayName: String,
    val unlockedRewards: Map<Int, Long> // milestone to timestamp
)

// ── Build Day Sections from Reward List ─────────────────────────────
private fun buildDaySections(rewards: List<Reward>): List<DaySection> {
    val today = LocalDate.now()
    val dateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.getDefault())

    // Extract unique dates and their unlocked milestones from rewards
    val rewardsByDate = mutableMapOf<LocalDate, MutableMap<Int, Long>>()

    for (reward in rewards) {
        // Reward ID format: "yyyy-MM-dd_milestone"
        val datePart = reward.id.substringBefore("_")
        try {
            val date = LocalDate.parse(datePart, DateTimeFormatter.ISO_LOCAL_DATE)
            rewardsByDate.getOrPut(date) { mutableMapOf() }[reward.milestone] = reward.timestamp
        } catch (_: Exception) {
            // Skip malformed IDs
        }
    }

    // Always include today even if no rewards earned yet
    rewardsByDate.getOrPut(today) { mutableMapOf() }

    // Build sections sorted newest first
    return rewardsByDate.entries
        .sortedByDescending { it.key }
        .map { (date, milestoneMap) ->
            DaySection(
                date = date,
                dateFormatted = date.format(dateFormatter),
                dayName = date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault()),
                unlockedRewards = milestoneMap
            )
        }
}

// ═══════════════════════════════════════════════════════════════════
// ██  MAIN REWARDS SCREEN  ████████████████████████████████████████
// ═══════════════════════════════════════════════════════════════════

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RewardsScreen(
    rewards: List<Reward>,
    todaySteps: Int = 0,
    onBack: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }

    val daySections = remember(rewards) {
        buildDaySections(rewards)
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = Slate800,
                    contentColor = Slate100,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.padding(12.dp)
                )
            }
        },
        topBar = {
            TopAppBar(
                title = { Text("My Rewards", color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = Slate100)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Slate900,
                ),
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Slate900, Color(0xFF0B1120), Slate900)))
                .padding(padding)
        ) {
            if (daySections.isEmpty()) {
                EmptyRewardsState()
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(
                        items = daySections,
                        key = { _, section -> section.date.toString() }
                    ) { index, daySection ->
                        AnimatedVisibility(
                            visible = true,
                            enter = fadeIn(tween(400, delayMillis = index * 80)) +
                                    slideInVertically(tween(400, delayMillis = index * 80)) { 60 }
                        ) {
                            DaySectionCard(
                                daySection = daySection,
                                todaySteps = todaySteps,
                                snackbarHostState = snackbarHostState
                            )
                        }
                    }
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════
// ██  DAY SECTION CARD  ███████████████████████████████████████████
// ═══════════════════════════════════════════════════════════════════

@Composable
private fun DaySectionCard(
    daySection: DaySection,
    todaySteps: Int,
    snackbarHostState: SnackbarHostState
) {
    val scope = rememberCoroutineScope()
    val isToday = daySection.date == LocalDate.now()
    val unlockedCount = daySection.unlockedRewards.size

    Column {
        // ── Date Header ─────────────────────────────────────────
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            // Calendar icon
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (isToday) Emerald500.copy(alpha = 0.15f)
                        else Slate800.copy(alpha = 0.5f)
                    )
            ) {
                Icon(
                    Icons.Outlined.CalendarToday,
                    contentDescription = null,
                    tint = if (isToday) Emerald400 else Slate400,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (isToday) "Today · ${daySection.dateFormatted}" else daySection.dateFormatted,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isToday) Emerald400 else Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    if (isToday) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Emerald500.copy(alpha = 0.15f),
                            modifier = Modifier.border(
                                1.dp, Emerald500.copy(alpha = 0.3f), RoundedCornerShape(6.dp)
                            )
                        ) {
                            Text(
                                "LIVE",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = Emerald400,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                }
                Text(
                    text = daySection.dayName + " • $unlockedCount/${TROPHY_TIERS.size} unlocked",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate400
                )
            }
        }

        // ── Trophy Grid (3 columns) ─────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TROPHY_TIERS.forEach { tier ->
                val earnedTimestamp = daySection.unlockedRewards[tier.milestone]
                val isUnlocked = earnedTimestamp != null
                TrophyCard(
                    tier = tier,
                    isUnlocked = isUnlocked,
                    earnedTimestamp = earnedTimestamp,
                    modifier = Modifier.weight(1f),
                    onLockedClick = {
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(tier.hintText)
                        }
                    }
                )
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════
// ██  TROPHY CARD  ████████████████████████████████████████████████
// ═══════════════════════════════════════════════════════════════════

@Composable
private fun TrophyCard(
    tier: TrophyTier,
    isUnlocked: Boolean,
    earnedTimestamp: Long? = null,
    modifier: Modifier = Modifier,
    onLockedClick: () -> Unit
) {
    val displayColor = if (isUnlocked) tier.color else Slate600
    val bgAlpha = if (isUnlocked) 0.5f else 0.25f
    val borderColor = if (isUnlocked) tier.color.copy(alpha = 0.35f) else Slate700.copy(alpha = 0.4f)
    val contentAlpha = if (isUnlocked) 1f else 0.5f

    // Subtle glow pulse for unlocked trophies
    val infiniteTransition = rememberInfiniteTransition(label = "trophy_${tier.label}")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_${tier.label}"
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Slate800.copy(alpha = bgAlpha),
        modifier = modifier
            .border(
                width = if (isUnlocked) 1.5.dp else 1.dp,
                brush = if (isUnlocked) Brush.linearGradient(
                    listOf(tier.color.copy(alpha = glowAlpha), tier.color.copy(alpha = 0.1f))
                ) else Brush.linearGradient(
                    listOf(borderColor, borderColor)
                ),
                shape = RoundedCornerShape(16.dp)
            )
            .then(if (!isUnlocked) Modifier.clickable { onLockedClick() } else Modifier)
    ) {
        Column(
            modifier = Modifier
                .padding(vertical = 16.dp, horizontal = 8.dp)
                .alpha(contentAlpha),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Trophy icon with background circle
            Box(contentAlignment = Alignment.Center) {
                // Glow circle behind unlocked trophies
                if (isUnlocked) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(tier.color.copy(alpha = glowAlpha * 0.3f))
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(
                            if (isUnlocked) tier.color.copy(alpha = 0.15f)
                            else Slate700.copy(alpha = 0.3f)
                        )
                        .border(
                            1.dp,
                            if (isUnlocked) tier.color.copy(alpha = 0.3f)
                            else Slate600.copy(alpha = 0.3f),
                            CircleShape
                        )
                ) {
                    Icon(
                        imageVector = tier.icon,
                        contentDescription = tier.label,
                        tint = displayColor,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Lock indicator for locked trophies
                if (!isUnlocked) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 2.dp, y = 2.dp)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(Slate900)
                            .border(1.dp, Slate700, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.Lock,
                            contentDescription = "Locked",
                            tint = Slate500,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Trophy label
            Text(
                text = tier.label,
                style = MaterialTheme.typography.labelMedium,
                color = if (isUnlocked) Color.White else Slate500,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(2.dp))

            // Milestone step count
            Text(
                text = NumberFormat.getIntegerInstance().format(tier.milestone),
                style = MaterialTheme.typography.labelSmall,
                color = if (isUnlocked) displayColor else Slate600,
                fontWeight = FontWeight.Medium
            )

            Text(
                text = "steps",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = Slate500
            )

            Spacer(Modifier.height(6.dp))

            // Status badge
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isUnlocked) tier.color.copy(alpha = 0.12f)
                else Slate700.copy(alpha = 0.3f),
                modifier = if (isUnlocked) Modifier.border(
                    0.5.dp, tier.color.copy(alpha = 0.2f), RoundedCornerShape(8.dp)
                ) else Modifier
            ) {
                val timeStr = remember(earnedTimestamp) {
                    if (earnedTimestamp != null) {
                        try {
                            val time = java.time.Instant.ofEpochMilli(earnedTimestamp)
                                .atZone(java.time.ZoneId.systemDefault())
                                .toLocalTime()
                            val formatter = java.time.format.DateTimeFormatter.ofPattern("h:mm a")
                            time.format(formatter)
                        } catch (e: Exception) { "EARNED" }
                    } else "LOCKED"
                }

                Text(
                    text = if (isUnlocked) timeStr else "LOCKED",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = if (isUnlocked) tier.color else Slate500,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════
// ██  EMPTY STATE  ████████████████████████████████████████████████
// ═══════════════════════════════════════════════════════════════════

@Composable
private fun EmptyRewardsState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Outlined.EmojiEvents,
            contentDescription = "No Trophies",
            modifier = Modifier.size(80.dp),
            tint = Slate600
        )
        Spacer(Modifier.height(16.dp))
        Text(
            "No Trophies Yet",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Unlock Bronze, Silver, and Gold trophies by hitting daily step milestones. Your collection starts with your first ${NumberFormat.getIntegerInstance().format(AppConstants.BRONZE_MILESTONE)} steps!",
            style = MaterialTheme.typography.bodyMedium,
            color = Slate400,
            textAlign = TextAlign.Center
        )
    }
}
