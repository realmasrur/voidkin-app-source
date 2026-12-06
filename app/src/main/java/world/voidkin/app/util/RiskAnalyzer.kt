package world.voidkin.app.util

import world.voidkin.app.data.model.AuthorityStatus
import world.voidkin.app.data.model.RiskFactor
import world.voidkin.app.data.model.RiskLevel
import world.voidkin.app.data.model.SolanaTokens
import kotlin.math.abs

object RiskAnalyzer {

    data class RiskEvaluation(
        val level: RiskLevel,
        val score: Int,
        val explanation: String,
        val factors: List<RiskFactor>
    )

    private val verifiedStableMints = setOf(
        SolanaTokens.USDC_MINT,
        SolanaTokens.USDT_MINT
    )

    fun evaluate(
        mintAddress: String,
        symbol: String,
        liquidityUsd: Double?,
        fdvUsd: Double?,
        priceChange24hPct: Double?,
        mintAuthority: AuthorityStatus,
        freezeAuthority: AuthorityStatus,
        topHolderPct: Double?,
        top10HoldersPct: Double?
    ): RiskEvaluation {
        val isStable = mintAddress in verifiedStableMints
        val isWrappedSol = mintAddress == SolanaTokens.SOL_MINT
        var score = 0
        val factors = mutableListOf<RiskFactor>()

        // Mint Authority
        when (mintAuthority) {
            AuthorityStatus.REVOKED -> {
                factors += RiskFactor(
                    title = "Mint authority revoked",
                    detail = "Supply is fixed; no one can mint additional $symbol tokens.",
                    severity = RiskLevel.LOW
                )
            }
            AuthorityStatus.ACTIVE -> {
                if (isStable) {
                    factors += RiskFactor(
                        title = "Regulated issuer mint authority",
                        detail = "Expected for fiat-backed stablecoins like $symbol to issue and redeem reserves.",
                        severity = RiskLevel.LOW
                    )
                } else {
                    score += 32
                    factors += RiskFactor(
                        title = "Mint authority is active",
                        detail = "The token creator can mint new supply at any time, which can dilute holders.",
                        severity = RiskLevel.HIGH
                    )
                }
            }
            AuthorityStatus.UNKNOWN -> {
                score += 8
                factors += RiskFactor(
                    title = "Mint authority unavailable",
                    detail = "Could not verify mint authority from Solana RPC right now.",
                    severity = RiskLevel.MEDIUM
                )
            }
        }

        // Freeze Authority
        when (freezeAuthority) {
            AuthorityStatus.REVOKED -> {
                factors += RiskFactor(
                    title = "Freeze authority revoked",
                    detail = "Token accounts cannot be frozen or blocked from transferring.",
                    severity = RiskLevel.LOW
                )
            }
            AuthorityStatus.ACTIVE -> {
                if (isStable) {
                    factors += RiskFactor(
                        title = "Compliance freeze authority",
                        detail = "Standard for regulated stablecoins like $symbol.",
                        severity = RiskLevel.LOW
                    )
                } else {
                    score += 30
                    factors += RiskFactor(
                        title = "Freeze authority is active",
                        detail = "An administrator can freeze holder accounts and prevent selling.",
                        severity = RiskLevel.HIGH
                    )
                }
            }
            AuthorityStatus.UNKNOWN -> {
                score += 6
                factors += RiskFactor(
                    title = "Freeze authority unavailable",
                    detail = "Could not confirm freeze authority status from RPC.",
                    severity = RiskLevel.MEDIUM
                )
            }
        }

        // Liquidity depth
        when {
            liquidityUsd == null -> {
                if (!isWrappedSol && !isStable) score += 18
                factors += RiskFactor(
                    title = "Pool liquidity unverified",
                    detail = "No active DEX pool depth was returned by CoinGecko / GeckoTerminal.",
                    severity = if (isWrappedSol || isStable) RiskLevel.LOW else RiskLevel.MEDIUM
                )
            }
            liquidityUsd >= 500_000.0 -> {
                factors += RiskFactor(
                    title = "Deep DEX liquidity",
                    detail = "${Formatters.formatCompactUsd(liquidityUsd)} available across Solana pools for low-slippage swaps.",
                    severity = RiskLevel.LOW
                )
            }
            liquidityUsd >= 50_000.0 -> {
                score += 14
                factors += RiskFactor(
                    title = "Moderate pool liquidity",
                    detail = "${Formatters.formatCompactUsd(liquidityUsd)} pooled. Large orders may experience noticeable slippage.",
                    severity = RiskLevel.MEDIUM
                )
            }
            else -> {
                score += 32
                factors += RiskFactor(
                    title = "Thin pool liquidity",
                    detail = "Only ${Formatters.formatCompactUsd(liquidityUsd)} detected. High risk of severe slippage or liquidity pull.",
                    severity = RiskLevel.HIGH
                )
            }
        }

        // Top holder concentration
        if (topHolderPct != null) {
            when {
                isStable || isWrappedSol -> {
                    factors += RiskFactor(
                        title = "Protocol & exchange custody",
                        detail = "Top account holds ${Formatters.formatPercent(topHolderPct)} (typically DEX vaults or exchanges).",
                        severity = RiskLevel.LOW
                    )
                }
                topHolderPct >= 30.0 -> {
                    score += 24
                    factors += RiskFactor(
                        title = "High single-holder share",
                        detail = "The largest account holds ${Formatters.formatPercent(topHolderPct)} of total supply.",
                        severity = RiskLevel.HIGH
                    )
                }
                topHolderPct >= 12.0 -> {
                    score += 10
                    factors += RiskFactor(
                        title = "Moderate top holder share",
                        detail = "Largest account holds ${Formatters.formatPercent(topHolderPct)} of supply (may be a DEX pool).",
                        severity = RiskLevel.MEDIUM
                    )
                }
                else -> {
                    factors += RiskFactor(
                        title = "Healthy top holder distribution",
                        detail = "No single non-vault wallet dominates supply (${Formatters.formatPercent(topHolderPct)} max).",
                        severity = RiskLevel.LOW
                    )
                }
            }
        }

        if (top10HoldersPct != null && !isStable && !isWrappedSol && top10HoldersPct > 65.0) {
            score += 12
            factors += RiskFactor(
                title = "Concentrated top 10 wallets",
                detail = "Top 10 accounts collectively hold ${Formatters.formatPercent(top10HoldersPct)} of supply.",
                severity = RiskLevel.MEDIUM
            )
        }

        // Volatility & FDV/Liquidity ratio
        if (priceChange24hPct != null && abs(priceChange24hPct) >= 35.0) {
            score += 10
            factors += RiskFactor(
                title = "Elevated 24h volatility",
                detail = "Moved ${Formatters.formatPercentChange(priceChange24hPct)} over the past 24 hours.",
                severity = RiskLevel.MEDIUM
            )
        }

        if (liquidityUsd != null && fdvUsd != null && liquidityUsd > 0 && fdvUsd / liquidityUsd > 80.0 && !isStable && !isWrappedSol) {
            score += 10
            factors += RiskFactor(
                title = "High FDV-to-liquidity ratio",
                detail = "Valuation is high relative to available exit liquidity.",
                severity = RiskLevel.MEDIUM
            )
        }

        val clampedScore = score.coerceIn(0, 100)
        val level = when {
            clampedScore >= 50 -> RiskLevel.HIGH
            clampedScore >= 22 -> RiskLevel.MEDIUM
            else -> RiskLevel.LOW
        }

        val explanation = when (level) {
            RiskLevel.LOW -> "$symbol passes key Solana safety checks with healthy liquidity and expected authority settings. Always double-check the swap quote before signing."
            RiskLevel.MEDIUM -> "$symbol shows moderate risk signals such as thinner liquidity, volatility, or elevated holder concentration. Consider smaller trade sizes."
            RiskLevel.HIGH -> "$symbol triggers major risk warnings (active authorities, very low liquidity, or heavy holder concentration). Proceed only if you explicitly trust the issuer."
        }

        return RiskEvaluation(
            level = level,
            score = clampedScore,
            explanation = explanation,
            factors = factors
        )
    }
}
