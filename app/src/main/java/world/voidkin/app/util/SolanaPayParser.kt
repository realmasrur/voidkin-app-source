package world.voidkin.app.util

import android.net.Uri
import world.voidkin.app.data.model.ParsedSolanaPayRequest
import world.voidkin.app.data.model.SolanaTokens
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

sealed interface ScanInputResult {
    data class TokenMint(val mintAddress: String) : ScanInputResult
    data class SolanaPay(val request: ParsedSolanaPayRequest) : ScanInputResult
    data class Invalid(val reason: String) : ScanInputResult
}

object SolanaPayParser {
    private val BASE58_REGEX = Regex("^[1-9A-HJ-NP-Za-km-z]{32,44}$")
    private val BASE58_EMBEDDED = Regex("[1-9A-HJ-NP-Za-km-z]{32,44}")

    fun isValidSolanaAddress(input: String): Boolean {
        return BASE58_REGEX.matches(input.trim())
    }

    fun parseScanInput(raw: String): ScanInputResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return ScanInputResult.Invalid("Paste a Solana token address, URL, or Solana Pay link.")
        }

        // Direct Solana Base58 address
        if (isValidSolanaAddress(trimmed)) {
            return ScanInputResult.TokenMint(trimmed)
        }

        // Quick symbol match (e.g. user typed "JUP" or "SKR")
        SolanaTokens.quickSelectTokens.firstOrNull {
            it.symbol.equals(trimmed, ignoreCase = true)
        }?.let {
            return ScanInputResult.TokenMint(it.mintAddress)
        }

        // Solana Pay URI: solana:<recipient>?amount=...&spl-token=...&label=...&memo=...
        if (trimmed.startsWith("solana:", ignoreCase = true)) {
            val parsed = parseSolanaPayUri(trimmed)
            if (parsed != null) {
                return ScanInputResult.SolanaPay(parsed)
            }
            return ScanInputResult.Invalid("Unrecognized Solana Pay URI format.")
        }

        // Web URLs (DexScreener, Birdeye, Solscan, Pump.fun, Jupiter, CoinGecko, GeckoTerminal)
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            val uri = runCatching { Uri.parse(trimmed) }.getOrNull()
            // Check query params first (e.g. ?inputMint=... or ?outputMint=... or ?token=...)
            val queryCandidate = listOf("outputMint", "mint", "token", "address", "contract")
                .firstNotNullOfOrNull { key -> uri?.getQueryParameter(key) }
                ?.trim()
            if (queryCandidate != null && isValidSolanaAddress(queryCandidate)) {
                return ScanInputResult.TokenMint(queryCandidate)
            }
            // Check path segments from end to start (usually token address is near the end)
            val segments = uri?.pathSegments.orEmpty().asReversed()
            for (seg in segments) {
                val cleaned = seg.substringAfter("-").trim()
                if (isValidSolanaAddress(seg)) {
                    return ScanInputResult.TokenMint(seg)
                }
                if (isValidSolanaAddress(cleaned)) {
                    return ScanInputResult.TokenMint(cleaned)
                }
            }
        }

        // Fallback: extract embedded Base58 string if user pasted text containing an address
        val match = BASE58_EMBEDDED.find(trimmed)?.value
        if (match != null && isValidSolanaAddress(match)) {
            return ScanInputResult.TokenMint(match)
        }

        return ScanInputResult.Invalid("Could not find a valid Solana address (32–44 Base58 characters).")
    }

    fun parseSolanaPayUri(rawUri: String): ParsedSolanaPayRequest? {
        val trimmed = rawUri.trim()
        if (!trimmed.startsWith("solana:", ignoreCase = true)) return null
        val afterScheme = trimmed.substringAfter(":").removePrefix("//")
        val recipient = afterScheme.substringBefore("?").trim()
        if (!isValidSolanaAddress(recipient)) return null

        val queryPart = afterScheme.substringAfter("?", "")
        val params = mutableMapOf<String, String>()
        if (queryPart.isNotEmpty()) {
            queryPart.split("&").forEach { pair ->
                val idx = pair.indexOf('=')
                if (idx > 0) {
                    val key = Uri.decode(pair.substring(0, idx)).lowercase()
                    val value = Uri.decode(pair.substring(idx + 1))
                    params[key] = value
                }
            }
        }

        return ParsedSolanaPayRequest(
            recipient = recipient,
            amount = params["amount"]?.toDoubleOrNull(),
            splTokenMint = params["spl-token"]?.takeIf { isValidSolanaAddress(it) },
            label = params["label"]?.takeIf { it.isNotBlank() },
            message = params["message"]?.takeIf { it.isNotBlank() },
            memo = params["memo"]?.takeIf { it.isNotBlank() },
            rawUri = trimmed
        )
    }

    fun buildSolanaPayUri(
        recipient: String,
        amount: Double?,
        splTokenMint: String? = SolanaTokens.USDC_MINT,
        label: String? = null,
        message: String? = null,
        memo: String? = null
    ): String {
        val sb = StringBuilder("solana:").append(recipient.trim())
        val queryParts = mutableListOf<String>()
        if (amount != null && amount > 0.0) {
            val formatted = String.format(java.util.Locale.US, "%.6f", amount)
                .trimEnd('0')
                .trimEnd('.')
            queryParts += "amount=$formatted"
        }
        if (!splTokenMint.isNullOrBlank() && splTokenMint != SolanaTokens.SOL_MINT) {
            queryParts += "spl-token=${encode(splTokenMint)}"
        }
        if (!label.isNullOrBlank()) {
            queryParts += "label=${encode(label.trim())}"
        }
        if (!message.isNullOrBlank()) {
            queryParts += "message=${encode(message.trim())}"
        }
        if (!memo.isNullOrBlank()) {
            queryParts += "memo=${encode(memo.trim())}"
        }
        if (queryParts.isNotEmpty()) {
            sb.append("?").append(queryParts.joinToString("&"))
        }
        return sb.toString()
    }

    fun buildJupiterSwapUrl(outputMint: String, inputMint: String = SolanaTokens.USDC_MINT, amount: Double? = null): String {
        val base = "https://jup.ag/swap/$inputMint-$outputMint"
        return if (amount != null && amount > 0) {
            val clean = String.format(java.util.Locale.US, "%.4f", amount).trimEnd('0').trimEnd('.')
            "$base?inAmount=$clean"
        } else {
            base
        }
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.toString()).replace("+", "%20")
}
