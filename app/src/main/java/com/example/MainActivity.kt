package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Toll
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Toll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.BattlezoneRepository
import com.example.data.backup.PhoneBackupStorage
import com.example.data.model.CafeSettings
import com.example.ui.BattlezoneViewModel
import com.example.ui.UiState
import com.example.ui.components.GoogleMapsReviewDialog
import com.example.ui.components.UpiCheckoutSheet
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.ArcadeBoardScreen
import com.example.ui.screens.ArenaHomeScreen
import com.example.ui.screens.CafeMenuPlaceholderScreen
import com.example.ui.theme.BattlezoneTheme
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta

private enum class CustomerNavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    ARENA("Arena", Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports),
    ARCADE("Arcade & Board", Icons.Filled.Toll, Icons.Outlined.Toll),
    CAFE("Cafe Menu", Icons.Filled.LocalCafe, Icons.Outlined.LocalCafe)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BattlezoneTheme {
                BattlezoneMainShell()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BattlezoneMainShell() {
    val viewModel: BattlezoneViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                BattlezoneViewModel(
                    repository = BattlezoneRepository(app.applicationContext),
                    phoneBackupStorage = PhoneBackupStorage(app.applicationContext)
                )
            }
        }
    )

    val stationsState by viewModel.stationsState.collectAsStateWithLifecycle()
    val settingsState by viewModel.settingsState.collectAsStateWithLifecycle()
    val bookingsState by viewModel.bookingsState.collectAsStateWithLifecycle()
    val activityLogsState by viewModel.activityLogsState.collectAsStateWithLifecycle()
    val nowEpochMs by viewModel.currentTimeMs.collectAsStateWithLifecycle()
    val isAdminMode by viewModel.isAdminMode.collectAsStateWithLifecycle()
    val selectedAdminTab by viewModel.selectedAdminTab.collectAsStateWithLifecycle()
    val localBackupMeta by viewModel.localBackupMeta.collectAsStateWithLifecycle()
    val checkoutDraft by viewModel.checkoutDraft.collectAsStateWithLifecycle()
    val reviewPromptBooking by viewModel.reviewPromptBooking.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val settings = (settingsState as? UiState.Success)?.data ?: CafeSettings()
    var selectedCustomerTab by remember { mutableStateOf(CustomerNavTab.ARENA) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    if (isAdminMode) {
        BackHandler {
            viewModel.setAdminMode(false)
        }
    } else if (selectedCustomerTab != CustomerNavTab.ARENA) {
        BackHandler {
            selectedCustomerTab = CustomerNavTab.ARENA
        }
    }

    if (checkoutDraft != null) {
        UpiCheckoutSheet(
            draft = checkoutDraft!!,
            settings = settings,
            isBusy = isBusy,
            onDismiss = { viewModel.dismissCheckout() },
            onConfirmPayment = { method, utr, name, phone ->
                viewModel.submitCheckout(method, utr, name, phone)
            }
        )
    }

    if (reviewPromptBooking != null) {
        GoogleMapsReviewDialog(
            booking = reviewPromptBooking!!,
            reviewUrl = settings.googleMapsReviewUrl,
            onDismiss = { viewModel.dismissReviewPrompt(reviewPromptBooking!!) }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    title = {
                        Column {
                            Text(
                                text = if (isAdminMode) "OWNER DASHBOARD" else "BATTLEZONE9T",
                                style = MaterialTheme.typography.titleLarge,
                                color = if (isAdminMode) NeonMagenta else NeonCyan
                            )
                            Text(
                                text = if (isAdminMode) "Cafe Management & Backups" else "PS5 • RTX PC • G29 • VR • Arcade",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.openBackupPanel() },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("quick_backup_button")
                        ) {
                            Icon(
                                Icons.Default.Backup,
                                contentDescription = "Cloud & Phone Backup",
                                tint = NeonCyan
                            )
                        }
                        Surface(
                            onClick = { viewModel.setAdminMode(!isAdminMode) },
                            color = if (isAdminMode) NeonCyan.copy(alpha = 0.16f) else NeonMagenta.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isAdminMode) NeonCyan.copy(alpha = 0.6f) else NeonMagenta.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier
                                .padding(end = 10.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("toggle_admin_mode_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = if (isAdminMode) NeonCyan else NeonMagenta,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isAdminMode) "Player View" else "Admin",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isAdminMode) NeonCyan else NeonMagenta
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (!isAdminMode && !useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.navigationBarsPadding()
                    ) {
                        CustomerNavTab.entries.forEach { tab ->
                            val selected = selectedCustomerTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedCustomerTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = NeonCyan,
                                    selectedTextColor = NeonCyan,
                                    indicatorColor = NeonCyan.copy(alpha = 0.16f)
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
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
                if (!isAdminMode && useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        CustomerNavTab.entries.forEach { tab ->
                            val selected = selectedCustomerTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedCustomerTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = NeonCyan,
                                    selectedTextColor = NeonCyan,
                                    indicatorColor = NeonCyan.copy(alpha = 0.16f)
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    if (isAdminMode) {
                        AdminDashboardScreen(
                            stationsState = stationsState,
                            bookingsState = bookingsState,
                            activityLogsState = activityLogsState,
                            settings = settings,
                            nowEpochMs = nowEpochMs,
                            isBusy = isBusy,
                            selectedTab = selectedAdminTab,
                            onSelectTab = { tab -> viewModel.setSelectedAdminTab(tab) },
                            localBackupMeta = localBackupMeta,
                            onApproveBooking = { id, status -> viewModel.adminApproveBookingPayment(id, status) },
                            onApproveActivity = { id, status -> viewModel.adminApproveActivityPayment(id, status) },
                            onSetStationStatus = { st, status, mins -> viewModel.adminSetStationStatus(st, status, mins) },
                            onQuickLogActivity = { name, type, count -> viewModel.adminQuickLogActivity(name, type, count, settings) },
                            onSettlePlayerTab = { name -> viewModel.adminSettlePlayerTab(name) },
                            onSaveSettings = { updated -> viewModel.adminSaveSettings(updated) },
                            onSavePhoneSnapshot = { viewModel.savePhoneSnapshot() },
                            onRestorePhoneSnapshot = { viewModel.restorePhoneSnapshot() },
                            onExportPhoneUri = { uri -> viewModel.exportBackupToPhoneUri(uri) },
                            onImportPhoneUri = { uri -> viewModel.importBackupFromPhoneUri(uri) },
                            onPrepareCloudShare = { callback -> viewModel.prepareCloudShareBackup(callback) },
                            onBackupFeedback = { msg -> viewModel.showMessage(msg) }
                        )
                    } else {
                        when (selectedCustomerTab) {
                            CustomerNavTab.ARENA -> ArenaHomeScreen(
                                stationsState = stationsState,
                                bookingsState = bookingsState,
                                settings = settings,
                                nowEpochMs = nowEpochMs,
                                onBookSlot = { st, slot, mins -> viewModel.openStationCheckout(st, slot, mins) },
                                onCompleteBooking = { booking -> viewModel.completeBooking(booking) }
                            )
                            CustomerNavTab.ARCADE -> ArcadeBoardScreen(
                                settings = settings,
                                activityLogsState = activityLogsState,
                                onBuyTekkenCoins = { packs, playerName -> viewModel.openArcadeCheckout(packs, settings, playerName) },
                                onBookBoardGame = { type, matches, playerName -> viewModel.openBoardGameCheckout(type, matches, settings, playerName) },
                                onAddToPlayerTab = { playerName, type, count -> viewModel.logPlayerActivityToTab(playerName, type, count, settings) },
                                onSettlePlayerTab = { playerName, pendingAmt -> viewModel.openSettlePlayerTabCheckout(playerName, pendingAmt) }
                            )
                            CustomerNavTab.CAFE -> CafeMenuPlaceholderScreen()
                        }
                    }
                }
            }
        }
    }
}
