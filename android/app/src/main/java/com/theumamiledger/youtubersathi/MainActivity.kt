package com.theumamiledger.youtubersathi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.theumamiledger.youtubersathi.core.config.UserPreferences
import com.theumamiledger.youtubersathi.core.ui.theme.ThemeMode
import com.theumamiledger.youtubersathi.core.ui.theme.UmamiLedgerTheme
import com.theumamiledger.youtubersathi.ui.components.HonestEmptyStateCard
import com.theumamiledger.youtubersathi.ui.navigation.AppDestination
import com.theumamiledger.youtubersathi.ui.navigation.DiscoverTab
import com.theumamiledger.youtubersathi.ui.navigation.TeamTab
import com.theumamiledger.youtubersathi.ui.screens.AnalyticsScreen
import com.theumamiledger.youtubersathi.ui.screens.DiscoverScreen
import com.theumamiledger.youtubersathi.ui.screens.HomeDashboardScreen
import com.theumamiledger.youtubersathi.ui.screens.SettingsScreen
import com.theumamiledger.youtubersathi.ui.screens.TeamScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = UserPreferences(this)
        setContent {
            var themeMode by remember { mutableStateOf(prefs.getThemeMode()) }
            UmamiLedgerTheme(themeMode = themeMode) {
                YouTuberSathiRoot(
                    themeMode = themeMode,
                    onThemeModeChange = { next ->
                        themeMode = next
                        prefs.setThemeMode(next)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun YouTuberSathiRoot(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    var discoverTab by rememberSaveable { mutableStateOf(DiscoverTab.TRENDS) }
    var teamTab by rememberSaveable { mutableStateOf(TeamTab.CHAT) }
    var showNotificationsSheet by rememberSaveable { mutableStateOf(false) }

    fun navigateTo(destination: AppDestination) {
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "YouTuber Sathi",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "The Umami Ledger",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showNotificationsSheet = true }) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsNone,
                            contentDescription = "Open notifications"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            NavigationBar {
                AppDestination.entries.forEach { destination ->
                    val selected = currentRoute == destination.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = { navigateTo(destination) },
                        icon = {
                            Icon(
                                imageVector = if (selected) {
                                    destination.selectedIcon
                                } else {
                                    destination.unselectedIcon
                                },
                                contentDescription = destination.label
                            )
                        },
                        label = { Text(destination.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppDestination.HOME.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(AppDestination.HOME.route) {
                HomeDashboardScreen(
                    onOpenDiscover = { tab ->
                        discoverTab = tab
                        navigateTo(AppDestination.DISCOVER)
                    },
                    onOpenAnalytics = {
                        navigateTo(AppDestination.ANALYTICS)
                    },
                    onOpenTeam = { tab ->
                        teamTab = tab
                        navigateTo(AppDestination.TEAM)
                    },
                    onOpenNotifications = {
                        showNotificationsSheet = true
                    }
                )
            }
            composable(AppDestination.DISCOVER.route) {
                DiscoverScreen(
                    selectedTab = discoverTab,
                    onTabSelected = { discoverTab = it }
                )
            }
            composable(AppDestination.ANALYTICS.route) {
                AnalyticsScreen()
            }
            composable(AppDestination.TEAM.route) {
                TeamScreen(
                    selectedTab = teamTab,
                    onTabSelected = { teamTab = it }
                )
            }
            composable(AppDestination.SETTINGS.route) {
                SettingsScreen(
                    themeMode = themeMode,
                    onThemeModeChange = onThemeModeChange
                )
            }
        }
    }

    if (showNotificationsSheet) {
        ModalBottomSheet(onDismissRequest = { showNotificationsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Notifications",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))
                HonestEmptyStateCard(
                    icon = Icons.Rounded.Notifications,
                    title = "No Notifications Available",
                    message = "Firebase Cloud Messaging alerts for team announcements, tasks, and polls will be connected in Phase 8. Notification permission is requested only when you enable alerts."
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
