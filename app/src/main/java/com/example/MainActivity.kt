package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.AnisThemeMode
import com.example.core.UiState
import com.example.ui.components.FloatingMiniAssistantOrb
import com.example.ui.components.SensitiveActionConfirmDialog
import com.example.ui.screens.AnisHomeScreen
import com.example.ui.screens.AppLauncherScreen
import com.example.ui.screens.AutomationCentreScreen
import com.example.ui.screens.ConversationScreen
import com.example.ui.screens.DesktopDashboardScreen
import com.example.ui.screens.DeviceMonitorScreen
import com.example.ui.screens.DiagnosticsScreen
import com.example.ui.screens.GestureControlScreen
import com.example.ui.screens.HolographicModeScreen
import com.example.ui.screens.MemoryCentreScreen
import com.example.ui.screens.OwnerVerificationGateScreen
import com.example.ui.screens.PowerSuiteScreen
import com.example.ui.screens.SettingsSecurityScreen
import com.example.ui.theme.AnisTheme
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.SpaceObsidian
import com.example.ui.viewmodel.AnisAppContainer
import com.example.ui.viewmodel.AnisViewModel

private data class NavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val primaryTabs = listOf(
    NavTab("home", "Home", Icons.Default.Home),
    NavTab("chat", "Chat", Icons.AutoMirrored.Filled.Chat),
    NavTab("tools", "100+ Tools", Icons.Default.Build),
    NavTab("gestures", "Gestures", Icons.Default.PanTool),
    NavTab("memory", "Memory", Icons.Default.Memory)
)

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AnisRootApp()
        }
    }
}

@Composable
fun AnisRootApp() {
    val viewModel: AnisViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                AnisViewModel(container = AnisAppContainer(app.applicationContext))
            }
        }
    )
    AnisShell(viewModel = viewModel)
}

@Composable
private fun AnisShell(viewModel: AnisViewModel) {
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val ownerVerified by viewModel.ownerVerified.collectAsStateWithLifecycle()
    val pendingAction by viewModel.pendingAction.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val floatingOrbEnabled by viewModel.floatingMiniOrbEnabled.collectAsStateWithLifecycle()
    val isListening by viewModel.voiceEngine.isListening.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceEngine.isSpeaking.collectAsStateWithLifecycle()

    val themeMode = (profileState as? UiState.Success)?.data?.themeMode
        ?.let { AnisThemeMode.fromName(it) } ?: AnisThemeMode.CYBER_CYAN

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    AnisTheme(themeMode = themeMode) {
        if (!ownerVerified) {
            OwnerVerificationGateScreen(
                secureVault = viewModel.secureVault,
                onVerified = { viewModel.setOwnerVerified(true) }
            )
            return@AnisTheme
        }

        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: "home"
        val navigateTo: (String) -> Unit = { route ->
            navController.navigate(route) {
                launchSingleTop = true
                restoreState = true
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(SpaceObsidian, DeepNavySurface)))
        ) {
            val isWide = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!isWide) {
                        NavigationBar(containerColor = DeepNavySurface.copy(alpha = 0.96f)) {
                            primaryTabs.forEach { tab ->
                                NavigationBarItem(
                                    selected = currentRoute == tab.route,
                                    onClick = { navigateTo(tab.route) },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, maxLines = 1) }
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isWide) {
                        NavigationRail(
                            containerColor = DeepNavySurface.copy(alpha = 0.94f),
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            primaryTabs.forEach { tab ->
                                NavigationRailItem(
                                    selected = currentRoute == tab.route,
                                    onClick = { navigateTo(tab.route) },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) }
                                )
                            }
                            NavigationRailItem(
                                selected = currentRoute == "desktop",
                                onClick = { navigateTo("desktop") },
                                icon = { Icon(Icons.Default.Dashboard, contentDescription = "Desktop") },
                                label = { Text("Desktop") }
                            )
                            NavigationRailItem(
                                selected = currentRoute == "automation",
                                onClick = { navigateTo("automation") },
                                icon = { Icon(Icons.Default.Bolt, contentDescription = "Automation") },
                                label = { Text("Auto") }
                            )
                            NavigationRailItem(
                                selected = currentRoute == "settings",
                                onClick = { navigateTo("settings") },
                                icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                                label = { Text("Settings") }
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        NavHost(
                            navController = navController,
                            startDestination = "home",
                            modifier = Modifier.fillMaxSize()
                        ) {
                            composable("home") { AnisHomeScreen(viewModel, navigateTo) }
                            composable("chat") { ConversationScreen(viewModel, navigateTo) }
                            composable("tools") { PowerSuiteScreen(viewModel, navigateTo) }
                            composable("holographic") { HolographicModeScreen(viewModel, navigateTo) }
                            composable("gestures") { GestureControlScreen(viewModel, navigateTo) }
                            composable("desktop") { DesktopDashboardScreen(viewModel, navigateTo) }
                            composable("apps") { AppLauncherScreen(viewModel) }
                            composable("device") { DeviceMonitorScreen(viewModel, navigateTo) }
                            composable("automation") { AutomationCentreScreen(viewModel, navigateTo) }
                            composable("memory") { MemoryCentreScreen(viewModel) }
                            composable("diagnostics") { DiagnosticsScreen(viewModel) }
                            composable("settings") { SettingsSecurityScreen(viewModel, navigateTo) }
                        }

                        if (floatingOrbEnabled && currentRoute != "holographic") {
                            FloatingMiniAssistantOrb(
                                isListening = isListening,
                                isSpeaking = isSpeaking,
                                onMicClick = { viewModel.startVoiceCommand() },
                                onStopClick = { viewModel.stopVoiceAndSpeech() },
                                onOpenHolo = { navigateTo("holographic") },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(14.dp)
                            )
                        }
                    }
                }
            }

            pendingAction?.let { action ->
                SensitiveActionConfirmDialog(
                    action = action,
                    onConfirm = { viewModel.confirmPendingSensitiveAction() },
                    onDismiss = { viewModel.dismissPendingAction() }
                )
            }
        }
    }
}
