package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BeverageType
import com.example.data.model.WaterLog
import com.example.ui.viewmodel.HydrationUiState
import com.example.ui.viewmodel.HydrationViewModel
import com.example.util.DateUtils
import com.example.util.ExportHelper
import java.util.Locale

@Composable
fun HistoryScreen(
    state: HydrationUiState,
    viewModel: HydrationViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(0) } // 0: Monthly Heatmap, 1: Weekly (7d), 2: Monthly (30d)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Header Title & Range Selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Hydration Trends & Heatmap",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    contentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .testTag("history_range_tabrow")
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Heatmap", fontWeight = FontWeight.SemiBold) },
                        icon = { Icon(imageVector = Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("7 Days", fontWeight = FontWeight.SemiBold) },
                        icon = { Icon(imageVector = Icons.Filled.DateRange, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("30 Days", fontWeight = FontWeight.SemiBold) },
                        icon = { Icon(imageVector = Icons.Filled.BarChart, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                }
            }
        }

        if (selectedTab == 0) {
            // ==================== CALENDAR HEATMAP TAB ====================
            item {
                CalendarMonthHeatmapSection(
                    state = state,
                    viewModel = viewModel,
                    context = context
                )
            }
        } else {
            // ==================== BAR CHART TRENDS TAB (7d or 30d) ====================
            val isWeekly = selectedTab == 1
            val summaries = if (isWeekly) state.weeklySummaries else state.monthlySummaries
            val totalIntake = summaries.sumOf { it.totalMl }
            val avgIntake = if (summaries.isNotEmpty()) totalIntake / summaries.size else 0
            val daysMet = summaries.count { it.totalMl >= it.targetMl }
            val targetMl = state.profile.dailyTargetMl

            // Visual Bar Chart Card
            item {
                ElevatedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hydration_chart_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isWeekly) "7-Day Daily Volume (mL)" else "30-Day Daily Volume (mL)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Goal: $targetMl mL",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        HydrationBarChart(
                            summaries = summaries,
                            targetMl = targetMl,
                            isWeekly = isWeekly
                        )
                    }
                }
            }

            // Analytics Highlights Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard(
                        title = "Total Intake",
                        value = "${String.format(Locale.getDefault(), "%,d", totalIntake)} mL",
                        subtitle = if (isWeekly) "in last 7 days" else "in last 30 days",
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Daily Average",
                        value = "${String.format(Locale.getDefault(), "%,d", avgIntake)} mL",
                        subtitle = if (avgIntake >= targetMl) "Goal achieved 🎉" else "Target: $targetMl mL",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard(
                        title = "Active Goal Streak",
                        value = "🔥 ${state.dailyStreak} ${if (state.dailyStreak == 1) "Day" else "Days"}",
                        subtitle = if (state.dailyStreak > 0) "Unbroken goal momentum!" else "Meet today's goal to build streak",
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Goal Consistency",
                        value = "$daysMet / ${summaries.size} Days",
                        subtitle = "${if (summaries.isNotEmpty()) (daysMet * 100 / summaries.size) else 0}% completion rate",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Exportable Reports Hub (CSV & Formatted Summary)
            item {
                ExportReportsCard(
                    isWeekly = isWeekly,
                    viewModel = viewModel,
                    context = context
                )
            }

            // Day-by-Day Log Table
            item {
                Text(
                    text = "Detailed Daily Breakdown",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            items(summaries.reversed()) { day ->
                DaySummaryRow(day = day)
            }
        }
    }
}

