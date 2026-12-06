package world.voidkin.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Dangerous
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import world.voidkin.app.R
import world.voidkin.app.data.local.WatchlistEntity
import world.voidkin.app.data.model.AuthorityStatus
import world.voidkin.app.data.model.RiskLevel
import world.voidkin.app.data.model.SolanaTokens
import world.voidkin.app.data.model.TokenRiskReport
import world.voidkin.app.data.model.UserProfile
import world.voidkin.app.ui.RiskAnalysisState
import world.voidkin.app.ui.SwapQuoteState
import world.voidkin.app.ui.VoidkinUiState
import world.voidkin.app.ui.components.CameraQrScanner
import world.voidkin.app.ui.components.RiskBadge
import world.voidkin.app.ui.components.TokenAvatar
import world.voidkin.app.ui.components.VoidkinCard
import world.voidkin.app.ui.components.VoidkinTopHeader
import world.voidkin.app.ui.theme.InkMuted
import world.voidkin.app.ui.theme.InkPrimary
import world.voidkin.app.ui.theme.InkSecondary
import world.voidkin.app.ui.theme.JetBrainsMono
import world.voidkin.app.ui.theme.NegativeRed
import world.voidkin.app.ui.theme.PositiveGreen
import world.voidkin.app.ui.theme.PureWhite
import world.voidkin.app.ui.theme.RiskHighBg
import world.voidkin.app.ui.theme.RiskHighFg
import world.voidkin.app.ui.theme.RiskLowBg
import world.voidkin.app.ui.theme.RiskLowFg
import world.voidkin.app.ui.theme.RiskMedBg
import world.voidkin.app.ui.theme.RiskMedFg
import world.voidkin.app.ui.theme.SoftBlueContainer
import world.voidkin.app.ui.theme.SoftBlueDeep
import world.voidkin.app.ui.theme.SoftBluePrimary
import world.voidkin.app.ui.theme.SoftBorder
import world.voidkin.app.ui.theme.SoftSurfaceVariant
import world.voidkin.app.util.Formatters

