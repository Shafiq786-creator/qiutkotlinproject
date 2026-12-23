package com.example.ui.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.LocalStrings
import com.example.ui.components.SyncStatusPill
import com.example.ui.screens.admin.*
import com.example.ui.screens.farmer.*
import com.example.ui.viewmodel.MainViewModel

private data class NavItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppShell(
    viewModel: MainViewModel,
    languageCode: String,
    darkModeOverride: Boolean?,
    onSignedOut: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalStrings.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: if (state.isAdmin) "dashboard" else "home"
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.statusMessage, state.errorMessage) {
        val msg = state.errorMessage ?: state.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessages()
        }
    }

    val mc = state.moduleControl
    val adminNavItems = buildList {
        add(NavItem("dashboard", strings.navDashboard, Icons.Filled.Dashboard))
        add(NavItem("farmers", strings.navFarmers, Icons.Filled.Groups))
        if (mc.irrigationEnabled) add(NavItem("irrigation", strings.navIrrigation, Icons.Filled.WaterDrop))
        if (mc.ushrEnabled) add(NavItem("ushr", strings.navUshr, Icons.Filled.VolunteerActivism))
        add(NavItem("settings", strings.navSettings, Icons.Filled.Settings))
    }
    val farmerNavItems = buildList {
        add(NavItem("home", strings.navHome, Icons.Filled.Home))
        if (mc.irrigationEnabled) add(NavItem("irrigation", strings.navIrrigation, Icons.Filled.WaterDrop))
        if (mc.agricultureEnabled) add(NavItem("agriculture", strings.navAgriculture, Icons.Filled.Eco))
        if (mc.ushrEnabled) add(NavItem("contributions", strings.navContributions, Icons.Filled.VolunteerActivism))
        if (mc.receiptsEnabled) add(NavItem("receipts", strings.navReceipts, Icons.Filled.QrCode2))
    }
    val navItems = if (state.isAdmin) adminNavItems else farmerNavItems
    val topRoutes = navItems.map { it.route }.toSet()
    val isSubRoute = currentRoute !in topRoutes

    val brandTitle = state.trustBranding.trustName.takeIf { it.isNotBlank() } ?: strings.appTitle
    val title = when (currentRoute) {
        "dashboard" -> brandTitle
        "farmers" -> strings.navFarmers
        "irrigation" -> strings.navIrrigation
        "agriculture" -> strings.navAgriculture
        "ushr" -> strings.navUshr
        "inventory" -> strings.navInventory
        "finance" -> strings.navFinance
        "receipts" -> strings.navReceipts
        "settings" -> strings.navSettings
        "admins" -> strings.navAdmins
        "trust_branding" -> if (strings.isUrdu) "ٹرسٹ اور رسید برانڈنگ" else "Trust & Receipt Branding"
        "irrigation_rules" -> if (strings.isUrdu) "آبپاشی کے عالمی قواعد" else "Global Irrigation Rules"
        "announcements" -> if (strings.isUrdu) "اعلانات بورڈ" else "Notice Board"
        "audit_logs" -> if (strings.isUrdu) "مکمل آڈٹ لاگ" else "Full Audit Log"
        "module_control" -> if (strings.isUrdu) "ماڈیول کنٹرول" else "Module Control"
        "home" -> brandTitle
        "contributions" -> strings.navContributions
        else -> brandTitle
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight().statusBarsPadding().navigationBarsPadding()
                ) {
                    Spacer(Modifier.height(12.dp))
                    navItems.forEach { item ->
                        NavigationRailItem(
                            selected = currentRoute == item.route,
                            onClick = {
                                navController.navigate(item.route) {
                                    launchSingleTop = true
                                }
                            },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) }
                        )
                    }
                }
            }

            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = { Text(title) },
                        navigationIcon = {
                            if (isSubRoute) {
                                IconButton(
                                    onClick = { navController.popBackStack() },
                                    modifier = Modifier.testTag("top_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = strings.backLabel
                                    )
                                }
                            }
                        },
                        actions = {
                            if (currentRoute != "dashboard") {
                                SyncStatusPill(
                                    isOnline = state.isOnline,
                                    pendingCount = state.pendingSyncCount,
                                    onSyncClick = { viewModel.syncNow(silent = false) },
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                            }
                            if (!state.isAdmin && currentRoute != "settings") {
                                IconButton(
                                    onClick = { navController.navigate("settings") { launchSingleTop = true } },
                                    modifier = Modifier.testTag("farmer_settings_button")
                                ) {
                                    Icon(Icons.Filled.Settings, contentDescription = strings.navSettings)
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            navItems.forEach { item ->
                                NavigationBarItem(
                                    selected = currentRoute == item.route,
                                    onClick = {
                                        navController.navigate(item.route) {
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = { Icon(item.icon, contentDescription = item.label) },
                                    label = { Text(item.label, maxLines = 1) },
                                    modifier = Modifier.testTag("nav_${item.route}")
                                )
                            }
                        }
                    }
                },
                modifier = Modifier.weight(1f)
            ) { innerPadding ->
                val startDest = if (state.isAdmin) "dashboard" else "home"
                NavHost(
                    navController = navController,
                    startDestination = startDest,
                    modifier = Modifier.fillMaxSize().padding(innerPadding)
                ) {
                    composable("dashboard") {
                        AdminDashboardScreen(
                            state = state,
                            onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } },
                            onSyncClick = { viewModel.syncNow(silent = false) }
                        )
                    }
                    composable("farmers") { FarmersScreen(state, viewModel) }
                    composable("irrigation") {
                        if (!mc.irrigationEnabled) ModuleDisabledPlaceholder(strings.isUrdu)
                        else if (state.isAdmin) IrrigationScreen(state, viewModel)
                        else FarmerIrrigationScreen(state, viewModel)
                    }
                    composable("agriculture") {
                        if (!mc.agricultureEnabled) ModuleDisabledPlaceholder(strings.isUrdu)
                        else if (state.isAdmin) AgricultureScreen(state, viewModel)
                        else FarmerCropsScreen(state)
                    }
                    composable("ushr") {
                        if (!mc.ushrEnabled) ModuleDisabledPlaceholder(strings.isUrdu)
                        else UshrScreen(state, viewModel)
                    }
                    composable("inventory") {
                        if (!mc.inventoryEnabled) ModuleDisabledPlaceholder(strings.isUrdu)
                        else InventoryScreen(state, viewModel)
                    }
                    composable("finance") {
                        if (!mc.financeEnabled) ModuleDisabledPlaceholder(strings.isUrdu)
                        else FinanceScreen(state, viewModel)
                    }
                    composable("receipts") {
                        if (!mc.receiptsEnabled) ModuleDisabledPlaceholder(strings.isUrdu)
                        else ReceiptsScreen(state, viewModel, isAdmin = state.isAdmin)
                    }
                    composable("admins") {
                        if (state.isAdmin) AdminsScreen(state, viewModel)
                    }
                    composable("trust_branding") {
                        if (state.isAdmin) TrustBrandingScreen(state, viewModel)
                    }
                    composable("irrigation_rules") {
                        if (state.isAdmin) IrrigationRulesScreen(state, viewModel)
                    }
                    composable("announcements") {
                        if (!mc.announcementsEnabled) ModuleDisabledPlaceholder(strings.isUrdu)
                        else if (state.isAdmin) AnnouncementsScreen(state, viewModel)
                    }
                    composable("audit_logs") {
                        if (state.isAdmin) AuditLogScreen(state)
                    }
                    composable("module_control") {
                        if (state.isAdmin) ModuleControlScreen(state, viewModel)
                    }
                    composable("settings") {
                        SettingsScreen(
                            state = state,
                            languageCode = languageCode,
                            darkModeOverride = darkModeOverride,
                            viewModel = viewModel,
                            onSignedOut = onSignedOut,
                            onOpenAdmins = if (state.isAdmin) {
                                { navController.navigate("admins") { launchSingleTop = true } }
                            } else null,
                            onOpenBranding = if (state.isAdmin) {
                                { navController.navigate("trust_branding") { launchSingleTop = true } }
                            } else null,
                            onOpenIrrigationRules = if (state.isAdmin) {
                                { navController.navigate("irrigation_rules") { launchSingleTop = true } }
                            } else null,
                            onOpenAnnouncements = if (state.isAdmin) {
                                { navController.navigate("announcements") { launchSingleTop = true } }
                            } else null,
                            onOpenAuditLogs = if (state.isAdmin) {
                                { navController.navigate("audit_logs") { launchSingleTop = true } }
                            } else null,
                            onOpenModuleControl = if (state.isAdmin) {
                                { navController.navigate("module_control") { launchSingleTop = true } }
                            } else null
                        )
                    }
                    composable("home") {
                        FarmerHomeScreen(
                            state = state,
                            viewModel = viewModel,
                            onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } }
                        )
                    }
                    composable("contributions") {
                        if (!mc.ushrEnabled) ModuleDisabledPlaceholder(strings.isUrdu)
                        else FarmerContributionsScreen(state)
                    }
                }
            }
        }
    }
}

@Composable
private fun ModuleDisabledPlaceholder(isUrdu: Boolean) {
    Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        com.example.ui.components.EmptyStateCard(
            icon = Icons.Filled.ToggleOff,
            title = if (isUrdu) "یہ ماڈیول فی الحال بند ہے" else "Module Currently Disabled",
            message = if (isUrdu) {
                "سپر ایڈمنسٹریٹر نے اس ماڈیول کو سیٹنگز میں بند کیا ہوا ہے۔"
            } else {
                "The Super Administrator has temporarily turned off this module in Module Control."
            }
        )
    }
}
