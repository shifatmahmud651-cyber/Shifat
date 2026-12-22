package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.CustomerEntity
import com.example.notifications.BillReminderScheduler
import com.example.ui.components.DeveloperFooterBanner
import com.example.ui.screens.AccountsScreen
import com.example.ui.screens.AddEditCustomerScreen
import com.example.ui.screens.CustomerHistoryScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LockScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TodayDueScreen
import com.example.ui.viewmodel.BillCollectViewModel

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("হোম", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    CUSTOMERS("গ্রাহক", Icons.Rounded.Group, Icons.Outlined.Group, "nav_customers"),
    ACCOUNTS("হিসাব", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_accounts"),
    REPORTS("রিপোর্ট", Icons.Rounded.BarChart, Icons.Outlined.BarChart, "nav_reports"),
    SETTINGS("সেটিংস", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
}

private sealed class OverlayScreen {
    data object None : OverlayScreen()
    data class AddEditCustomer(val customer: CustomerEntity?) : OverlayScreen()
    data class CustomerHistory(val customer: CustomerEntity) : OverlayScreen()
    data object TodayDue : OverlayScreen()
}

@Composable
fun BillCollectRoot(viewModel: BillCollectViewModel) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val customerFilter by viewModel.customerFilter.collectAsStateWithLifecycle()
    val isLocked by viewModel.isLocked.collectAsStateWithLifecycle()
    val lockInitialized by viewModel.lockInitialized.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var accountsTabIndex by remember { mutableIntStateOf(0) }
    var overlay by remember { mutableStateOf<OverlayScreen>(OverlayScreen.None) }

    val snackbarHostState = remember { SnackbarHostState() }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.emitMessage("নোটিফিকেশন অনুমতি সক্রিয় হয়েছে।")
        } else {
            viewModel.emitMessage("রিমাইন্ডার পেতে সেটিংস থেকে Notification অনুমতি দিন।")
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !BillReminderScheduler.hasNotificationPermission(context)
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (!lockInitialized) {
        Box(modifier = Modifier.fillMaxSize())
        return
    }

    if (isLocked) {
        LockScreen(
            isPasswordMode = uiState.preferences.isPasswordMode,
            onVerifySecret = { secret -> viewModel.verifyAndUnlock(secret) }
        )
        return
    }

    when (val activeOverlay = overlay) {
        is OverlayScreen.AddEditCustomer -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                AddEditCustomerScreen(
                    existingCustomer = activeOverlay.customer,
                    allCustomers = uiState.customers,
                    onSaveNew = { codeSuffix, name, address, bill, prevPaid, due, collectNow, onDone ->
                        viewModel.addCustomer(codeSuffix, name, address, bill, prevPaid, due, collectNow, onDone)
                    },
                    onSaveEdit = { id, name, address, bill, prevPaid, due, onDone ->
                        viewModel.updateCustomer(id, name, address, bill, prevPaid, due, onDone)
                    },
                    onBack = { overlay = OverlayScreen.None }
                )
            }
            return
        }

        is OverlayScreen.CustomerHistory -> {
            val latestCustomer = uiState.customers.find { it.id == activeOverlay.customer.id } ?: activeOverlay.customer
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                CustomerHistoryScreen(
                    customer = latestCustomer,
                    historyFlow = viewModel.observeCustomerHistory(latestCustomer.id, latestCustomer.customerCode),
                    onBack = { overlay = OverlayScreen.None }
                )
            }
            return
        }

        is OverlayScreen.TodayDue -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                TodayDueScreen(
                    uiState = uiState,
                    onCollectBill = { customer -> viewModel.collectBill(customer) },
                    onViewHistory = { customer -> overlay = OverlayScreen.CustomerHistory(customer) },
                    onBack = { overlay = OverlayScreen.None }
                )
            }
            return
        }

        OverlayScreen.None -> Unit
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp

        if (isExpanded) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight(),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    MainTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = { DeveloperFooterBanner() },
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0)
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        MainTabContent(
                            currentTab = currentTab,
                            uiState = uiState,
                            searchQuery = searchQuery,
                            customerFilter = customerFilter,
                            accountsTabIndex = accountsTabIndex,
                            onAccountsTabChange = { accountsTabIndex = it },
                            viewModel = viewModel,
                            onSelectTab = { currentTab = it },
                            onOpenOverlay = { overlay = it },
                            onRequestNotifPerm = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            context = context
                        )
                    }
                }
            }
        } else {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
                        DeveloperFooterBanner()
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            windowInsets = WindowInsets(0, 0, 0, 0)
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    MainTabContent(
                        currentTab = currentTab,
                        uiState = uiState,
                        searchQuery = searchQuery,
                        customerFilter = customerFilter,
                        accountsTabIndex = accountsTabIndex,
                        onAccountsTabChange = { accountsTabIndex = it },
                        viewModel = viewModel,
                        onSelectTab = { currentTab = it },
                        onOpenOverlay = { overlay = it },
                        onRequestNotifPerm = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        context = context
                    )
                }
            }
        }
    }
}

