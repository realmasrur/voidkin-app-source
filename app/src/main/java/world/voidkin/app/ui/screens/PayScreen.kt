package world.voidkin.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import world.voidkin.app.R
import world.voidkin.app.data.local.PaymentRecordEntity
import world.voidkin.app.data.model.PaymentDirection
import world.voidkin.app.data.model.PaymentStatus
import world.voidkin.app.data.model.SolanaTokens
import world.voidkin.app.data.model.UserProfile
import world.voidkin.app.ui.ActivePaymentRequest
import world.voidkin.app.ui.PaySubTab
import world.voidkin.app.ui.SwapQuoteState
import world.voidkin.app.ui.VoidkinUiState
import world.voidkin.app.ui.components.EmptyStateCard
import world.voidkin.app.ui.components.VoidkinCard
import world.voidkin.app.ui.components.VoidkinTopHeader
import world.voidkin.app.ui.theme.InkMuted
import world.voidkin.app.ui.theme.InkPrimary
import world.voidkin.app.ui.theme.InkSecondary
import world.voidkin.app.ui.theme.JetBrainsMono
import world.voidkin.app.ui.theme.PureWhite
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
import world.voidkin.app.util.NfcHardwareState
import world.voidkin.app.util.NfcPaymentController
import world.voidkin.app.util.QrCodeGenerator
import world.voidkin.app.util.SolanaPayParser
import java.util.Locale

