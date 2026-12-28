package com.theumamiledger.youtubersathi.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector

enum class AppDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    DISCOVER("discover", "Discover", Icons.Rounded.Explore, Icons.Outlined.Explore),
    ANALYTICS("analytics", "Analytics", Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    TEAM("team", "Team", Icons.Rounded.Groups, Icons.Outlined.Groups),
    SETTINGS("settings", "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
}

enum class DiscoverTab(val label: String) {
    TRENDS("Food Trends"),
    CAFES("Nearby Cafes")
}

enum class TeamTab(val label: String) {
    LIVE("Live"),
    CHAT("Chat"),
    TASKS("Tasks"),
    POLLS("Polls")
}
