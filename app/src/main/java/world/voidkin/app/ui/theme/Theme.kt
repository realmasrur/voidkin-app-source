package world.voidkin.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val VoidkinLightColorScheme = lightColorScheme(
    primary = SoftBluePrimary,
    onPrimary = PureWhite,
    primaryContainer = SoftBlueContainer,
    onPrimaryContainer = OnSoftBlueContainer,
    secondary = SkySecondary,
    onSecondary = PureWhite,
    secondaryContainer = SkyContainer,
    onSecondaryContainer = OnSkyContainer,
    tertiary = PeriwinkleTertiary,
    onTertiary = PureWhite,
    tertiaryContainer = PeriwinkleContainer,
    onTertiaryContainer = InkPrimary,
    background = CanvasIceWhite,
    onBackground = InkPrimary,
    surface = PureWhite,
    onSurface = InkPrimary,
    surfaceVariant = SoftSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = ColorTokens.SurfaceLow,
    surfaceContainer = SoftSurfaceVariant,
    surfaceContainerHigh = ColorTokens.SurfaceHigh,
    outline = SoftBorderStrong,
    outlineVariant = SoftBorder,
    error = RiskHighFg,
    onError = PureWhite,
    errorContainer = RiskHighBg,
    onErrorContainer = RiskHighFg
)

private object ColorTokens {
    val SurfaceLow = androidx.compose.ui.graphics.Color(0xFFF8FBFF)
    val SurfaceHigh = androidx.compose.ui.graphics.Color(0xFFE3ECF9)
}

val VoidkinShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun VoidkinTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = VoidkinLightColorScheme,
        typography = VoidkinTypography,
        shapes = VoidkinShapes,
        content = content
    )
}
