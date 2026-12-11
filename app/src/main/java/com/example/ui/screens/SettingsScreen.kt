package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Watch
import com.example.health.HealthConnectManager
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.ActivityLevel
import com.example.data.model.Trimester
import com.example.data.model.UserProfile
import com.example.ui.navigation.NavTab
import com.example.ui.theme.AppThemeMode
import com.example.ui.viewmodel.HydrationUiState
import com.example.ui.viewmodel.HydrationViewModel
import com.example.util.DateUtils
import com.example.util.HydrationCalculator
import com.example.util.MaternalWellnessGuide

@Composable
fun SettingsScreen(
    state: HydrationUiState,
    viewModel: HydrationViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val profile = state.profile

    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotificationPermission = isGranted
    }

    var showProfileEditDialog by remember { mutableStateOf(false) }
    var showToneSelectorDialog by remember { mutableStateOf(false) }
    var showAiToneComposerDialog by remember { mutableStateOf(false) }
    var showManageContainersDialog by remember { mutableStateOf(false) }
    var showAddContainerDialog by remember { mutableStateOf(false) }

    val healthConnectLauncher = rememberLauncherForActivityResult(
        contract = androidx.health.connect.client.PermissionController.createRequestPermissionResultContract()
    ) {
        viewModel.checkHealthConnectStatus(context)
    }

    if (showManageContainersDialog) {
        ManageContainersDialog(
            containers = state.containers,
            onDismiss = { showManageContainersDialog = false },
            onAddClick = {
                showManageContainersDialog = false
                showAddContainerDialog = true
            },
            onDeleteContainer = { id ->
                viewModel.deleteCustomContainer(id)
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

    // Dialogs for Disclaimer and User Guide
    if (state.isDisclaimerVisible) {
        MedicalDisclaimerDialog(onDismiss = { viewModel.setDisclaimerVisible(false) })
    }
    if (state.isUserGuideVisible) {
        UserGuideDialog(onDismiss = { viewModel.setUserGuideVisible(false) })
    }

    if (showProfileEditDialog) {
        ProfileEditDialog(
            profile = profile,
            onDismiss = { showProfileEditDialog = false },
            onSave = { updated ->
                viewModel.saveProfile(updated, context)
                showProfileEditDialog = false
            }
        )
    }

    if (showToneSelectorDialog) {
        ToneSelectorDialog(
            currentTone = profile.alertTone,
            previewingTone = state.previewingTone,
            customNotesJson = profile.customAiToneNotesJson,
            onDismiss = {
                viewModel.stopTonePreview()
                showToneSelectorDialog = false
            },
            onSelect = { tone, notesJson ->
                viewModel.setAlarmTone(tone, notesJson, context)
                viewModel.previewTone(context, tone, notesJson)
            },
            onPreview = { tone, notesJson ->
                if (state.previewingTone == tone) {
                    viewModel.stopTonePreview()
                } else {
                    viewModel.previewTone(context, tone, notesJson)
                }
            },
            onOpenAiComposer = {
                viewModel.stopTonePreview()
                showToneSelectorDialog = false
                showAiToneComposerDialog = true
            }
        )
    }

    if (showAiToneComposerDialog) {
        GeminiAiToneComposerDialog(
            state = state,
            viewModel = viewModel,
            onDismiss = {
                viewModel.stopTonePreview()
                viewModel.clearGeneratedTonePreview()
                showAiToneComposerDialog = false
            },
            onSaveTone = { toneTitle, notesJson ->
                viewModel.setAlarmTone("AI: $toneTitle", notesJson, context)
                viewModel.clearGeneratedTonePreview()
                showAiToneComposerDialog = false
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
        // 1. Header
        item {
            Text(
                text = "Settings & Configuration",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        // 2. Personal Body Metrics & Goal Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_profile_card"),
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Personal Hydration Profile",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        TextButton(
                            onClick = { showProfileEditDialog = true },
                            modifier = Modifier.testTag("edit_profile_btn")
                        ) {
                            Text("Edit")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Target Goal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${profile.dailyTargetMl} mL/day", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Column {
                            Text("Weight & Height", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${profile.weightKg} kg • ${profile.heightCm} cm", style = MaterialTheme.typography.bodyMedium)
                        }
                        Column {
                            Text("Activity", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(profile.activityLevel.name.lowercase().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    val clinicalTarget = remember(profile.weightKg, profile.heightCm, profile.activityLevel, profile.isPregnant, profile.trimester) {
                        HydrationCalculator.calculateTargetMl(
                            weightKg = profile.weightKg,
                            activityLevel = profile.activityLevel,
                            isPregnant = profile.isPregnant,
                            trimester = profile.trimester,
                            wearableSteps = profile.wearableSteps,
                            heightCm = profile.heightCm
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Clinical Recommendation",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "$clinicalTarget mL/day (~${String.format(java.util.Locale.US, "%.2f", clinicalTarget / 1000f)} L) • EFSA/WHO Guideline (~30–35 mL/kg)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (profile.dailyTargetMl != clinicalTarget) {
                                FilledTonalButton(
                                    onClick = {
                                        viewModel.saveProfile(profile.copy(dailyTargetMl = clinicalTarget), context)
                                    },
                                    modifier = Modifier.testTag("calibrate_goal_btn"),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Calibrate", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Maternal Health & Pregnancy Mode Card
        item {
            val isPregnant = profile.isPregnant
            val currentTrimester = profile.trimester
            val guideline = remember(currentTrimester) {
                MaternalWellnessGuide.getGuideline(currentTrimester)
            }
            val dynamicTarget = remember(profile.weightKg, profile.heightCm, profile.activityLevel, isPregnant, currentTrimester) {
                HydrationCalculator.calculateTargetMl(
                    weightKg = profile.weightKg,
                    activityLevel = profile.activityLevel,
                    isPregnant = isPregnant,
                    trimester = currentTrimester,
                    wearableSteps = profile.wearableSteps,
                    heightCm = profile.heightCm
                )
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_pregnancy_mode_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isPregnant) {
                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header with Icon, Title, and Master Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(
                                        if (isPregnant) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surfaceVariant,
                                        RoundedCornerShape(10.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = null,
                                    tint = if (isPregnant) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Pregnancy Mode",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (isPregnant) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.tertiary
                                        ) {
                                            Text(
                                                text = "ACTIVE",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onTertiary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = if (isPregnant) {
                                        "Trimester guidelines & fluid calibration enabled"
                                    } else {
                                        "Calibrate hydration for maternal wellness"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Switch(
                            checked = isPregnant,
                            onCheckedChange = { isChecked ->
                                viewModel.setPregnancyMode(isChecked, currentTrimester, context)
                            },
                            modifier = Modifier.testTag("pregnancy_mode_toggle")
                        )
                    }

                    AnimatedVisibility(
                        visible = isPregnant,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            // Trimester Selection Segment
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Current Trimester Stage",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Trimester.entries.forEach { tri ->
                                        val isSelected = currentTrimester == tri
                                        val triGuideline = MaternalWellnessGuide.getGuideline(tri)
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = {
                                                viewModel.setTrimester(tri, context)
                                            },
                                            label = {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    modifier = Modifier.padding(vertical = 4.dp)
                                                ) {
                                                    Text(
                                                        triGuideline.name,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        style = MaterialTheme.typography.labelMedium
                                                    )
                                                    Text(
                                                        "+${triGuideline.recommendedBonusMl} mL",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("trimester_chip_${tri.name.lowercase()}"),
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        )
                                    }
                                }
                            }

                            // Dynamic Recommendation & Clinical Guideline Box
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 2.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "${guideline.name} (${guideline.weeksRange})",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "Recommended Daily Target",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "$dynamicTarget mL/day",
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "(+${guideline.recommendedBonusMl} mL maternal boost)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.tertiary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Info,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp).padding(top = 2.dp)
                                        )
                                        Text(
                                            text = "${guideline.clinicalRationale} Guidelines based on ACOG and EFSA maternal hydration recommendations.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            // Trimester-Specific Wellness & Hydration Tips
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Lightbulb,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "${guideline.name} Maternal Wellness Tips",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                guideline.tips.forEach { tip ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = tip.title,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                                                ) {
                                                    Text(
                                                        text = tip.category,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = tip.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            // Quick Link to Maternal Symptom & Appointment Hub
                            OutlinedButton(
                                onClick = {
                                    viewModel.selectTab(NavTab.PREGNANCY)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("open_pregnancy_companion_btn"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Open Maternal Wellness Log & Appointments")
                                Spacer(modifier = Modifier.weight(1f))
                                Icon(
                                    imageVector = Icons.Filled.ChevronRight,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Wake-Up, Bedtime & Reminder Schedule
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_reminders_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Master Alarm System Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .background(
                                        if (profile.remindersEnabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                        RoundedCornerShape(12.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (profile.remindersEnabled) Icons.Filled.Notifications else Icons.Filled.NotificationsOff,
                                    contentDescription = null,
                                    tint = if (profile.remindersEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Hydration Alarms & Reminders",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (profile.remindersEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = if (profile.remindersEnabled) "ACTIVE" else "OFF",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (profile.remindersEnabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = if (profile.remindersEnabled) "Timed alarms, alert dialogs & background audio active" else "Turn off all reminders, scheduled alarms, and audio tones",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = profile.remindersEnabled,
                            onCheckedChange = { isChecked ->
                                viewModel.setRemindersEnabled(isChecked, context)
                            },
                            modifier = Modifier.testTag("master_reminder_toggle")
                        )
                    }

                    // Live Device Audio Mode (Normal Ring / Vibrate / Silent) Analysis Card
                    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }
                    val ringerMode = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("device_audio_mode_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = when (ringerMode) {
                                    AudioManager.RINGER_MODE_SILENT -> Icons.Filled.Vibration
                                    AudioManager.RINGER_MODE_VIBRATE -> Icons.Filled.Vibration
                                    else -> Icons.AutoMirrored.Filled.VolumeUp
                                },
                                contentDescription = null,
                                tint = when (ringerMode) {
                                    AudioManager.RINGER_MODE_SILENT -> MaterialTheme.colorScheme.tertiary
                                    AudioManager.RINGER_MODE_VIBRATE -> MaterialTheme.colorScheme.tertiary
                                    else -> MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = when (ringerMode) {
                                        AudioManager.RINGER_MODE_SILENT -> "Device in Silent Mode"
                                        AudioManager.RINGER_MODE_VIBRATE -> "Device in Vibrate Mode"
                                        else -> "Device in Ring Mode (Normal)"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = when (ringerMode) {
                                        AudioManager.RINGER_MODE_SILENT -> "Phone is on silent. Alarm melody is muted; reminders will vibrate tactilely."
                                        AudioManager.RINGER_MODE_VIBRATE -> "Phone is on vibrate. Alarm melody is muted; reminders will vibrate tactilely."
                                        else -> "Phone is on ring. Alarms will play your selected tone melody and vibrate."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (!profile.remindersEnabled) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "All alarms and reminders are currently turned off. No notifications, vibrations, or tones will ring.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Filled.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Daily Reminder Schedule",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = "Selective hours scheduled strictly between wake-up (${DateUtils.formatMinutesToTime(profile.wakeTimeMinutes)}) and bedtime (${DateUtils.formatMinutesToTime(profile.bedTimeMinutes)}) to protect sleep.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudDone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Android WorkManager Engine Active",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Guaranteed periodic reminders even when closed or swiped away. Battery-optimized with zero network drain and sleep-window protection.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // 1. Reminder Frequency Selector (1 hour, 2 hours, 3 hours, custom interval, equal splits)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Reminder Frequency",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            val frequencySummary = when (profile.reminderFrequencyType) {
                                "1_HOUR" -> "Every 1 hour (60m)"
                                "2_HOURS" -> "Every 2 hours (120m)"
                                "3_HOURS" -> "Every 3 hours (180m)"
                                "CUSTOM_SPLIT" -> "${profile.customSplitCount} splits (Every ${profile.reminderIntervalMinutes}m)"
                                else -> "Every ${profile.reminderIntervalMinutes} mins"
                            }
                            Text(
                                text = frequencySummary,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        // Presets and mode chips
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                Triple("1_HOUR", 60, "1 hr once"),
                                Triple("2_HOURS", 120, "2 hrs once"),
                                Triple("3_HOURS", 180, "3 hrs once")
                            ).forEach { (type, mins, label) ->
                                val isSelected = profile.reminderFrequencyType == type ||
                                        (profile.reminderFrequencyType !in listOf("CUSTOM_INTERVAL", "CUSTOM_SPLIT") && profile.reminderIntervalMinutes == mins)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        viewModel.setReminderFrequency(type, mins, context = context)
                                    },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = profile.reminderFrequencyType == "CUSTOM_INTERVAL",
                                onClick = {
                                    viewModel.setReminderFrequency("CUSTOM_INTERVAL", profile.reminderIntervalMinutes, context = context)
                                },
                                label = { Text("Custom Time", style = MaterialTheme.typography.labelSmall) }
                            )
                            FilterChip(
                                selected = profile.reminderFrequencyType == "CUSTOM_SPLIT",
                                onClick = {
                                    val interval = HydrationCalculator.calculateIntervalFromSplits(
                                        profile.wakeTimeMinutes,
                                        profile.bedTimeMinutes,
                                        profile.customSplitCount
                                    )
                                    viewModel.setReminderFrequency("CUSTOM_SPLIT", interval, profile.customSplitCount, context = context)
                                },
                                label = { Text("Split Day Evenly", style = MaterialTheme.typography.labelSmall) }
                            )
                        }

                        // Custom Interval Controls
                        if (profile.reminderFrequencyType == "CUSTOM_INTERVAL") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Custom Interval Duration", style = MaterialTheme.typography.labelMedium)
                                    Text("${profile.reminderIntervalMinutes} minutes", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                                Slider(
                                    value = profile.reminderIntervalMinutes.toFloat(),
                                    onValueChange = { newMins ->
                                        val rounded = ((newMins.toInt() + 7) / 15) * 15
                                        viewModel.setReminderFrequency("CUSTOM_INTERVAL", rounded.coerceIn(15, 240), context = context)
                                    },
                                    valueRange = 15f..240f,
                                    steps = 14
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(30, 45, 90, 150, 240).forEach { m ->
                                        FilterChip(
                                            selected = profile.reminderIntervalMinutes == m,
                                            onClick = {
                                                viewModel.setReminderFrequency("CUSTOM_INTERVAL", m, context = context)
                                            },
                                            label = { Text("${m}m", style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                            }
                        }

                        // Equal Split Day Controls
                        if (profile.reminderFrequencyType == "CUSTOM_SPLIT") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Divide your active daytime into equal hydration checkpoints:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(4, 6, 8, 10, 12).forEach { splits ->
                                        FilterChip(
                                            selected = profile.customSplitCount == splits,
                                            onClick = {
                                                val interval = HydrationCalculator.calculateIntervalFromSplits(
                                                    profile.wakeTimeMinutes,
                                                    profile.bedTimeMinutes,
                                                    splits
                                                )
                                                viewModel.setReminderFrequency("CUSTOM_SPLIT", interval, splits, context = context)
                                            },
                                            label = { Text("$splits splits", style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                                val activeMins = if (profile.bedTimeMinutes <= profile.wakeTimeMinutes) {
                                    (profile.bedTimeMinutes + 24 * 60) - profile.wakeTimeMinutes
                                } else {
                                    profile.bedTimeMinutes - profile.wakeTimeMinutes
                                }
                                Text(
                                    text = "${activeMins / 60} active waking hours divided into ${profile.customSplitCount} checkpoints = Alert every ${profile.reminderIntervalMinutes} minutes.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        // Schedule Preview times
                        val previewTimes = remember(profile.wakeTimeMinutes, profile.bedTimeMinutes, profile.reminderIntervalMinutes) {
                            HydrationCalculator.getSchedulePreviewStrings(profile.wakeTimeMinutes, profile.bedTimeMinutes, profile.reminderIntervalMinutes)
                        }
                        if (previewTimes.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Scheduled Alerts (${previewTimes.size} daily)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = previewTimes.take(7).joinToString(" • ") + (if (previewTimes.size > 7) " • +${previewTimes.size - 7} more" else ""),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2
                                )
                            }
                        }
                    }

                    // 2. Alert Tone with direct preview and Gemini AI creator
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .clickable { showToneSelectorDialog = true }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(imageVector = Icons.Filled.MusicNote, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Alarm Tone", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    if (profile.alertTone.startsWith("AI:")) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(MaterialTheme.colorScheme.primary)
                                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                        ) {
                                            Text("Gemini AI", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary)
                                        }
                                    }
                                }
                                Text(profile.alertTone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val isPlaying = state.previewingTone == profile.alertTone
                            IconButton(
                                onClick = {
                                    if (isPlaying) {
                                        viewModel.stopTonePreview()
                                    } else {
                                        viewModel.previewTone(context, profile.alertTone, profile.customAiToneNotesJson)
                                    }
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                    contentDescription = if (isPlaying) "Stop Preview" else "Play Preview",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Icon(imageVector = Icons.Filled.ChevronRight, contentDescription = "Choose tone")
                        }
                    }

                    // 3. Modifiable Snooze Duration
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Filled.Timer, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Snooze Timer Duration", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            }
                            Text("${profile.snoozeDurationMinutes} mins", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        Text("Duration to pause reminder alert before sounding again:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(5, 10, 15, 20, 30).forEach { mins ->
                                FilterChip(
                                    selected = profile.snoozeDurationMinutes == mins,
                                    onClick = {
                                        viewModel.setSnoozeDuration(mins, context)
                                    },
                                    label = { Text("${mins}m", style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }

                    // 4. Vibrate in Silent mode toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(imageVector = Icons.Filled.Vibration, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Mute Melody (Vibrate Only)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("Silence audio melodies and only vibrate during alarms", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = profile.vibrateOnly,
                            onCheckedChange = { isChecked ->
                                viewModel.saveProfile(profile.copy(vibrateOnly = isChecked), context)
                            }
                        )
                    }

                    // 5. Test Alarm & Snooze buttons
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    Toast.makeText(context, "Testing alarm: ${profile.alertTone}", Toast.LENGTH_SHORT).show()
                                    viewModel.testAlarmNotification(context)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("test_alarm_btn"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(imageVector = Icons.Filled.Alarm, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Test Alarm")
                            }

                            FilledTonalButton(
                                onClick = {
                                    if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    Toast.makeText(context, "Alarm set for in 5s! You can minimize the app to test.", Toast.LENGTH_LONG).show()
                                    viewModel.scheduleTestAlarm(context, delaySeconds = 5)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("test_alarm_5s_btn"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Test in 5s")
                            }
                        }

                        Button(
                            onClick = {
                                Toast.makeText(context, "Snoozed for ${profile.snoozeDurationMinutes} minutes", Toast.LENGTH_SHORT).show()
                                viewModel.snoozeAlert(context, profile.snoozeDurationMinutes)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("snooze_alert_btn"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(imageVector = Icons.Filled.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Snooze (${profile.snoozeDurationMinutes}m)")
                        }
                    }
                }
            }
        }

        // 4. Notification Permission Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_permissions_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(imageVector = Icons.Filled.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Push Notifications", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (hasNotificationPermission) "Enabled & Active" else "Permission Required for Reminders",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (hasNotificationPermission) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Button(
                            onClick = {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Grant")
                        }
                    } else if (!hasNotificationPermission) {
                        Button(
                            onClick = {
                                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                }
                                context.startActivity(intent)
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Settings")
                        }
                    }
                }
            }
        }

        // 5. Visual Appearance & Dark Mode / High Contrast
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_appearance_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Filled.Brightness4, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Display Theme & Accessibility",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = "Toggle between System, Light, and Dark Mode to reduce eye strain for late-night hydration checks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "SYSTEM" to "System Auto",
                            "LIGHT" to "Light Mode",
                            "DARK" to "Dark Mode"
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = profile.themeMode == mode,
                                onClick = {
                                    viewModel.saveProfile(profile.copy(themeMode = mode), context)
                                },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }

        // 6. Wearable Health Device Sync Bridge (Fitbit/Wear OS)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_wearable_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Filled.Watch, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Wearable Health Sync",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Switch(
                            checked = profile.wearableSyncEnabled,
                            onCheckedChange = { isChecked ->
                                viewModel.setWearableSync(isChecked, simulatedSteps = if (isChecked) 8450 else 0)
                            },
                            modifier = Modifier.testTag("wearable_sync_toggle")
                        )
                    }

                    Text(
                        text = if (profile.wearableSyncEnabled) {
                            "Connected to Wear OS Health Services. Synced ${profile.wearableSteps} daily steps. Target goal auto-boosted by +200 mL."
                        } else {
                            "Connect to wearable health devices (smartwatches/fitness trackers) to automatically adjust water goals based on real daily active steps."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 6b. Preset Container Manager ("My Water Bottles")
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showManageContainersDialog = true }
                    .testTag("settings_containers_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalDrink,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "My Water Bottles & Containers",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${state.containers.size} bottles configured (Stanley Cup, HydroFlask, Mugs). Tap to customize.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = "Edit Containers",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 6c. Android 14 Health Connect Integration
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_health_connect_card"),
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Android 14 Health Connect",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Switch(
                            checked = profile.healthConnectSyncEnabled,
                            onCheckedChange = { isChecked ->
                                if (isChecked) {
                                    val isAvailable = HealthConnectManager.isAvailable(context)
                                    if (isAvailable) {
                                        if (!state.isHealthConnectConnected) {
                                            healthConnectLauncher.launch(HealthConnectManager.PERMISSIONS)
                                        }
                                        viewModel.setHealthConnectSync(true, context)
                                    } else {
                                        Toast.makeText(
                                            context,
                                            "Health Connect is supported on Android 9+ and built-in on Android 14+.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                        viewModel.setHealthConnectSync(false, context)
                                    }
                                } else {
                                    viewModel.setHealthConnectSync(false, context)
                                }
                            },
                            modifier = Modifier.testTag("health_connect_toggle")
                        )
                    }

                    Text(
                        text = "Bi-directional hydration sync with Samsung Health, Google Fit, Garmin, and Wear OS via androidx.health.connect.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Ecosystem tags
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Samsung Health", "Google Fit", "Garmin").forEach { eco ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                            ) {
                                Text(
                                    text = eco,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    if (profile.healthConnectSyncEnabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (state.isHealthConnectConnected) "✓ Connected & Syncing" else "Permissions Required",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (state.isHealthConnectConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold
                            )

                            FilledTonalButton(
                                onClick = {
                                    viewModel.syncFromHealthConnect(context)
                                    Toast.makeText(context, "Hydration records synced with Health Connect!", Toast.LENGTH_SHORT).show()
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sync Now", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // 7. Offline & Local Storage Status
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Filled.CloudDone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("Offline-First Room Persistence", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "All records, appointments, and custom metrics are safely stored on-device. Zero network required for tracking.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 8. Help, User Guide & Medical Disclaimer
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.setUserGuideVisible(true) }
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("AquaFlow User Guide", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }
                        Icon(imageVector = Icons.Filled.ChevronRight, contentDescription = null)
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.setDisclaimerVisible(true) }
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Filled.Policy, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Medical Disclaimer & Data Processing", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }
                        Icon(imageVector = Icons.Filled.ChevronRight, contentDescription = null)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileEditDialog(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onSave: (UserProfile) -> Unit
) {
    var name by remember { mutableStateOf(profile.name) }
    var weightText by remember { mutableStateOf(profile.weightKg.toString()) }
    var heightText by remember { mutableStateOf(profile.heightCm.toString()) }
    var wakeHourText by remember { mutableStateOf((profile.wakeTimeMinutes / 60).toString()) }
    var bedHourText by remember { mutableStateOf((profile.bedTimeMinutes / 60).toString()) }
    var selectedActivity by remember { mutableStateOf(profile.activityLevel) }
    var isPregnantState by remember { mutableStateOf(profile.isPregnant) }
    var selectedTrimester by remember { mutableStateOf(profile.trimester) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Hydration Metrics") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Your Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Weight (kg)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = heightText,
                        onValueChange = { heightText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Height (cm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = wakeHourText,
                        onValueChange = { wakeHourText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Wake Hour (0-23)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = bedHourText,
                        onValueChange = { bedHourText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Bed Hour (0-23)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("Activity Level:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ActivityLevel.entries.forEach { level ->
                        FilterChip(
                            selected = selectedActivity == level,
                            onClick = { selectedActivity = level },
                            label = { Text(level.name.lowercase().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Filled.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pregnancy Mode", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                    Switch(
                        checked = isPregnantState,
                        onCheckedChange = { isPregnantState = it }
                    )
                }

                if (isPregnantState) {
                    Text("Trimester:", style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Trimester.entries.forEach { tri ->
                            FilterChip(
                                selected = selectedTrimester == tri,
                                onClick = { selectedTrimester = tri },
                                label = { Text(tri.name.lowercase().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                val liveTarget = remember(weightText, heightText, selectedActivity, isPregnantState, selectedTrimester) {
                    val w = weightText.toIntOrNull() ?: profile.weightKg
                    val h = heightText.toIntOrNull() ?: profile.heightCm
                    HydrationCalculator.calculateTargetMl(
                        weightKg = w,
                        activityLevel = selectedActivity,
                        isPregnant = isPregnantState,
                        trimester = selectedTrimester,
                        wearableSteps = profile.wearableSteps,
                        heightCm = h
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Calculated Clinical Goal: $liveTarget mL/day (~${String.format(java.util.Locale.US, "%.2f", liveTarget / 1000f)} L)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isPregnantState) {
                                "Includes maternal fluid adjustment (+${MaternalWellnessGuide.getGuideline(selectedTrimester).recommendedBonusMl} mL for ${selectedTrimester.name.lowercase().replaceFirstChar { it.uppercase() }} Trimester)."
                            } else {
                                "Standard clinical baseline: ~30–35 mL/kg body mass (EFSA & WHO guidelines)."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val w = weightText.toIntOrNull() ?: profile.weightKg
                    val h = heightText.toIntOrNull() ?: profile.heightCm
                    val wakeH = (wakeHourText.toIntOrNull() ?: 7).coerceIn(0, 23)
                    val bedH = (bedHourText.toIntOrNull() ?: 23).coerceIn(0, 23)

                    onSave(
                        profile.copy(
                            name = name,
                            weightKg = w,
                            heightCm = h,
                            wakeTimeMinutes = wakeH * 60,
                            bedTimeMinutes = bedH * 60,
                            activityLevel = selectedActivity,
                            isPregnant = isPregnantState,
                            trimester = selectedTrimester
                        )
                    )
                }
            ) {
                Text("Save Changes")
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
private fun ToneSelectorDialog(
    currentTone: String,
    previewingTone: String?,
    customNotesJson: String,
    onDismiss: () -> Unit,
    onSelect: (String, String) -> Unit,
    onPreview: (String, String) -> Unit,
    onOpenAiComposer: () -> Unit
) {
    val presetTones = com.example.util.AlarmToneManager.AVAILABLE_TONES

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Filled.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Hydration Alarm Tones", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Gemini AI Tone Generator Banner Button
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenAiComposer() },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(imageVector = Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Compose Tone with Gemini AI", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                Text("Create custom harmonic melodies using AI", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                            }
                        }
                        Icon(imageVector = Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }

                Text("Available Tones & Chimes", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                // List of tones
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // If user has an active custom AI tone that is selected
                    if (currentTone.startsWith("AI:") && customNotesJson.isNotBlank()) {
                        item {
                            val isSelected = true
                            val isPlaying = previewingTone == currentTone
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                                    .clickable { onSelect(currentTone, customNotesJson) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(imageVector = Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(currentTone, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                        Text("Active custom AI melody", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                IconButton(
                                    onClick = { onPreview(currentTone, customNotesJson) }
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                        contentDescription = if (isPlaying) "Stop" else "Preview",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    items(presetTones.size) { index: Int ->
                        val tone = presetTones[index]
                        val isSelected = tone == currentTone
                        val isPlaying = previewingTone == tone

                        val description = when (tone) {
                            "Zen Singing Bowl" -> "Warm 432Hz harmonic meditation bell"
                            "Crystalline Chime" -> "Sparkling dual-harmonic crystal chimes"
                            "Water Droplet Ripple" -> "Playful cascading upward fluid droplets"
                            "Morning Birdsong" -> "Gentle avian chirps with trill vibrato"
                            "Ocean Wave Surge" -> "Calming ambient pink noise ocean swell"
                            "Marimba Pulse" -> "Crisp wooden pentatonic melodic marimba"
                            "Celtic Water Harp" -> "Gentle plucked nylon string arpeggio"
                            "Gemini AI Melodic Wave" -> "Uplifting celestial pentatonic harmony"
                            "Serene Piano Prelude" -> "Warm grand piano arpeggio in F major"
                            "Bamboo Forest Flute" -> "Insen pentatonic shakuhachi with express vibrato"
                            "Vibrant Kalimba Dream" -> "African thumb piano with distinct metal tine strike"
                            "Tibetan Temple Bells" -> "Ceremonial singing bells with 1.8Hz acoustic beating"
                            "Rainforest Dawn Chorus" -> "Canopy rain shower with birds and water drops"
                            "Starlight Music Box" -> "Delicate high-bell celesta lullaby"
                            "Upbeat Ukulele Strum" -> "Bright nylon string ukulele chord rolls"
                            "Glacier Stream Ambient" -> "Crisp alpine meltwater with bubbling swirls"
                            else -> "Hydration notification tone"
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                .clickable { onSelect(tone, "") }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = if (isSelected) Icons.Filled.Check else Icons.Filled.MusicNote,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = tone,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                    Text(
                                        text = description,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            IconButton(
                                onClick = { onPreview(tone, "") }
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                    contentDescription = if (isPlaying) "Stop Preview" else "Play Preview",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun GeminiAiToneComposerDialog(
    state: HydrationUiState,
    viewModel: HydrationViewModel,
    onDismiss: () -> Unit,
    onSaveTone: (String, String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var promptText by remember { mutableStateOf("Tranquil Japanese bamboo garden water dropper with gentle pentatonic chimes") }
    val generated = state.generatedTonePreview
    val isGenerating = state.isGeneratingAiTone

    val promptPresets = listOf(
        "Bamboo Zen Garden",
        "Crystal Waterfall",
        "Sunrise Energy Pulse",
        "Celestial Bells",
        "Ocean Surf Chime"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Gemini AI Tone Composer", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Use Gemini AI to compose a personalized, soothing hydration alarm melody crafted to your mood.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Quick presets
                Text("Quick Themes", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    promptPresets.take(3).forEach { theme ->
                        FilterChip(
                            selected = promptText.contains(theme),
                            onClick = {
                                promptText = when (theme) {
                                    "Bamboo Zen Garden" -> "Tranquil bamboo water garden with eastern pentatonic bells"
                                    "Crystal Waterfall" -> "Bright crystal fluid drops cascading in pure harmony"
                                    else -> "Energizing morning sunrise arpeggio to awaken hydration"
                                }
                            },
                            label = { Text(theme, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    label = { Text("Melody Mood & Description") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3,
                    shape = RoundedCornerShape(10.dp)
                )

                Button(
                    onClick = { viewModel.generateAiTone(promptText) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isGenerating && promptText.isNotBlank(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Gemini AI is composing...")
                    } else {
                        Icon(imageVector = Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Compose with Gemini")
                    }
                }

                // Result Preview Card
                if (generated != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = generated.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = generated.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }

                                val isPlaying = state.previewingTone == generated.title
                                IconButton(
                                    onClick = {
                                        if (isPlaying) {
                                            viewModel.stopTonePreview()
                                        } else {
                                            viewModel.previewTone(context, generated.title, generated.notesJson)
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                        contentDescription = if (isPlaying) "Stop Preview" else "Play AI Melody",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            Button(
                                onClick = { onSaveTone(generated.title, generated.notesJson) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(imageVector = Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Use This Alarm Tone")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun MedicalDisclaimerDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Medical Disclaimer & Data Policy", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "AquaFlow is an educational lifestyle and hydration tracking tool. It is not intended to replace professional medical advice, clinical diagnosis, or medical treatment.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "During pregnancy, individual fluid requirements vary based on climate, medical conditions (such as preeclampsia or gestational diabetes), and physician guidance. Consult your healthcare provider before following strict fluid regimens.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Your health data (weight, logs, symptoms, appointments) is stored strictly on your local device and is never uploaded to any remote server without your consent.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Understood")
            }
        }
    )
}

@Composable
private fun UserGuideDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("AquaFlow User Guide", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "1. Tracker Tab: View circular progress ring, remaining volume, countdown to your next interval, and tap quick amounts (+250 mL, +500 mL) to record drinks.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "2. Trends Tab: Analyze past 7-day and 30-day hydration history with visual bar charts. Export reports as formatted CSV data or text summaries via the Share button.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "3. Maternal Mode: Toggle in Settings or Maternal Tab to track pregnancy-adjusted intake, log symptoms with 1-5 severity scales, and schedule prenatal appointments.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "4. Smart Reminders: Intervals only trigger between your wake and bed hours. Even in silent mode, tactile haptic vibrations ensure you never miss a sip.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Got It")
            }
        }
    )
}
