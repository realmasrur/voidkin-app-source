package world.voidkin.app.data

import world.voidkin.app.data.local.PaymentRecordDao
import world.voidkin.app.data.local.PaymentRecordEntity
import world.voidkin.app.data.local.RecentScanDao
import world.voidkin.app.data.local.RecentScanEntity
import world.voidkin.app.data.local.WatchlistDao
import world.voidkin.app.data.local.WatchlistEntity
import world.voidkin.app.data.model.AuthorityStatus
import world.voidkin.app.data.model.JupiterQuote
import world.voidkin.app.data.model.PaymentDirection
import world.voidkin.app.data.model.PaymentStatus
import world.voidkin.app.data.model.SolanaTokens
import world.voidkin.app.data.model.TokenRiskReport
import world.voidkin.app.data.model.WalletHolding
import world.voidkin.app.data.remote.ApiConfig
import world.voidkin.app.data.remote.CoinGeckoApi
import world.voidkin.app.data.remote.GeckoTerminalApi
import world.voidkin.app.data.remote.JupiterSwapApi
import world.voidkin.app.data.remote.SolanaRpcApi
import world.voidkin.app.util.Formatters
import world.voidkin.app.util.RiskAnalyzer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Response
import kotlin.math.pow
import kotlin.math.roundToLong

