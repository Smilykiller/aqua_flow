package com.example.ui.screens

import android.content.Context
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.EmojiFoodBeverage
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BeverageType
import com.example.data.model.CustomContainer
import com.example.data.model.PendingTask
import com.example.data.model.TaskCategory
import com.example.data.model.WaterLog
import com.example.ui.components.AnimatedBottleVisualizer
import com.example.ui.viewmodel.HydrationUiState
import com.example.ui.viewmodel.HydrationViewModel
import com.example.util.DateUtils
import com.example.util.SmartHydrationAdvisor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    state: HydrationUiState,
    viewModel: HydrationViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedBeverage by remember { mutableStateOf(BeverageType.WATER) }
    var showCustomAmountDialog by remember { mutableStateOf(false) }
    var showManageContainersDialog by remember { mutableStateOf(false) }
    var showAddContainerDialog by remember { mutableStateOf(false) }

    // Milestone celebration dialog
    state.celebratedMilestone?.let { milestone ->
        MilestoneCelebrationDialog(
            milestone = milestone,
            onDismiss = { viewModel.dismissMilestone() }
        )
    }

    if (showCustomAmountDialog) {
        CustomAmountDialog(
            beverageType = selectedBeverage,
            onDismiss = { showCustomAmountDialog = false },
            onConfirm = { amount ->
                viewModel.logWater(amount, selectedBeverage, context)
                showCustomAmountDialog = false
            }
        )
    }

    if (showManageContainersDialog) {
        ManageContainersDialog(
            containers = state.containers,
            onDismiss = { showManageContainersDialog = false },
            onAddClick = {
                showManageContainersDialog = false
                showAddContainerDialog = true
            },
            onDeleteContainer = { containerId ->
                viewModel.deleteCustomContainer(containerId)
            }
        )
    }

    if (showAddContainerDialog) {
        AddCustomContainerDialog(
            onDismiss = { showAddContainerDialog = false },
            onConfirm = { name, capacityMl, iconType ->
                viewModel.addCustomContainer(name, capacityMl, iconType)
                showAddContainerDialog = false
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Top Header Bar
        item {
            DashboardHeader(
                userName = state.profile.name,
                isPregnant = state.profile.isPregnant,
                wearableSync = state.profile.wearableSyncEnabled,
                steps = state.profile.wearableSteps,
                dailyStreak = state.dailyStreak,
                onTestAlarm = { viewModel.testAlarmNotification(context) }
            )
        }

        // 2. Smart Daily Hydration Advice Card
        item {
            SmartHydrationAdviceCard(
                state = state,
                onNextTip = { viewModel.nextAdviceTip() }
            )
        }

        // 3. Animated Bottle Visualizer & Hydration Progress Hero
        item {
            HydrationProgressCard(
                totalMl = state.todayTotalMl,
                targetMl = state.profile.dailyTargetMl,
                remainingMl = state.remainingMl,
                completionPercent = state.completionPercent,
                sipsLeft = state.sipsRemaining,
                nextReminder = state.nextReminderTime,
                dailyStreak = state.dailyStreak,
                onMarkDrank = {
                    viewModel.logWater(250, selectedBeverage, context)
                },
                onSnooze = { viewModel.snoozeAlert(context, 15) }
            )
        }

        // 4. Preset Container Quick Selector ("My Water Bottles") & Beverage Logs
        item {
            QuickLogSection(
                selectedBeverage = selectedBeverage,
                onBeverageSelected = { selectedBeverage = it },
                containers = state.containers,
                onQuickAdd = { amount ->
                    viewModel.logWater(amount, selectedBeverage, context)
                },
                onCustomAmount = { showCustomAmountDialog = true },
                onManageContainers = { showManageContainersDialog = true },
                onAddBottle = { showAddContainerDialog = true }
            )
        }

        // 4. Pending Tasks Summary Card
        if (state.pendingTasks.isNotEmpty()) {
            item {
                PendingTasksSummaryCard(
                    tasks = state.pendingTasks,
                    onTaskAction = { task ->
                        when (task.category) {
                            TaskCategory.HYDRATION -> {
                                viewModel.logWater(250, selectedBeverage, context)
                            }
                            TaskCategory.WELLNESS -> {
                                viewModel.selectTab(com.example.ui.navigation.NavTab.PREGNANCY)
                            }
                            TaskCategory.APPOINTMENT -> {
                                val apptId = task.id.removePrefix("appt_").toLongOrNull()
                                if (apptId != null) {
                                    viewModel.toggleAppointment(apptId, true)
                                } else {
                                    viewModel.selectTab(com.example.ui.navigation.NavTab.PREGNANCY)
                                }
                            }
                            TaskCategory.WEARABLE_SYNC -> {
                                viewModel.selectTab(com.example.ui.navigation.NavTab.SETTINGS)
                            }
                        }
                    }
                )
            }
        }

        // 5. Today's Drink Logs Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Today's Intake Activity",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${state.todayLogs.size} logs",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 6. List of Today's Logs
        if (state.todayLogs.isEmpty()) {
            item {
                EmptyLogsPlaceholder()
            }
        } else {
            items(state.todayLogs, key = { it.id }) { log ->
                WaterLogItem(
                    log = log,
                    onDelete = { viewModel.deleteWaterLog(log.id, context) }
                )
            }
        }
    }
}

@Composable
private fun DashboardHeader(
    userName: String,
    isPregnant: Boolean,
    wearableSync: Boolean,
    steps: Int,
    dailyStreak: Int,
    onTestAlarm: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "Welcome back, $userName",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 2.dp)
            ) {
                Text(
                    text = DateUtils.formatDisplayDate(DateUtils.getTodayDateString()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Daily Goal Streak Badge
                Box(
                    modifier = Modifier
                        .background(
                            brush = Brush.horizontalGradient(
                                listOf(Color(0xFFFF6D00), Color(0xFFFF9100))
                            ),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "🔥 ${dailyStreak}d Streak",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (isPregnant) {
                    Box(
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.tertiaryContainer, RoundedCornerShape(8.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Maternal",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                if (wearableSync) {
                    Box(
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(8.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Watch,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "$steps",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }

        IconButton(
            onClick = onTestAlarm,
            modifier = Modifier.testTag("dashboard_test_alarm_btn")
        ) {
            Icon(
                imageVector = Icons.Filled.NotificationsActive,
                contentDescription = "Test Notification Alarm",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun HydrationProgressCard(
    totalMl: Int,
    targetMl: Int,
    remainingMl: Int,
    completionPercent: Float,
    sipsLeft: Int,
    nextReminder: String,
    dailyStreak: Int,
    onMarkDrank: () -> Unit,
    onSnooze: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hydration_progress_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Streak Header Bar in Card
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            brush = Brush.horizontalGradient(
                                listOf(Color(0xFFFF6D00), Color(0xFFFF9100))
                            ),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "🔥 ${dailyStreak}-Day Goal Streak",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "${(completionPercent * 100).toInt()}% of daily goal",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Animated Bottle Shape Water Level Visualizer
            AnimatedBottleVisualizer(
                totalMl = totalMl,
                targetMl = targetMl,
                completionPercent = completionPercent
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Prominent Hero Button to mark water drank immediately
            Button(
                onClick = onMarkDrank,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("mark_water_drank_btn"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.WaterDrop,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Mark Water Drank (+250 mL)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Sub-metrics row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Remaining",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$remainingMl mL",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Box(
                    modifier = Modifier
                        .height(28.dp)
                        .width(1.dp)
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Approx. Sips Left",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$sipsLeft sips",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Next reminder strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Alarm,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Next Reminder: $nextReminder",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onMarkDrank,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        modifier = Modifier.testTag("reminder_strip_mark_drank_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WaterDrop,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "Drank", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }

                    TextButton(
                        onClick = onSnooze,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Snooze,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "Snooze 15m", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickLogSection(
    selectedBeverage: BeverageType,
    onBeverageSelected: (BeverageType) -> Unit,
    containers: List<CustomContainer>,
    onQuickAdd: (Int) -> Unit,
    onCustomAmount: () -> Unit,
    onManageContainers: () -> Unit,
    onAddBottle: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Log Water & Beverages",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            // Beverage selector chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                BeverageType.entries.forEach { bev ->
                    FilterChip(
                        selected = selectedBeverage == bev,
                        onClick = { onBeverageSelected(bev) },
                        label = { Text(bev.displayName, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            // "My Water Bottles" Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.LocalDrink,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "My Water Bottles (1-Tap)",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onAddBottle,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Icon(imageVector = Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        Text("+ Bottle", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }

                    IconButton(
                        onClick = onManageContainers,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Manage Bottles",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Preset Container Quick Selector
            val displayContainers = if (containers.isNotEmpty()) {
                containers
            } else {
                listOf(
                    CustomContainer(1, "Glass", 250, "GLASS", true),
                    CustomContainer(2, "Mug", 350, "MUG", true),
                    CustomContainer(3, "Bottle", 500, "BOTTLE", true),
                    CustomContainer(4, "HydroFlask", 710, "FLASK", true),
                    CustomContainer(5, "Stanley Cup", 1200, "TUMBLER", true)
                )
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(displayContainers) { container ->
                    ContainerQuickItem(
                        container = container,
                        onClick = { onQuickAdd(container.capacityMl) }
                    )
                }
            }

            // Custom Amount Button
            OutlinedButton(
                onClick = onCustomAmount,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_amount_btn"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(imageVector = Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Custom Amount...", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun ContainerQuickItem(
    container: CustomContainer,
    onClick: () -> Unit
) {
    val icon = when (container.iconType.uppercase()) {
        "GLASS" -> Icons.Filled.LocalDrink
        "MUG" -> Icons.Filled.Coffee
        "FLASK" -> Icons.Filled.Science
        "TUMBLER" -> Icons.Filled.EmojiFoodBeverage
        "FITNESS" -> Icons.Filled.FitnessCenter
        else -> Icons.Filled.WaterDrop
    }

    Surface(
        modifier = Modifier
            .width(92.dp)
            .clickable(onClick = onClick)
            .testTag("quick_add_container_${container.id}"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
        )
    ) {
        Column(
            modifier = Modifier
                .padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Text(
                text = "${container.capacityMl} mL",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = container.name,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
fun SmartHydrationAdviceCard(
    state: HydrationUiState,
    onNextTip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val advice = remember(state.profile.isPregnant, state.profile.trimester, state.completionPercent, state.adviceTipIndex) {
        SmartHydrationAdvisor.getAdvice(
            isPregnant = state.profile.isPregnant,
            trimester = state.profile.trimester,
            completionPercent = state.completionPercent,
            tipIndex = state.adviceTipIndex
        )
    }

    val icon = when (advice.iconType) {
        "MORNING" -> Icons.Filled.WbSunny
        "AFTERNOON" -> Icons.Filled.LightMode
        "EVENING" -> Icons.Filled.Bedtime
        "MATERNAL" -> Icons.Filled.Favorite
        "GOAL_MET" -> Icons.Filled.EmojiEvents
        else -> Icons.Filled.WaterDrop
    }

    val accentColor = when (advice.iconType) {
        "MORNING" -> Color(0xFFFF9800)
        "AFTERNOON" -> Color(0xFF00B0FF)
        "EVENING" -> Color(0xFF7C4DFF)
        "MATERNAL" -> Color(0xFFE91E63)
        "GOAL_MET" -> Color(0xFF4CAF50)
        else -> MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(accentColor.copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Surface(
                        color = accentColor.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = advice.timeSlotTag,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onNextTip,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = "Next Tip",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = advice.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = advice.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 20.sp
            )
        }
    }
}

@Composable
private fun PendingTasksSummaryCard(
    tasks: List<PendingTask>,
    onTaskAction: (PendingTask) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pending_tasks_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pending Schedule & Tasks",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${tasks.size} active",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            tasks.forEach { task ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .clickable { onTaskAction(task) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (task.isDone) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = if (task.isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = task.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (task.category == TaskCategory.HYDRATION && !task.isDone) {
                        Button(
                            onClick = { onTaskAction(task) },
                            modifier = Modifier
                                .testTag("task_mark_drank_btn")
                                .padding(start = 6.dp),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Mark Drank", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .background(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = task.timeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WaterLogItem(
    log: WaterLog,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("water_log_item_${log.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocalDrink,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = if (log.beverageType.hydrationFactor != 1.0f) {
                            val net = (log.amountMl * log.beverageType.hydrationFactor).toInt()
                            "${log.amountMl} mL • ${log.beverageType.displayName} ($net mL net)"
                        } else {
                            "${log.amountMl} mL • ${log.beverageType.displayName}"
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = DateUtils.formatTimestampTime(log.timestamp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_log_${log.id}_btn")
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Delete log entry",
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyLogsPlaceholder() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Filled.LocalDrink,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(40.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "No water intake recorded yet today",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Tap any quick amount above to start hydrating!",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
private fun CustomAmountDialog(
    beverageType: BeverageType,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var textValue by remember { mutableStateOf("300") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Custom ${beverageType.displayName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Enter volume consumed in milliliters (mL):",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = textValue,
                    onValueChange = {
                        textValue = it.filter { ch -> ch.isDigit() }
                        errorText = null
                    },
                    label = { Text("Amount (mL)") },
                    singleLine = true,
                    isError = errorText != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_amount_input")
                )
                errorText?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = textValue.toIntOrNull()
                    if (amount == null || amount <= 0 || amount > 3000) {
                        errorText = "Please enter an amount between 10 and 3000 mL"
                    } else {
                        onConfirm(amount)
                    }
                },
                modifier = Modifier.testTag("confirm_custom_amount_btn")
            ) {
                Text("Add Intake")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun MilestoneCelebrationDialog(
    milestone: Int,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (milestone >= 100) "🏆 Daily Goal Achieved!" else "🎉 Halfway Milestone!",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (milestone >= 100) {
                        "Congratulations! You met 100% of your personalized daily hydration goal. Your body, mind, and wellness thank you!"
                    } else {
                        "Keep it up! You've successfully logged 50% of your daily water intake. Stay refreshed!"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Continue Hydrating")
            }
        }
    )
}

@Composable
fun ManageContainersDialog(
    containers: List<CustomContainer>,
    onDismiss: () -> Unit,
    onAddClick: () -> Unit,
    onDeleteContainer: (Long) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("My Water Bottles", fontWeight = FontWeight.Bold)
                TextButton(onClick = onAddClick) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add New")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (containers.isEmpty()) {
                    Text("No bottles configured. Tap 'Add New' to create one.")
                } else {
                    containers.forEach { container ->
                        val icon = when (container.iconType.uppercase()) {
                            "GLASS" -> Icons.Filled.LocalDrink
                            "MUG" -> Icons.Filled.Coffee
                            "FLASK" -> Icons.Filled.Science
                            "TUMBLER" -> Icons.Filled.EmojiFoodBeverage
                            "FITNESS" -> Icons.Filled.FitnessCenter
                            else -> Icons.Filled.WaterDrop
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Column {
                                    Text(container.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text("${container.capacityMl} mL", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            IconButton(
                                onClick = { onDeleteContainer(container.id) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddCustomContainerDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, capacityMl: Int, iconType: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var capacityText by remember { mutableStateOf("") }
    var selectedIcon by remember { mutableStateOf("BOTTLE") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val iconOptions = listOf(
        Pair("GLASS", "Glass"),
        Pair("MUG", "Mug"),
        Pair("BOTTLE", "Bottle"),
        Pair("FLASK", "Flask"),
        Pair("TUMBLER", "Tumbler"),
        Pair("FITNESS", "Fitness")
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Custom Water Bottle", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorText = null
                    },
                    label = { Text("Bottle Name (e.g. Stanley Cup)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = capacityText,
                    onValueChange = {
                        if (it.all { char -> char.isDigit() }) {
                            capacityText = it
                            errorText = null
                        }
                    },
                    label = { Text("Capacity in mL (e.g. 1200)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Select Container Icon:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    iconOptions.forEach { (type, label) ->
                        FilterChip(
                            selected = selectedIcon == type,
                            onClick = { selectedIcon = type },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }

                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cap = capacityText.toIntOrNull()
                    if (name.isBlank()) {
                        errorText = "Please enter a container name"
                    } else if (cap == null || cap <= 0 || cap > 5000) {
                        errorText = "Please enter a valid capacity (10 - 5000 mL)"
                    } else {
                        onConfirm(name, cap, selectedIcon)
                    }
                }
            ) {
                Text("Save Bottle")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
