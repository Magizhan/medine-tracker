package com.medicinetracker.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.medicinetracker.data.repository.MedicineRepository
import com.medicinetracker.ui.schedule.ScheduleScreen
import com.medicinetracker.ui.settings.SettingsScreen
import com.medicinetracker.ui.share.ShareScreen
import com.medicinetracker.ui.trends.TrendsScreen

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    data object Schedule : Screen("schedule", "Schedule", Icons.Default.CalendarToday)
    data object Trends : Screen("trends", "Trends", Icons.Default.BarChart)
    data object Share : Screen("share", "Share", Icons.Default.Share)
    data object Settings : Screen("settings", "Settings", Icons.Default.Settings)
}

val screens = listOf(Screen.Schedule, Screen.Trends, Screen.Share, Screen.Settings)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavigation(repository: MedicineRepository) {
    val navController = rememberNavController()

    Scaffold(
        bottomBar = {
            NavigationBar(
                tonalElevation = 8.dp
            ) {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination

                screens.forEach { screen ->
                    NavigationBarItem(
                        icon = {
                            Icon(
                                screen.icon,
                                contentDescription = screen.title,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        },
                        label = { Text(screen.title, fontSize = 13.sp) },
                        selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Schedule.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Schedule.route) { ScheduleScreen(repository) }
            composable(Screen.Trends.route) { TrendsScreen(repository) }
            composable(Screen.Share.route) { ShareScreen(repository) }
            composable(Screen.Settings.route) { SettingsScreen(repository) }
        }
    }
}