@Composable
fun PayScreen(
    uiState: VoidkinUiState,
    profile: UserProfile,
    payments: List<PaymentRecordEntity>,
    onProfileClick: () -> Unit,
    onWalletClick: () -> Unit,
    onSelectSubTab: (PaySubTab) -> Unit,
    onRefreshRates: () -> Unit,
    onComputeUsdc: (Double, String) -> Double,
    onGenerateRequest: (Double, String, String, String?, String?) -> Unit,
    onToggleNfcArmed: () -> Unit,
    onDismissRequest: () -> Unit,
    onReopenHistoryRequest: (PaymentRecordEntity) -> Unit,
    onMarkConfirmed: (Long) -> Unit,
    onLoadPayTokenPrice: (String) -> Unit,
    onRequestPayQuote: (String, Int, Double?) -> Unit,
    onSendPayment: (String, Double, String, Int, String, Double, String?, String?) -> Unit,
    onOpenQrScanner: () -> Unit,
    onClearIncomingRequest: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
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

            // Segmented Tabs: Request | Pay | History
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SoftSurfaceVariant,
                    border = BorderStroke(1.dp, SoftBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PaySubTab.entries.forEach { tab ->
                            val selected = uiState.paySubTab == tab
                            Surface(
                                onClick = { onSelectSubTab(tab) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) PureWhite else SoftSurfaceVariant,
                                shadowElevation = if (selected) 2.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .testTag("pay_tab_${tab.name.lowercase()}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) SoftBlueDeep else InkMuted,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                    when (uiState.paySubTab) {
                        PaySubTab.REQUEST -> {
                            val active = uiState.activeRequest
                            if (active != null) {
                                ActiveQrNfcRequestCard(
                                    request = active,
                                    onToggleNfc = onToggleNfcArmed,
                                    onMarkPaid = {
                                        onMarkConfirmed(active.recordId)
                                        onDismissRequest()
                                    },
                                    onNewRequest = onDismissRequest,
                                    onShowMessage = onShowMessage
                                )
                            } else {
                                RequestPaymentForm(
                                    uiState = uiState,
                                    profile = profile,
                                    onRefreshRates = onRefreshRates,
                                    onComputeUsdc = onComputeUsdc,
                                    onGenerateRequest = onGenerateRequest,
                                    onShowMessage = onShowMessage
                                )
                            }
                        }

                        PaySubTab.PAY -> {
                            SendPaymentForm(
                                uiState = uiState,
                                profile = profile,
                                onLoadPayTokenPrice = onLoadPayTokenPrice,
                                onRequestPayQuote = onRequestPayQuote,
                                onSendPayment = onSendPayment,
                                onOpenQrScanner = onOpenQrScanner,
                                onClearIncomingRequest = onClearIncomingRequest,
                                onShowMessage = onShowMessage
                            )
                        }

                        PaySubTab.HISTORY -> {
                            PaymentHistorySection(
                                payments = payments,
                                onReopenQr = onReopenHistoryRequest,
                                onMarkConfirmed = onMarkConfirmed,
                                onStartRequest = { onSelectSubTab(PaySubTab.REQUEST) },
                                onShowMessage = onShowMessage
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RequestPaymentForm(
    uiState: VoidkinUiState,
    profile: UserProfile,
    onRefreshRates: () -> Unit,
    onComputeUsdc: (Double, String) -> Double,
    onGenerateRequest: (Double, String, String, String?, String?) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current
    var selectedCurrency by remember(profile.defaultCurrency) { mutableStateOf(profile.defaultCurrency) }
    var amountText by remember { mutableStateOf("") }
    var recipientAddress by remember(profile.walletAddress) { mutableStateOf(profile.walletAddress.orEmpty()) }
    var merchantLabel by remember { mutableStateOf(profile.name) }
    var memo by remember { mutableStateOf("") }

    val currencyMeta = SolanaTokens.supportedFiatCurrencies.firstOrNull { it.code == selectedCurrency }
        ?: SolanaTokens.supportedFiatCurrencies.first()
    val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
    val usdcAmount = onComputeUsdc(parsedAmount, selectedCurrency)
    val rate = uiState.fiatRatesPerUsdc[selectedCurrency] ?: 1.0

    VoidkinCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Request Payment",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPrimary
                    )
                    Text(
                        text = if (profile.preferUsdcSettlement) "Auto-settled in USDC via Solana Pay" else "Settled in SOL via Solana Pay",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
                IconButton(onClick = onRefreshRates) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh CoinGecko FX rate",
                        tint = SoftBluePrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Currency Selector
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SolanaTokens.supportedFiatCurrencies) { cur ->
                    val selected = cur.code == selectedCurrency
                    Surface(
                        onClick = { selectedCurrency = cur.code },
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) SoftBluePrimary else SoftSurfaceVariant,
                        modifier = Modifier.testTag("currency_chip_${cur.code}")
                    ) {
                        Text(
                            text = "${cur.symbol} ${cur.code}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) PureWhite else InkPrimary,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Amount Input
            OutlinedTextField(
                value = amountText,
                onValueChange = { next ->
                    if (next.isEmpty() || next.matches(Regex("^\\d*\\.?\\d{0,4}$"))) {
                        amountText = next
                    }
                },
                label = { Text("Amount ($selectedCurrency)") },
                placeholder = { Text("0.00") },
                prefix = {
                    Text(
                        text = "${currencyMeta.symbol} ",
                        style = MaterialTheme.typography.headlineSmall,
                        color = InkMuted
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMono),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SoftBluePrimary,
                    unfocusedBorderColor = SoftBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("request_amount_input")
            )

            // Live CoinGecko USDC Settlement Banner
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SoftBlueContainer.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, SoftBluePrimary.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Live Settlement",
                            style = MaterialTheme.typography.labelSmall,
                            color = SoftBlueDeep
                        )
                        Text(
                            text = "1 USDC = ${String.format(Locale.US, "%.4f", rate)} $selectedCurrency",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                            color = InkSecondary
                        )
                    }
                    Text(
                        text = "${String.format(Locale.US, "%.2f", usdcAmount)} USDC",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold
                        ),
                        color = SoftBlueDeep,
                        modifier = Modifier.testTag("request_usdc_settlement")
                    )
                }
            }

            // Recipient Solana address
            OutlinedTextField(
                value = recipientAddress,
                onValueChange = { recipientAddress = it.trim() },
                label = { Text("Recipient Solana address") },
                placeholder = { Text("Paste receiving address") },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
                shape = RoundedCornerShape(16.dp),
                trailingIcon = {
                    IconButton(
                        onClick = {
                            val clip = clipboard.getText()?.text?.trim().orEmpty()
                            if (clip.isNotEmpty()) recipientAddress = clip
                            else onShowMessage("Clipboard is empty")
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = "Paste recipient address",
                            tint = SoftBluePrimary
                        )
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SoftBluePrimary,
                    unfocusedBorderColor = SoftBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("request_recipient_input")
            )

            // Optional Merchant Label & Memo
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = merchantLabel,
                    onValueChange = { merchantLabel = it },
                    label = { Text("Label (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SoftBluePrimary,
                        unfocusedBorderColor = SoftBorder
                    ),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = memo,
                    onValueChange = { memo = it },
                    label = { Text("Memo (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SoftBluePrimary,
                        unfocusedBorderColor = SoftBorder
                    ),
                    modifier = Modifier.weight(1f)
                )
            }

            Button(
                onClick = {
                    if (profile.hapticFeedback) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    onGenerateRequest(parsedAmount, selectedCurrency, recipientAddress, merchantLabel, memo)
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SoftBluePrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("generate_qr_nfc_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.QrCode2,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.pay_generate_qr_nfc),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun ActiveQrNfcRequestCard(
    request: ActivePaymentRequest,
    onToggleNfc: () -> Unit,
    onMarkPaid: () -> Unit,
    onNewRequest: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val qrBitmap = remember(request.solanaPayUri) {
        QrCodeGenerator.generateQrBitmap(request.solanaPayUri, sizePx = 640)
    }
    val nfcState = remember(request.nfcArmed) {
        NfcPaymentController.getHardwareState(context, request.nfcArmed)
    }
    val nfcColor = when (nfcState) {
        NfcHardwareState.ARMED -> RiskLowFg
        NfcHardwareState.READY -> SoftBluePrimary
        NfcHardwareState.DISABLED -> RiskMedFg
        NfcHardwareState.UNSUPPORTED -> InkMuted
    }
    val nfcBg = when (nfcState) {
        NfcHardwareState.ARMED -> RiskLowBg
        NfcHardwareState.READY -> SoftBlueContainer
        NfcHardwareState.DISABLED -> RiskMedBg
        NfcHardwareState.UNSUPPORTED -> SoftSurfaceVariant
    }

    VoidkinCard(modifier = Modifier.testTag("active_qr_card")) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = request.merchantLabel ?: "Payment Request",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPrimary
                    )
                    Text(
                        text = "Scan with any Solana wallet",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
                IconButton(onClick = onNewRequest) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close QR",
                        tint = InkMuted
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${String.format(Locale.US, "%.2f", request.usdcSettlementAmount)} USDC",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = JetBrainsMono,
                        fontSize = 30.sp
                    ),
                    color = InkPrimary
                )
                if (request.currency != "USDC") {
                    Text(
                        text = "Requested ${String.format(Locale.US, "%.2f", request.amountDisplay)} ${request.currency}",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
            }

            // Crisp QR Code
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = PureWhite,
                border = BorderStroke(1.5.dp, SoftBorder),
                shadowElevation = 2.dp
            ) {
                if (qrBitmap != null) {
                    Image(
                        bitmap = qrBitmap,
                        contentDescription = "Solana Pay QR Code",
                        modifier = Modifier
                            .padding(16.dp)
                            .size(216.dp)
                    )
                }
            }

            // NFC Armed indicator pill
            Surface(
                onClick = onToggleNfc,
                shape = RoundedCornerShape(999.dp),
                color = nfcBg,
                border = BorderStroke(1.dp, nfcColor.copy(alpha = 0.25f)),
                modifier = Modifier.testTag("nfc_arm_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Contactless,
                        contentDescription = null,
                        tint = nfcColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = nfcState.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = nfcColor
                    )
                }
            }

            if (!request.memo.isNullOrBlank()) {
                Text(
                    text = "Memo: ${request.memo}",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                    textAlign = TextAlign.Center
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(request.solanaPayUri))
                        onShowMessage("Solana Pay link copied")
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SoftBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        tint = SoftBluePrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy Link", color = InkPrimary)
                }
                OutlinedButton(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, request.solanaPayUri)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share Solana Pay Request"))
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SoftBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = SoftBluePrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share", color = InkPrimary)
                }
            }

            Button(
                onClick = onMarkPaid,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RiskLowFg),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Mark Payment Received")
            }
        }
    }
}

private data class PayTokenOption(
    val symbol: String,
    val mint: String,
    val balance: Double,
    val decimals: Int
)

@Composable
private fun SendPaymentForm(
    uiState: VoidkinUiState,
    profile: UserProfile,
    onLoadPayTokenPrice: (String) -> Unit,
    onRequestPayQuote: (String, Int, Double?) -> Unit,
    onSendPayment: (String, Double, String, Int, String, Double, String?, String?) -> Unit,
    onOpenQrScanner: () -> Unit,
    onClearIncomingRequest: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current

    // Combine wallet's live holdings + standard Solana tokens so user can pay with any token they hold
    val tokenOptions = remember(uiState.walletHoldings) {
        val fromHoldings = uiState.walletHoldings.map {
            PayTokenOption(it.symbol, it.mintAddress, it.balance, it.decimals)
        }
        val existingMints = fromHoldings.map { it.mint }.toSet()
        val extras = SolanaTokens.quickSelectTokens
            .filter { it.mintAddress !in existingMints }
            .map { PayTokenOption(it.symbol, it.mintAddress, 0.0, it.decimals) }
        fromHoldings + extras
    }

    var recipientInput by remember { mutableStateOf("") }
    var amountInput by remember { mutableStateOf("") }
    var memoInput by remember { mutableStateOf("") }
    var labelInput by remember { mutableStateOf<String?>(null) }
    var selectedMint by remember { mutableStateOf(SolanaTokens.USDC_MINT) }
    var selectedSymbol by remember { mutableStateOf("USDC") }
    var selectedDecimals by remember { mutableStateOf(6) }

    // Apply incoming scanned QR / NFC Solana Pay request
    LaunchedEffect(uiState.incomingPayRequest) {
        uiState.incomingPayRequest?.let { req ->
            recipientInput = req.recipient
            if (req.amount != null) amountInput = req.amount.toString()
            memoInput = req.memo.orEmpty()
            labelInput = req.label
            val mint = req.splTokenMint ?: SolanaTokens.SOL_MINT
            selectedMint = mint
            val known = SolanaTokens.byMint[mint]
            selectedSymbol = known?.symbol ?: if (mint == SolanaTokens.SOL_MINT) "SOL" else "TOKEN"
            selectedDecimals = known?.decimals ?: if (mint == SolanaTokens.SOL_MINT) 9 else 6
        }
    }

    LaunchedEffect(selectedMint) {
        onLoadPayTokenPrice(selectedMint)
    }

    val amountVal = amountInput.toDoubleOrNull() ?: 0.0
    LaunchedEffect(selectedMint, selectedDecimals, amountInput) {
        onRequestPayQuote(selectedMint, selectedDecimals, amountInput.toDoubleOrNull())
    }

    val liveHoldingPrice = uiState.walletHoldings.firstOrNull { it.mintAddress == selectedMint }?.priceUsd
    val tokenPriceUsd = when {
        selectedMint == SolanaTokens.USDC_MINT -> 1.0
        liveHoldingPrice != null && liveHoldingPrice > 0.0 -> liveHoldingPrice
        else -> uiState.selectedPayTokenPriceUsd
    }
    val jupQuote = (uiState.payQuoteState as? SwapQuoteState.Ready)?.quote
    val usdcEquivalent = jupQuote?.outAmountUi ?: (amountVal * tokenPriceUsd)

    VoidkinCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Send Payment",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPrimary
                    )
                    Text(
                        text = "Pay with any Solana token you hold",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
                Surface(
                    onClick = onOpenQrScanner,
                    shape = RoundedCornerShape(12.dp),
                    color = SoftBlueContainer,
                    modifier = Modifier.testTag("pay_scan_qr_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QrCodeScanner,
                            contentDescription = "Scan QR",
                            tint = SoftBlueDeep,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Scan",
                            style = MaterialTheme.typography.labelMedium,
                            color = SoftBlueDeep
                        )
                    }
                }
            }

            if (labelInput != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SoftBlueContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Paying: $labelInput",
                            style = MaterialTheme.typography.labelMedium,
                            color = SoftBlueDeep
                        )
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear request",
                            tint = SoftBlueDeep,
                            modifier = Modifier
                                .size(16.dp)
                                .clickable {
                                    labelInput = null
                                    onClearIncomingRequest()
                                }
                        )
                    }
                }
            }

            // Recipient address or Solana Pay URI
            OutlinedTextField(
                value = recipientInput,
                onValueChange = { raw ->
                    val trimmed = raw.trim()
                    if (trimmed.startsWith("solana:", ignoreCase = true)) {
                        SolanaPayParser.parseSolanaPayUri(trimmed)?.let { parsed ->
                            recipientInput = parsed.recipient
                            if (parsed.amount != null) amountInput = parsed.amount.toString()
                            memoInput = parsed.memo.orEmpty()
                            labelInput = parsed.label
                            return@OutlinedTextField
                        }
                    }
                    recipientInput = trimmed
                },
                label = { Text("Recipient or Solana Pay link") },
                placeholder = { Text("Paste address or solana: URI") },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
                shape = RoundedCornerShape(16.dp),
                trailingIcon = {
                    IconButton(
                        onClick = {
                            val clip = clipboard.getText()?.text?.trim().orEmpty()
                            if (clip.isNotEmpty()) {
                                val parsed = SolanaPayParser.parseSolanaPayUri(clip)
                                if (parsed != null) {
                                    recipientInput = parsed.recipient
                                    if (parsed.amount != null) amountInput = parsed.amount.toString()
                                    memoInput = parsed.memo.orEmpty()
                                    labelInput = parsed.label
                                } else {
                                    recipientInput = clip
                                }
                            } else {
                                onShowMessage("Clipboard is empty")
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = "Paste",
                            tint = SoftBluePrimary
                        )
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SoftBluePrimary,
                    unfocusedBorderColor = SoftBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pay_recipient_input")
            )

            // Pay Token Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Pay with token",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSecondary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(tokenOptions) { opt ->
                        val selected = opt.mint == selectedMint
                        Surface(
                            onClick = {
                                selectedMint = opt.mint
                                selectedSymbol = opt.symbol
                                selectedDecimals = opt.decimals
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) SoftBluePrimary else SoftSurfaceVariant,
                            modifier = Modifier.testTag("pay_token_chip_${opt.symbol}")
                        ) {
                            Text(
                                text = if (opt.balance > 0.0) "${opt.symbol} (${Formatters.formatTokenAmount(opt.balance)})" else opt.symbol,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) PureWhite else InkPrimary,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Amount Input
            OutlinedTextField(
                value = amountInput,
                onValueChange = { next ->
                    if (next.isEmpty() || next.matches(Regex("^\\d*\\.?\\d{0,6}$"))) {
                        amountInput = next
                    }
                },
                label = { Text("Amount ($selectedSymbol)") },
                placeholder = { Text("0.00") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMono),
                shape = RoundedCornerShape(16.dp),
                supportingText = {
                    val text = when (val qs = uiState.payQuoteState) {
                        is SwapQuoteState.Loading -> "Fetching Jupiter v1 USDC settlement quote…"
                        is SwapQuoteState.Ready -> "Jupiter v1 → ${Formatters.formatUsdBalance(qs.quote.outAmountUi)} USDC (${qs.quote.routeLabel})"
                        else -> "Est. settlement ≈ ${Formatters.formatUsdBalance(usdcEquivalent)} USDC"
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                        color = SoftBlueDeep
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SoftBluePrimary,
                    unfocusedBorderColor = SoftBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pay_amount_input")
            )

            OutlinedTextField(
                value = memoInput,
                onValueChange = { memoInput = it },
                label = { Text("Memo (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SoftBluePrimary,
                    unfocusedBorderColor = SoftBorder
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    if (profile.hapticFeedback) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    onSendPayment(
                        recipientInput,
                        amountVal,
                        selectedMint,
                        selectedDecimals,
                        selectedSymbol,
                        usdcEquivalent,
                        memoInput,
                        labelInput
                    )
                },
                enabled = !uiState.isSendingPayment,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SoftBluePrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("send_payment_button")
            ) {
                if (uiState.isSendingPayment) {
                    CircularProgressIndicator(
                        color = PureWhite,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Awaiting wallet approval…", style = MaterialTheme.typography.labelLarge)
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (jupQuote != null) "Swap & Pay in USDC" else stringResource(R.string.pay_send_payment),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun PaymentHistorySection(
    payments: List<PaymentRecordEntity>,
    onReopenQr: (PaymentRecordEntity) -> Unit,
    onMarkConfirmed: (Long) -> Unit,
    onStartRequest: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var filter by remember { mutableStateOf("ALL") }
    val filtered = remember(payments, filter) {
        when (filter) {
            "REQUESTED" -> payments.filter { it.direction == PaymentDirection.REQUESTED.name }
            "SENT" -> payments.filter { it.direction == PaymentDirection.SENT.name }
            else -> payments
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (payments.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ALL" to "All", "REQUESTED" to "Requested", "SENT" to "Sent").forEach { (key, label) ->
                    val selected = filter == key
                    Surface(
                        onClick = { filter = key },
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) SoftBluePrimary else PureWhite,
                        border = BorderStroke(1.dp, if (selected) SoftBluePrimary else SoftBorder)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) PureWhite else InkPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.ReceiptLong,
                title = stringResource(R.string.pay_empty_history_title),
                subtitle = stringResource(R.string.pay_empty_history_subtitle),
                actionLabel = "Create Request",
                onAction = onStartRequest,
                testTag = "pay_empty_history"
            )
        } else {
            VoidkinCard {
                Column {
                    filtered.forEachIndexed { idx, record ->
                        val isRequest = record.direction == PaymentDirection.REQUESTED.name
                        val status = runCatching { PaymentStatus.valueOf(record.status) }
                            .getOrDefault(PaymentStatus.PENDING)
                        val (sFg, sBg) = when (status) {
                            PaymentStatus.CONFIRMED -> RiskLowFg to RiskLowBg
                            PaymentStatus.SUBMITTED -> SoftBlueDeep to SoftBlueContainer
                            PaymentStatus.PENDING -> RiskMedFg to RiskMedBg
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isRequest) onReopenQr(record)
                                    else {
                                        clipboard.setText(AnnotatedString(record.solanaPayUri))
                                        onShowMessage("Solana Pay URI copied")
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (isRequest) SoftBlueContainer else SoftSurfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isRequest) Icons.AutoMirrored.Rounded.CallReceived else Icons.AutoMirrored.Rounded.CallMade,
                                    contentDescription = record.direction,
                                    tint = SoftBluePrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = record.merchantLabel
                                        ?: Formatters.shortenAddress(record.recipientAddress, 5, 4),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(if (isRequest) "Request" else "Sent")
                                        append(" • ")
                                        append(Formatters.formatRelativeTime(record.timestamp))
                                        if (!record.memo.isNullOrBlank()) append(" • ${record.memo}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${if (isRequest) "+" else "-"}${String.format(Locale.US, "%.2f", record.usdcSettlementAmount)} USDC",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                                    color = InkPrimary
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Surface(
                                    onClick = {
                                        if (status != PaymentStatus.CONFIRMED) onMarkConfirmed(record.id)
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    color = sBg
                                ) {
                                    Text(
                                        text = status.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = sFg,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        if (idx < filtered.lastIndex) {
                            HorizontalDivider(
                                color = SoftBorder,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
