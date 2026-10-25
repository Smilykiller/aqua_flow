package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.ui.graphics.vector.ImageVector

enum class NavTab(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    DASHBOARD("Tracker", Icons.Filled.WaterDrop, Icons.Outlined.WaterDrop, "nav_tab_dashboard"),
    HISTORY("Trends", Icons.Filled.BarChart, Icons.Outlined.BarChart, "nav_tab_history"),
    PREGNANCY("Maternal", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder, "nav_tab_pregnancy"),
    SETTINGS("Settings", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_tab_settings")
}
