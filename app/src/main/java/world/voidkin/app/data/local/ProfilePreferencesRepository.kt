package world.voidkin.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import world.voidkin.app.data.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.voidkinDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "voidkin_profile_prefs"
)

class ProfilePreferencesRepository(private val context: Context) {

    private object Keys {
        val PROFILE_NAME = stringPreferencesKey("profile_name")
        val AVATAR_URI = stringPreferencesKey("avatar_uri")
        val AVATAR_PRESET = intPreferencesKey("avatar_preset")
        val PREFER_USDC = booleanPreferencesKey("prefer_usdc_settlement")
        val PRICE_ALERTS = booleanPreferencesKey("price_liquidity_alerts")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val DEFAULT_CURRENCY = stringPreferencesKey("default_currency")
        val WALLET_ADDRESS = stringPreferencesKey("wallet_address")
        val WALLET_PROVIDER = stringPreferencesKey("wallet_provider")
        val WALLET_AUTH_TOKEN = stringPreferencesKey("wallet_auth_token")
        val IS_WATCH_ONLY = booleanPreferencesKey("is_watch_only")
    }

    val profileFlow: Flow<UserProfile> = context.voidkinDataStore.data
        .catch { e ->
            if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw e
        }
        .map { prefs ->
            UserProfile(
                name = prefs[Keys.PROFILE_NAME]?.takeIf { it.isNotBlank() } ?: "Seeker Explorer",
                avatarUri = prefs[Keys.AVATAR_URI]?.takeIf { it.isNotBlank() },
                avatarPreset = prefs[Keys.AVATAR_PRESET] ?: 0,
                preferUsdcSettlement = prefs[Keys.PREFER_USDC] ?: true,
                priceLiquidityAlerts = prefs[Keys.PRICE_ALERTS] ?: true,
                hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
                defaultCurrency = prefs[Keys.DEFAULT_CURRENCY] ?: "USD",
                walletAddress = prefs[Keys.WALLET_ADDRESS]?.takeIf { it.isNotBlank() },
                walletProvider = prefs[Keys.WALLET_PROVIDER]?.takeIf { it.isNotBlank() },
                walletAuthToken = prefs[Keys.WALLET_AUTH_TOKEN]?.takeIf { it.isNotBlank() },
                isWatchOnly = prefs[Keys.IS_WATCH_ONLY] ?: false
            )
        }

    suspend fun updateProfileIdentity(name: String, avatarUri: String?, avatarPreset: Int) {
        context.voidkinDataStore.edit { prefs ->
            prefs[Keys.PROFILE_NAME] = name.trim().ifEmpty { "Seeker Explorer" }
            if (avatarUri.isNullOrBlank()) {
                prefs.remove(Keys.AVATAR_URI)
            } else {
                prefs[Keys.AVATAR_URI] = avatarUri
            }
            prefs[Keys.AVATAR_PRESET] = avatarPreset
        }
    }

    suspend fun setPreferUsdcSettlement(enabled: Boolean) {
        context.voidkinDataStore.edit { it[Keys.PREFER_USDC] = enabled }
    }

    suspend fun setPriceLiquidityAlerts(enabled: Boolean) {
        context.voidkinDataStore.edit { it[Keys.PRICE_ALERTS] = enabled }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.voidkinDataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
    }

    suspend fun setDefaultCurrency(currencyCode: String) {
        context.voidkinDataStore.edit { it[Keys.DEFAULT_CURRENCY] = currencyCode }
    }

    suspend fun saveWalletConnection(
        address: String,
        provider: String,
        isWatchOnly: Boolean,
        authToken: String? = null
    ) {
        context.voidkinDataStore.edit { prefs ->
            prefs[Keys.WALLET_ADDRESS] = address.trim()
            prefs[Keys.WALLET_PROVIDER] = provider
            prefs[Keys.IS_WATCH_ONLY] = isWatchOnly
            if (authToken.isNullOrBlank()) {
                prefs.remove(Keys.WALLET_AUTH_TOKEN)
            } else {
                prefs[Keys.WALLET_AUTH_TOKEN] = authToken
            }
        }
    }

    suspend fun clearWalletConnection() {
        context.voidkinDataStore.edit { prefs ->
            prefs.remove(Keys.WALLET_ADDRESS)
            prefs.remove(Keys.WALLET_PROVIDER)
            prefs.remove(Keys.WALLET_AUTH_TOKEN)
            prefs.remove(Keys.IS_WATCH_ONLY)
        }
    }
}
