package world.voidkin.app.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import world.voidkin.app.R
import world.voidkin.app.data.model.SolanaTokens
import world.voidkin.app.data.model.UserProfile
import world.voidkin.app.data.remote.ApiConfig
import world.voidkin.app.ui.components.AvatarPresetGradients
import world.voidkin.app.ui.components.SectionHeader
import world.voidkin.app.ui.components.VoidkinAvatar
import world.voidkin.app.ui.components.VoidkinCard
import world.voidkin.app.ui.theme.InkMuted
import world.voidkin.app.ui.theme.InkPrimary
import world.voidkin.app.ui.theme.JetBrainsMono
import world.voidkin.app.ui.theme.PureWhite
import world.voidkin.app.ui.theme.RiskHighBg
import world.voidkin.app.ui.theme.RiskHighFg
import world.voidkin.app.ui.theme.RiskLowBg
import world.voidkin.app.ui.theme.RiskLowFg
import world.voidkin.app.ui.theme.SoftBlueContainer
import world.voidkin.app.ui.theme.SoftBlueDeep
import world.voidkin.app.ui.theme.SoftBluePrimary
import world.voidkin.app.ui.theme.SoftBorder
import world.voidkin.app.ui.theme.SoftSurfaceVariant
import world.voidkin.app.util.Formatters

@Composable
fun ProfileScreen(
    profile: UserProfile,
    recentScanCount: Int,
    watchlistCount: Int,
    isSeekerDevice: Boolean,
    onManageWallet: () -> Unit,
    onUpdateProfile: (String, String?, Int) -> Unit,
    onTogglePreferUsdc: (Boolean) -> Unit,
    onTogglePriceAlerts: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onSelectDefaultCurrency: (String) -> Unit,
    onClearRecentScans: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showEditDialog by remember { mutableStateOf(false) }
    var showCurrencyDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    val isConnected = !profile.walletAddress.isNullOrBlank()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Text(
                    text = "Profile",
                    style = MaterialTheme.typography.headlineMedium,
                    color = InkPrimary
                )
            }

            // Profile Identity Card
            item {
                VoidkinCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VoidkinAvatar(
                            name = profile.name,
                            avatarUri = profile.avatarUri,
                            avatarPreset = profile.avatarPreset,
                            size = 80.dp
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = profile.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = InkPrimary,
                                modifier = Modifier.testTag("profile_display_name")
                            )
                            Text(
                                text = if (isSeekerDevice) "Solana Seeker • Local Profile" else "VOIDKIN • Stored on device",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            StatPill(label = "Scans", value = recentScanCount.toString())
                            StatPill(label = "Watchlist", value = watchlistCount.toString())
                            StatPill(label = "Currency", value = profile.defaultCurrency)
                        }

                        OutlinedButton(
                            onClick = { showEditDialog = true },
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, SoftBluePrimary.copy(alpha = 0.45f)),
                            modifier = Modifier.testTag("edit_profile_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = SoftBluePrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.profile_edit),
                                style = MaterialTheme.typography.labelLarge,
                                color = SoftBluePrimary
                            )
                        }
                    }
                }
            }

            // Wallet Management Card
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = "Wallet Connection")
                    VoidkinCard(
                        onClick = onManageWallet,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_wallet_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(if (isConnected) RiskLowBg else SoftBlueContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = if (isConnected) RiskLowFg else SoftBluePrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isConnected) (profile.walletProvider ?: "Connected Wallet") else "Connect Solana Wallet",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = InkPrimary
                                )
                                Text(
                                    text = if (isConnected) {
                                        Formatters.shortenAddress(profile.walletAddress, 8, 6)
                                    } else {
                                        "Seeker Seed Vault, MWA 2.0, or address"
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = if (isConnected) JetBrainsMono else MaterialTheme.typography.bodySmall.fontFamily
                                    ),
                                    color = InkMuted
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Manage wallet",
                                tint = InkMuted
                            )
                        }
                    }
                }
            }

            // Settings Card
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = stringResource(R.string.profile_settings))
                    VoidkinCard {
                        Column {
                            SettingToggleRow(
                                icon = Icons.Rounded.Payments,
                                title = stringResource(R.string.setting_prefer_usdc),
                                subtitle = stringResource(R.string.setting_prefer_usdc_desc),
                                checked = profile.preferUsdcSettlement,
                                onCheckedChange = onTogglePreferUsdc,
                                testTag = "toggle_prefer_usdc"
                            )
                            HorizontalDivider(color = SoftBorder, modifier = Modifier.padding(horizontal = 16.dp))
                            SettingToggleRow(
                                icon = Icons.Rounded.NotificationsActive,
                                title = stringResource(R.string.setting_price_alerts),
                                subtitle = stringResource(R.string.setting_price_alerts_desc),
                                checked = profile.priceLiquidityAlerts,
                                onCheckedChange = onTogglePriceAlerts,
                                testTag = "toggle_price_alerts"
                            )
                            HorizontalDivider(color = SoftBorder, modifier = Modifier.padding(horizontal = 16.dp))
                            SettingToggleRow(
                                icon = Icons.Rounded.Vibration,
                                title = stringResource(R.string.setting_haptics),
                                subtitle = stringResource(R.string.setting_haptics_desc),
                                checked = profile.hapticFeedback,
                                onCheckedChange = onToggleHaptics,
                                testTag = "toggle_haptics"
                            )
                            HorizontalDivider(color = SoftBorder, modifier = Modifier.padding(horizontal = 16.dp))
                            SettingActionRow(
                                icon = Icons.Rounded.CurrencyExchange,
                                iconTint = SoftBluePrimary,
                                iconBg = SoftBlueContainer,
                                title = stringResource(R.string.setting_default_currency),
                                subtitle = profile.defaultCurrency,
                                onClick = { showCurrencyDialog = true },
                                testTag = "setting_default_currency"
                            )
                            HorizontalDivider(color = SoftBorder, modifier = Modifier.padding(horizontal = 16.dp))
                            SettingActionRow(
                                icon = Icons.Rounded.DeleteOutline,
                                iconTint = RiskHighFg,
                                iconBg = RiskHighBg,
                                title = stringResource(R.string.setting_clear_scans),
                                subtitle = if (recentScanCount == 0) "No local scans saved" else "$recentScanCount recent scan(s) saved locally",
                                onClick = { if (recentScanCount > 0) showClearConfirm = true },
                                testTag = "setting_clear_scans"
                            )
                        }
                    }
                }
            }

            // Read-only API Infrastructure Status Card
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = "Connected Data & Swap APIs")
                    VoidkinCard(elevation = 1.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ApiStatusRow(
                                name = "CoinGecko API",
                                detail = if (ApiConfig.isCoinGeckoProConfigured) "Pro Key Active" else "Public Fallback",
                                active = ApiConfig.isCoinGeckoProConfigured
                            )
                            HorizontalDivider(color = SoftBorder)
                            ApiStatusRow(
                                name = "Solana Mainnet RPC",
                                detail = ApiConfig.rpcProviderLabel,
                                active = ApiConfig.isCustomRpcConfigured
                            )
                            HorizontalDivider(color = SoftBorder)
                            ApiStatusRow(
                                name = "Jupiter Swap v1",
                                detail = if (ApiConfig.isJupiterConfigured) "API Key Active" else "Web Fallback",
                                active = ApiConfig.isJupiterConfigured
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "VOIDKIN v1.0 • Built for Solana Seeker\nMarket & liquidity risk powered by CoinGecko, Jupiter v1, and Solana RPC",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                )
            }
        }
    }

    if (showEditDialog) {
        EditProfileDialog(
            profile = profile,
            onDismiss = { showEditDialog = false },
            onSave = { name, uri, preset ->
                onUpdateProfile(name, uri, preset)
                showEditDialog = false
            }
        )
    }

    if (showCurrencyDialog) {
        AlertDialog(
            onDismissRequest = { showCurrencyDialog = false },
            containerColor = PureWhite,
            title = { Text("Default request currency", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SolanaTokens.supportedFiatCurrencies.forEach { option ->
                        val selected = option.code == profile.defaultCurrency
                        Surface(
                            onClick = {
                                onSelectDefaultCurrency(option.code)
                                showCurrencyDialog = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) SoftBlueContainer else Color.Transparent,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${option.symbol}  ${option.name}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkPrimary
                                )
                                Text(
                                    text = option.code,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) SoftBlueDeep else InkMuted
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCurrencyDialog = false }) {
                    Text("Close", color = SoftBluePrimary)
                }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = PureWhite,
            title = { Text("Clear recent scans?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    text = "This removes your $recentScanCount recent token risk scans from local storage. Your Watchlist will not be affected.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearRecentScans()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RiskHighFg)
                ) {
                    Text("Clear Scans")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel", color = InkMuted)
                }
            }
        )
    }
}