class VoidkinRepository(
    private val coinGeckoProApi: CoinGeckoApi,
    private val coinGeckoPublicApi: CoinGeckoApi,
    private val geckoTerminalApi: GeckoTerminalApi,
    private val solanaRpcApi: SolanaRpcApi,
    private val jupiterSwapApi: JupiterSwapApi,
    private val recentScanDao: RecentScanDao,
    private val watchlistDao: WatchlistDao,
    private val paymentRecordDao: PaymentRecordDao
) {
    val recentScans: Flow<List<RecentScanEntity>> = recentScanDao.observeRecentScans()
    val watchlist: Flow<List<WatchlistEntity>> = watchlistDao.observeWatchlist()
    val payments: Flow<List<PaymentRecordEntity>> = paymentRecordDao.observePayments()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    /**
     * Executes a CoinGecko API call against Pro API when CG_API_KEY is configured,
     * automatically falling back to Public/Demo API if unconfigured or rejected.
     */
    private suspend fun callCoinGecko(
        block: suspend (CoinGeckoApi) -> Response<ResponseBody>
    ): Response<ResponseBody> {
        if (ApiConfig.isCoinGeckoProConfigured) {
            val proResp = runCatching { block(coinGeckoProApi) }.getOrNull()
            if (proResp != null && proResp.isSuccessful) {
                return proResp
            }
        }
        return block(coinGeckoPublicApi)
    }

    /**
     * Executes a Solana JSON-RPC call against the configured SOLANA_RPC_URL (e.g. Alchemy / Helius),
     * falling back to public Mainnet RPC if the custom URL is unconfigured or errors.
     */
    private suspend fun postSolanaRpc(payload: JSONObject): JSONObject? {
        val bodyStr = payload.toString()
        val primaryUrl = ApiConfig.activeSolanaRpcUrl
        val primary = runCatching {
            val resp = solanaRpcApi.postRpc(primaryUrl, bodyStr.toRequestBody(jsonMediaType))
            if (resp.isSuccessful) resp.body()?.string()?.let { JSONObject(it) } else null
        }.getOrNull()
        if (primary != null && !primary.has("error")) return primary

        if (primaryUrl != ApiConfig.PUBLIC_SOLANA_RPC) {
            return runCatching {
                val resp = solanaRpcApi.postRpc(ApiConfig.PUBLIC_SOLANA_RPC, bodyStr.toRequestBody(jsonMediaType))
                if (resp.isSuccessful) resp.body()?.string()?.let { JSONObject(it) } else null
            }.getOrNull()
        }
        return primary
    }

    /**
     * Fetches live CoinGecko fiat exchange rates for 1 USDC.
     */
    suspend fun fetchUsdcFiatRates(): Result<Map<String, Double>> = withContext(Dispatchers.IO) {
        runCatching {
            val vs = SolanaTokens.supportedFiatCurrencies
                .map { it.geckoKey }
                .distinct()
                .joinToString(",")
            val resp = callCoinGecko { api ->
                api.getSimplePrice(ids = "usd-coin", vsCurrencies = vs, include24hChange = false)
            }
            if (!resp.isSuccessful) error("CoinGecko HTTP ${resp.code()}")
            val root = JSONObject(resp.body()?.string().orEmpty())
            val usdcObj = root.optJSONObject("usd-coin") ?: error("Missing usd-coin rate")
            val result = mutableMapOf<String, Double>()
            SolanaTokens.supportedFiatCurrencies.forEach { option ->
                val v = usdcObj.optDouble(option.geckoKey, Double.NaN)
                if (!v.isNaN() && v > 0) {
                    result[option.code] = v
                }
            }
            result["USDC"] = 1.0
            if (result["USD"] == null) result["USD"] = 1.0
            result
        }
    }

    /**
     * Fetches a live Jupiter Swap v1 quote using JUPITER_API_KEY.
     */
    suspend fun fetchJupiterQuote(
        inputMint: String,
        inputDecimals: Int,
        outputMint: String,
        outputDecimals: Int,
        amountUi: Double,
        slippageBps: Int = 50
    ): Result<JupiterQuote> = withContext(Dispatchers.IO) {
        runCatching {
            if (amountUi <= 0.0) error("Amount must be greater than zero.")
            if (inputMint == outputMint) error("Input and output token must be different.")
            val atomic = (amountUi * 10.0.pow(inputDecimals.toDouble())).roundToLong().coerceAtLeast(1L)
            val resp = jupiterSwapApi.getQuote(
                inputMint = inputMint,
                outputMint = outputMint,
                amountAtomic = atomic.toString(),
                slippageBps = slippageBps,
                apiKey = ApiConfig.jupiterApiKey
            )
            if (!resp.isSuccessful) {
                val errBody = resp.errorBody()?.string().orEmpty().take(120)
                if (resp.code() == 401 || resp.code() == 403) {
                    error("Jupiter API key required or invalid. Set JUPITER_API_KEY in your .env file.")
                }
                error("Jupiter quote failed (HTTP ${resp.code()}): $errBody")
            }
            val raw = resp.body()?.string() ?: error("Empty Jupiter quote response")
            val obj = JSONObject(raw)
            val outAtomicStr = obj.optString("outAmount").ifBlank { error("Missing outAmount") }
            val outAtomic = outAtomicStr.toDoubleOrNull() ?: 0.0
            val outUi = outAtomic / 10.0.pow(outputDecimals.toDouble())
            val priceImpact = obj.optString("priceImpactPct").toDoubleOrNull()?.let { it * 100.0 }
            val routePlan = obj.optJSONArray("routePlan")
            val dexLabels = mutableListOf<String>()
            if (routePlan != null) {
                for (i in 0 until routePlan.length()) {
                    val label = routePlan.optJSONObject(i)
                        ?.optJSONObject("swapInfo")
                        ?.optString("label")
                        ?.takeIf { it.isNotBlank() }
                    if (label != null && label !in dexLabels) dexLabels += label
                }
            }
            JupiterQuote(
                inputMint = inputMint,
                outputMint = outputMint,
                inAmountAtomic = atomic.toString(),
                outAmountAtomic = outAtomicStr,
                outAmountUi = outUi,
                priceImpactPct = priceImpact,
                routeLabel = dexLabels.take(2).joinToString(" → ").ifEmpty { "Jupiter v1" },
                slippageBps = slippageBps,
                rawQuoteJson = raw
            )
        }
    }

    /**
     * Builds a serialized unsigned base64 swap transaction via Jupiter Swap v1 `/swap`.
     * If `destinationOwnerAddress` is provided (Any Token Pay -> USDC settlement), resolves
     * the recipient's existing SPL token account for `outputMint` so the swap settles directly to them.
     */
    suspend fun buildJupiterSwapTransaction(
        quote: JupiterQuote,
        userPublicKey: String,
        destinationOwnerAddress: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val destTokenAccount = if (!destinationOwnerAddress.isNullOrBlank() &&
                destinationOwnerAddress != userPublicKey
            ) {
                findOwnerTokenAccount(destinationOwnerAddress, quote.outputMint)
            } else null

            val payload = JSONObject().apply {
                put("userPublicKey", userPublicKey)
                put("quoteResponse", JSONObject(quote.rawQuoteJson))
                put("wrapAndUnwrapSol", true)
                put("dynamicComputeUnitLimit", true)
                put("prioritizationFeeLamports", "auto")
                if (!destTokenAccount.isNullOrBlank()) {
                    put("destinationTokenAccount", destTokenAccount)
                }
            }
            val resp = jupiterSwapApi.buildSwapTransaction(
                body = payload.toString().toRequestBody(jsonMediaType),
                apiKey = ApiConfig.jupiterApiKey
            )
            if (!resp.isSuccessful) {
                if (resp.code() == 401 || resp.code() == 403) {
                    error("Jupiter API key required or invalid. Set JUPITER_API_KEY in your .env file.")
                }
                val errBody = resp.errorBody()?.string().orEmpty().take(120)
                error("Jupiter swap build failed (HTTP ${resp.code()}): $errBody")
            }
            val root = JSONObject(resp.body()?.string().orEmpty())
            root.optString("swapTransaction").takeIf { it.isNotBlank() }
                ?: error("Jupiter did not return a swapTransaction")
        }
    }

    /**
     * Performs full token risk analysis using CoinGecko Pro (or public fallback) + Solana RPC (Alchemy/Helius).
     */
    suspend fun analyzeToken(mintAddress: String): Result<TokenRiskReport> = withContext(Dispatchers.IO) {
        runCatching {
            coroutineScope {
                val onChainDeferred = async { fetchOnChainTokenPools(mintAddress) }
                val coinGeckoDeferred = async { fetchCoinGeckoContractInfo(mintAddress) }
                val rpcMintDeferred = async { fetchSolanaMintAuthorities(mintAddress) }
                val rpcHoldersDeferred = async { fetchTopHolderConcentration(mintAddress) }

                val gt = onChainDeferred.await()
                val cg = coinGeckoDeferred.await()
                val mintInfo = rpcMintDeferred.await()
                val holders = rpcHoldersDeferred.await()

                val known = SolanaTokens.byMint[mintAddress]

                if (gt == null && cg == null && mintInfo == null && known == null) {
                    error("Token not found on CoinGecko or Solana Mainnet. Verify the mint address and network connection.")
                }

                val symbol = (gt?.symbol ?: cg?.symbol ?: known?.symbol ?: Formatters.shortenAddress(mintAddress, 3, 2))
                    .uppercase()
                val name = gt?.name ?: cg?.name ?: known?.name ?: "Unknown Solana Token"
                val decimals = mintInfo?.decimals ?: gt?.decimals ?: known?.decimals ?: 6
                val logoUrl = cg?.logoUrl ?: gt?.logoUrl
                val priceUsd = gt?.priceUsd ?: cg?.priceUsd
                val change24h = gt?.priceChange24hPct ?: cg?.priceChange24hPct
                val liquidityUsd = gt?.liquidityUsd
                val volume24h = gt?.volume24hUsd ?: cg?.volume24hUsd
                val fdvUsd = gt?.fdvUsd ?: cg?.fdvUsd
                val marketCapUsd = cg?.marketCapUsd ?: gt?.marketCapUsd

                val totalSupply = mintInfo?.uiSupply
                val topHolderPct = if (holders != null && totalSupply != null && totalSupply > 0.0) {
                    (holders.largestUiAmount / totalSupply * 100.0).coerceIn(0.0, 100.0)
                } else null
                val top10Pct = if (holders != null && totalSupply != null && totalSupply > 0.0) {
                    (holders.top10SumUiAmount / totalSupply * 100.0).coerceIn(0.0, 100.0)
                } else null

                val mintAuth = mintInfo?.mintAuthority ?: AuthorityStatus.UNKNOWN
                val freezeAuth = mintInfo?.freezeAuthority ?: AuthorityStatus.UNKNOWN

                val eval = RiskAnalyzer.evaluate(
                    mintAddress = mintAddress,
                    symbol = symbol,
                    liquidityUsd = liquidityUsd,
                    fdvUsd = fdvUsd,
                    priceChange24hPct = change24h,
                    mintAuthority = mintAuth,
                    freezeAuthority = freezeAuth,
                    topHolderPct = topHolderPct,
                    top10HoldersPct = top10Pct
                )

                val sources = buildList {
                    if (gt != null || cg != null) {
                        add(if (ApiConfig.isCoinGeckoProConfigured) "CoinGecko Pro" else "CoinGecko")
                    }
                    if (mintInfo != null || holders != null) {
                        add(ApiConfig.rpcProviderLabel)
                    }
                }.ifEmpty { listOf("Limited offline data") }

                val report = TokenRiskReport(
                    mintAddress = mintAddress,
                    symbol = symbol,
                    name = name,
                    decimals = decimals,
                    logoUrl = logoUrl,
                    priceUsd = priceUsd,
                    priceChange24hPct = change24h,
                    liquidityUsd = liquidityUsd,
                    volume24hUsd = volume24h,
                    fdvUsd = fdvUsd,
                    marketCapUsd = marketCapUsd,
                    poolName = gt?.poolName,
                    poolAddress = gt?.poolAddress,
                    dexName = gt?.dexName,
                    mintAuthorityStatus = mintAuth,
                    freezeAuthorityStatus = freezeAuth,
                    topHolderPct = topHolderPct,
                    top10HoldersPct = top10Pct,
                    riskLevel = eval.level,
                    riskScore = eval.score,
                    riskExplanation = eval.explanation,
                    factors = eval.factors,
                    dataSourceNote = "Live data: ${sources.joinToString(" + ")}",
                    scannedAt = System.currentTimeMillis()
                )

                recentScanDao.upsertScan(
                    RecentScanEntity(
                        mintAddress = report.mintAddress,
                        symbol = report.symbol,
                        name = report.name,
                        logoUrl = report.logoUrl,
                        priceUsd = report.priceUsd,
                        priceChange24hPct = report.priceChange24hPct,
                        liquidityUsd = report.liquidityUsd,
                        volume24hUsd = report.volume24hUsd,
                        fdvUsd = report.fdvUsd,
                        marketCapUsd = report.marketCapUsd,
                        poolName = report.poolName,
                        dexName = report.dexName,
                        mintAuthorityStatus = report.mintAuthorityStatus.name,
                        freezeAuthorityStatus = report.freezeAuthorityStatus.name,
                        topHolderPct = report.topHolderPct,
                        top10HoldersPct = report.top10HoldersPct,
                        riskLevel = report.riskLevel.name,
                        riskScore = report.riskScore,
                        riskExplanation = report.riskExplanation,
                        scannedAt = report.scannedAt
                    )
                )

                if (watchlistDao.isWatchlisted(report.mintAddress)) {
                    watchlistDao.updateWatchlistSnapshot(
                        mintAddress = report.mintAddress,
                        priceUsd = report.priceUsd,
                        change24h = report.priceChange24hPct,
                        liquidityUsd = report.liquidityUsd,
                        riskLevel = report.riskLevel.name
                    )
                }

                report
            }
        }
    }

    /**
     * Fetches real SOL & SPL token balances via Alchemy/Helius/Mainnet RPC priced with CoinGecko.
     */
    suspend fun fetchWalletHoldings(ownerAddress: String): Result<List<WalletHolding>> = withContext(Dispatchers.IO) {
        runCatching {
            coroutineScope {
                val solDeferred = async { fetchSolBalance(ownerAddress) }
                val splDeferred = async { fetchSplTokenBalances(ownerAddress) }

                val solBalance = solDeferred.await()
                val splRaw = splDeferred.await()

                val allMints = (listOf(SolanaTokens.SOL_MINT) + splRaw.map { it.mint }).distinct()
                val prices = fetchTokenUsdPrices(allMints)

                val holdings = mutableListOf<WalletHolding>()
                val solPrice = prices[SolanaTokens.SOL_MINT] ?: 0.0
                holdings += WalletHolding(
                    mintAddress = SolanaTokens.SOL_MINT,
                    symbol = "SOL",
                    name = "Solana",
                    balance = solBalance,
                    decimals = 9,
                    priceUsd = solPrice,
                    valueUsd = solBalance * solPrice
                )

                splRaw.forEach { acc ->
                    if (acc.uiAmount > 0.0) {
                        val known = SolanaTokens.byMint[acc.mint]
                        val price = when (acc.mint) {
                            SolanaTokens.USDC_MINT, SolanaTokens.USDT_MINT -> prices[acc.mint] ?: 1.0
                            else -> prices[acc.mint] ?: 0.0
                        }
                        holdings += WalletHolding(
                            mintAddress = acc.mint,
                            symbol = known?.symbol ?: Formatters.shortenAddress(acc.mint, 3, 2),
                            name = known?.name ?: "SPL Token",
                            balance = acc.uiAmount,
                            decimals = acc.decimals,
                            priceUsd = price,
                            valueUsd = acc.uiAmount * price
                        )
                    }
                }

                holdings.sortedByDescending { it.valueUsd }
            }
        }
    }

    suspend fun toggleWatchlist(report: TokenRiskReport): Boolean {
        val exists = watchlistDao.isWatchlisted(report.mintAddress)
        if (exists) {
            watchlistDao.removeWatchlistItem(report.mintAddress)
            return false
        } else {
            watchlistDao.upsertWatchlistItem(
                WatchlistEntity(
                    mintAddress = report.mintAddress,
                    symbol = report.symbol,
                    name = report.name,
                    logoUrl = report.logoUrl,
                    priceUsd = report.priceUsd,
                    priceChange24hPct = report.priceChange24hPct,
                    liquidityUsd = report.liquidityUsd,
                    riskLevel = report.riskLevel.name
                )
            )
            return true
        }
    }

    suspend fun removeFromWatchlist(mintAddress: String) {
        watchlistDao.removeWatchlistItem(mintAddress)
    }

    suspend fun clearRecentScans() {
        recentScanDao.clearAllScans()
    }

    suspend fun recordPayment(
        direction: PaymentDirection,
        amountDisplay: Double,
        currency: String,
        usdcSettlementAmount: Double,
        payTokenSymbol: String,
        recipientAddress: String,
        merchantLabel: String?,
        memo: String?,
        solanaPayUri: String,
        status: PaymentStatus,
        txSignature: String? = null
    ): Long {
        return paymentRecordDao.insertPayment(
            PaymentRecordEntity(
                direction = direction.name,
                amountDisplay = amountDisplay,
                currency = currency,
                usdcSettlementAmount = usdcSettlementAmount,
                payTokenSymbol = payTokenSymbol,
                recipientAddress = recipientAddress,
                merchantLabel = merchantLabel?.takeIf { it.isNotBlank() },
                memo = memo?.takeIf { it.isNotBlank() },
                solanaPayUri = solanaPayUri,
                status = status.name,
                txSignature = txSignature
            )
        )
    }

    suspend fun markPaymentStatus(id: Long, status: PaymentStatus) {
        paymentRecordDao.updateStatus(id, status.name)
    }

    suspend fun fetchTokenPriceUsd(mintAddress: String): Double? = withContext(Dispatchers.IO) {
        if (mintAddress == SolanaTokens.USDC_MINT || mintAddress == SolanaTokens.USDT_MINT) return@withContext 1.0
        val prices = fetchTokenUsdPrices(listOf(mintAddress))
        prices[mintAddress] ?: fetchOnChainTokenPools(mintAddress)?.priceUsd
    }

    // Internal API Parsing Helpers

    private data class GeckoTerminalData(
        val symbol: String?,
        val name: String?,
        val decimals: Int?,
        val logoUrl: String?,
        val priceUsd: Double?,
        val priceChange24hPct: Double?,
        val liquidityUsd: Double?,
        val volume24hUsd: Double?,
        val fdvUsd: Double?,
        val marketCapUsd: Double?,
        val poolName: String?,
        val poolAddress: String?,
        val dexName: String?
    )

    private data class CoinGeckoData(
        val symbol: String?,
        val name: String?,
        val logoUrl: String?,
        val priceUsd: Double?,
        val priceChange24hPct: Double?,
        val volume24hUsd: Double?,
        val fdvUsd: Double?,
        val marketCapUsd: Double?
    )

    private data class RpcMintData(
        val mintAuthority: AuthorityStatus,
        val freezeAuthority: AuthorityStatus,
        val uiSupply: Double?,
        val decimals: Int
    )

    private data class RpcHoldersData(
        val largestUiAmount: Double,
        val top10SumUiAmount: Double
    )

    private data class RawSplAccount(
        val mint: String,
        val uiAmount: Double,
        val decimals: Int
    )

    private suspend fun fetchOnChainTokenPools(mint: String): GeckoTerminalData? {
        // Prefer CoinGecko Pro On-Chain endpoint when CG_API_KEY is configured
        val rawBody = runCatching {
            if (ApiConfig.isCoinGeckoProConfigured) {
                val proResp = coinGeckoProApi.getOnChainSolanaTokenWithPools(mint)
                if (proResp.isSuccessful) {
                    proResp.body()?.string()?.takeIf { it.isNotBlank() }?.let { return@runCatching it }
                }
            }
            val gtResp = geckoTerminalApi.getSolanaTokenWithPools(mint)
            if (gtResp.isSuccessful) gtResp.body()?.string() else null
        }.getOrNull() ?: return null

        return runCatching {
            val root = JSONObject(rawBody)
            val data = root.optJSONObject("data") ?: return@runCatching null
            val attrs = data.optJSONObject("attributes") ?: return@runCatching null

            val included = root.optJSONArray("included")
            var bestPoolName: String? = null
            var bestPoolAddr: String? = null
            var bestDex: String? = null
            var bestPoolLiquidity: Double? = null
            var bestPoolChange24h: Double? = null

            if (included != null && included.length() > 0) {
                for (i in 0 until included.length()) {
                    val item = included.optJSONObject(i) ?: continue
                    if (item.optString("type") == "pool") {
                        val pAttrs = item.optJSONObject("attributes") ?: continue
                        val reserve = pAttrs.optString("reserve_in_usd").toDoubleOrNull()
                        if (bestPoolLiquidity == null || (reserve != null && reserve > bestPoolLiquidity)) {
                            bestPoolLiquidity = reserve
                            bestPoolName = pAttrs.optString("name").takeIf { it.isNotBlank() }
                            bestPoolAddr = pAttrs.optString("address").takeIf { it.isNotBlank() }
                            bestPoolChange24h = pAttrs.optJSONObject("price_change_percentage")
                                ?.optString("h24")
                                ?.toDoubleOrNull()
                            bestDex = item.optJSONObject("relationships")
                                ?.optJSONObject("dex")
                                ?.optJSONObject("data")
                                ?.optString("id")
                                ?.replace("-", " ")
                                ?.replaceFirstChar { it.uppercase() }
                        }
                    }
                }
            }

            val totalReserve = attrs.optString("total_reserve_in_usd").toDoubleOrNull() ?: bestPoolLiquidity
            val vol24h = attrs.optJSONObject("volume_usd")?.optString("h24")?.toDoubleOrNull()

            GeckoTerminalData(
                symbol = attrs.optString("symbol").takeIf { it.isNotBlank() },
                name = attrs.optString("name").takeIf { it.isNotBlank() },
                decimals = if (attrs.has("decimals") && !attrs.isNull("decimals")) attrs.optInt("decimals") else null,
                logoUrl = attrs.optString("image_url").takeIf { it.isNotBlank() && !it.contains("missing") },
                priceUsd = attrs.optString("price_usd").toDoubleOrNull(),
                priceChange24hPct = bestPoolChange24h,
                liquidityUsd = totalReserve,
                volume24hUsd = vol24h,
                fdvUsd = attrs.optString("fdv_usd").toDoubleOrNull(),
                marketCapUsd = attrs.optString("market_cap_usd").toDoubleOrNull(),
                poolName = bestPoolName,
                poolAddress = bestPoolAddr,
                dexName = bestDex
            )
        }.getOrNull()
    }

    private suspend fun fetchCoinGeckoContractInfo(mint: String): CoinGeckoData? {
        return runCatching {
            val resp = callCoinGecko { api -> api.getSolanaTokenDetails(mint) }
            if (!resp.isSuccessful) return@runCatching null
            val body = resp.body()?.string() ?: return@runCatching null
            val root = JSONObject(body)
            val md = root.optJSONObject("market_data")
            CoinGeckoData(
                symbol = root.optString("symbol").takeIf { it.isNotBlank() },
                name = root.optString("name").takeIf { it.isNotBlank() },
                logoUrl = root.optJSONObject("image")?.optString("large")?.takeIf { it.isNotBlank() },
                priceUsd = md?.optJSONObject("current_price")?.optDouble("usd")?.takeIf { !it.isNaN() },
                priceChange24hPct = md?.optDouble("price_change_percentage_24h")?.takeIf { !it.isNaN() },
                volume24hUsd = md?.optJSONObject("total_volume")?.optDouble("usd")?.takeIf { !it.isNaN() },
                fdvUsd = md?.optJSONObject("fully_diluted_valuation")?.optDouble("usd")?.takeIf { !it.isNaN() },
                marketCapUsd = md?.optJSONObject("market_cap")?.optDouble("usd")?.takeIf { !it.isNaN() }
            )
        }.getOrNull()
    }

    private suspend fun fetchSolanaMintAuthorities(mint: String): RpcMintData? {
        return runCatching {
            val payload = JSONObject().apply {
                put("jsonrpc", "2.0")
                put("id", 1)
                put("method", "getAccountInfo")
                put("params", JSONArray().apply {
                    put(mint)
                    put(JSONObject().put("encoding", "jsonParsed"))
                })
            }
            val root = postSolanaRpc(payload) ?: return@runCatching null
            val info = root.optJSONObject("result")
                ?.optJSONObject("value")
                ?.optJSONObject("data")
                ?.optJSONObject("parsed")
                ?.optJSONObject("info") ?: return@runCatching null

            val mintAuth = if (info.isNull("mintAuthority") || info.optString("mintAuthority").isBlank()) {
                AuthorityStatus.REVOKED
            } else {
                AuthorityStatus.ACTIVE
            }
            val freezeAuth = if (info.isNull("freezeAuthority") || info.optString("freezeAuthority").isBlank()) {
                AuthorityStatus.REVOKED
            } else {
                AuthorityStatus.ACTIVE
            }
            val supplyRaw = info.optString("supply").toDoubleOrNull()
            val decimals = info.optInt("decimals", 6)
            val uiSupply = if (supplyRaw != null) supplyRaw / 10.0.pow(decimals.toDouble()) else null

            RpcMintData(mintAuth, freezeAuth, uiSupply, decimals)
        }.getOrNull()
    }

    private suspend fun fetchTopHolderConcentration(mint: String): RpcHoldersData? {
        return runCatching {
            val payload = JSONObject().apply {
                put("jsonrpc", "2.0")
                put("id", 2)
                put("method", "getTokenLargestAccounts")
                put("params", JSONArray().apply { put(mint) })
            }
            val root = postSolanaRpc(payload) ?: return@runCatching null
            val list = root.optJSONObject("result")?.optJSONArray("value") ?: return@runCatching null
            if (list.length() == 0) return@runCatching null
            val amounts = mutableListOf<Double>()
            for (i in 0 until list.length()) {
                val obj = list.optJSONObject(i) ?: continue
                val ui = obj.optDouble("uiAmount", obj.optString("uiAmountString").toDoubleOrNull() ?: 0.0)
                if (!ui.isNaN() && ui > 0) amounts += ui
            }
            if (amounts.isEmpty()) return@runCatching null
            RpcHoldersData(
                largestUiAmount = amounts.first(),
                top10SumUiAmount = amounts.take(10).sum()
            )
        }.getOrNull()
    }

    private suspend fun fetchSolBalance(owner: String): Double {
        return runCatching {
            val payload = JSONObject().apply {
                put("jsonrpc", "2.0")
                put("id", 3)
                put("method", "getBalance")
                put("params", JSONArray().apply { put(owner) })
            }
            val root = postSolanaRpc(payload) ?: return@runCatching 0.0
            val lamports = root.optJSONObject("result")?.optLong("value", 0L) ?: 0L
            lamports / 1_000_000_000.0
        }.getOrDefault(0.0)
    }

    private suspend fun fetchSplTokenBalances(owner: String): List<RawSplAccount> {
        return runCatching {
            val payload = JSONObject().apply {
                put("jsonrpc", "2.0")
                put("id", 4)
                put("method", "getTokenAccountsByOwner")
                put("params", JSONArray().apply {
                    put(owner)
                    put(JSONObject().put("programId", "TokenkegQfeZyiNwAJbNbGKPFXCWuBvf9Ss623VQ5DA"))
                    put(JSONObject().put("encoding", "jsonParsed"))
                })
            }
            val root = postSolanaRpc(payload) ?: return@runCatching emptyList()
            val arr = root.optJSONObject("result")?.optJSONArray("value") ?: return@runCatching emptyList()
            val results = mutableListOf<RawSplAccount>()
            for (i in 0 until arr.length()) {
                val info = arr.optJSONObject(i)
                    ?.optJSONObject("account")
                    ?.optJSONObject("data")
                    ?.optJSONObject("parsed")
                    ?.optJSONObject("info") ?: continue
                val mint = info.optString("mint").takeIf { it.isNotBlank() } ?: continue
                val tokenAmount = info.optJSONObject("tokenAmount") ?: continue
                val ui = tokenAmount.optDouble("uiAmount", 0.0)
                val dec = tokenAmount.optInt("decimals", 6)
                if (!ui.isNaN() && ui > 0.0) {
                    results += RawSplAccount(mint, ui, dec)
                }
            }
            results
        }.getOrDefault(emptyList())
    }

    private suspend fun findOwnerTokenAccount(owner: String, mint: String): String? {
        return runCatching {
            val payload = JSONObject().apply {
                put("jsonrpc", "2.0")
                put("id", 5)
                put("method", "getTokenAccountsByOwner")
                put("params", JSONArray().apply {
                    put(owner)
                    put(JSONObject().put("mint", mint))
                    put(JSONObject().put("encoding", "jsonParsed"))
                })
            }
            val root = postSolanaRpc(payload) ?: return@runCatching null
            val arr = root.optJSONObject("result")?.optJSONArray("value") ?: return@runCatching null
            arr.optJSONObject(0)?.optString("pubkey")?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    private suspend fun fetchTokenUsdPrices(mints: List<String>): Map<String, Double> {
        if (mints.isEmpty()) return emptyMap()
        return runCatching {
            val map = mutableMapOf<String, Double>()
            if (SolanaTokens.SOL_MINT in mints) {
                val solResp = callCoinGecko { it.getSimplePrice("solana", "usd", false) }
                if (solResp.isSuccessful) {
                    val obj = JSONObject(solResp.body()?.string().orEmpty())
                    val p = obj.optJSONObject("solana")?.optDouble("usd", Double.NaN) ?: Double.NaN
                    if (!p.isNaN()) map[SolanaTokens.SOL_MINT] = p
                }
            }
            val splMints = mints.filter { it != SolanaTokens.SOL_MINT }.take(25)
            if (splMints.isNotEmpty()) {
                val resp = callCoinGecko { it.getSolanaTokenPrices(splMints.joinToString(",")) }
                if (resp.isSuccessful) {
                    val obj = JSONObject(resp.body()?.string().orEmpty())
                    splMints.forEach { m ->
                        val p = obj.optJSONObject(m)?.optDouble("usd", Double.NaN)
                            ?: obj.optJSONObject(m.lowercase())?.optDouble("usd", Double.NaN)
                            ?: Double.NaN
                        if (!p.isNaN() && p > 0) map[m] = p
                    }
                }
            }
            map
        }.getOrDefault(emptyMap())
    }
}