@Composable
private fun MainTabContent(
    currentTab: MainTab,
    uiState: com.example.ui.viewmodel.BillCollectUiState,
    searchQuery: String,
    customerFilter: com.example.ui.viewmodel.CustomerFilter,
    accountsTabIndex: Int,
    onAccountsTabChange: (Int) -> Unit,
    viewModel: BillCollectViewModel,
    onSelectTab: (MainTab) -> Unit,
    onOpenOverlay: (OverlayScreen) -> Unit,
    onRequestNotifPerm: () -> Unit,
    context: android.content.Context
) {
    when (currentTab) {
        MainTab.HOME -> HomeScreen(
            uiState = uiState,
            searchQuery = searchQuery,
            onSearchQueryChange = viewModel::updateSearchQuery,
            onAddNewBill = { onOpenOverlay(OverlayScreen.AddEditCustomer(null)) },
            onOpenTodayDue = { onOpenOverlay(OverlayScreen.TodayDue) },
            onOpenCustomers = { onSelectTab(MainTab.CUSTOMERS) },
            onOpenAccountsTab = { idx ->
                onAccountsTabChange(idx)
                onSelectTab(MainTab.ACCOUNTS)
            },
            onOpenReports = { onSelectTab(MainTab.REPORTS) },
            onOpenSettings = { onSelectTab(MainTab.SETTINGS) },
            onLockClick = viewModel::lockNow,
            onCollectBill = { customer -> viewModel.collectBill(customer) },
            onViewHistory = { customer -> onOpenOverlay(OverlayScreen.CustomerHistory(customer)) },
            onEditCustomer = { customer -> onOpenOverlay(OverlayScreen.AddEditCustomer(customer)) }
        )

        MainTab.CUSTOMERS -> CustomersScreen(
            uiState = uiState,
            searchQuery = searchQuery,
            activeFilter = customerFilter,
            onSearchQueryChange = viewModel::updateSearchQuery,
            onFilterChange = viewModel::updateCustomerFilter,
            onAddCustomer = { onOpenOverlay(OverlayScreen.AddEditCustomer(null)) },
            onEditCustomer = { customer -> onOpenOverlay(OverlayScreen.AddEditCustomer(customer)) },
            onDeleteCustomer = viewModel::deleteCustomer,
            onViewHistory = { customer -> onOpenOverlay(OverlayScreen.CustomerHistory(customer)) },
            onCollectBill = { customer -> viewModel.collectBill(customer) }
        )

        MainTab.ACCOUNTS -> AccountsScreen(
            uiState = uiState,
            selectedTab = accountsTabIndex,
            onSelectTab = onAccountsTabChange,
            onUpdateDeposit = viewModel::updateOfficeDeposit,
            onSaveExpense = viewModel::saveExpense,
            onDeleteExpense = viewModel::deleteExpense
        )

        MainTab.REPORTS -> ReportsScreen(uiState = uiState)

        MainTab.SETTINGS -> SettingsScreen(
            uiState = uiState,
            onSetPin = { secret, isPassword -> viewModel.setPin(secret, isPassword) },
            onToggleAppLock = viewModel::setAppLockEnabled,
            onSetAutoLockMinutes = viewModel::setAutoLockMinutes,
            onSetOperatorName = viewModel::setOperatorName,
            onUpdateNotifications = viewModel::updateNotificationSettings,
            onExportBackup = { uri -> viewModel.exportBackup(context, uri) },
            onRestoreBackup = { uri -> viewModel.restoreBackup(context, uri) },
            onRequestNotificationPermission = onRequestNotifPerm,
            onMessage = viewModel::emitMessage
        )
    }
}
