package com.deezerwake.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.deezerwake.app.ui.alarms.AlarmEditScreen
import com.deezerwake.app.ui.alarms.AlarmListScreen
import com.deezerwake.app.ui.auth.AuthViewModel
import com.deezerwake.app.ui.auth.LoginScreen
import com.deezerwake.app.ui.settings.SettingsScreen
import com.deezerwake.app.ui.stats.StatsScreen
import com.deezerwake.app.ui.theme.CardBackground
import com.deezerwake.app.ui.theme.DarkBackground
import com.deezerwake.app.ui.theme.DeezerPurple

sealed class Screen(val route: String) {
    object Login : Screen("login")
    object Main : Screen("main")
    object AlarmEdit : Screen("alarm_edit/{alarmId}") {
        fun createRoute(alarmId: Long? = null) = "alarm_edit/${alarmId ?: -1}"
    }
}

sealed class BottomNavItem(val route: String, val title: String, val icon: ImageVector) {
    object Alarms : BottomNavItem("alarms", "Réveils", Icons.Default.Alarm)
    object Stats : BottomNavItem("stats", "Stats", Icons.Default.BarChart)
    object Settings : BottomNavItem("settings", "Paramètres", Icons.Default.Settings)
}

@Composable
fun DeezerWakeNavGraph(
    navController: NavHostController,
    isLoggedIn: Boolean,
    authViewModel: AuthViewModel
) {
    val startDestination = if (isLoggedIn) Screen.Main.route else Screen.Login.route

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Screen.Main.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                viewModel = authViewModel
            )
        }

        composable(Screen.Main.route) {
            MainScreen(
                rootNavController = navController,
                authViewModel = authViewModel
            )
        }

        composable(
            route = Screen.AlarmEdit.route,
            arguments = listOf(
                navArgument("alarmId") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val alarmId = backStackEntry.arguments?.getLong("alarmId") ?: -1L
            AlarmEditScreen(
                alarmId = if (alarmId == -1L) null else alarmId,
                onBack = { navController.popBackStack() }
            )
        }
    }
}

@Composable
fun MainScreen(
    rootNavController: NavHostController,
    authViewModel: AuthViewModel
) {
    val bottomNavController = rememberNavController()
    val bottomNavItems = listOf(
        BottomNavItem.Alarms,
        BottomNavItem.Stats,
        BottomNavItem.Settings
    )

    Scaffold(
        containerColor = DarkBackground,
        bottomBar = {
            NavigationBar(
                containerColor = CardBackground,
                contentColor = Color.White
            ) {
                val navBackStackEntry by bottomNavController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination

                bottomNavItems.forEach { item ->
                    val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true

                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            bottomNavController.navigate(item.route) {
                                popUpTo(bottomNavController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.title
                            )
                        },
                        label = {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = DeezerPurple,
                            selectedTextColor = DeezerPurple,
                            unselectedIconColor = Color.White.copy(alpha = 0.6f),
                            unselectedTextColor = Color.White.copy(alpha = 0.6f),
                            indicatorColor = DeezerPurple.copy(alpha = 0.15f)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = bottomNavController,
            startDestination = BottomNavItem.Alarms.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(BottomNavItem.Alarms.route) {
                AlarmListScreen(
                    onEditAlarm = { alarmId ->
                        rootNavController.navigate(Screen.AlarmEdit.createRoute(alarmId))
                    }
                )
            }

            composable(BottomNavItem.Stats.route) {
                StatsScreen()
            }

            composable(BottomNavItem.Settings.route) {
                SettingsScreen(
                    onLogout = {
                        rootNavController.navigate(Screen.Login.route) {
                            popUpTo(Screen.Main.route) { inclusive = true }
                        }
                    },
                    viewModel = authViewModel
                )
            }
        }
    }
}
