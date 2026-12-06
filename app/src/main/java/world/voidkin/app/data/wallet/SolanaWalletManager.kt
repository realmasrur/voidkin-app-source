package world.voidkin.app.data.wallet

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Base64
import world.voidkin.app.data.model.InstalledWalletInfo
import world.voidkin.app.util.Base58
import world.voidkin.app.util.SolanaPayParser
import com.solana.mobilewalletadapter.clientlib.ActivityResultSender
import com.solana.mobilewalletadapter.clientlib.ConnectionIdentity
import com.solana.mobilewalletadapter.clientlib.MobileWalletAdapter
import com.solana.mobilewalletadapter.clientlib.Solana
import com.solana.mobilewalletadapter.clientlib.TransactionResult

sealed interface MwaConnectOutcome {
    data class Connected(
        val publicKeyBase58: String,
        val authToken: String,
        val providerLabel: String
    ) : MwaConnectOutcome

    data class NoWalletFound(val message: String) : MwaConnectOutcome
    data class Failure(val message: String) : MwaConnectOutcome
}

sealed interface MwaTxOutcome {
    data class Sent(
        val signatureBase58: String,
        val updatedAuthToken: String?
    ) : MwaTxOutcome

    data class NoWalletFound(val message: String) : MwaTxOutcome
    data class Failure(val message: String) : MwaTxOutcome
}

sealed interface WalletLaunchResult {
    data class Launched(val message: String) : WalletLaunchResult
    data class NoWalletFound(val fallbackWebUrl: String?, val message: String) : WalletLaunchResult
    data class Error(val message: String) : WalletLaunchResult
}

/**
 * Real Solana Mobile Wallet Adapter (MWA) 2.0 & Seeker Seed Vault manager using
 * the official `com.solanamobile:mobile-wallet-adapter-clientlib-ktx` library.
 * Establishes a proper WebSocket association session so Phantom, Solflare, Backpack,
 * and Seeker Seed Vault show the native authorization and transaction signing popups.
 */
class SolanaWalletManager(private val context: Context) {

    private val connectionIdentity = ConnectionIdentity(
        identityUri = Uri.parse("https://voidkin.app"),
        iconUri = Uri.parse("favicon.ico"),
        identityName = "VOIDKIN"
    )

    private val walletAdapter: MobileWalletAdapter by lazy {
        MobileWalletAdapter(connectionIdentity = connectionIdentity).apply {
            blockchain = Solana.Mainnet
        }
    }

    fun isSolanaSeekerDevice(): Boolean {
        val brand = Build.BRAND.orEmpty()
        val model = Build.MODEL.orEmpty()
        val manufacturer = Build.MANUFACTURER.orEmpty()
        return brand.contains("solana", ignoreCase = true) ||
            manufacturer.contains("solana", ignoreCase = true) ||
            model.contains("seeker", ignoreCase = true) ||
            model.contains("saga", ignoreCase = true)
    }

    fun detectInstalledWallets(): List<InstalledWalletInfo> {
        val pm = context.packageManager
        val discovered = mutableListOf<InstalledWalletInfo>()

        val knownPackages = listOf(
            Triple("Seeker Seed Vault", "com.solanamobile.seedvaultimpl", true),
            Triple("Phantom", "app.phantom", false),
            Triple("Solflare", "com.solflare.mobile", false),
            Triple("Backpack", "app.backpack.mobile", false),
            Triple("MWA Fake Wallet", "com.solanamobile.walletadapter.fakewallet", false)
        )

        for ((label, pkg, isSeeker) in knownPackages) {
            if (isPackageInstalled(pm, pkg)) {
                discovered += InstalledWalletInfo(
                    name = label,
                    packageName = pkg,
                    isSeekerNative = isSeeker,
                    supportsMwa = true
                )
            }
        }

        val mwaIntent = Intent(Intent.ACTION_VIEW, Uri.parse("solana-wallet:/v1/associate/local"))
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(mwaIntent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mwaIntent, 0)
        }
        resolveInfos.forEach { info ->
            val pkg = info.activityInfo?.packageName ?: return@forEach
            if (discovered.none { it.packageName == pkg }) {
                val appLabel = info.loadLabel(pm)?.toString().orEmpty().ifBlank { pkg }
                discovered += InstalledWalletInfo(
                    name = appLabel,
                    packageName = pkg,
                    isSeekerNative = pkg.contains("solanamobile", ignoreCase = true),
                    supportsMwa = true
                )
            }
        }

