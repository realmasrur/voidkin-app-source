package world.voidkin.app.data.model

enum class RiskLevel(val label: String) {
    LOW("Low Risk"),
    MEDIUM("Medium Risk"),
    HIGH("High Risk")
}

enum class AuthorityStatus(val label: String) {
    REVOKED("Revoked"),
    ACTIVE("Active"),
    UNKNOWN("Unavailable")
}

enum class PaymentDirection(val label: String) {
    REQUESTED("Requested"),
    SENT("Sent"),
    RECEIVED("Received")
}

enum class PaymentStatus(val label: String) {
    PENDING("Pending"),
    SUBMITTED("Wallet Opened"),
    CONFIRMED("Confirmed")
}

data class QuickToken(
    val symbol: String,
    val name: String,
    val mintAddress: String,
    val decimals: Int,
    val coinGeckoId: String? = null
)

object SolanaTokens {
    const val SOL_MINT = "So11111111111111111111111111111111111111112"
    const val USDC_MINT = "EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v"
    const val USDT_MINT = "Es9vMFrzaCERmJfrF4H2FYD4KCoNkY11McCe8BenwNYB"
    const val JUP_MINT = "JUPyiwrYJFskUPiHa7hkeR8VUtAeFoSYbKedZNsDvCN"
    const val BONK_MINT = "DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263"
    const val WIF_MINT = "EKpQGSJtjMFqKZ9KQanSqYXRcF8fBopzLHYxdM65zcjm"
    const val RAY_MINT = "4k3Dyjzvzp8eMZWUXbBCjEvwSkkk59S5iCNLY3QrkX6R"
    const val SKR_MINT = "SKRbvo6Gf7GondiT3BbTfuRDPqLWei4j2Qy2NPGZhW3"

    val quickSelectTokens: List<QuickToken> = listOf(
        QuickToken("SKR", "Seeker", SKR_MINT, 6, "seeker"),
        QuickToken("JUP", "Jupiter", JUP_MINT, 6, "jupiter-exchange-solana"),
        QuickToken("BONK", "Bonk", BONK_MINT, 5, "bonk"),
        QuickToken("USDC", "USD Coin", USDC_MINT, 6, "usd-coin"),
        QuickToken("SOL", "Wrapped SOL", SOL_MINT, 9, "solana"),
        QuickToken("WIF", "dogwifhat", WIF_MINT, 6, "dogwifhat"),
        QuickToken("RAY", "Raydium", RAY_MINT, 6, "raydium")
    )

    val byMint: Map<String, QuickToken> = quickSelectTokens.associateBy { it.mintAddress }

    val supportedFiatCurrencies: List<CurrencyOption> = listOf(
        CurrencyOption("USD", "$", "US Dollar", "usd"),
        CurrencyOption("USDC", "$", "USD Coin", "usd"),
        CurrencyOption("EUR", "€", "Euro", "eur"),
        CurrencyOption("GBP", "£", "British Pound", "gbp"),
        CurrencyOption("JPY", "¥", "Japanese Yen", "jpy"),
        CurrencyOption("CAD", "C$", "Canadian Dollar", "cad"),
        CurrencyOption("AUD", "A$", "Australian Dollar", "aud"),
        CurrencyOption("CHF", "Fr", "Swiss Franc", "chf"),
        CurrencyOption("SGD", "S$", "Singapore Dollar", "sgd")
    )
}

data class CurrencyOption(
    val code: String,
    val symbol: String,
    val name: String,
    val geckoKey: String
)

data class RiskFactor(
    val title: String,
    val detail: String,
    val severity: RiskLevel
)

data class TokenRiskReport(
    val mintAddress: String,
    val symbol: String,
    val name: String,
    val decimals: Int = 6,
    val logoUrl: String?,
    val priceUsd: Double?,
    val priceChange24hPct: Double?,
    val liquidityUsd: Double?,
    val volume24hUsd: Double?,
    val fdvUsd: Double?,
    val marketCapUsd: Double?,
    val poolName: String?,
    val poolAddress: String?,
    val dexName: String?,
    val mintAuthorityStatus: AuthorityStatus,
    val freezeAuthorityStatus: AuthorityStatus,
    val topHolderPct: Double?,
    val top10HoldersPct: Double?,
    val riskLevel: RiskLevel,
    val riskScore: Int, // 0 (safest) - 100 (highest risk)
    val riskExplanation: String,
    val factors: List<RiskFactor>,
    val dataSourceNote: String,
    val scannedAt: Long = System.currentTimeMillis()
)

data class JupiterQuote(
    val inputMint: String,
    val outputMint: String,
    val inAmountAtomic: String,
    val outAmountAtomic: String,
    val outAmountUi: Double,
    val priceImpactPct: Double?,
    val routeLabel: String,
    val slippageBps: Int,
    val rawQuoteJson: String
)

data class WalletHolding(
    val mintAddress: String,
    val symbol: String,
    val name: String,
    val balance: Double,
    val decimals: Int,
    val priceUsd: Double,
    val valueUsd: Double,
    val logoUrl: String? = null
)

data class UserProfile(
    val name: String = "Seeker Explorer",
    val avatarUri: String? = null,
    val avatarPreset: Int = 0,
    val preferUsdcSettlement: Boolean = true,
    val priceLiquidityAlerts: Boolean = true,
    val hapticFeedback: Boolean = true,
    val defaultCurrency: String = "USD",
    val walletAddress: String? = null,
    val walletProvider: String? = null,
    val walletAuthToken: String? = null,
    val isWatchOnly: Boolean = false
)

data class ParsedSolanaPayRequest(
    val recipient: String,
    val amount: Double? = null,
    val splTokenMint: String? = null,
    val label: String? = null,
    val message: String? = null,
    val memo: String? = null,
    val rawUri: String
)

data class InstalledWalletInfo(
    val name: String,
    val packageName: String,
    val isSeekerNative: Boolean = false,
    val supportsMwa: Boolean = true
)
