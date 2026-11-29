package com.nguyenbaolong.myapplication.feature.stats.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nguyenbaolong.myapplication.core.ui.AppIcons
import com.nguyenbaolong.myapplication.core.ui.ShimmerProgressBar
import com.nguyenbaolong.myapplication.core.ui.bounceClick
import com.nguyenbaolong.myapplication.core.utils.getCategoryColor
import com.nguyenbaolong.myapplication.core.utils.getCategoryIcon
import com.nguyenbaolong.myapplication.core.utils.getCategoryName
import com.nguyenbaolong.myapplication.feature.stats.domain.InsightKind
import com.nguyenbaolong.myapplication.feature.stats.domain.PersonalInsight
import com.nguyenbaolong.myapplication.ui.theme.*
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Editorial Progress & Smart Analytics Screen:
 * - Real period-over-period deltas (zero hardcoded "+12%")
 * - Honest empty/starter states when logged minutes = 0
 * - Smart On-Device Correlation Insights (Peak Energy/Time, Top Focus, Movement Boost)
 * - Activity Heatmap with guaranteed bottom padding so legend is NEVER clipped
 * - Shareable Performance Card & Daily Effort Receipt modal
 */
@Composable
fun StatsScreen(viewModel: StatsViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedFilterIndex by remember { mutableIntStateOf(1) } // 0: Today, 1: This week, 2: This month
    var showSummaryModal by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (state.isLoading) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(strokeWidth = 3.dp, color = MaterialTheme.colorScheme.primary)
            }
        } else {
            val activeMinutes = when (selectedFilterIndex) {
                0 -> state.totalMinutesToday
                1 -> state.totalMinutesThisWeek
                else -> state.totalMinutesThisMonth
            }
            val activeCategoryStats = when (selectedFilterIndex) {
                0 -> state.categoryStatsToday
                1 -> state.categoryStats
                else -> state.categoryStatsMonth
            }
            val activeTaskRate = if (selectedFilterIndex == 0) state.todayCompletionRate else state.weekCompletionRate
            val activeTaskTotal = if (selectedFilterIndex == 0) state.todayTotalTasks else state.weekTotalTasks

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Clean Editorial Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "ANALYTICS & INSIGHTS",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Progress & Analytics",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .height(38.dp)
                            .bounceClick { showSummaryModal = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AppIcons.Receipt,
                                contentDescription = "Share Card or Receipt",
                                tint = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Share Card",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.surface
                            )
                        }
                    }
                }

                // 2. Period Segmented Filter
                val filterOptions = listOf("Today", "This week", "This month")
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        filterOptions.forEachIndexed { index, title ->
                            val isSelected = selectedFilterIndex == index
                            Surface(
                                onClick = { selectedFilterIndex = index },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
                                border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Honest Summary Card (Zero hardcoded claims, zero privacy disclaimers)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = AppIcons.Insight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${filterOptions[selectedFilterIndex]} Summary",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Spacer(Modifier.height(8.dp))

                        val hours = activeMinutes / 60
                        val mins = activeMinutes % 60
                        val summaryCopy = if (activeMinutes == 0 && activeTaskTotal == 0) {
                            "No logged effort yet for ${filterOptions[selectedFilterIndex].lowercase()}. Start a Focus Sprint, spin a Quick Move, or capture a quick Journal entry to build your chart."
                        } else if (selectedFilterIndex == 1 && state.mostActiveDay != null) {
                            "Your most active day this week was ${state.mostActiveDay}, with ${hours}h ${mins}m of focused effort logged across ${activeCategoryStats.sumOf { it.count }} entries."
                        } else {
                            "Total logged effort: ${hours}h ${mins}m across ${activeCategoryStats.sumOf { it.count }} ${if (activeCategoryStats.sumOf { it.count } == 1) "entry" else "entries"}."
                        }

                        Text(
                            text = summaryCopy,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 19.sp
                        )
                    }
                }

                // 4. Two Real Key Metric Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Card 1: Task Completion (Real delta, no fake "+12%")
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Task Completion",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Icon(
                                    imageVector = AppIcons.Done,
                                    contentDescription = null,
                                    tint = if (activeTaskTotal > 0) progressColorFor(activeTaskRate) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (activeTaskTotal > 0) "$activeTaskRate%" else "—",
                                style = MaterialTheme.typography.headlineMedium.withTabularNumbers(),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(4.dp))

                            val weekDelta = state.weekTaskDelta
                            val deltaLabel = when {
                                activeTaskTotal == 0 -> "No tasks scheduled"
                                selectedFilterIndex == 0 -> "${state.todayCompletedTasks}/${state.todayTotalTasks} done today"
                                weekDelta == null -> "${state.weekCompletedTasks}/${state.weekTotalTasks} this week"
                                weekDelta > 0 -> "+$weekDelta% vs last week"
                                weekDelta < 0 -> "$weekDelta% vs last week"
                                else -> "Same as last week"
                            }
                            val deltaColor = when {
                                weekDelta != null && weekDelta > 0 && selectedFilterIndex != 0 -> ProgressHigh
                                weekDelta != null && weekDelta < 0 && selectedFilterIndex != 0 -> ProgressLow
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Text(
                                text = deltaLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp).withTabularNumbers(),
                                color = deltaColor,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Card 2: Habit Consistency (Real percentage & streak)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Habit Consistency",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Icon(
                                    imageVector = AppIcons.Streak,
                                    contentDescription = null,
                                    tint = ProgressMid,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (state.totalHabitsCount > 0) "${state.habitConsistencyRate}%" else "—",
                                style = MaterialTheme.typography.headlineMedium.withTabularNumbers(),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (state.totalHabitsCount == 0) {
                                    "No habits yet"
                                } else {
                                    "Best streak: ${state.bestStreakAcrossHabits}d"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp).withTabularNumbers(),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // 5. Smart Offline Insights Section
                if (state.insights.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "PERSONAL INSIGHTS",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        state.insights.forEach { insight ->
                            PersonalInsightCard(insight = insight)
                        }
                    }
                }

                // 6. Category & Duration Breakdown
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Category Breakdown",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val h = activeMinutes / 60
                            val m = activeMinutes % 60
                            Text(
                                text = "${h}h ${m}m",
                                style = MaterialTheme.typography.labelMedium.withTabularNumbers(),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        if (activeCategoryStats.isEmpty()) {
                            Text(
                                text = "No categorized effort logged in this period yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            val totalCatMins = activeCategoryStats.sumOf { it.totalMinutes }.coerceAtLeast(1)
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                activeCategoryStats.forEach { stat ->
                                    val ratio = (stat.totalMinutes.toFloat() / totalCatMins.toFloat()).coerceIn(0f, 1f)
                                    val catColor = getCategoryColor(stat.category)
                                    Column {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = getCategoryIcon(stat.category),
                                                    contentDescription = null,
                                                    tint = catColor,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = getCategoryName(stat.category),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            Text(
                                                text = "${stat.totalMinutes}m • ${stat.count} ${if (stat.count == 1) "log" else "logs"}",
                                                style = MaterialTheme.typography.labelSmall.withTabularNumbers(),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(Modifier.height(5.dp))
                                        ShimmerProgressBar(
                                            progress = ratio,
                                            color = catColor,
                                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                            height = 6.dp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 7. Activity Heatmap (Guaranteed never clipped by bottom navigation dock)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = AppIcons.Calendar,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Activity Heatmap",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "Last 4 weeks",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        ActivityHeatmapGrid(heatmapData = state.heatmapData)

                        Spacer(Modifier.height(12.dp))

                        // Legend row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Less",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                listOf(
                                    MaterialTheme.colorScheme.surfaceVariant,
                                    ProgressHigh.copy(alpha = 0.28f),
                                    ProgressHigh.copy(alpha = 0.55f),
                                    ProgressHigh.copy(alpha = 0.80f),
                                    ProgressHigh
                                ).forEach { color ->
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .background(color, RoundedCornerShape(4.dp))
                                    )
                                }
                            }
                            Text(
                                text = "More",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSummaryModal) {
        ActivitySummaryModal(
            state = state,
            onDismiss = { showSummaryModal = false }
        )
    }
}

@Composable
private fun PersonalInsightCard(insight: PersonalInsight) {
    val (icon, accentColor) = when (insight.kind) {
        InsightKind.ENERGY_PATTERN -> AppIcons.Bolt to ProgressHigh
        InsightKind.PEAK_TIME -> AppIcons.Morning to MascotOrange
        InsightKind.TOP_CATEGORY -> AppIcons.Goal to AiIndigo
        InsightKind.FITNESS_BOOST -> AppIcons.Fitness to QuickMoveCoral
        InsightKind.STARTER -> AppIcons.Sparkle to MaterialTheme.colorScheme.primary
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accentColor.copy(alpha = 0.12f),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = insight.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accentColor.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = insight.highlightBadge,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp).withTabularNumbers(),
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = insight.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@Composable
private fun ActivityHeatmapGrid(heatmapData: Map<LocalDate, Int>) {
    val today = LocalDate.now()
    val startDate = today.minusDays(27)
    val dayLabels = listOf("M", "T", "W", "T", "F", "S", "S")

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // 4 rows of 7 days (28 days total)
        for (week in 0 until 4) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (day in 0 until 7) {
                    val date = startDate.plusDays((week * 7 + day).toLong())
                    val count = heatmapData[date] ?: 0
                    val tileColor = when {
                        count <= 0 -> MaterialTheme.colorScheme.surfaceVariant
                        count == 1 -> ProgressHigh.copy(alpha = 0.30f)
                        count == 2 -> ProgressHigh.copy(alpha = 0.55f)
                        count == 3 -> ProgressHigh.copy(alpha = 0.80f)
                        else -> ProgressHigh
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1.35f)
                            .background(tileColor, RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (date == today) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .background(
                                        if (count > 0) Color.White else MaterialTheme.colorScheme.primary,
                                        CircleShape
                                    )
                            )
                        }
                    }
                }
            }
        }

        // Day-of-week reference strip
        val firstDayIdx = (startDate.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (col in 0 until 7) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = dayLabels[(firstDayIdx + col) % 7],
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
