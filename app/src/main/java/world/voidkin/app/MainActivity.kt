package world.voidkin.app

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import world.voidkin.app.ui.VoidkinTab
import world.voidkin.app.ui.VoidkinViewModel
import world.voidkin.app.ui.components.WalletConnectSheet
import world.voidkin.app.ui.screens.HomeScreen
import world.voidkin.app.ui.screens.PayScreen
import world.voidkin.app.ui.screens.ProfileScreen
import world.voidkin.app.ui.screens.ScanAndBuyScreen
import world.voidkin.app.ui.theme.CanvasIceWhite
import world.voidkin.app.ui.theme.InkMuted
import world.voidkin.app.ui.theme.InkPrimary
import world.voidkin.app.ui.theme.PureWhite
import world.voidkin.app.ui.theme.SoftBlueContainer
import world.voidkin.app.ui.theme.SoftBluePrimary
import world.voidkin.app.ui.theme.SoftBorder
import world.voidkin.app.ui.theme.VoidkinTheme
import world.voidkin.app.util.NfcPaymentController
import com.solana.mobilewalletadapter.clientlib.ActivityResultSender

class MainActivity : ComponentActivity() {

    private lateinit var activityResultSender: ActivityResultSender

    private val viewModel: VoidkinViewModel by viewModels {
        val app = application as VoidkinApplication
        VoidkinViewModel.Factory(
            repository = app.repository,
            profilePrefs = app.profilePreferences,
            walletManager = app.walletManager
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        activityResultSender = ActivityResultSender(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )

        handleIncomingSolanaIntent(intent)

        setContent {
            VoidkinTheme {
                VoidkinAppRoot(
                    activity = this,
                    activityResultSender = activityResultSender,
                    viewModel = viewModel
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingSolanaIntent(intent)
    }

    private fun handleIncomingSolanaIntent(intent: Intent?) {
        val uri = NfcPaymentController.extractUriFromIntent(intent) ?: return
        viewModel.handleScannedOrPastedInput(uri, autoSwitchTab = true)
    }
}

@Composable
private fun VoidkinAppRoot(
    activity: ComponentActivity,
    activityResultSender: ActivityResultSender,
    viewModel: VoidkinViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val recentScans by viewModel.recentScans.collectAsStateWithLifecycle()
    val watchlist by viewModel.watchlist.collectAsStateWithLifecycle()
    val payments by viewModel.payments.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Bind live NFC reader/writer mode when on the Pay tab with an active armed request
    val armedUri = uiState.activeRequest?.takeIf { it.nfcArmed }?.solanaPayUri
    DisposableEffect(uiState.selectedTab, armedUri) {
        if (uiState.selectedTab == VoidkinTab.PAY) {
            NfcPaymentController.enableReaderModeForWriteOrRead(
                activity = activity,
                uriToWrite = armedUri,
                onUriRead = { uri -> viewModel.handleScannedOrPastedInput(uri) },
                onTagWritten = { result ->
                    viewModel.onNfcTagWritten(
                        success = result.isSuccess,
                        error = result.exceptionOrNull()?.localizedMessage
                    )
                }
            )
        }
        onDispose {
            NfcPaymentController.disableReaderMode(activity)
        }
    }

    // Return to Home tab on system back press from secondary tabs
    BackHandler(enabled = uiState.selectedTab != VoidkinTab.HOME) {
        if (uiState.selectedTab == VoidkinTab.PAY && uiState.activeRequest != null) {
            viewModel.dismissActiveRequest()
        } else {
            viewModel.selectTab(VoidkinTab.HOME)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = CanvasIceWhite,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(16.dp),
                        containerColor = InkPrimary,
                        contentColor = PureWhite
                    )
                }
            },
            bottomBar = {
                if (!useNavRail) {
                    VoidkinBottomNavBar(
                        selectedTab = uiState.selectedTab,
                        onSelectTab = viewModel::selectTab
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    VoidkinNavRail(
                        selectedTab = uiState.selectedTab,
                        onSelectTab = viewModel::selectTab
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    when (uiState.selectedTab) {
                        VoidkinTab.HOME -> HomeScreen(
                            uiState = uiState,
                            profile = profile,
                            recentScans = recentScans,
                            watchlist = watchlist,
                            onProfileClick = { viewModel.selectTab(VoidkinTab.PROFILE) },
                            onWalletClick = viewModel::openWalletSheet,
                            onRefreshBalance = { viewModel.refreshWalletBalance() },
                            onScanBuyClick = { viewModel.selectTab(VoidkinTab.SCAN_BUY) },
                            onPayClick = viewModel::navigateToPay,
                            onTokenClick = viewModel::analyzeTokenMint
                        )

                        VoidkinTab.SCAN_BUY -> ScanAndBuyScreen(
                            uiState = uiState,
                            profile = profile,
                            watchlist = watchlist,
                            onProfileClick = { viewModel.selectTab(VoidkinTab.PROFILE) },
                            onWalletClick = viewModel::openWalletSheet,
                            onInputChange = viewModel::updateScanInput,
                            onSubmitInput = { viewModel.handleScannedOrPastedInput(it, autoSwitchTab = false) },
                            onQuickTokenClick = viewModel::analyzeTokenMint,
                            onClearReport = viewModel::clearRiskReport,
                            onToggleWatchlist = viewModel::toggleWatchlist,
                            onRequestBuyQuote = viewModel::requestBuyQuote,
                            onClearBuyQuote = viewModel::clearBuyQuote,
                            onExecuteBuySwap = { report, payMint, amount, onDone ->
                                viewModel.executeBuySwap(activityResultSender, report, payMint, amount, onDone)
                            },
                            onShowMessage = viewModel::emitMessage
                        )

                        VoidkinTab.PAY -> PayScreen(
                            uiState = uiState,
                            profile = profile,
                            payments = payments,
                            onProfileClick = { viewModel.selectTab(VoidkinTab.PROFILE) },
                            onWalletClick = viewModel::openWalletSheet,
                            onSelectSubTab = viewModel::selectPaySubTab,
                            onRefreshRates = viewModel::refreshFiatRates,
                            onComputeUsdc = viewModel::computeUsdcSettlement,
                            onGenerateRequest = viewModel::generatePaymentRequest,
                            onToggleNfcArmed = viewModel::toggleNfcArmed,
                            onDismissRequest = viewModel::dismissActiveRequest,
                            onReopenHistoryRequest = viewModel::reopenHistoryRequest,
                            onMarkConfirmed = viewModel::markPaymentConfirmed,
                            onLoadPayTokenPrice = viewModel::loadPayTokenPrice,
                            onRequestPayQuote = viewModel::requestPaySettlementQuote,
                            onSendPayment = { recipient, amount, mint, decimals, sym, usdcEq, memo, label ->
                                viewModel.sendPayment(
                                    sender = activityResultSender,
                                    recipientAddress = recipient,
                                    tokenAmount = amount,
                                    tokenMint = mint,
                                    tokenDecimals = decimals,
                                    tokenSymbol = sym,
                                    usdcEquivalent = usdcEq,
                                    memo = memo,
                                    label = label
                                )
                            },
                            onOpenQrScanner = { viewModel.selectTab(VoidkinTab.SCAN_BUY) },
                            onClearIncomingRequest = viewModel::clearIncomingPayRequest,
                            onShowMessage = viewModel::emitMessage
                        )

                        VoidkinTab.PROFILE -> ProfileScreen(
                            profile = profile,
                            recentScanCount = recentScans.size,
                            watchlistCount = watchlist.size,
                            isSeekerDevice = uiState.isSeekerDevice,
                            onManageWallet = viewModel::openWalletSheet,
                            onUpdateProfile = viewModel::updateProfile,
                            onTogglePreferUsdc = viewModel::setPreferUsdcSettlement,
                            onTogglePriceAlerts = viewModel::setPriceLiquidityAlerts,
                            onToggleHaptics = viewModel::setHapticFeedback,
                            onSelectDefaultCurrency = viewModel::setDefaultCurrency,
                            onClearRecentScans = viewModel::clearRecentScans
                        )
                    }
                }
            }
        }
    }

    if (uiState.showWalletSheet) {
        WalletConnectSheet(
            profile = profile,
            isConnecting = uiState.isConnectingWallet,
            isSeekerDevice = uiState.isSeekerDevice,
            installedWallets = uiState.installedWallets,
            onDismiss = viewModel::dismissWalletSheet,
            onConnectMwa = { viewModel.connectMwaWallet(activityResultSender) },
            onConnectAddress = viewModel::connectAddress,
            onDisconnect = { viewModel.disconnectWallet(activityResultSender) },
            onCopied = viewModel::emitMessage
        )
    }
}

@Composable
private fun VoidkinBottomNavBar(
    selectedTab: VoidkinTab,
    onSelectTab: (VoidkinTab) -> Unit
) {
    androidx.compose.foundation.layout.Column {
        HorizontalDivider(color = SoftBorder, thickness = 1.dp)
        NavigationBar(
            containerColor = PureWhite,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets.navigationBars
        ) {
            VoidkinTab.entries.forEach { tab ->
                val selected = tab == selectedTab
                val (selectedIcon, unselectedIcon) = tabIcons(tab)
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    icon = {
                        Icon(
                            imageVector = if (selected) selectedIcon else unselectedIcon,
                            contentDescription = tab.label
                        )
                    },
                    label = {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = SoftBluePrimary,
                        selectedTextColor = SoftBluePrimary,
                        indicatorColor = SoftBlueContainer,
                        unselectedIconColor = InkMuted,
                        unselectedTextColor = InkMuted
                    ),
                    modifier = Modifier.testTag("nav_${tab.route}")
                )
            }
        }
    }
}

@Composable
private fun VoidkinNavRail(
    selectedTab: VoidkinTab,
    onSelectTab: (VoidkinTab) -> Unit
) {
    NavigationRail(
        containerColor = PureWhite,
        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        VoidkinTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            val (selectedIcon, unselectedIcon) = tabIcons(tab)
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = if (selected) selectedIcon else unselectedIcon,
                        contentDescription = tab.label
                    )
                },
                label = {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = SoftBluePrimary,
                    selectedTextColor = SoftBluePrimary,
                    indicatorColor = SoftBlueContainer,
                    unselectedIconColor = InkMuted,
                    unselectedTextColor = InkMuted
                ),
                modifier = Modifier.testTag("nav_rail_${tab.route}")
            )
        }
    }
}

private fun tabIcons(tab: VoidkinTab) = when (tab) {
    VoidkinTab.HOME -> Icons.Rounded.Home to Icons.Outlined.Home
    VoidkinTab.SCAN_BUY -> Icons.Rounded.QrCodeScanner to Icons.Outlined.QrCodeScanner
    VoidkinTab.PAY -> Icons.Rounded.Payments to Icons.Outlined.Payments
    VoidkinTab.PROFILE -> Icons.Rounded.Person to Icons.Outlined.Person
}
