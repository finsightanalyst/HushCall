package com.example

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Rule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Rule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.InterceptedAlertEntity
import com.example.data.local.NumberListType
import com.example.service.ServiceStatusHelper
import com.example.ui.HushCallViewModel
import com.example.ui.components.AddNumberDialog
import com.example.ui.components.AlertDetailSheet
import com.example.ui.components.ProminentDisclosureDialog
import com.example.ui.screens.BlocklistRulesScreen
import com.example.ui.screens.CallLogsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShieldDashboardScreen
import com.example.ui.theme.HushCallTheme
import kotlinx.coroutines.launch

object Routes {
    const val SHIELD = "shield"
    const val LOGS = "logs"
    const val RULES = "rules"
    const val SETTINGS = "settings"
}

private data class NavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TopDestinations = listOf(
    NavDestination(Routes.SHIELD, R.string.nav_shield, Icons.Rounded.Shield, Icons.Outlined.Shield),
    NavDestination(Routes.LOGS, R.string.nav_logs, Icons.Rounded.History, Icons.Outlined.History),
    NavDestination(Routes.RULES, R.string.nav_rules, Icons.Rounded.Rule, Icons.Outlined.Rule),
    NavDestination(Routes.SETTINGS, R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as HushCallApp
        setContent {
            val viewModel: HushCallViewModel = viewModel(
                factory = HushCallViewModel.Factory(app, app.container)
            )
            HushCallRoot(viewModel = viewModel)
        }
    }
}

