package com.ericmewes.huenfc.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ericmewes.huenfc.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainApp(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination?.route

    val title = when (currentDestination) {
        "tag_settings" -> "Tag Settings"
        "bridge_settings" -> "Bridge Settings"
        else -> "HueNFC"
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text(title, fontWeight = FontWeight.Bold) })
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                    label = { Text("Home") },
                    selected = currentDestination == "home" || currentDestination == null,
                    onClick = {
                        navController.navigate("home") {
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Build, contentDescription = "Tag Settings") },
                    label = { Text("Tags") },
                    selected = currentDestination == "tag_settings",
                    onClick = {
                        navController.navigate("tag_settings") {
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Bridge Settings") },
                    label = { Text("Bridge") },
                    selected = currentDestination == "bridge_settings",
                    onClick = {
                        navController.navigate("bridge_settings") {
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        AppNavigation(navController, innerPadding, viewModel)
    }
}

@Composable
fun AppNavigation(
    navController: NavHostController,
    padding: PaddingValues,
    viewModel: MainViewModel
) {
    NavHost(
        navController = navController,
        startDestination = "home",
        modifier = Modifier.padding(padding),
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None }
    ) {
        composable("home") {
            HomeScreen(
                currentTagId = viewModel.currentTagId,
                tagIdLabel = viewModel.tagIdLabel,
                isTagFormatted = viewModel.isTagFormatted,
                currentDeviceId = viewModel.currentDeviceId,
                lastActionResult = viewModel.lastActionResult
            )
        }
        composable("tag_settings") {
            TagSettingsScreen(
                currentTagId = viewModel.currentTagId,
                isTagFormatted = viewModel.isTagFormatted,
                isWriteMode = viewModel.isWriteMode,
                currentDeviceId = viewModel.currentDeviceId,
                savedMappings = viewModel.savedMappings,
                availableDevices = viewModel.availableDevices,
                onToggleWriteMode = { viewModel.toggleWriteMode() },
                onSaveMapping = { id, name -> viewModel.saveMapping(id, name) },
                onDeleteMapping = { id -> viewModel.deleteMapping(id) },
                onFetchDevices = { viewModel.fetchDevices() }
            )
        }
        composable("bridge_settings") {
            BridgeSettingsScreen(
                bridgeIp = viewModel.bridgeIp,
                apiKey = viewModel.apiKey,
                autoCloseEnabled = viewModel.autoCloseEnabled,
                availableDevices = viewModel.availableDevices,
                onIpChange = { viewModel.updateBridgeIp(it) },
                onApiKeyChange = { viewModel.updateApiKey(it) },
                onAutoCloseChange = { viewModel.toggleAutoClose(it) },
                onFetchDevices = { viewModel.fetchDevices() }
            )
        }
    }
}
