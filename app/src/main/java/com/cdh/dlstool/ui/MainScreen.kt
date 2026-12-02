package com.cdh.dlstool.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch

private data class AppTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

private val tabs = listOf(
    AppTab("tool", "Công cụ", Icons.Filled.PowerSettingsNew),
    AppTab("stats", "Thống kê", Icons.Filled.BarChart),
    AppTab("settings", "Cài đặt", Icons.Filled.Settings),
)

@Composable
fun MainScreen() {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: tabs.first().route
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route ||
                            (tab.route == "settings" && currentRoute == "permissions"),
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = tabs.first().route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable("tool") {
                ToolScreen(
                    onPermissionsRequired = {
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                message = "Chưa cấp đủ quyền. Hãy bật đủ 3 quyền rồi bật lại công cụ.",
                                duration = SnackbarDuration.Short,
                            )
                        }
                        navController.navigate("permissions") {
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable("stats") { StatsScreen() }
            composable("settings") {
                SettingsScreen(onOpenPermissions = { navController.navigate("permissions") })
            }
            composable("permissions") {
                PermissionsScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