@Composable
private fun HushCallRoot(viewModel: HushCallViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    var showDisclosureDialog by remember { mutableStateOf(false) }
    var showAddNumberDialog by remember { mutableStateOf(false) }
    var selectedAlert by remember { mutableStateOf<InterceptedAlertEntity?>(null) }

    val testSentMessage = stringResource(R.string.test_sent_snackbar)
    val testPermNeededMessage = stringResource(R.string.test_notif_permission_needed)
    val copiedMessage = stringResource(R.string.copied_number)

    // Refresh real system service statuses whenever user returns from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshGuardStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshGuardStatus()
        if (granted) {
            ServiceStatusHelper.postSelfTestNotification(context)
            scope.launch { snackbarHostState.showSnackbar(testSentMessage) }
        } else {
            scope.launch { snackbarHostState.showSnackbar(testPermNeededMessage) }
        }
    }

    val callScreeningLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshGuardStatus()
    }

    val triggerSelfTest: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !uiState.guardStatus.postNotificationsGranted) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            ServiceStatusHelper.postSelfTestNotification(context)
            scope.launch { snackbarHostState.showSnackbar(testSentMessage) }
        }
    }

    val triggerAccessibilitySetup: () -> Unit = {
        if (!uiState.settings.accessibilityDisclosureAccepted && !uiState.guardStatus.accessibilityEnabled) {
            showDisclosureDialog = true
        } else {
            ServiceStatusHelper.openAccessibilitySettings(context)
        }
    }

    val triggerCallScreeningSetup: () -> Unit = {
        val intent = ServiceStatusHelper.createCallScreeningRoleIntent(context)
        if (intent != null) {
            callScreeningLauncher.launch(intent)
        } else {
            scope.launch { snackbarHostState.showSnackbar("Call screening role is unavailable on this device.") }
        }
    }

    val copyPhone: (String) -> Unit = { number ->
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard?.setPrimaryClip(ClipData.newPlainText("Phone Number", number))
        scope.launch { snackbarHostState.showSnackbar(copiedMessage) }
    }

    val exportCsv: () -> Unit = {
        scope.launch {
            val csv = viewModel.buildCsvExport()
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_SUBJECT, "HushCall Intercept Logs")
                putExtra(Intent.EXTRA_TEXT, csv)
            }
            runCatching {
                context.startActivity(Intent.createChooser(sendIntent, "Export Intercept Logs"))
            }
        }
    }

    HushCallTheme(themeMode = uiState.settings.themeMode) {
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: Routes.SHIELD

        if (showDisclosureDialog) {
            ProminentDisclosureDialog(
                onAccept = {
                    viewModel.markDisclosureAccepted()
                    showDisclosureDialog = false
                    ServiceStatusHelper.openAccessibilitySettings(context)
                },
                onDismiss = { showDisclosureDialog = false }
            )
        }

        if (showAddNumberDialog) {
            AddNumberDialog(
                initialListType = NumberListType.BLOCKED,
                onDismiss = { showAddNumberDialog = false },
                onSave = { phone, label, carrier, listType, blockPreRing ->
                    viewModel.addOrUpdateNumber(phone, label, carrier, listType, blockPreRing)
                }
            )
        }

        selectedAlert?.let { alert ->
            val isBlocked = uiState.blockedNumbers.any { it.phoneNumber == alert.phoneNumber }
            val isTrusted = uiState.trustedNumbers.any { it.phoneNumber == alert.phoneNumber }
            AlertDetailSheet(
                alert = alert,
                isBlocked = isBlocked,
                isTrusted = isTrusted,
                onDismiss = { selectedAlert = null },
                onCopyNumber = copyPhone,
                onToggleBlock = { viewModel.toggleAlertBlock(alert, isBlocked) },
                onToggleTrust = { viewModel.toggleAlertTrust(alert, isTrusted) },
                onDelete = { viewModel.deleteAlert(alert.id) }
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            val navigateTo: (String) -> Unit = { route ->
                if (route != currentRoute) {
                    navController.navigate(route) {
                        popUpTo(navController.graph.startDestinationId) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            TopDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    modifier = Modifier.testTag("nav_${dest.route}")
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
                    if (useRail) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            TopDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    modifier = Modifier.testTag("nav_rail_${dest.route}")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        NavHost(
                            navController = navController,
                            startDestination = Routes.SHIELD
                        ) {
                            composable(Routes.SHIELD) {
                                ShieldDashboardScreen(
                                    uiState = uiState,
                                    onToggleMasterShield = viewModel::setMasterShieldEnabled,
                                    onRequestAccessibility = triggerAccessibilitySetup,
                                    onOpenNotificationListener = {
                                        ServiceStatusHelper.openNotificationListenerSettings(context)
                                    },
                                    onRequestCallScreening = triggerCallScreeningSetup,
                                    onOpenBatterySettings = {
                                        ServiceStatusHelper.openBatteryOptimizationSettings(context)
                                    },
                                    onRunSelfTest = triggerSelfTest,
                                    onOpenAddNumber = { showAddNumberDialog = true },
                                    onNavigateToLogs = { navigateTo(Routes.LOGS) },
                                    onAlertClick = { selectedAlert = it },
                                    onToggleBlock = viewModel::toggleAlertBlock,
                                    onToggleTrust = viewModel::toggleAlertTrust
                                )
                            }
                            composable(Routes.LOGS) {
                                CallLogsScreen(
                                    uiState = uiState,
                                    onSearchChange = viewModel::setSearchQuery,
                                    onFilterChange = viewModel::setLogFilter,
                                    onAlertClick = { selectedAlert = it },
                                    onToggleBlock = viewModel::toggleAlertBlock,
                                    onToggleTrust = viewModel::toggleAlertTrust,
                                    onClearAll = viewModel::clearAllAlerts,
                                    onRunSelfTest = triggerSelfTest
                                )
                            }
                            composable(Routes.RULES) {
                                BlocklistRulesScreen(
                                    uiState = uiState,
                                    onAddOrUpdateNumber = viewModel::addOrUpdateNumber,
                                    onRemoveNumber = viewModel::removeManagedNumber,
                                    onAddKeyword = viewModel::addKeywordRule,
                                    onToggleRule = viewModel::setRuleEnabled,
                                    onDeleteRule = viewModel::deleteRule
                                )
                            }
                            composable(Routes.SETTINGS) {
                                SettingsScreen(
                                    uiState = uiState,
                                    onDismissOverlaysChange = viewModel::setDismissOverlaysEnabled,
                                    onSilenceNotificationsChange = viewModel::setSilenceNotificationsEnabled,
                                    onAutoBackFallbackChange = viewModel::setAutoBackFallbackEnabled,
                                    onRespectAllowlistChange = viewModel::setRespectAllowlist,
                                    onHapticChange = viewModel::setHapticFeedback,
                                    onBlock140Change = viewModel::setPreRingBlock140,
                                    onBlock160Change = viewModel::setPreRingBlock160,
                                    onThemeModeChange = viewModel::setThemeMode,
                                    onExportCsv = exportCsv,
                                    onShowDisclosure = { showDisclosureDialog = true },
                                    onClearAllLogs = viewModel::clearAllAlerts
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
