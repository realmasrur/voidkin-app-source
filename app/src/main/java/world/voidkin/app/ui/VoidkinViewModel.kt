package world.voidkin.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import world.voidkin.app.data.VoidkinRepository
import world.voidkin.app.data.local.PaymentRecordEntity
import world.voidkin.app.data.local.ProfilePreferencesRepository
import world.voidkin.app.data.local.RecentScanEntity
import world.voidkin.app.data.local.WatchlistEntity
import world.voidkin.app.data.model.InstalledWalletInfo
import world.voidkin.app.data.model.JupiterQuote
import world.voidkin.app.data.model.ParsedSolanaPayRequest
import world.voidkin.app.data.model.PaymentDirection
import world.voidkin.app.data.model.PaymentStatus
import world.voidkin.app.data.model.SolanaTokens
import world.voidkin.app.data.model.TokenRiskReport
import world.voidkin.app.data.model.UserProfile
import world.voidkin.app.data.model.WalletHolding
import world.voidkin.app.data.remote.ApiConfig
import world.voidkin.app.data.wallet.MwaConnectOutcome
import world.voidkin.app.data.wallet.MwaTxOutcome
import world.voidkin.app.data.wallet.SolanaWalletManager
import world.voidkin.app.data.wallet.WalletLaunchResult
import world.voidkin.app.util.Formatters
import world.voidkin.app.util.ScanInputResult
import world.voidkin.app.util.SolanaPayParser
import com.solana.mobilewalletadapter.clientlib.ActivityResultSender
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class VoidkinTab(val route: String, val label: String) {
    HOME("home", "Home"),
    SCAN_BUY("scan_buy", "Scan & Buy"),
    PAY("pay", "Pay"),
    PROFILE("profile", "Profile")
}

enum class PaySubTab(val label: String) {
    REQUEST("Request"),
    PAY("Pay"),
    HISTORY("History")
}

sealed interface RiskAnalysisState {
    data object Idle : RiskAnalysisState
    data class Loading(val mintAddress: String) : RiskAnalysisState
    data class Success(val report: TokenRiskReport) : RiskAnalysisState
    data class Error(val message: String, val lastInput: String) : RiskAnalysisState
}

sealed interface SwapQuoteState {
    data object Idle : SwapQuoteState
    data object Loading : SwapQuoteState
    data class Ready(val quote: JupiterQuote) : SwapQuoteState
    data class Error(val message: String) : SwapQuoteState
}

data class ActivePaymentRequest(
    val recordId: Long,
    val amountDisplay: Double,
    val currency: String,
    val usdcSettlementAmount: Double,
    val recipientAddress: String,
    val merchantLabel: String?,
    val memo: String?,
    val solanaPayUri: String,
    val nfcArmed: Boolean
)

data class VoidkinUiState(
    val selectedTab: VoidkinTab = VoidkinTab.HOME,
    val paySubTab: PaySubTab = PaySubTab.REQUEST,
    val showWalletSheet: Boolean = false,
    val isConnectingWallet: Boolean = false,
    val isSeekerDevice: Boolean = false,
    val installedWallets: List<InstalledWalletInfo> = emptyList(),
    val isLoadingWalletBalance: Boolean = false,
    val walletHoldings: List<WalletHolding> = emptyList(),
    val totalBalanceUsd: Double = 0.0,
    val walletBalanceError: String? = null,
    // Scan & Buy + Jupiter v1
    val scanInput: String = "",
    val riskAnalysisState: RiskAnalysisState = RiskAnalysisState.Idle,
    val buyQuoteState: SwapQuoteState = SwapQuoteState.Idle,
    val isExecutingSwap: Boolean = false,
    // Pay / Request + Any Token USDC settlement
    val fiatRatesPerUsdc: Map<String, Double> = mapOf("USD" to 1.0, "USDC" to 1.0),
    val isLoadingRates: Boolean = false,
    val ratesLastUpdatedMs: Long? = null,
    val activeRequest: ActivePaymentRequest? = null,
    val incomingPayRequest: ParsedSolanaPayRequest? = null,
    val selectedPayTokenPriceUsd: Double = 1.0,
    val payQuoteState: SwapQuoteState = SwapQuoteState.Idle,
    val isSendingPayment: Boolean = false
)

