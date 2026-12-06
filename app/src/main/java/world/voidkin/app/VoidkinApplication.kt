package world.voidkin.app

import android.app.Application
import world.voidkin.app.data.VoidkinRepository
import world.voidkin.app.data.local.ProfilePreferencesRepository
import world.voidkin.app.data.local.VoidkinDatabase
import world.voidkin.app.data.remote.NetworkModule
import world.voidkin.app.data.wallet.SolanaWalletManager

class VoidkinApplication : Application() {
    val database: VoidkinDatabase by lazy { VoidkinDatabase.getInstance(this) }
    val profilePreferences: ProfilePreferencesRepository by lazy { ProfilePreferencesRepository(this) }
    val walletManager: SolanaWalletManager by lazy { SolanaWalletManager(this) }
    val repository: VoidkinRepository by lazy {
        VoidkinRepository(
            coinGeckoProApi = NetworkModule.coinGeckoProApi,
            coinGeckoPublicApi = NetworkModule.coinGeckoPublicApi,
            geckoTerminalApi = NetworkModule.geckoTerminalApi,
            solanaRpcApi = NetworkModule.solanaRpcApi,
            jupiterSwapApi = NetworkModule.jupiterSwapApi,
            recentScanDao = database.recentScanDao(),
            watchlistDao = database.watchlistDao(),
            paymentRecordDao = database.paymentRecordDao()
        )
    }
}