@Composable
private fun CalendarMonthHeatmapSection(
    state: HydrationUiState,
    viewModel: HydrationViewModel,
    context: Context
) {
    val currentYear = state.heatmapYear
    val currentMonth = state.heatmapMonthIndex
    val targetMl = state.profile.dailyTargetMl.coerceAtLeast(500)
    val summaries = state.heatmapMonthSummaries
    val summaryMap = remember(summaries) { summaries.associateBy { it.dateString } }

    val daysInMonth = DateUtils.getDaysInMonth(currentYear, currentMonth)
    val firstDayOfWeek = DateUtils.getFirstDayOfWeek(currentYear, currentMonth) // Sunday = 1, Monday = 2, ...
    val emptyLeadCount = (firstDayOfWeek - 1) % 7

    val isCurrentCalendarMonth = (currentYear == DateUtils.getCurrentYear() && currentMonth == DateUtils.getCurrentMonthIndex())

    // Month metrics
    val elapsedDaysInMonth = if (isCurrentCalendarMonth) {
        DateUtils.parseDayOfMonth(DateUtils.getTodayDateString()).coerceAtMost(daysInMonth)
    } else if (DateUtils.buildDateString(currentYear, currentMonth, 1) < DateUtils.getTodayDateString()) {
        daysInMonth
    } else {
        0
    }

    val daysMet = summaries.filter { !DateUtils.isFutureDate(it.dateString) }.count { it.totalMl >= it.targetMl && it.targetMl > 0 }
    val monthTotalMl = summaries.sumOf { it.totalMl }
    val monthDailyAvg = if (elapsedDaysInMonth > 0) monthTotalMl / elapsedDaysInMonth else 0
    val consistencyRate = if (elapsedDaysInMonth > 0) (daysMet * 100 / elapsedDaysInMonth) else 0

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Month Navigation Header
        ElevatedCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("month_navigation_card"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.previousHeatmapMonth() },
                    modifier = Modifier.testTag("heatmap_prev_month_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Previous Month"
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = DateUtils.formatMonthYear(currentYear, currentMonth),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!isCurrentCalendarMonth) {
                        TextButton(
                            onClick = { viewModel.resetHeatmapToCurrentMonth() },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Icon(imageVector = Icons.Filled.Today, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Jump to Current Month", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                IconButton(
                    onClick = { viewModel.nextHeatmapMonth() },
                    modifier = Modifier.testTag("heatmap_next_month_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Next Month"
                    )
                }
            }
        }

        // Consistency Metrics Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                title = "Days Goal Met",
                value = "$daysMet / $elapsedDaysInMonth Days",
                subtitle = "$consistencyRate% goal achievement",
                modifier = Modifier.weight(1f)
            )
            StatCard(
                title = "Monthly Intake",
                value = "${String.format(Locale.getDefault(), "%,d", monthTotalMl)} mL",
                subtitle = "Avg ${String.format(Locale.getDefault(), "%,d", monthDailyAvg)} mL/day",
                modifier = Modifier.weight(1f)
            )
        }

        // Calendar Heatmap Grid Card
        ElevatedCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("calendar_heatmap_card"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Hydration Heatmap",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Target: $targetMl mL/day",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Day of Week Header
                val daysOfWeek = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    daysOfWeek.forEach { dayName ->
                        Text(
                            text = dayName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Heatmap Matrix
                val totalCells = emptyLeadCount + daysInMonth
                val totalRows = (totalCells + 6) / 7

                for (row in 0 until totalRows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (col in 0 until 7) {
                            val cellIndex = row * 7 + col
                            val dayNum = cellIndex - emptyLeadCount + 1

                            if (cellIndex < emptyLeadCount || dayNum > daysInMonth) {
                                // Empty spacer cell
                                Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                            } else {
                                val dateStr = DateUtils.buildDateString(currentYear, currentMonth, dayNum)
                                val daySummary = summaryMap[dateStr]
                                val totalMl = daySummary?.totalMl ?: 0
                                val dayTarget = daySummary?.targetMl ?: targetMl
                                val percent = if (dayTarget > 0) ((totalMl.toFloat() / dayTarget) * 100).toInt() else 0
                                val isToday = DateUtils.isToday(dateStr)
                                val isFuture = DateUtils.isFutureDate(dateStr)
                                val isSelected = (dateStr == state.selectedHeatmapDate)

                                HeatmapDayCell(
                                    dayNum = dayNum,
                                    percent = percent,
                                    isToday = isToday,
                                    isFuture = isFuture,
                                    isSelected = isSelected,
                                    onClick = { viewModel.selectHeatmapDate(dateStr) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Heatmap Color Legend
                HeatmapLegendRow()
            }
        }

        // Selected Day Deep-Dive Inspector Card
        SelectedDayInspectorCard(
            selectedDate = state.selectedHeatmapDate,
            daySummary = summaryMap[state.selectedHeatmapDate],
            targetMl = targetMl,
            logs = state.heatmapSelectedDayLogs,
            onQuickAddWater = { amount ->
                viewModel.logWaterForDate(state.selectedHeatmapDate, amount, BeverageType.WATER, context)
            },
            onDeleteLog = { logId ->
                viewModel.deleteWaterLog(logId, context)
            }
        )

        // Streak & Consistency Motivation Card
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "🔥", fontSize = 28.sp)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Active Streak: ${state.dailyStreak} ${if (state.dailyStreak == 1) "Day" else "Days"}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = if (state.dailyStreak > 0)
                            "Consistent daily hydration boosts stamina, digestion, and focus!"
                        else
                            "Complete today's goal to start building your hydration streak!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
            }
        }

        // Export Reports Card
        ExportReportsCard(
            isWeekly = false,
            viewModel = viewModel,
            context = context
        )
    }
}

@Composable
private fun HeatmapDayCell(
    dayNum: Int,
    percent: Int,
    isToday: Boolean,
    isFuture: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant

    // Determine cell background and content colors based on achievement level
    val (bgColor, contentColor) = when {
        isFuture -> Pair(
            surfaceVariant.copy(alpha = 0.25f),
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
        )
        percent >= 100 -> Pair(
            primaryColor,
            MaterialTheme.colorScheme.onPrimary
        )
        percent >= 75 -> Pair(
            primaryColor.copy(alpha = 0.75f),
            MaterialTheme.colorScheme.onPrimary
        )
        percent >= 40 -> Pair(
            primaryColor.copy(alpha = 0.45f),
            MaterialTheme.colorScheme.onSurface
        )
        percent > 0 -> Pair(
            primaryColor.copy(alpha = 0.20f),
            MaterialTheme.colorScheme.onSurface
        )
        else -> Pair(
            surfaceVariant.copy(alpha = 0.45f),
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    val borderModifier = when {
        isSelected -> Modifier.border(
            width = 2.5.dp,
            color = MaterialTheme.colorScheme.secondary,
            shape = RoundedCornerShape(8.dp)
        )
        isToday -> Modifier.border(
            width = 1.5.dp,
            color = MaterialTheme.colorScheme.primary,
            shape = RoundedCornerShape(8.dp)
        )
        else -> Modifier
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .then(borderModifier)
            .clickable(onClick = onClick)
            .testTag("heatmap_day_$dayNum"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = dayNum.toString(),
                fontSize = 11.sp,
                fontWeight = if (isSelected || isToday || percent >= 100) FontWeight.Bold else FontWeight.Medium,
                color = contentColor
            )

            if (percent >= 100 && !isFuture) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(9.dp)
                )
            } else if (isToday) {
                Box(
                    modifier = Modifier
                        .size(3.dp)
                        .background(contentColor, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun HeatmapLegendRow() {
    val primary = MaterialTheme.colorScheme.primary
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        LegendItem(
            color = surfaceVariant.copy(alpha = 0.5f),
            label = "0%"
        )
        LegendItem(
            color = primary.copy(alpha = 0.20f),
            label = "1-39%"
        )
        LegendItem(
            color = primary.copy(alpha = 0.50f),
            label = "40-74%"
        )
        LegendItem(
            color = primary.copy(alpha = 0.75f),
            label = "75-99%"
        )
        LegendItem(
            color = primary,
            label = "100%+ Met 🎉"
        )
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SelectedDayInspectorCard(
    selectedDate: String,
    daySummary: ExportHelper.DaySummary?,
    targetMl: Int,
    logs: List<WaterLog>,
    onQuickAddWater: (Int) -> Unit,
    onDeleteLog: (Long) -> Unit
) {
    val totalMl = daySummary?.totalMl ?: 0
    val target = if (daySummary != null && daySummary.targetMl > 0) daySummary.targetMl else targetMl
    val percent = if (target > 0) ((totalMl.toFloat() / target) * 100).toInt() else 0
    val isToday = DateUtils.isToday(selectedDate)
    val isFuture = DateUtils.isFutureDate(selectedDate)

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("heatmap_selected_day_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: Date & Status Chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = DateUtils.formatDisplayDate(selectedDate),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (isToday) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Today",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                    Text(
                        text = if (isFuture) "Upcoming day" else "$totalMl of $target mL logged",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Completion status badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (percent >= 100) MaterialTheme.colorScheme.primaryContainer
                            else if (percent >= 50) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = when {
                            isFuture -> "Future"
                            percent >= 100 -> "Goal Met ($percent%) 🎉"
                            percent > 0 -> "$percent% Done"
                            else -> "No Logs"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            percent >= 100 -> MaterialTheme.colorScheme.onPrimaryContainer
                            percent >= 50 -> MaterialTheme.colorScheme.onSecondaryContainer
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            // Progress Bar
            LinearProgressIndicator(
                progress = { (percent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (percent >= 100) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round
            )

            // Drinks Logged List
            if (logs.isNotEmpty()) {
                Text(
                    text = "Intake Logs (${logs.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    logs.forEach { log ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.LocalDrink,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = if (log.beverageType.hydrationFactor != 1.0f) {
                                            val net = (log.amountMl * log.beverageType.hydrationFactor).toInt()
                                            "${log.amountMl} mL • ${log.beverageType.displayName} ($net mL net)"
                                        } else {
                                            "${log.amountMl} mL • ${log.beverageType.displayName}"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = DateUtils.formatTimestampTime(log.timestamp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            IconButton(
                                onClick = { onDeleteLog(log.id) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Delete log",
                                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            } else if (!isFuture) {
                Text(
                    text = "No drinks logged on this day.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Quick Add Drink Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = { onQuickAddWater(250) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_log_heatmap_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("+ 250 mL Drink")
                }

                FilledTonalButton(
                    onClick = { onQuickAddWater(500) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("+ 500 mL Bottle")
                }
            }
        }
    }
}

@Composable
private fun ExportReportsCard(
    isWeekly: Boolean,
    viewModel: HydrationViewModel,
    context: Context
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("export_reports_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.FileDownload,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Exportable Reports",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Share ${if (isWeekly) "Weekly" else "Monthly"} logs with doctors or personal records",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        if (isWeekly) viewModel.exportWeeklyReport(context, isCsv = true)
                        else viewModel.exportMonthlyReport(context, isCsv = true)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_csv_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export CSV")
                }

                OutlinedButton(
                    onClick = {
                        if (isWeekly) viewModel.exportWeeklyReport(context, isCsv = false)
                        else viewModel.exportMonthlyReport(context, isCsv = false)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_text_summary_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share Summary")
                }
            }
        }
    }
}

@Composable
private fun HydrationBarChart(
    summaries: List<ExportHelper.DaySummary>,
    targetMl: Int,
    isWeekly: Boolean
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val successColor = MaterialTheme.colorScheme.secondary
    val maxMl = (summaries.maxOfOrNull { it.totalMl } ?: targetMl).coerceAtLeast(targetMl)

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .padding(vertical = 8.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val canvasWidth = size.width
                val canvasHeight = size.height
                val count = summaries.size
                if (count == 0) return@Canvas

                val barSpacing = if (isWeekly) 16.dp.toPx() else 4.dp.toPx()
                val totalSpacing = barSpacing * (count + 1)
                val barWidth = ((canvasWidth - totalSpacing) / count).coerceAtLeast(4f)

                // Goal reference line
                val goalY = canvasHeight - ((targetMl.toFloat() / maxMl) * canvasHeight)
                drawLine(
                    color = Color.Gray.copy(alpha = 0.4f),
                    start = Offset(0f, goalY),
                    end = Offset(canvasWidth, goalY),
                    strokeWidth = 2.dp.toPx()
                )

                // Draw bars
                summaries.forEachIndexed { index, day ->
                    val barHeight = ((day.totalMl.toFloat() / maxMl) * canvasHeight).coerceAtLeast(4f)
                    val x = barSpacing + index * (barWidth + barSpacing)
                    val y = canvasHeight - barHeight

                    val barColor = if (day.totalMl >= day.targetMl) successColor else primaryColor
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(x, y),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }
        }

        // Date labels row for weekly view
        if (isWeekly) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                summaries.forEach { day ->
                    Text(
                        text = DateUtils.formatShortDay(day.dateString),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun DaySummaryRow(day: ExportHelper.DaySummary) {
    val percent = if (day.targetMl > 0) ((day.totalMl.toFloat() / day.targetMl) * 100).toInt() else 0
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = DateUtils.formatDisplayDate(day.dateString),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${day.logCount} drinks logged",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${day.totalMl} / ${day.targetMl} mL",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .background(
                            color = if (percent >= 100) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "$percent%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (percent >= 100) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
