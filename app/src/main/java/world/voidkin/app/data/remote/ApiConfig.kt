package world.voidkin.app.data.remote

import world.voidkin.app.BuildConfig

/** API keys come from `.env` via BuildConfig; the template placeholder values count as "not set". */
object ApiConfig {
    private const val CG_PLACEHOLDER = "MY_COINGECKO_PRO_API_KEY"
    private const val RPC_PLACEHOLDER = "MY_SOLANA_RPC_URL"
    private const val JUP_PLACEHOLDER = "MY_JUPITER_API_KEY"

    const val PUBLIC_SOLANA_RPC = "https://api.mainnet-beta.solana.com"
    const val COINGECKO_PRO_BASE_URL = "https://pro-api.coingecko.com/api/v3/"
    const val COINGECKO_PUBLIC_BASE_URL = "https://api.coingecko.com/api/v3/"
    const val GECKOTERMINAL_BASE_URL = "https://api.geckoterminal.com/api/v2/"
    const val JUPITER_SWAP_V1_BASE_URL = "https://api.jup.ag/swap/v1/"

    val coinGeckoApiKey: String?
        get() = BuildConfig.CG_API_KEY
            .trim()
            .takeIf { it.isNotEmpty() && it != CG_PLACEHOLDER }

    val customSolanaRpcUrl: String?
        get() = BuildConfig.SOLANA_RPC_URL
            .trim()
            .takeIf {
                it.isNotEmpty() &&
                    it != RPC_PLACEHOLDER &&
                    (it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true))
            }

    val activeSolanaRpcUrl: String
        get() = customSolanaRpcUrl ?: PUBLIC_SOLANA_RPC

    val jupiterApiKey: String?
        get() = BuildConfig.JUPITER_API_KEY
            .trim()
            .takeIf { it.isNotEmpty() && it != JUP_PLACEHOLDER }

    val isCoinGeckoProConfigured: Boolean get() = coinGeckoApiKey != null
    val isCustomRpcConfigured: Boolean get() = customSolanaRpcUrl != null
    val isJupiterConfigured: Boolean get() = jupiterApiKey != null

    val rpcProviderLabel: String
        get() {
            val url = customSolanaRpcUrl ?: return "Public Solana RPC"
            return when {
                url.contains("alchemy", ignoreCase = true) -> "Alchemy RPC"
                url.contains("helius", ignoreCase = true) -> "Helius RPC"
                url.contains("quicknode", ignoreCase = true) -> "QuickNode RPC"
                url.contains("triton", ignoreCase = true) -> "Triton RPC"
                else -> "Custom Mainnet RPC"
            }
        }
}