@Composable
private fun ApiStatusRow(name: String, detail: String, active: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.titleSmall,
            color = InkPrimary
        )
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (active) RiskLowBg else SoftBlueContainer
        ) {
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) RiskLowFg else SoftBlueDeep,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun StatPill(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SoftSurfaceVariant
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                color = InkPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = InkMuted
            )
        }
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(SoftBlueContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = SoftBluePrimary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = InkPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = PureWhite,
                checkedTrackColor = SoftBluePrimary,
                uncheckedThumbColor = PureWhite,
                uncheckedTrackColor = SoftBorder
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SettingActionRow(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = InkPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = InkMuted
        )
    }
}

@Composable
private fun EditProfileDialog(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onSave: (String, String?, Int) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(profile.name) }
    var avatarUri by remember { mutableStateOf(profile.avatarUri) }
    var avatarPreset by remember { mutableIntStateOf(profile.avatarPreset) }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            avatarUri = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = { Text("Edit Profile", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                VoidkinAvatar(
                    name = name,
                    avatarUri = avatarUri,
                    avatarPreset = avatarPreset,
                    size = 76.dp
                )

                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, SoftBorder),
                    modifier = Modifier.testTag("pick_avatar_photo_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        tint = SoftBluePrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Choose Photo", color = SoftBluePrimary)
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(AvatarPresetGradients.size) { index ->
                        val selected = avatarUri == null && avatarPreset == index
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) SoftBluePrimary else SoftBorder,
                                    shape = CircleShape
                                )
                                .clickable {
                                    avatarUri = null
                                    avatarPreset = index
                                }
                                .padding(2.dp)
                        ) {
                            VoidkinAvatar(
                                name = name,
                                avatarUri = null,
                                avatarPreset = index,
                                size = 40.dp
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 28) name = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SoftBluePrimary,
                        unfocusedBorderColor = SoftBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_name_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, avatarUri, avatarPreset) },
                colors = ButtonDefaults.buttonColors(containerColor = SoftBluePrimary),
                modifier = Modifier.testTag("save_profile_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = InkMuted)
            }
        }
    )
}
