package world.voidkin.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import world.voidkin.app.R
import world.voidkin.app.data.local.RecentScanEntity
import world.voidkin.app.data.local.WatchlistEntity
import world.voidkin.app.data.model.UserProfile
import world.voidkin.app.data.model.WalletHolding
import world.voidkin.app.ui.PaySubTab
import world.voidkin.app.ui.VoidkinUiState
import world.voidkin.app.ui.components.EmptyStateCard
import world.voidkin.app.ui.components.RiskBadge
import world.voidkin.app.ui.components.SectionHeader
import world.voidkin.app.ui.components.TokenAvatar
import world.voidkin.app.ui.components.VoidkinCard
import world.voidkin.app.ui.components.VoidkinTopHeader
import world.voidkin.app.ui.components.parseRiskLevel
import world.voidkin.app.ui.theme.InkMuted
import world.voidkin.app.ui.theme.InkPrimary
import world.voidkin.app.ui.theme.JetBrainsMono
import world.voidkin.app.ui.theme.NegativeRed
import world.voidkin.app.ui.theme.PositiveGreen
import world.voidkin.app.ui.theme.PureWhite
import world.voidkin.app.ui.theme.RiskLowFg
import world.voidkin.app.ui.theme.SoftBlueContainer
import world.voidkin.app.ui.theme.SoftBlueDeep
import world.voidkin.app.ui.theme.SoftBluePrimary
import world.voidkin.app.ui.theme.SoftBorder
import world.voidkin.app.util.Formatters

