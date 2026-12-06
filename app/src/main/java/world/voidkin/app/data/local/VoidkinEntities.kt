package world.voidkin.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recent_scans")
data class RecentScanEntity(
    @PrimaryKey val mintAddress: String,
    val symbol: String,
    val name: String,
    val logoUrl: String?,
    val priceUsd: Double?,
    val priceChange24hPct: Double?,
    val liquidityUsd: Double?,
    val volume24hUsd: Double?,
    val fdvUsd: Double?,
    val marketCapUsd: Double?,
    val poolName: String?,
    val dexName: String?,
    val mintAuthorityStatus: String,
    val freezeAuthorityStatus: String,
    val topHolderPct: Double?,
    val top10HoldersPct: Double?,
    val riskLevel: String,
    val riskScore: Int,
    val riskExplanation: String,
    val scannedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "watchlist")
data class WatchlistEntity(
    @PrimaryKey val mintAddress: String,
    val symbol: String,
    val name: String,
    val logoUrl: String?,
    val priceUsd: Double?,
    val priceChange24hPct: Double?,
    val liquidityUsd: Double?,
    val riskLevel: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "payment_records")
data class PaymentRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val direction: String, // REQUESTED, SENT, RECEIVED
    val amountDisplay: Double,
    val currency: String,
    val usdcSettlementAmount: Double,
    val payTokenSymbol: String,
    val recipientAddress: String,
    val merchantLabel: String?,
    val memo: String?,
    val solanaPayUri: String,
    val status: String, // PENDING, SUBMITTED, CONFIRMED
    val txSignature: String?,
    val timestamp: Long = System.currentTimeMillis()
)
