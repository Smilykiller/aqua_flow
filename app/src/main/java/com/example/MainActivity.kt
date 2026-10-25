package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.navigation.NavTab
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PregnancyScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AquaFlowTheme
import com.example.ui.viewmodel.HydrationViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: HydrationViewModel by viewModels { HydrationViewModel.Factory }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Notification permission handled
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val prefs = androidx.compose.runtime.remember { getSharedPreferences("aquaflow_prefs", android.content.Context.MODE_PRIVATE) }
            val hasCompletedOnboardingPref = androidx.compose.runtime.remember {
                androidx.compose.runtime.mutableStateOf(prefs.getBoolean("has_completed_onboarding", false))
            }

            // Sync Room database state with SharedPreferences
            androidx.compose.runtime.LaunchedEffect(uiState.profile.isOnboardingCompleted) {
                if (uiState.profile.isOnboardingCompleted && !hasCompletedOnboardingPref.value) {
                    prefs.edit().putBoolean("has_completed_onboarding", true).apply()
                    hasCompletedOnboardingPref.value = true
                }
            }

            val isCompleted = hasCompletedOnboardingPref.value || uiState.profile.isOnboardingCompleted

            AquaFlowTheme(themeMode = uiState.activeThemeMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    if (!isCompleted) {
                        OnboardingScreen(
                            initialProfile = uiState.profile,
                            viewModel = viewModel,
                            onOnboardingFinished = {
                                prefs.edit().putBoolean("has_completed_onboarding", true).apply()
                                hasCompletedOnboardingPref.value = true
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        MainAppContent(
                            uiState = uiState,
                            viewModel = viewModel
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MainAppContent(
    uiState: com.example.ui.viewmodel.HydrationUiState,
    viewModel: HydrationViewModel
) {
    // Handle back button on sub-tabs to smoothly navigate back to Dashboard
    if (uiState.currentTab != NavTab.DASHBOARD) {
        BackHandler {
            viewModel.selectTab(NavTab.DASHBOARD)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            NavigationBar(
                windowInsets = WindowInsets.navigationBars,
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.testTag("bottom_nav_bar")
            ) {
                NavTab.entries.forEach { tab ->
                    val isSelected = uiState.currentTab == tab
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { viewModel.selectTab(tab) },
                        icon = {
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.title
                            )
                        },
                        label = { Text(tab.title) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag(tab.testTag)
                    )
                }
            }
        }
    ) { innerPadding ->
        Crossfade(
            targetState = uiState.currentTab,
            label = "tab_transition",
            modifier = Modifier.padding(innerPadding)
        ) { tab ->
            when (tab) {
                NavTab.DASHBOARD -> DashboardScreen(
                    state = uiState,
                    viewModel = viewModel
                )
                NavTab.HISTORY -> HistoryScreen(
                    state = uiState,
                    viewModel = viewModel
                )
                NavTab.PREGNANCY -> PregnancyScreen(
                    state = uiState,
                    viewModel = viewModel
                )
                NavTab.SETTINGS -> SettingsScreen(
                    state = uiState,
                    viewModel = viewModel
                )
            }
        }
    }
}