@Composable
fun HomeScreen(
    uiState: VoidkinUiState,
    profile: UserProfile,
    recentScans: List<RecentScanEntity>,
    watchlist: List<WatchlistEntity>,
    onProfileClick: () -> Unit,
    onWalletClick: () -> Unit,
    onRefreshBalance: () -> Unit,
    onScanBuyClick: () -> Unit,
    onPayClick: (PaySubTab) -> Unit,
    onTokenClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val isConnected = !profile.walletAddress.isNullOrBlank()

    fun triggerHaptic() {
        if (profile.hapticFeedback) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFDBEAFE).copy(alpha = 0.72f),
                            Color(0xFFE0F2FE).copy(alpha = 0.28f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, 120.dp.toPx()),
                        radius = size.width * 0.85f
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.5f, 120.dp.toPx())
                )
            },
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                VoidkinTopHeader(
                    profile = profile,
                    onProfileClick = onProfileClick,
                    onWalletClick = onWalletClick
                )
            }

            // Hero Centered Balance
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.total_balance),
                        style = MaterialTheme.typography.labelLarge,
                        color = InkMuted
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = if (isConnected) Formatters.formatUsdBalance(uiState.totalBalanceUsd) else "$0.00",
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = JetBrainsMono,
                                fontSize = 42.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-1.5).sp
                            ),
                            color = InkPrimary,
                            maxLines = 1,
                            modifier = Modifier.testTag("home_total_balance")
                        )
                        if (isConnected) {
                            Spacer(modifier = Modifier.width(4.dp))
                            if (uiState.isLoadingWalletBalance) {
                                CircularProgressIndicator(
                                    modifier = Modifier
                                        .padding(start = 6.dp)
                                        .size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = SoftBluePrimary
                                )
                            } else {
                                IconButton(
                                    onClick = {
                                        triggerHaptic()
                                        onRefreshBalance()
                                    },
                                    modifier = Modifier
                                        .size(34.dp)
                                        .testTag("home_refresh_balance_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Refresh wallet balance",
                                        tint = InkMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Wallet status badge
                    Surface(
                        onClick = {
                            triggerHaptic()
                            onWalletClick()
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = if (isConnected) PureWhite else SoftBlueContainer,
                        border = BorderStroke(1.dp, if (isConnected) SoftBorder else SoftBluePrimary.copy(alpha = 0.22f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_wallet_status_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (isConnected) RiskLowFg else SoftBluePrimary)
                            )
                            Text(
                                text = if (isConnected) {
                                    "${profile.walletProvider ?: "Wallet"} • ${Formatters.shortenAddress(profile.walletAddress, 4, 4)}"
                                } else {
                                    "Connect Seeker or Solana wallet"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isConnected) InkPrimary else SoftBlueDeep
                            )
                        }
                    }

                    if (uiState.walletBalanceError != null && isConnected) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = uiState.walletBalanceError,
                            style = MaterialTheme.typography.labelSmall,
                            color = NegativeRed,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // 4 Quick Action Buttons Row
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    QuickActionButton(
                        icon = Icons.Rounded.QrCodeScanner,
                        label = stringResource(R.string.action_scan_buy),
                        highlighted = true,
                        testTag = "home_action_scan_buy",
                        onClick = {
                            triggerHaptic()
                            onScanBuyClick()
                        }
                    )
                    QuickActionButton(
                        icon = Icons.AutoMirrored.Rounded.Send,
                        label = stringResource(R.string.action_pay),
                        testTag = "home_action_pay",
                        onClick = {
                            triggerHaptic()
                            onPayClick(PaySubTab.PAY)
                        }
                    )
                    QuickActionButton(
                        icon = Icons.Rounded.QrCode2,
                        label = stringResource(R.string.action_request),
                        testTag = "home_action_request",
                        onClick = {
                            triggerHaptic()
                            onPayClick(PaySubTab.REQUEST)
                        }
                    )
                    QuickActionButton(
                        icon = Icons.Rounded.History,
                        label = stringResource(R.string.action_history),
                        testTag = "home_action_history",
                        onClick = {
                            triggerHaptic()
                            onPayClick(PaySubTab.HISTORY)
                        }
                    )
                }
            }

            // Connected Wallet Holdings (when available)
            if (isConnected && uiState.walletHoldings.isNotEmpty()) {
                item {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeader(title = "Your Tokens")
                        VoidkinCard {
                            Column {
                                val shown = uiState.walletHoldings.take(4)
                                shown.forEachIndexed { idx, holding ->
                                    HoldingRow(
                                        holding = holding,
                                        onClick = { onTokenClick(holding.mintAddress) }
                                    )
                                    if (idx < shown.lastIndex) {
                                        HorizontalDivider(
                                            color = SoftBorder,
                                            modifier = Modifier.padding(horizontal = 16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recent Risk Scans Section
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(
                        title = stringResource(R.string.section_recent_scans),
                        actionText = if (recentScans.isNotEmpty()) "Scan new" else null,
                        onAction = onScanBuyClick
                    )
                    if (recentScans.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Rounded.Shield,
                            title = stringResource(R.string.empty_scans_title),
                            subtitle = stringResource(R.string.empty_scans_subtitle),
                            actionLabel = "Scan a Token",
                            onAction = onScanBuyClick,
                            testTag = "home_empty_scans"
                        )
                    } else {
                        VoidkinCard(modifier = Modifier.testTag("home_recent_scans_card")) {
                            Column {
                                val items = recentScans.take(5)
                                items.forEachIndexed { idx, scan ->
                                    RecentScanRow(
                                        scan = scan,
                                        onClick = {
                                            triggerHaptic()
                                            onTokenClick(scan.mintAddress)
                                        }
                                    )
                                    if (idx < items.lastIndex) {
                                        HorizontalDivider(
                                            color = SoftBorder,
                                            modifier = Modifier.padding(horizontal = 16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Watchlist Section
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(
                        title = stringResource(R.string.section_watchlist),
                        actionText = if (watchlist.isNotEmpty()) "Add token" else null,
                        onAction = onScanBuyClick
                    )
                    if (watchlist.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Rounded.BookmarkBorder,
                            title = stringResource(R.string.empty_watchlist_title),
                            subtitle = stringResource(R.string.empty_watchlist_subtitle),
                            actionLabel = "Explore Tokens",
                            onAction = onScanBuyClick,
                            testTag = "home_empty_watchlist"
                        )
                    } else {
                        VoidkinCard(modifier = Modifier.testTag("home_watchlist_card")) {
                            Column {
                                watchlist.forEachIndexed { idx, item ->
                                    WatchlistRow(
                                        item = item,
                                        onClick = {
                                            triggerHaptic()
                                            onTokenClick(item.mintAddress)
                                        }
                                    )
                                    if (idx < watchlist.lastIndex) {
                                        HorizontalDivider(
                                            color = SoftBorder,
                                            modifier = Modifier.padding(horizontal = 16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionButton(
    icon: ImageVector,
    label: String,
    highlighted: Boolean = false,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .width(78.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag(testTag)
    ) {
        Surface(
            shape = CircleShape,
            color = if (highlighted) SoftBluePrimary else PureWhite,
            border = if (highlighted) null else BorderStroke(1.dp, SoftBorder),
            shadowElevation = if (highlighted) 4.dp else 2.dp,
            modifier = Modifier.size(56.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (highlighted) PureWhite else SoftBluePrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = InkPrimary,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HoldingRow(
    holding: WalletHolding,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TokenAvatar(symbol = holding.symbol, logoUrl = holding.logoUrl, size = 40.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = holding.symbol,
                style = MaterialTheme.typography.titleSmall,
                color = InkPrimary
            )
            Text(
                text = Formatters.formatTokenAmount(holding.balance, holding.symbol),
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                color = InkMuted
            )
        }
        Text(
            text = Formatters.formatUsdBalance(holding.valueUsd),
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
            color = InkPrimary
        )
    }
}

@Composable
private fun RecentScanRow(
    scan: RecentScanEntity,
    onClick: () -> Unit
) {
    val changeColor = when {
        (scan.priceChange24hPct ?: 0.0) > 0.0 -> PositiveGreen
        (scan.priceChange24hPct ?: 0.0) < 0.0 -> NegativeRed
        else -> InkMuted
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp)
            .testTag("recent_scan_item_${scan.symbol}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TokenAvatar(symbol = scan.symbol, logoUrl = scan.logoUrl, size = 42.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = scan.symbol,
                    style = MaterialTheme.typography.titleSmall,
                    color = InkPrimary,
                    maxLines = 1
                )
                RiskBadge(level = parseRiskLevel(scan.riskLevel), compact = true)
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${scan.name} • ${Formatters.formatRelativeTime(scan.scannedAt)}",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = Formatters.formatTokenPrice(scan.priceUsd),
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                color = InkPrimary
            )
            Text(
                text = if (scan.priceChange24hPct != null) Formatters.formatPercentChange(scan.priceChange24hPct) else "—",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                color = changeColor
            )
        }
    }
}

@Composable
private fun WatchlistRow(
    item: WatchlistEntity,
    onClick: () -> Unit
) {
    val changeColor = when {
        (item.priceChange24hPct ?: 0.0) > 0.0 -> PositiveGreen
        (item.priceChange24hPct ?: 0.0) < 0.0 -> NegativeRed
        else -> InkMuted
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp)
            .testTag("watchlist_item_${item.symbol}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TokenAvatar(symbol = item.symbol, logoUrl = item.logoUrl, size = 42.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = item.symbol,
                    style = MaterialTheme.typography.titleSmall,
                    color = InkPrimary
                )
                RiskBadge(level = parseRiskLevel(item.riskLevel), compact = true)
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Liq ${Formatters.formatCompactUsd(item.liquidityUsd)} • ${item.name}",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = Formatters.formatTokenPrice(item.priceUsd),
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                color = InkPrimary
            )
            Text(
                text = if (item.priceChange24hPct != null) Formatters.formatPercentChange(item.priceChange24hPct) else "—",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                color = changeColor
            )
        }
    }
}