@Composable
fun ScanAndBuyScreen(
    uiState: VoidkinUiState,
    profile: UserProfile,
    watchlist: List<WatchlistEntity>,
    onProfileClick: () -> Unit,
    onWalletClick: () -> Unit,
    onInputChange: (String) -> Unit,
    onSubmitInput: (String) -> Unit,
    onQuickTokenClick: (String) -> Unit,
    onClearReport: () -> Unit,
    onToggleWatchlist: (TokenRiskReport) -> Unit,
    onRequestBuyQuote: (TokenRiskReport, String, Double?) -> Unit,
    onClearBuyQuote: () -> Unit,
    onExecuteBuySwap: (TokenRiskReport, String, Double, () -> Unit) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraExpanded by remember { mutableStateOf(true) }
    var buySheetReport by remember { mutableStateOf<TokenRiskReport?>(null) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) {
            onShowMessage("Camera permission denied. You can still paste any token address below.")
        }
    }

    val isWatchlistedMints = remember(watchlist) { watchlist.map { it.mintAddress }.toSet() }

    fun haptic() {
        if (profile.hapticFeedback) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                VoidkinTopHeader(
                    profile = profile,
                    onProfileClick = onProfileClick,
                    onWalletClick = onWalletClick
                )
            }

            // Title & Camera Toggle
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.scan_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = InkPrimary
                        )
                        Text(
                            text = stringResource(R.string.scan_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                    Surface(
                        onClick = { cameraExpanded = !cameraExpanded },
                        shape = RoundedCornerShape(999.dp),
                        color = SoftBlueContainer,
                        modifier = Modifier.testTag("toggle_camera_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                tint = SoftBlueDeep,
                                modifier = Modifier.size(16.dp)
                            )
                            Icon(
                                imageVector = if (cameraExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (cameraExpanded) "Hide camera" else "Show camera",
                                tint = SoftBlueDeep,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Camera QR Scanner Card
            item {
                AnimatedVisibility(
                    visible = cameraExpanded,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        if (hasCameraPermission) {
                            CameraQrScanner(
                                onQrDetected = { decoded ->
                                    haptic()
                                    cameraExpanded = false
                                    onSubmitInput(decoded)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                            )
                        } else {
                            VoidkinCard(
                                modifier = Modifier.fillMaxWidth(),
                                containerColor = PureWhite
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(CircleShape)
                                            .background(SoftBlueContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CameraAlt,
                                            contentDescription = null,
                                            tint = SoftBluePrimary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.scan_camera_permission_title),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = InkPrimary
                                        )
                                        Text(
                                            text = stringResource(R.string.scan_camera_permission_body),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkMuted
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Button(
                                            onClick = {
                                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = SoftBluePrimary),
                                            modifier = Modifier.testTag("enable_camera_button")
                                        ) {
                                            Text(
                                                text = stringResource(R.string.scan_enable_camera),
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Paste Token Address / URL Input
            item {
                VoidkinCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = uiState.scanInput,
                            onValueChange = onInputChange,
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.scan_paste_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkMuted
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = InkMuted
                                )
                            },
                            trailingIcon = {
                                Row {
                                    if (uiState.scanInput.isNotEmpty()) {
                                        IconButton(onClick = onClearReport) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Clear input",
                                                tint = InkMuted,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            val pasted = clipboard.getText()?.text?.trim().orEmpty()
                                            if (pasted.isNotEmpty()) {
                                                haptic()
                                                onSubmitInput(pasted)
                                            } else {
                                                onShowMessage("Clipboard is empty")
                                            }
                                        },
                                        modifier = Modifier.testTag("scan_paste_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentPaste,
                                            contentDescription = "Paste from clipboard",
                                            tint = SoftBluePrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    if (uiState.scanInput.isNotBlank()) {
                                        haptic()
                                        onSubmitInput(uiState.scanInput)
                                    }
                                }
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SoftBluePrimary,
                                unfocusedBorderColor = SoftBorder,
                                focusedContainerColor = PureWhite,
                                unfocusedContainerColor = SoftSurfaceVariant.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("scan_address_input")
                        )

                        Button(
                            onClick = {
                                haptic()
                                onSubmitInput(uiState.scanInput)
                            },
                            enabled = uiState.scanInput.isNotBlank() &&
                                uiState.riskAnalysisState !is RiskAnalysisState.Loading,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SoftBluePrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("scan_analyze_button")
                        ) {
                            Text(
                                text = stringResource(R.string.scan_analyze),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Quick Select Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.scan_quick_select),
                        style = MaterialTheme.typography.labelLarge,
                        color = InkSecondary,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(SolanaTokens.quickSelectTokens) { token ->
                            val selected = uiState.scanInput.equals(token.mintAddress, ignoreCase = true)
                            Surface(
                                onClick = {
                                    haptic()
                                    cameraExpanded = false
                                    onQuickTokenClick(token.mintAddress)
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) SoftBluePrimary else PureWhite,
                                border = BorderStroke(1.dp, if (selected) SoftBluePrimary else SoftBorder),
                                shadowElevation = 1.dp,
                                modifier = Modifier.testTag("quick_chip_${token.symbol}")
                            ) {
                                Text(
                                    text = token.symbol,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) PureWhite else InkPrimary,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Risk Analysis Output Area
            item {
                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                    when (val state = uiState.riskAnalysisState) {
                        is RiskAnalysisState.Idle -> {
                            VoidkinCard(elevation = 1.dp) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(22.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "CoinGecko + On-Chain Safety Check",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = "Tap any quick-select token above, scan a QR code, or paste a Pump.fun, DexScreener, Jupiter, or Solscan URL to inspect live liquidity, mint/freeze authorities, and top holder concentration.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkMuted
                                    )
                                }
                            }
                        }

                        is RiskAnalysisState.Loading -> {
                            VoidkinCard {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = SoftBluePrimary,
                                        strokeWidth = 3.dp,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Text(
                                        text = "Analyzing ${Formatters.shortenAddress(state.mintAddress, 6, 4)}…",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = "Querying CoinGecko liquidity pools & Solana Mainnet authorities",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkMuted
                                    )
                                }
                            }
                        }

                        is RiskAnalysisState.Error -> {
                            VoidkinCard(
                                containerColor = RiskHighBg,
                                borderColor = RiskHighFg.copy(alpha = 0.28f),
                                elevation = 0.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = "Error",
                                        tint = RiskHighFg
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Analysis failed",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = RiskHighFg
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = state.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkPrimary
                                        )
                                    }
                                }
                            }
                        }

                        is RiskAnalysisState.Success -> {
                            val report = state.report
                            val saved = report.mintAddress in isWatchlistedMints
                            TokenRiskReportCard(
                                report = report,
                                isWatchlisted = saved,
                                onCopyMint = {
                                    clipboard.setText(AnnotatedString(report.mintAddress))
                                    onShowMessage("Contract address copied")
                                },
                                onToggleWatchlist = {
                                    haptic()
                                    onToggleWatchlist(report)
                                },
                                onBuyClick = {
                                    haptic()
                                    buySheetReport = report
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    buySheetReport?.let { report ->
        BuyTokenBottomSheet(
            report = report,
            isWalletConnected = !profile.walletAddress.isNullOrBlank() && !profile.isWatchOnly,
            preferUsdc = profile.preferUsdcSettlement,
            quoteState = uiState.buyQuoteState,
            isExecutingSwap = uiState.isExecutingSwap,
            onRequestQuote = { payMint, amount -> onRequestBuyQuote(report, payMint, amount) },
            onDismiss = {
                onClearBuyQuote()
                buySheetReport = null
            },
            onConnectWallet = {
                onClearBuyQuote()
                buySheetReport = null
                onWalletClick()
            },
            onConfirmSwap = { payMint, amount ->
                onExecuteBuySwap(report, payMint, amount) {
                    onClearBuyQuote()
                    buySheetReport = null
                }
            }
        )
    }
}

@Composable
private fun TokenRiskReportCard(
    report: TokenRiskReport,
    isWatchlisted: Boolean,
    onCopyMint: () -> Unit,
    onToggleWatchlist: () -> Unit,
    onBuyClick: () -> Unit
) {
    val changeColor = when {
        (report.priceChange24hPct ?: 0.0) > 0.0 -> PositiveGreen
        (report.priceChange24hPct ?: 0.0) < 0.0 -> NegativeRed
        else -> InkMuted
    }
    val meterColor = when (report.riskLevel) {
        RiskLevel.LOW -> RiskLowFg
        RiskLevel.MEDIUM -> RiskMedFg
        RiskLevel.HIGH -> RiskHighFg
    }
    val riskBg = when (report.riskLevel) {
        RiskLevel.LOW -> RiskLowBg
        RiskLevel.MEDIUM -> RiskMedBg
        RiskLevel.HIGH -> RiskHighBg
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        VoidkinCard(modifier = Modifier.testTag("risk_report_card")) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TokenAvatar(symbol = report.symbol, logoUrl = report.logoUrl, size = 48.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = report.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = onCopyMint)
                                .padding(vertical = 2.dp)
                        ) {
                            Text(
                                text = "${report.symbol} • ${Formatters.shortenAddress(report.mintAddress, 5, 4)}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                color = InkMuted
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy mint address",
                                tint = InkMuted,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    RiskBadge(level = report.riskLevel)
                }

                // Price + 24h change
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Current Price",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted
                        )
                        Text(
                            text = Formatters.formatTokenPrice(report.priceUsd),
                            style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMono),
                            color = InkPrimary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = changeColor.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = if (report.priceChange24hPct != null) {
                                "${Formatters.formatPercentChange(report.priceChange24hPct)} (24h)"
                            } else "24h —",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                            color = changeColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                // Plain language risk box + meter
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = riskBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${report.riskLevel.label} Assessment",
                                style = MaterialTheme.typography.titleSmall,
                                color = meterColor
                            )
                            Text(
                                text = "Score ${report.riskScore}/100",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                                color = meterColor
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (report.riskScore / 100f).coerceIn(0.06f, 1f) },
                            color = meterColor,
                            trackColor = PureWhite.copy(alpha = 0.7f),
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                        Text(
                            text = report.riskExplanation,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkPrimary
                        )
                    }
                }

                // Market & Pool Metrics Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricTile(
                        label = "Liquidity",
                        value = Formatters.formatCompactUsd(report.liquidityUsd),
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "24h Volume",
                        value = Formatters.formatCompactUsd(report.volume24hUsd),
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "FDV",
                        value = Formatters.formatCompactUsd(report.fdvUsd ?: report.marketCapUsd),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (!report.poolName.isNullOrBlank() || !report.dexName.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SoftSurfaceVariant)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Top Pool",
                            style = MaterialTheme.typography.labelMedium,
                            color = InkMuted
                        )
                        Text(
                            text = listOfNotNull(report.dexName, report.poolName).joinToString(" • "),
                            style = MaterialTheme.typography.labelMedium,
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Mint & Freeze Authorities
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AuthorityTile(
                        title = "Mint Authority",
                        status = report.mintAuthorityStatus,
                        modifier = Modifier.weight(1f)
                    )
                    AuthorityTile(
                        title = "Freeze Authority",
                        status = report.freezeAuthorityStatus,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Top Holder Concentration
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Top Holder Concentration",
                            style = MaterialTheme.typography.labelMedium,
                            color = InkSecondary
                        )
                        Text(
                            text = if (report.topHolderPct != null) {
                                "Top 1: ${Formatters.formatPercent(report.topHolderPct)} • Top 10: ${Formatters.formatPercent(report.top10HoldersPct)}"
                            } else "Unavailable",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                            color = InkPrimary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { ((report.top10HoldersPct ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f) },
                        color = SoftBluePrimary,
                        trackColor = SoftSurfaceVariant,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                }

                // Action Buttons: One-Tap Buy & Watchlist
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onToggleWatchlist,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, if (isWatchlisted) SoftBluePrimary else SoftBorder),
                        modifier = Modifier
                            .weight(0.44f)
                            .height(52.dp)
                            .testTag("toggle_watchlist_button")
                    ) {
                        Icon(
                            imageVector = if (isWatchlisted) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = null,
                            tint = SoftBluePrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isWatchlisted) "Saved" else "Watchlist",
                            style = MaterialTheme.typography.labelLarge,
                            color = SoftBluePrimary,
                            maxLines = 1
                        )
                    }
                    Button(
                        onClick = onBuyClick,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SoftBluePrimary),
                        modifier = Modifier
                            .weight(0.56f)
                            .height(52.dp)
                            .testTag("one_tap_buy_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ShoppingBag,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Buy ${report.symbol}",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Text(
                    text = report.dataSourceNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted
                )
            }
        }

        // Factor Breakdown Card
        if (report.factors.isNotEmpty()) {
            VoidkinCard(elevation = 1.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Safety Breakdown",
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPrimary
                    )
                    report.factors.forEachIndexed { idx, factor ->
                        val (icon, tint) = when (factor.severity) {
                            RiskLevel.LOW -> Icons.Rounded.CheckCircle to RiskLowFg
                            RiskLevel.MEDIUM -> Icons.Rounded.WarningAmber to RiskMedFg
                            RiskLevel.HIGH -> Icons.Rounded.Dangerous to RiskHighFg
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = factor.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = InkPrimary
                                )
                                Text(
                                    text = factor.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted
                                )
                            }
                        }
                        if (idx < report.factors.lastIndex) {
                            HorizontalDivider(color = SoftBorder)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = SoftSurfaceVariant.copy(alpha = 0.6f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = InkMuted
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                color = InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AuthorityTile(
    title: String,
    status: AuthorityStatus,
    modifier: Modifier = Modifier
) {
    val (fg, bg) = when (status) {
        AuthorityStatus.REVOKED -> RiskLowFg to RiskLowBg
        AuthorityStatus.ACTIVE -> RiskHighFg to RiskHighBg
        AuthorityStatus.UNKNOWN -> RiskMedFg to RiskMedBg
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.22f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = InkSecondary
            )
            Text(
                text = status.label,
                style = MaterialTheme.typography.titleSmall,
                color = fg,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BuyTokenBottomSheet(
    report: TokenRiskReport,
    isWalletConnected: Boolean,
    preferUsdc: Boolean,
    quoteState: SwapQuoteState,
    isExecutingSwap: Boolean,
    onRequestQuote: (String, Double?) -> Unit,
    onDismiss: () -> Unit,
    onConnectWallet: () -> Unit,
    onConfirmSwap: (String, Double) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var payWithUsdc by remember {
        mutableStateOf(
            if (report.mintAddress == SolanaTokens.USDC_MINT) false else preferUsdc
        )
    }
    var amountText by remember { mutableStateOf(if (payWithUsdc) "25" else "0.25") }
    val presets = if (payWithUsdc) listOf("10", "25", "50", "100") else listOf("0.1", "0.25", "0.5", "1")
    val inputMint = if (payWithUsdc) SolanaTokens.USDC_MINT else SolanaTokens.SOL_MINT
    val parsedAmount = amountText.toDoubleOrNull()

    LaunchedEffect(inputMint, amountText) {
        onRequestQuote(inputMint, parsedAmount)
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isExecutingSwap) onDismiss() },
        sheetState = sheetState,
        containerColor = PureWhite,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TokenAvatar(symbol = report.symbol, logoUrl = report.logoUrl, size = 44.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Buy ${report.symbol}",
                        style = MaterialTheme.typography.titleLarge,
                        color = InkPrimary
                    )
                    Text(
                        text = "Jupiter Swap v1 • Spot ${Formatters.formatTokenPrice(report.priceUsd)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
                RiskBadge(level = report.riskLevel, compact = true)
            }

            if (report.riskLevel == RiskLevel.HIGH) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = RiskHighBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "High risk warning: verify mint/freeze authorities and pool liquidity before signing this swap.",
                        style = MaterialTheme.typography.bodySmall,
                        color = RiskHighFg,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(true to "Pay with USDC", false to "Pay with SOL").forEach { (isUsdc, label) ->
                    Surface(
                        onClick = {
                            payWithUsdc = isUsdc
                            amountText = if (isUsdc) "25" else "0.25"
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = if (payWithUsdc == isUsdc) SoftBlueContainer else SoftSurfaceVariant,
                        border = if (payWithUsdc == isUsdc) BorderStroke(1.dp, SoftBluePrimary) else null,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (payWithUsdc == isUsdc) SoftBlueDeep else InkSecondary
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { next ->
                    if (next.isEmpty() || next.matches(Regex("^\\d*\\.?\\d{0,6}$"))) {
                        amountText = next
                    }
                },
                label = { Text(if (payWithUsdc) "Amount (USDC)" else "Amount (SOL)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presets.forEach { preset ->
                    Surface(
                        onClick = { amountText = preset },
                        shape = RoundedCornerShape(12.dp),
                        color = if (amountText == preset) SoftBluePrimary else SoftSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (payWithUsdc) "$$preset" else "$preset SOL",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (amountText == preset) PureWhite else InkPrimary
                            )
                        }
                    }
                }
            }

            // Live Jupiter Swap v1 Quote Banner
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SoftSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    when (quoteState) {
                        is SwapQuoteState.Loading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = SoftBluePrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Fetching live Jupiter v1 route…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted
                                )
                            }
                        }

                        is SwapQuoteState.Ready -> {
                            val q = quoteState.quote
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("You receive", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                Text(
                                    text = Formatters.formatTokenAmount(q.outAmountUi, report.symbol),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                                    color = InkPrimary
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Route: ${q.routeLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SoftBlueDeep
                                )
                                Text(
                                    text = "Impact ${Formatters.formatPercent(q.priceImpactPct)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                    color = InkMuted
                                )
                            }
                        }

                        is SwapQuoteState.Error -> {
                            if (payWithUsdc && parsedAmount != null && parsedAmount > 0 && report.priceUsd != null && report.priceUsd > 0) {
                                Text(
                                    text = "Est. receive ≈ ${Formatters.formatTokenAmount(parsedAmount / report.priceUsd, report.symbol)}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                    color = InkPrimary
                                )
                            }
                            Text(
                                text = quoteState.message,
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted
                            )
                        }

                        SwapQuoteState.Idle -> {
                            Text(
                                text = if (inputMint == report.mintAddress) "Choose a different input token to swap." else "Enter an amount to get a live Jupiter v1 quote.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val amt = parsedAmount ?: return@Button
                    onConfirmSwap(inputMint, amt)
                },
                enabled = !isExecutingSwap && (parsedAmount ?: 0.0) > 0.0 && inputMint != report.mintAddress,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SoftBluePrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_buy_swap_button")
            ) {
                if (isExecutingSwap) {
                    CircularProgressIndicator(
                        color = PureWhite,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Awaiting wallet signature…", style = MaterialTheme.typography.labelLarge)
                } else {
                    Text(
                        text = if (isWalletConnected) "Sign Swap in Wallet" else "Connect & Sign Swap",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            if (!isWalletConnected) {
                OutlinedButton(
                    onClick = onConnectWallet,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Manage Wallet Connection", color = SoftBluePrimary)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