        return discovered
    }

    /**
     * Triggers a full MWA 2.0 `connect()` handshake with the installed wallet app,
     * displaying the native authorization popup and returning the Base58 public key.
     */
    suspend fun connectWithMwa(
        sender: ActivityResultSender,
        savedAuthToken: String? = null
    ): MwaConnectOutcome {
        walletAdapter.blockchain = Solana.Mainnet
        walletAdapter.authToken = savedAuthToken

        return try {
            when (val result = walletAdapter.connect(sender)) {
                is TransactionResult.Success -> {
                    val auth = result.authResult
                    val firstAccount = auth.accounts.firstOrNull()
                        ?: return MwaConnectOutcome.Failure("Wallet connected but returned no accounts.")
                    val pubKeyBase58 = Base58.encode(firstAccount.publicKey)
                    val label = firstAccount.accountLabel?.takeIf { it.isNotBlank() }
                        ?: auth.walletUriBase?.host?.replaceFirstChar { it.uppercase() }
                        ?: if (isSolanaSeekerDevice()) "Seeker Seed Vault" else "MWA Wallet"
                    MwaConnectOutcome.Connected(
                        publicKeyBase58 = pubKeyBase58,
                        authToken = auth.authToken,
                        providerLabel = label
                    )
                }

                is TransactionResult.NoWalletFound -> {
                    MwaConnectOutcome.NoWalletFound(
                        "No MWA-compatible Solana wallet found. Install Phantom, Solflare, Backpack, or Seed Vault, or sync a public address below."
                    )
                }

                is TransactionResult.Failure -> {
                    val reason = result.e.localizedMessage.orEmpty()
                    MwaConnectOutcome.Failure(
                        if (reason.contains("cancel", ignoreCase = true) || reason.contains("declined", ignoreCase = true)) {
                            "Wallet connection cancelled."
                        } else {
                            "Wallet connection failed: ${reason.ifBlank { result.e.javaClass.simpleName }}"
                        }
                    )
                }
            }
        } catch (e: Exception) {
            MwaConnectOutcome.Failure("Wallet adapter error: ${e.localizedMessage ?: "Unknown error"}")
        }
    }

    /**
     * Cleanly revokes an active MWA authorization token if present.
     */
    suspend fun disconnectMwa(
        sender: ActivityResultSender,
        savedAuthToken: String?
    ) {
        if (savedAuthToken.isNullOrBlank()) return
        runCatching {
            walletAdapter.authToken = savedAuthToken
            walletAdapter.disconnect(sender)
        }
        walletAdapter.authToken = null
    }

    /**
     * Opens the native wallet signing popup via MWA 2.0 `signAndSendTransactions`
     * for a base64-encoded serialized Solana transaction (e.g. from Jupiter Swap v1).
     */
    suspend fun signAndSendBase64Transaction(
        sender: ActivityResultSender,
        base64Transaction: String,
        savedAuthToken: String? = null
    ): MwaTxOutcome {
        val txBytes = runCatching {
            Base64.decode(base64Transaction, Base64.DEFAULT)
        }.getOrElse {
            return MwaTxOutcome.Failure("Invalid transaction payload returned by Jupiter.")
        }

        walletAdapter.blockchain = Solana.Mainnet
        walletAdapter.authToken = savedAuthToken

        return try {
            val result = walletAdapter.transact(sender) {
                signAndSendTransactions(transactions = arrayOf(txBytes))
            }
            when (result) {
                is TransactionResult.Success -> {
                    val sigBytes: ByteArray? = result.payload.signatures.firstOrNull()
                    val sigBase58 = if (sigBytes != null && sigBytes.isNotEmpty()) {
                        Base58.encode(sigBytes)
                    } else {
                        "submitted"
                    }
                    MwaTxOutcome.Sent(
                        signatureBase58 = sigBase58,
                        updatedAuthToken = result.authResult.authToken
                    )
                }

                is TransactionResult.NoWalletFound -> {
                    MwaTxOutcome.NoWalletFound("No MWA-compatible wallet found to sign this transaction.")
                }

                is TransactionResult.Failure -> {
                    val msg = result.e.localizedMessage.orEmpty()
                    MwaTxOutcome.Failure(
                        if (msg.contains("cancel", ignoreCase = true) || msg.contains("reject", ignoreCase = true)) {
                            "Transaction rejected in wallet."
                        } else {
                            "Signing failed: ${msg.ifBlank { result.e.javaClass.simpleName }}"
                        }
                    )
                }
            }
        } catch (e: Exception) {
            MwaTxOutcome.Failure("Transaction error: ${e.localizedMessage ?: "Unknown error"}")
        }
    }

    fun launchSolanaPayTransfer(solanaPayUri: String): WalletLaunchResult {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(solanaPayUri)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            val pm = context.packageManager
            val handlers = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }.filter { it.activityInfo?.packageName != context.packageName }

            if (handlers.isNotEmpty()) {
                val targetPkg = handlers.first().activityInfo.packageName
                intent.setPackage(targetPkg)
                context.startActivity(intent)
                WalletLaunchResult.Launched("Payment request sent to your Solana wallet for signing.")
            } else {
                WalletLaunchResult.NoWalletFound(
                    fallbackWebUrl = null,
                    message = "No external Solana wallet installed to sign this transfer. Copy the Solana Pay URI or connect an MWA wallet."
                )
            }
        }.getOrElse {
            WalletLaunchResult.Error("Unable to open wallet: ${it.localizedMessage}")
        }
    }

    fun launchJupiterWebFallback(outputMint: String, inputMint: String, amountIn: Double?): WalletLaunchResult {
        val jupUrl = SolanaPayParser.buildJupiterSwapUrl(outputMint, inputMint, amountIn)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(jupUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                WalletLaunchResult.Launched("Opening Jupiter swap in browser…")
            } else {
                WalletLaunchResult.NoWalletFound(
                    fallbackWebUrl = jupUrl,
                    message = "No browser or wallet found to open Jupiter."
                )
            }
        }.getOrElse {
            WalletLaunchResult.Error("Swap launch failed: ${it.localizedMessage}")
        }
    }

    private fun isPackageInstalled(pm: PackageManager, pkg: String): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(pkg, 0)
            }
            true
        }.getOrDefault(false)
    }
}
