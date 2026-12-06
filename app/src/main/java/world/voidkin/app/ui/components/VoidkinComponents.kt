package world.voidkin.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dangerous
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import world.voidkin.app.R
import world.voidkin.app.data.model.RiskLevel
import world.voidkin.app.data.model.UserProfile
import world.voidkin.app.ui.theme.InkMuted
import world.voidkin.app.ui.theme.InkPrimary
import world.voidkin.app.ui.theme.JetBrainsMono
import world.voidkin.app.ui.theme.PureWhite
import world.voidkin.app.ui.theme.RiskHighBg
import world.voidkin.app.ui.theme.RiskHighBorder
import world.voidkin.app.ui.theme.RiskHighFg
import world.voidkin.app.ui.theme.RiskLowBg
import world.voidkin.app.ui.theme.RiskLowBorder
import world.voidkin.app.ui.theme.RiskLowFg
import world.voidkin.app.ui.theme.RiskMedBg
import world.voidkin.app.ui.theme.RiskMedBorder
import world.voidkin.app.ui.theme.RiskMedFg
import world.voidkin.app.ui.theme.SoftBlueContainer
import world.voidkin.app.ui.theme.SoftBlueDeep
import world.voidkin.app.ui.theme.SoftBlueLight
import world.voidkin.app.ui.theme.SoftBluePrimary
import world.voidkin.app.ui.theme.SoftBorder
import world.voidkin.app.util.Formatters

val AvatarPresetGradients: List<List<Color>> = listOf(
    listOf(Color(0xFFDBEAFE), Color(0xFF93C5FD)), // Preset 0 uses generated art drawable
    listOf(Color(0xFF2F7CF6), Color(0xFF0EA5E9)),
    listOf(Color(0xFF38BDF8), Color(0xFF818CF8)),
    listOf(Color(0xFF1D4ED8), Color(0xFF60A5FA)),
    listOf(Color(0xFF0284C7), Color(0xFF34D399)),
    listOf(Color(0xFF4F46E5), Color(0xFF3B82F6))
)

@Composable
fun VoidkinAvatar(
    name: String,
    avatarUri: String?,
    avatarPreset: Int,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    val initials = name.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "V" }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(1.5.dp, SoftBlueContainer, CircleShape)
            .background(SoftBlueContainer),
        contentAlignment = Alignment.Center
    ) {
        when {
            !avatarUri.isNullOrBlank() -> {
                AsyncImage(
                    model = avatarUri,
                    contentDescription = "Profile avatar for $name",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            avatarPreset == 0 -> {
                Image(
                    painter = painterResource(id = R.drawable.avatar_default),
                    contentDescription = "Profile avatar for $name",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                val colors = AvatarPresetGradients[avatarPreset.coerceIn(1, AvatarPresetGradients.lastIndex)]
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(colors)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        style = if (size >= 56.dp) MaterialTheme.typography.titleLarge else MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite
                    )
                }
            }
        }
    }
}

@Composable
fun VoidkinTopHeader(
    profile: UserProfile,
    onProfileClick: () -> Unit,
    onWalletClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isConnected = !profile.walletAddress.isNullOrBlank()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .clickable(onClick = onProfileClick)
                .minimumInteractiveComponentSize()
                .padding(end = 8.dp)
                .testTag("header_profile_button"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VoidkinAvatar(
                name = profile.name,
                avatarUri = profile.avatarUri,
                avatarPreset = profile.avatarPreset,
                size = 42.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = profile.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "VOIDKIN",
                    style = MaterialTheme.typography.labelSmall,
                    color = SoftBluePrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Surface(
            onClick = onWalletClick,
            shape = RoundedCornerShape(999.dp),
            color = if (isConnected) PureWhite else SoftBluePrimary,
            border = if (isConnected) BorderStroke(1.dp, SoftBorder) else null,
            shadowElevation = if (isConnected) 1.dp else 2.dp,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("header_wallet_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isConnected) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(RiskLowFg)
                    )
                    Text(
                        text = Formatters.shortenAddress(profile.walletAddress, 4, 4),
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                        color = InkPrimary,
                        maxLines = 1
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = "Connect wallet",
                        tint = PureWhite,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Connect",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = PureWhite
                    )
                }
            }
        }
    }
}

@Composable
fun VoidkinCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    containerColor: Color = PureWhite,
    borderColor: Color = SoftBorder,
    elevation: Dp = 2.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val shadowMod = if (elevation > 0.dp) {
        modifier.shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = SoftBluePrimary.copy(alpha = 0.08f),
            spotColor = SoftBluePrimary.copy(alpha = 0.12f)
        )
    } else modifier

    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = shadowMod,
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            content = content
        )
    } else {
        Surface(
            modifier = shadowMod,
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            content = content
        )
    }
}

@Composable
fun RiskBadge(
    level: RiskLevel,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val (fg, bg, border, icon) = when (level) {
        RiskLevel.LOW -> Quad(RiskLowFg, RiskLowBg, RiskLowBorder, Icons.Rounded.CheckCircle)
        RiskLevel.MEDIUM -> Quad(RiskMedFg, RiskMedBg, RiskMedBorder, Icons.Rounded.WarningAmber)
        RiskLevel.HIGH -> Quad(RiskHighFg, RiskHighBg, RiskHighBorder, Icons.Rounded.Dangerous)
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 11.dp,
                vertical = if (compact) 3.dp else 5.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = level.label,
                tint = fg,
                modifier = Modifier.size(if (compact) 12.dp else 14.dp)
            )
            Text(
                text = if (compact) level.name.lowercase().replaceFirstChar { it.uppercase() } else level.label,
                style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = fg
            )
        }
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

@Composable
fun TokenAvatar(
    symbol: String,
    logoUrl: String?,
    size: Dp = 42.dp,
    modifier: Modifier = Modifier
) {
    val label = symbol.take(3).uppercase()
    val tint = when (symbol.uppercase()) {
        "USDC" -> listOf(Color(0xFF2775CA), Color(0xFF4F9CF9))
        "SOL" -> listOf(Color(0xFF3B82F6), Color(0xFF06B6D4))
        "JUP" -> listOf(Color(0xFF0EA5E9), Color(0xFF10B981))
        "BONK" -> listOf(Color(0xFFF59E0B), Color(0xFFFB923C))
        "SKR" -> listOf(SoftBlueDeep, SoftBlueLight)
        else -> listOf(SoftBluePrimary, Color(0xFF60A5FA))
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(tint)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = PureWhite
        )
        if (!logoUrl.isNullOrBlank()) {
            AsyncImage(
                model = logoUrl,
                contentDescription = "$symbol logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    testTag: String = "empty_state_card",
    modifier: Modifier = Modifier
) {
    VoidkinCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag),
        elevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(SoftBlueContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = SoftBluePrimary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = InkPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    onClick = onAction,
                    shape = RoundedCornerShape(999.dp),
                    color = SoftBlueContainer,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = SoftBlueDeep,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = InkPrimary
        )
        if (actionText != null && onAction != null) {
            Text(
                text = actionText,
                style = MaterialTheme.typography.labelLarge,
                color = SoftBluePrimary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
    }
}

fun parseRiskLevel(raw: String): RiskLevel =
    runCatching { RiskLevel.valueOf(raw) }.getOrDefault(RiskLevel.MEDIUM)
