package world.voidkin.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        RecentScanEntity::class,
        WatchlistEntity::class,
        PaymentRecordEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class VoidkinDatabase : RoomDatabase() {
    abstract fun recentScanDao(): RecentScanDao
    abstract fun watchlistDao(): WatchlistDao
    abstract fun paymentRecordDao(): PaymentRecordDao

    companion object {
        @Volatile
        private var instance: VoidkinDatabase? = null

        fun getInstance(context: Context): VoidkinDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    VoidkinDatabase::class.java,
                    "voidkin_local.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
