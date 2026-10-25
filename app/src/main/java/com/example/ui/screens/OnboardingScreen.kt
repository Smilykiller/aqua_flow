package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ActivityLevel
import com.example.data.model.Trimester
import com.example.data.model.UserProfile
import com.example.ui.viewmodel.HydrationViewModel
import com.example.util.HydrationCalculator

@Composable
fun OnboardingScreen(
    initialProfile: UserProfile,
    viewModel: HydrationViewModel,
    onOnboardingFinished: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var currentStep by remember { mutableStateOf(1) } // 1: Welcome/Disclaimer, 2: Metrics, 3: Goal Reveal

    val markOnboardingDone: () -> Unit = {
        try {
            context.getSharedPreferences("aquaflow_prefs", android.content.Context.MODE_PRIVATE)
                .edit()
                .putBoolean("has_completed_onboarding", true)
                .apply()
        } catch (_: Exception) {}
        onOnboardingFinished?.invoke()
    }

    var name by remember { mutableStateOf(initialProfile.name) }
    var weightText by remember { mutableStateOf(initialProfile.weightKg.toString()) }
    var heightText by remember { mutableStateOf(initialProfile.heightCm.toString()) }
    var ageText by remember { mutableStateOf(initialProfile.age.toString()) }
    var wakeHourText by remember { mutableStateOf("7") }
    var bedHourText by remember { mutableStateOf("23") }
    var activityLevel by remember { mutableStateOf(initialProfile.activityLevel) }
    var isPregnant by remember { mutableStateOf(initialProfile.isPregnant) }
    var trimester by remember { mutableStateOf(initialProfile.trimester) }

    val calculatedTarget = remember(weightText, heightText, activityLevel, isPregnant, trimester) {
        val w = weightText.toIntOrNull() ?: 65
        val h = heightText.toIntOrNull() ?: 165
        HydrationCalculator.calculateTargetMl(
            weightKg = w,
            activityLevel = activityLevel,
            isPregnant = isPregnant,
            trimester = trimester,
            heightCm = h
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(20.dp)
    ) {
        AnimatedContent(
            targetState = currentStep,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "onboarding_step"
        ) { step ->
            when (step) {
                1 -> StepWelcomeAndDisclaimer(
                    onProceed = { currentStep = 2 },
                    onSkip = {
                        markOnboardingDone()
                        viewModel.completeOnboarding(initialProfile, context)
                    }
                )
                2 -> StepMetricsCollection(
                    name = name,
                    onNameChange = { name = it },
                    weightText = weightText,
                    onWeightChange = { weightText = it },
                    heightText = heightText,
                    onHeightChange = { heightText = it },
                    ageText = ageText,
                    onAgeChange = { ageText = it },
                    wakeHourText = wakeHourText,
                    onWakeHourChange = { wakeHourText = it },
                    bedHourText = bedHourText,
                    onBedHourChange = { bedHourText = it },
                    activityLevel = activityLevel,
                    onActivityChange = { activityLevel = it },
                    isPregnant = isPregnant,
                    onPregnantChange = { isPregnant = it },
                    trimester = trimester,
                    onTrimesterChange = { trimester = it },
                    onProceed = { currentStep = 3 },
                    onSkip = {
                        markOnboardingDone()
                        viewModel.completeOnboarding(initialProfile, context)
                    }
                )
                3 -> StepGoalReveal(
                    name = name,
                    targetMl = calculatedTarget,
                    isPregnant = isPregnant,
                    trimester = trimester,
                    onComplete = {
                        val w = weightText.toIntOrNull() ?: 65
                        val h = heightText.toIntOrNull() ?: 165
                        val a = ageText.toIntOrNull() ?: 26
                        val wake = (wakeHourText.toIntOrNull() ?: 7).coerceIn(0, 23) * 60
                        val bed = (bedHourText.toIntOrNull() ?: 23).coerceIn(0, 23) * 60

                        val newProfile = initialProfile.copy(
                            name = if (name.isBlank()) "Friend" else name,
                            weightKg = w,
                            heightCm = h,
                            age = a,
                            wakeTimeMinutes = wake,
                            bedTimeMinutes = bed,
                            activityLevel = activityLevel,
                            isPregnant = isPregnant,
                            trimester = trimester,
                            dailyTargetMl = calculatedTarget
                        )
                        markOnboardingDone()
                        viewModel.completeOnboarding(newProfile, context)
                    }
                )
            }
        }
    }
}

@Composable
private fun StepWelcomeAndDisclaimer(
    onProceed: () -> Unit,
    onSkip: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(90.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.WaterDrop,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(54.dp)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Welcome to AquaFlow",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Text(
            text = "Smart Hydration & Maternal Wellness",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(modifier = Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Medical Disclaimer & Privacy",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "• AquaFlow calculates personalized fluid intake from scientific biometric formulas.\n• Expectant mothers receive trimester-tailored recommendations and symptom logging tools.\n• All metrics are stored locally on your device for absolute offline privacy.\n• This application is an educational habit aid and does not substitute medical care.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 20.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Button(
                onClick = onProceed,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("onboarding_agree_btn"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Agree & Personalize Goals", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(8.dp))
                Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }

            androidx.compose.material3.TextButton(
                onClick = onSkip,
                modifier = Modifier.testTag("onboarding_skip_btn")
            ) {
                Text("Skip to Dashboard", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun StepMetricsCollection(
    name: String,
    onNameChange: (String) -> Unit,
    weightText: String,
    onWeightChange: (String) -> Unit,
    heightText: String,
    onHeightChange: (String) -> Unit,
    ageText: String,
    onAgeChange: (String) -> Unit,
    wakeHourText: String,
    onWakeHourChange: (String) -> Unit,
    bedHourText: String,
    onBedHourChange: (String) -> Unit,
    activityLevel: ActivityLevel,
    onActivityChange: (ActivityLevel) -> Unit,
    isPregnant: Boolean,
    onPregnantChange: (Boolean) -> Unit,
    trimester: Trimester,
    onTrimesterChange: (Trimester) -> Unit,
    onProceed: () -> Unit,
    onSkip: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Text(
                text = "Personalize Your Plan",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "We use your metrics to compute exact daily volume and reminder intervals.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text("Your Name") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_name_input")
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = weightText,
                onValueChange = { onWeightChange(it.filter { ch -> ch.isDigit() }) },
                label = { Text("Weight (kg)") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("onboarding_weight_input")
            )
            OutlinedTextField(
                value = heightText,
                onValueChange = { onHeightChange(it.filter { ch -> ch.isDigit() }) },
                label = { Text("Height (cm)") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("onboarding_height_input")
            )
            OutlinedTextField(
                value = ageText,
                onValueChange = { onAgeChange(it.filter { ch -> ch.isDigit() }) },
                label = { Text("Age") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("onboarding_age_input")
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = wakeHourText,
                onValueChange = { onWakeHourChange(it.filter { ch -> ch.isDigit() }) },
                label = { Text("Wake Hour (0-23)") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("onboarding_wake_input")
            )
            OutlinedTextField(
                value = bedHourText,
                onValueChange = { onBedHourChange(it.filter { ch -> ch.isDigit() }) },
                label = { Text("Bed Hour (0-23)") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("onboarding_bed_input")
            )
        }

        Column {
            Text("Activity Level", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActivityLevel.values().forEach { level ->
                    FilterChip(
                        selected = activityLevel == level,
                        onClick = { onActivityChange(level) },
                        label = { Text(level.name.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }
        }

        // Pregnancy Wellness Mode Toggle
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)
            )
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Filled.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Pregnant or Expectant Mother", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(
                        checked = isPregnant,
                        onCheckedChange = onPregnantChange,
                        modifier = Modifier.testTag("onboarding_pregnancy_switch")
                    )
                }

                if (isPregnant) {
                    Text("Select current trimester for accurate hydration scaling:", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            Trimester.FIRST to "1st",
                            Trimester.SECOND to "2nd",
                            Trimester.THIRD to "3rd"
                        ).forEach { (tri, label) ->
                            FilterChip(
                                selected = trimester == tri,
                                onClick = { onTrimesterChange(tri) },
                                label = { Text("$label Trimester") }
                            )
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Button(
                onClick = onProceed,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("onboarding_calculate_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Calculate Hydration Goal", fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(8.dp))
                Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }

            androidx.compose.material3.TextButton(
                onClick = onSkip,
                modifier = Modifier.testTag("onboarding_metrics_skip_btn")
            ) {
                Text("Skip to Dashboard", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun StepGoalReveal(
    name: String,
    targetMl: Int,
    isPregnant: Boolean,
    trimester: Trimester,
    onComplete: () -> Unit
) {
    val sips = HydrationCalculator.calculateDailySips(targetMl)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Your Hydration Blueprint",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold
        )

        Text(
            text = "Prepared exclusively for ${if (name.isBlank()) "you" else name}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(20.dp))

        ElevatedCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("goal_reveal_card"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Daily Hydration Target",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "$targetMl mL",
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = "Equivalent to approx. $sips sips per day (20 mL/sip)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Grounded in Clinical Hydration Guidelines",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Calibrated to ~30–35 mL/kg body mass (EFSA, WHO & clinical standards). Adjusted for your specific weight, height, and activity level.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (isPregnant) {
                    Box(
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.tertiaryContainer, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Includes ${trimester.name.lowercase()} trimester maternal allowance",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Button(
            onClick = onComplete,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("start_hydrating_btn"),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("Start Hydrating Now", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}
