package world.voidkin.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import world.voidkin.app.data.model.InstalledWalletInfo
import world.voidkin.app.data.model.UserProfile
import world.voidkin.app.ui.theme.InkMuted
import world.voidkin.app.ui.theme.InkPrimary
import world.voidkin.app.ui.theme.JetBrainsMono
import world.voidkin.app.ui.theme.PureWhite
import world.voidkin.app.ui.theme.RiskHighFg
import world.voidkin.app.ui.theme.RiskLowBg
import world.voidkin.app.ui.theme.RiskLowFg
import world.voidkin.app.ui.theme.SoftBlueContainer
import world.voidkin.app.ui.theme.SoftBlueDeep
import world.voidkin.app.ui.theme.SoftBluePrimary
import world.voidkin.app.ui.theme.SoftBorder
import world.voidkin.app.util.Formatters
import world.voidkin.app.util.SolanaPayParser

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletConnectSheet(
    profile: UserProfile,
    isConnecting: Boolean,
    isSeekerDevice: Boolean,
    installedWallets: List<InstalledWalletInfo>,
    onDismiss: () -> Unit,
    onConnectMwa: () -> Unit,
    onConnectAddress: (String, String, Boolean) -> Unit,
    onDisconnect: () -> Unit,
    onCopied: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboard = LocalClipboardManager.current
    var addressInput by remember { mutableStateOf(profile.walletAddress.orEmpty()) }
    val isConnected = !profile.walletAddress.isNullOrBlank()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PureWhite,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(SoftBlueContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = SoftBluePrimary
                    )
                }
                Column {
                    Text(
                        text = if (isConnected) "Wallet Connected" else "Connect Solana Wallet",
                        style = MaterialTheme.typography.titleLarge,
                        color = InkPrimary
                    )
                    Text(
                        text = if (isSeekerDevice) "Solana Seeker hardware detected" else "Mobile Wallet Adapter & Seeker Connect",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
            }

            if (isConnected) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = RiskLowBg,
                    border = BorderStroke(1.dp, RiskLowFg.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.walletProvider ?: "Solana Wallet",
                                style = MaterialTheme.typography.labelMedium,
                                color = RiskLowFg,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = Formatters.shortenAddress(profile.walletAddress, 8, 8),
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
                                color = InkPrimary
                            )
                        }
                        IconButton(
                            onClick = {
                                profile.walletAddress?.let {
                                    clipboard.setText(AnnotatedString(it))
                                    onCopied("Address copied")
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy address",
                                tint = InkPrimary
                            )
                        }
                    }
                }
            }

            // Primary Seeker Connect / MWA 2.0 trigger
            Button(
                onClick = onConnectMwa,
                enabled = !isConnecting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("mwa_connect_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SoftBluePrimary)
            ) {
                if (isConnecting) {
                    CircularProgressIndicator(
                        color = PureWhite,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Waiting for wallet approval…",
                        style = MaterialTheme.typography.labelLarge
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.PhoneAndroid,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isSeekerDevice) "Connect with Seeker Seed Vault" else "Authorize via Mobile Wallet Adapter",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            if (installedWallets.isNotEmpty()) {
                Text(
                    text = "Detected on this device",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkMuted
                )
                installedWallets.forEach { wallet ->
                    Surface(
                        onClick = onConnectMwa,
                        enabled = !isConnecting,
                        shape = RoundedCornerShape(16.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, SoftBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = SoftBluePrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = wallet.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = InkPrimary
                                )
                            }
                            Text(
                                text = if (wallet.isSeekerNative) "Seeker" else "MWA 2.0",
                                style = MaterialTheme.typography.labelSmall,
                                color = SoftBlueDeep,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(SoftBlueContainer)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = SoftBorder)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Sync Solana Public Address",
                    style = MaterialTheme.typography.titleSmall,
                    color = InkPrimary
                )
                Text(
                    text = "Paste your public address to load live SOL & SPL balances from Solana Mainnet and receive Solana Pay requests.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
                OutlinedTextField(
                    value = addressInput,
                    onValueChange = { addressInput = it.trim() },
                    placeholder = { Text("Enter 32–44 char Solana address") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                clipboard.getText()?.text?.trim()?.let { addressInput = it }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = "Paste address",
                                tint = SoftBluePrimary
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SoftBluePrimary,
                        unfocusedBorderColor = SoftBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wallet_address_input")
                )
                val valid = SolanaPayParser.isValidSolanaAddress(addressInput)
                OutlinedButton(
                    onClick = {
                        onConnectAddress(
                            addressInput,
                            if (isSeekerDevice) "Seeker Wallet" else "Mainnet Address",
                            true
                        )
                    },
                    enabled = valid,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, if (valid) SoftBluePrimary else SoftBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sync_address_button")
                ) {
                    Text(
                        text = "Sync Live Balance",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (valid) SoftBluePrimary else InkMuted
                    )
                }
            }

            if (isConnected) {
                OutlinedButton(
                    onClick = onDisconnect,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, RiskHighFg.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("disconnect_wallet_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LinkOff,
                        contentDescription = null,
                        tint = RiskHighFg,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Disconnect Wallet",
                        style = MaterialTheme.typography.labelLarge,
                        color = RiskHighFg
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