class VoidkinViewModel(
    private val repository: VoidkinRepository,
    private val profilePrefs: ProfilePreferencesRepository,
    private val walletManager: SolanaWalletManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        VoidkinUiState(
            isSeekerDevice = walletManager.isSolanaSeekerDevice(),
            installedWallets = walletManager.detectInstalledWallets()
        )
    )
    val uiState: StateFlow<VoidkinUiState> = _uiState.asStateFlow()

    val profile: StateFlow<UserProfile> = profilePrefs.profileFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserProfile()
    )

    val recentScans: StateFlow<List<RecentScanEntity>> = repository.recentScans.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val watchlist: StateFlow<List<WatchlistEntity>> = repository.watchlist.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val payments: StateFlow<List<PaymentRecordEntity>> = repository.payments.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private var buyQuoteJob: Job? = null
    private var payQuoteJob: Job? = null

    init {
        refreshFiatRates()
        observeConnectedWallet()
    }

    private fun observeConnectedWallet() {
        viewModelScope.launch {
            var lastLoadedAddress: String? = null
            profilePrefs.profileFlow.collectLatest { userProfile ->
                val addr = userProfile.walletAddress
                if (addr.isNullOrBlank()) {
                    lastLoadedAddress = null
                    _uiState.update {
                        it.copy(
                            walletHoldings = emptyList(),
                            totalBalanceUsd = 0.0,
                            walletBalanceError = null,
                            isLoadingWalletBalance = false
                        )
                    }
                } else if (addr != lastLoadedAddress) {
                    lastLoadedAddress = addr
                    refreshWalletBalance(addr)
                }
            }
        }
    }

    fun selectTab(tab: VoidkinTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun navigateToPay(subTab: PaySubTab) {
        _uiState.update { it.copy(selectedTab = VoidkinTab.PAY, paySubTab = subTab) }
        if (subTab == PaySubTab.REQUEST) refreshFiatRates()
    }

    fun selectPaySubTab(subTab: PaySubTab) {
        _uiState.update { it.copy(paySubTab = subTab) }
    }

    fun openWalletSheet() {
        _uiState.update {
            it.copy(
                showWalletSheet = true,
                installedWallets = walletManager.detectInstalledWallets(),
                isSeekerDevice = walletManager.isSolanaSeekerDevice()
            )
        }
    }

    fun dismissWalletSheet() {
        _uiState.update { it.copy(showWalletSheet = false) }
    }

    /**
     * Real Solana Mobile Wallet Adapter (MWA) 2.0 `connect()` flow that triggers
     * the native wallet authorization popup (Seeker Seed Vault, Phantom, Solflare, Backpack).
     */
    fun connectMwaWallet(sender: ActivityResultSender) {
        if (_uiState.value.isConnectingWallet) return
        viewModelScope.launch {
            _uiState.update { it.copy(isConnectingWallet = true) }
            val outcome = walletManager.connectWithMwa(
                sender = sender,
                savedAuthToken = profile.value.walletAuthToken
            )
            _uiState.update { it.copy(isConnectingWallet = false) }
            when (outcome) {
                is MwaConnectOutcome.Connected -> {
                    profilePrefs.saveWalletConnection(
                        address = outcome.publicKeyBase58,
                        provider = outcome.providerLabel,
                        isWatchOnly = false,
                        authToken = outcome.authToken
                    )
                    _uiState.update { it.copy(showWalletSheet = false) }
                    emitMessage("Connected ${outcome.providerLabel} (${Formatters.shortenAddress(outcome.publicKeyBase58)})")
                    refreshWalletBalance(outcome.publicKeyBase58)
                }

                is MwaConnectOutcome.NoWalletFound -> emitMessage(outcome.message)
                is MwaConnectOutcome.Failure -> emitMessage(outcome.message)
            }
        }
    }

    fun connectAddress(address: String, providerLabel: String = "Watch Address", isWatchOnly: Boolean = true) {
        val trimmed = address.trim()
        if (!SolanaPayParser.isValidSolanaAddress(trimmed)) {
            emitMessage("Please enter a valid Solana Base58 public address.")
            return
        }
        viewModelScope.launch {
            profilePrefs.saveWalletConnection(trimmed, providerLabel, isWatchOnly, authToken = null)
            _uiState.update { it.copy(showWalletSheet = false) }
            emitMessage("Wallet synced with ${ApiConfig.rpcProviderLabel}")
            refreshWalletBalance(trimmed)
        }
    }

    fun disconnectWallet(sender: ActivityResultSender?) {
        viewModelScope.launch {
            val existingToken = profile.value.walletAuthToken
            if (sender != null && !existingToken.isNullOrBlank()) {
                walletManager.disconnectMwa(sender, existingToken)
            }
            profilePrefs.clearWalletConnection()
            _uiState.update {
                it.copy(
                    walletHoldings = emptyList(),
                    totalBalanceUsd = 0.0,
                    walletBalanceError = null,
                    showWalletSheet = false
                )
            }
            emitMessage("Wallet disconnected")
        }
    }

    fun refreshWalletBalance(addressOverride: String? = null) {
        val addr = addressOverride ?: profile.value.walletAddress ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingWalletBalance = true, walletBalanceError = null) }
            val result = repository.fetchWalletHoldings(addr)
            result.onSuccess { holdings ->
                val total = holdings.sumOf { it.valueUsd }
                _uiState.update {
                    it.copy(
                        isLoadingWalletBalance = false,
                        walletHoldings = holdings,
                        totalBalanceUsd = total,
                        walletBalanceError = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoadingWalletBalance = false,
                        walletBalanceError = err.localizedMessage ?: "Failed to load Solana balances"
                    )
                }
            }
        }
    }

    // Scan & Buy + Jupiter Swap v1

    fun updateScanInput(input: String) {
        _uiState.update { it.copy(scanInput = input) }
    }

    fun handleScannedOrPastedInput(raw: String, autoSwitchTab: Boolean = true) {
        val trimmed = raw.trim()
        when (val parsed = SolanaPayParser.parseScanInput(trimmed)) {
            is ScanInputResult.TokenMint -> {
                _uiState.update {
                    it.copy(
                        scanInput = parsed.mintAddress,
                        selectedTab = if (autoSwitchTab) VoidkinTab.SCAN_BUY else it.selectedTab
                    )
                }
                analyzeTokenMint(parsed.mintAddress)
            }

            is ScanInputResult.SolanaPay -> {
                _uiState.update {
                    it.copy(
                        incomingPayRequest = parsed.request,
                        selectedTab = VoidkinTab.PAY,
                        paySubTab = PaySubTab.PAY
                    )
                }
                emitMessage("Solana Pay request loaded")
            }

            is ScanInputResult.Invalid -> {
                _uiState.update {
                    it.copy(
                        scanInput = trimmed,
                        riskAnalysisState = RiskAnalysisState.Error(parsed.reason, trimmed)
                    )
                }
            }
        }
    }

    fun analyzeTokenMint(mintAddress: String) {
        val clean = mintAddress.trim()
        if (!SolanaPayParser.isValidSolanaAddress(clean)) {
            _uiState.update {
                it.copy(
                    riskAnalysisState = RiskAnalysisState.Error(
                        "Invalid Solana token mint address.",
                        clean
                    )
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    scanInput = clean,
                    selectedTab = VoidkinTab.SCAN_BUY,
                    riskAnalysisState = RiskAnalysisState.Loading(clean)
                )
            }
            val result = repository.analyzeToken(clean)
            result.onSuccess { report ->
                _uiState.update { it.copy(riskAnalysisState = RiskAnalysisState.Success(report)) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        riskAnalysisState = RiskAnalysisState.Error(
                            message = err.localizedMessage ?: "Unable to fetch CoinGecko risk data.",
                            lastInput = clean
                        )
                    )
                }
            }
        }
    }

    fun clearRiskReport() {
        _uiState.update { it.copy(riskAnalysisState = RiskAnalysisState.Idle, scanInput = "") }
    }

    fun toggleWatchlist(report: TokenRiskReport) {
        viewModelScope.launch {
            val added = repository.toggleWatchlist(report)
            emitMessage(if (added) "${report.symbol} added to Watchlist" else "${report.symbol} removed from Watchlist")
        }
    }

    fun requestBuyQuote(
        report: TokenRiskReport,
        inputMint: String,
        amountUi: Double?
    ) {
        buyQuoteJob?.cancel()
        if (amountUi == null || amountUi <= 0.0 || inputMint == report.mintAddress) {
            _uiState.update { it.copy(buyQuoteState = SwapQuoteState.Idle) }
            return
        }
        val inputDecimals = if (inputMint == SolanaTokens.SOL_MINT) 9 else 6
        buyQuoteJob = viewModelScope.launch {
            delay(350)
            _uiState.update { it.copy(buyQuoteState = SwapQuoteState.Loading) }
            repository.fetchJupiterQuote(
                inputMint = inputMint,
                inputDecimals = inputDecimals,
                outputMint = report.mintAddress,
                outputDecimals = report.decimals,
                amountUi = amountUi
            ).onSuccess { quote ->
                _uiState.update { it.copy(buyQuoteState = SwapQuoteState.Ready(quote)) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(buyQuoteState = SwapQuoteState.Error(err.localizedMessage ?: "Quote unavailable"))
                }
            }
        }
    }

    fun clearBuyQuote() {
        buyQuoteJob?.cancel()
        _uiState.update { it.copy(buyQuoteState = SwapQuoteState.Idle, isExecutingSwap = false) }
    }

    /**
     * Executes a real Scan & Buy swap using Jupiter Swap v1 `/swap` + MWA 2.0 `signAndSendTransactions`.
     * Automatically connects via MWA first if the wallet isn't authorized yet, or opens Jupiter web if no MWA key/wallet.
     */
    fun executeBuySwap(
        sender: ActivityResultSender,
        report: TokenRiskReport,
        inputMint: String,
        amountUi: Double,
        onComplete: () -> Unit
    ) {
        if (_uiState.value.isExecutingSwap) return
        viewModelScope.launch {
            _uiState.update { it.copy(isExecutingSwap = true) }

            // Ensure wallet is connected via MWA if possible
            var userPubKey = profile.value.walletAddress
            var authToken = profile.value.walletAuthToken
            if (userPubKey.isNullOrBlank() || profile.value.isWatchOnly) {
                when (val conn = walletManager.connectWithMwa(sender, authToken)) {
                    is MwaConnectOutcome.Connected -> {
                        userPubKey = conn.publicKeyBase58
                        authToken = conn.authToken
                        profilePrefs.saveWalletConnection(conn.publicKeyBase58, conn.providerLabel, false, conn.authToken)
                    }

                    is MwaConnectOutcome.NoWalletFound -> {
                        _uiState.update { it.copy(isExecutingSwap = false) }
                        walletManager.launchJupiterWebFallback(report.mintAddress, inputMint, amountUi)
                        emitMessage("No MWA wallet detected — opened Jupiter swap in browser.")
                        onComplete()
                        return@launch
                    }

                    is MwaConnectOutcome.Failure -> {
                        _uiState.update { it.copy(isExecutingSwap = false) }
                        emitMessage(conn.message)
                        return@launch
                    }
                }
            }

            // Ensure we have a live Jupiter v1 quote
            val inputDecimals = if (inputMint == SolanaTokens.SOL_MINT) 9 else 6
            val quote = (_uiState.value.buyQuoteState as? SwapQuoteState.Ready)?.quote
                ?: repository.fetchJupiterQuote(
                    inputMint = inputMint,
                    inputDecimals = inputDecimals,
                    outputMint = report.mintAddress,
                    outputDecimals = report.decimals,
                    amountUi = amountUi
                ).getOrElse { err ->
                    _uiState.update { it.copy(isExecutingSwap = false) }
                    if (!ApiConfig.isJupiterConfigured) {
                        walletManager.launchJupiterWebFallback(report.mintAddress, inputMint, amountUi)
                        emitMessage("Set JUPITER_API_KEY in Secrets for in-app signing. Opened Jupiter web.")
                        onComplete()
                    } else {
                        emitMessage(err.localizedMessage ?: "Failed to fetch Jupiter quote.")
                    }
                    return@launch
                }

            // Build unsigned transaction via Jupiter Swap v1
            val swapTxBase64 = repository.buildJupiterSwapTransaction(
                quote = quote,
                userPublicKey = userPubKey
            ).getOrElse { err ->
                _uiState.update { it.copy(isExecutingSwap = false) }
                emitMessage(err.localizedMessage ?: "Failed to build swap transaction.")
                return@launch
            }

            // Sign and send with MWA 2.0 native wallet popup
            when (val txResult = walletManager.signAndSendBase64Transaction(sender, swapTxBase64, authToken)) {
                is MwaTxOutcome.Sent -> {
                    if (!txResult.updatedAuthToken.isNullOrBlank()) {
                        profilePrefs.saveWalletConnection(
                            address = userPubKey,
                            provider = profile.value.walletProvider ?: "MWA Wallet",
                            isWatchOnly = false,
                            authToken = txResult.updatedAuthToken
                        )
                    }
                    _uiState.update { it.copy(isExecutingSwap = false) }
                    emitMessage("Swap submitted! Tx: ${Formatters.shortenAddress(txResult.signatureBase58, 6, 4)}")
                    refreshWalletBalance(userPubKey)
                    onComplete()
                }

                is MwaTxOutcome.NoWalletFound -> {
                    _uiState.update { it.copy(isExecutingSwap = false) }
                    emitMessage(txResult.message)
                }

                is MwaTxOutcome.Failure -> {
                    _uiState.update { it.copy(isExecutingSwap = false) }
                    emitMessage(txResult.message)
                }
            }
        }
    }

    // Pay & Request + Any Token Pay (Jupiter v1 USDC Settlement)

    fun refreshFiatRates() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingRates = true) }
            repository.fetchUsdcFiatRates()
                .onSuccess { rates ->
                    _uiState.update {
                        it.copy(
                            fiatRatesPerUsdc = rates,
                            isLoadingRates = false,
                            ratesLastUpdatedMs = System.currentTimeMillis()
                        )
                    }
                }
                .onFailure {
                    _uiState.update { it.copy(isLoadingRates = false) }
                }
        }
    }

    fun computeUsdcSettlement(amount: Double, currencyCode: String): Double {
        if (amount <= 0.0) return 0.0
        if (currencyCode == "USDC" || currencyCode == "USD") return amount
        val ratePerUsdc = _uiState.value.fiatRatesPerUsdc[currencyCode] ?: return amount
        return if (ratePerUsdc > 0.0) amount / ratePerUsdc else amount
    }

    fun requestPaySettlementQuote(
        inputMint: String,
        inputDecimals: Int,
        amountUi: Double?
    ) {
        payQuoteJob?.cancel()
        if (!profile.value.preferUsdcSettlement ||
            inputMint == SolanaTokens.USDC_MINT ||
            amountUi == null ||
            amountUi <= 0.0 ||
            !ApiConfig.isJupiterConfigured
        ) {
            _uiState.update { it.copy(payQuoteState = SwapQuoteState.Idle) }
            return
        }
        payQuoteJob = viewModelScope.launch {
            delay(350)
            _uiState.update { it.copy(payQuoteState = SwapQuoteState.Loading) }
            repository.fetchJupiterQuote(
                inputMint = inputMint,
                inputDecimals = inputDecimals,
                outputMint = SolanaTokens.USDC_MINT,
                outputDecimals = 6,
                amountUi = amountUi
            ).onSuccess { quote ->
                _uiState.update { it.copy(payQuoteState = SwapQuoteState.Ready(quote)) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(payQuoteState = SwapQuoteState.Error(err.localizedMessage ?: "Quote unavailable"))
                }
            }
        }
    }

    fun generatePaymentRequest(
        amount: Double,
        currencyCode: String,
        recipientAddress: String,
        merchantLabel: String?,
        memo: String?
    ) {
        val cleanRecipient = recipientAddress.trim()
        if (!SolanaPayParser.isValidSolanaAddress(cleanRecipient)) {
            emitMessage("Enter a valid recipient Solana address.")
            return
        }
        if (amount <= 0.0) {
            emitMessage("Enter an amount greater than 0.")
            return
        }
        val preferUsdc = profile.value.preferUsdcSettlement
        val usdcAmount = computeUsdcSettlement(amount, currencyCode)
        val splToken = if (preferUsdc) SolanaTokens.USDC_MINT else null
        val uri = SolanaPayParser.buildSolanaPayUri(
            recipient = cleanRecipient,
            amount = usdcAmount,
            splTokenMint = splToken,
            label = merchantLabel,
            message = "VOIDKIN Payment Request ($currencyCode)",
            memo = memo
        )

        viewModelScope.launch {
            val id = repository.recordPayment(
                direction = PaymentDirection.REQUESTED,
                amountDisplay = amount,
                currency = currencyCode,
                usdcSettlementAmount = usdcAmount,
                payTokenSymbol = if (preferUsdc) "USDC" else "SOL",
                recipientAddress = cleanRecipient,
                merchantLabel = merchantLabel,
                memo = memo,
                solanaPayUri = uri,
                status = PaymentStatus.PENDING
            )
            _uiState.update {
                it.copy(
                    activeRequest = ActivePaymentRequest(
                        recordId = id,
                        amountDisplay = amount,
                        currency = currencyCode,
                        usdcSettlementAmount = usdcAmount,
                        recipientAddress = cleanRecipient,
                        merchantLabel = merchantLabel?.takeIf { s -> s.isNotBlank() },
                        memo = memo?.takeIf { s -> s.isNotBlank() },
                        solanaPayUri = uri,
                        nfcArmed = true
                    )
                )
            }
            emitMessage("QR generated & NFC armed for settlement")
        }
    }

    fun reopenHistoryRequest(record: PaymentRecordEntity) {
        _uiState.update {
            it.copy(
                activeRequest = ActivePaymentRequest(
                    recordId = record.id,
                    amountDisplay = record.amountDisplay,
                    currency = record.currency,
                    usdcSettlementAmount = record.usdcSettlementAmount,
                    recipientAddress = record.recipientAddress,
                    merchantLabel = record.merchantLabel,
                    memo = record.memo,
                    solanaPayUri = record.solanaPayUri,
                    nfcArmed = true
                ),
                paySubTab = PaySubTab.REQUEST
            )
        }
    }

    fun toggleNfcArmed() {
        _uiState.update { state ->
            state.activeRequest?.let { req ->
                state.copy(activeRequest = req.copy(nfcArmed = !req.nfcArmed))
            } ?: state
        }
    }

    fun dismissActiveRequest() {
        _uiState.update { it.copy(activeRequest = null) }
    }

    fun onNfcTagWritten(success: Boolean, error: String?) {
        if (success) {
            emitMessage("Solana Pay request written to NFC tag!")
        } else {
            emitMessage(error ?: "Failed to write NFC tag")
        }
    }

    fun loadPayTokenPrice(mintAddress: String) {
        viewModelScope.launch {
            val price = repository.fetchTokenPriceUsd(mintAddress)
            if (price != null && price > 0.0) {
                _uiState.update { it.copy(selectedPayTokenPriceUsd = price) }
            }
        }
    }

    fun sendPayment(
        sender: ActivityResultSender,
        recipientAddress: String,
        tokenAmount: Double,
        tokenMint: String,
        tokenDecimals: Int,
        tokenSymbol: String,
        usdcEquivalent: Double,
        memo: String?,
        label: String?
    ) {
        val cleanRecipient = recipientAddress.trim()
        if (!SolanaPayParser.isValidSolanaAddress(cleanRecipient)) {
            emitMessage("Enter a valid recipient Solana address.")
            return
        }
        if (tokenAmount <= 0.0) {
            emitMessage("Enter a payment amount greater than 0.")
            return
        }

        val uri = SolanaPayParser.buildSolanaPayUri(
            recipient = cleanRecipient,
            amount = tokenAmount,
            splTokenMint = if (tokenMint == SolanaTokens.SOL_MINT) null else tokenMint,
            label = label,
            memo = memo
        )

        val shouldSwapToUsdc = profile.value.preferUsdcSettlement &&
            tokenMint != SolanaTokens.USDC_MINT &&
            ApiConfig.isJupiterConfigured &&
            !profile.value.walletAddress.isNullOrBlank() &&
            !profile.value.isWatchOnly

        if (shouldSwapToUsdc) {
            viewModelScope.launch {
                _uiState.update { it.copy(isSendingPayment = true) }
                val userPubKey = profile.value.walletAddress!!
                val quote = (_uiState.value.payQuoteState as? SwapQuoteState.Ready)?.quote
                    ?: repository.fetchJupiterQuote(
                        inputMint = tokenMint,
                        inputDecimals = tokenDecimals,
                        outputMint = SolanaTokens.USDC_MINT,
                        outputDecimals = 6,
                        amountUi = tokenAmount
                    ).getOrNull()

                if (quote != null) {
                    val txBase64 = repository.buildJupiterSwapTransaction(
                        quote = quote,
                        userPublicKey = userPubKey,
                        destinationOwnerAddress = cleanRecipient
                    ).getOrNull()

                    if (txBase64 != null) {
                        val txRes = walletManager.signAndSendBase64Transaction(
                            sender = sender,
                            base64Transaction = txBase64,
                            savedAuthToken = profile.value.walletAuthToken
                        )
                        _uiState.update { it.copy(isSendingPayment = false) }
                        when (txRes) {
                            is MwaTxOutcome.Sent -> {
                                repository.recordPayment(
                                    direction = PaymentDirection.SENT,
                                    amountDisplay = tokenAmount,
                                    currency = tokenSymbol,
                                    usdcSettlementAmount = quote.outAmountUi,
                                    payTokenSymbol = tokenSymbol,
                                    recipientAddress = cleanRecipient,
                                    merchantLabel = label,
                                    memo = memo,
                                    solanaPayUri = uri,
                                    status = PaymentStatus.CONFIRMED,
                                    txSignature = txRes.signatureBase58
                                )
                                _uiState.update { it.copy(incomingPayRequest = null, payQuoteState = SwapQuoteState.Idle) }
                                emitMessage("Paid & settled in USDC! Tx: ${Formatters.shortenAddress(txRes.signatureBase58, 6, 4)}")
                                refreshWalletBalance(userPubKey)
                                return@launch
                            }

                            is MwaTxOutcome.Failure -> {
                                emitMessage(txRes.message)
                                return@launch
                            }

                            is MwaTxOutcome.NoWalletFound -> {
                                // Fall through to Solana Pay URI intent
                            }
                        }
                    }
                }
                _uiState.update { it.copy(isSendingPayment = false) }
                fallbackSolanaPayTransfer(cleanRecipient, tokenAmount, tokenSymbol, usdcEquivalent, memo, label, uri)
            }
        } else {
            fallbackSolanaPayTransfer(cleanRecipient, tokenAmount, tokenSymbol, usdcEquivalent, memo, label, uri)
        }
    }

    private fun fallbackSolanaPayTransfer(
        cleanRecipient: String,
        tokenAmount: Double,
        tokenSymbol: String,
        usdcEquivalent: Double,
        memo: String?,
        label: String?,
        uri: String
    ) {
        val launch = walletManager.launchSolanaPayTransfer(uri)
        val status = when (launch) {
            is WalletLaunchResult.Launched -> PaymentStatus.SUBMITTED
            else -> PaymentStatus.PENDING
        }

        viewModelScope.launch {
            repository.recordPayment(
                direction = PaymentDirection.SENT,
                amountDisplay = tokenAmount,
                currency = tokenSymbol,
                usdcSettlementAmount = usdcEquivalent,
                payTokenSymbol = tokenSymbol,
                recipientAddress = cleanRecipient,
                merchantLabel = label,
                memo = memo,
                solanaPayUri = uri,
                status = status
            )
            _uiState.update { it.copy(incomingPayRequest = null) }
        }

        when (launch) {
            is WalletLaunchResult.Launched -> emitMessage(launch.message)
            is WalletLaunchResult.NoWalletFound -> emitMessage(launch.message)
            is WalletLaunchResult.Error -> emitMessage(launch.message)
        }
    }

    fun markPaymentConfirmed(recordId: Long) {
        viewModelScope.launch {
            repository.markPaymentStatus(recordId, PaymentStatus.CONFIRMED)
            emitMessage("Marked as confirmed")
        }
    }

    fun clearIncomingPayRequest() {
        _uiState.update { it.copy(incomingPayRequest = null) }
    }

    // Profile & Settings

    fun updateProfile(name: String, avatarUri: String?, avatarPreset: Int) {
        viewModelScope.launch {
            profilePrefs.updateProfileIdentity(name, avatarUri, avatarPreset)
            emitMessage("Profile updated")
        }
    }

    fun setPreferUsdcSettlement(enabled: Boolean) {
        viewModelScope.launch { profilePrefs.setPreferUsdcSettlement(enabled) }
    }

    fun setPriceLiquidityAlerts(enabled: Boolean) {
        viewModelScope.launch { profilePrefs.setPriceLiquidityAlerts(enabled) }
    }

    fun setHapticFeedback(enabled: Boolean) {
        viewModelScope.launch { profilePrefs.setHapticFeedback(enabled) }
    }

    fun setDefaultCurrency(code: String) {
        viewModelScope.launch {
            profilePrefs.setDefaultCurrency(code)
            emitMessage("Default currency set to $code")
        }
    }

    fun clearRecentScans() {
        viewModelScope.launch {
            repository.clearRecentScans()
            emitMessage("Recent risk scans cleared")
        }
    }

    fun emitMessage(msg: String) {
        _snackbarEvents.tryEmit(msg)
    }

    class Factory(
        private val repository: VoidkinRepository,
        private val profilePrefs: ProfilePreferencesRepository,
        private val walletManager: SolanaWalletManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return VoidkinViewModel(repository, profilePrefs, walletManager) as T
        }
    }
}
