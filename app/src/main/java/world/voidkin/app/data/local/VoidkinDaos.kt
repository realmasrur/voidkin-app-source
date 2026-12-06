package world.voidkin.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RecentScanDao {
    @Query("SELECT * FROM recent_scans ORDER BY scannedAt DESC LIMIT 25")
    fun observeRecentScans(): Flow<List<RecentScanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertScan(scan: RecentScanEntity)

    @Query("DELETE FROM recent_scans WHERE mintAddress = :mintAddress")
    suspend fun deleteScan(mintAddress: String)

    @Query("DELETE FROM recent_scans")
    suspend fun clearAllScans()
}

@Dao
interface WatchlistDao {
    @Query("SELECT * FROM watchlist ORDER BY addedAt DESC")
    fun observeWatchlist(): Flow<List<WatchlistEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM watchlist WHERE mintAddress = :mintAddress)")
    suspend fun isWatchlisted(mintAddress: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWatchlistItem(item: WatchlistEntity)

    @Query("DELETE FROM watchlist WHERE mintAddress = :mintAddress")
    suspend fun removeWatchlistItem(mintAddress: String)

    @Query("UPDATE watchlist SET priceUsd = :priceUsd, priceChange24hPct = :change24h, liquidityUsd = :liquidityUsd, riskLevel = :riskLevel WHERE mintAddress = :mintAddress")
    suspend fun updateWatchlistSnapshot(
        mintAddress: String,
        priceUsd: Double?,
        change24h: Double?,
        liquidityUsd: Double?,
        riskLevel: String
    )
}

@Dao
interface PaymentRecordDao {
    @Query("SELECT * FROM payment_records ORDER BY timestamp DESC LIMIT 50")
    fun observePayments(): Flow<List<PaymentRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(record: PaymentRecordEntity): Long

    @Query("UPDATE payment_records SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)

    @Query("DELETE FROM payment_records WHERE id = :id")
    suspend fun deletePayment(id: Long)
}
