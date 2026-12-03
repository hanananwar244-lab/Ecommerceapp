package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = DawoodBurgundy,
    onPrimary = PureWhiteSurface,
    primaryContainer = BurgundySoftTint,
    onPrimaryContainer = DawoodBurgundy,
    secondary = DawoodBurgundy,
    onSecondary = PureWhiteSurface,
    secondaryContainer = BurgundySoftTint,
    onSecondaryContainer = BurgundyPressed,
    tertiary = InStockEmerald,
    onTertiary = PureWhiteSurface,
    background = PureWhiteBackground,
    onBackground = DawoodBlack,
    surface = PureWhiteSurface,
    onSurface = DawoodBlack,
    surfaceVariant = LightCardBackground,
    onSurfaceVariant = SecondaryGreyText,
    outline = HairlineLightBorder,
    outlineVariant = SubtleSurfaceContainer,
    error = DawoodBurgundy,
    onError = PureWhiteSurface,
)

private val DarkColorScheme = darkColorScheme(
    primary = BurgundyDarkHighlight,
    onPrimary = PureWhiteText,
    primaryContainer = BurgundyDarkContainer,
    onPrimaryContainer = Color(0xFFFFDADF),
    secondary = BurgundyDarkHighlight,
    onSecondary = PureWhiteText,
    secondaryContainer = BurgundyDarkContainer,
    onSecondaryContainer = Color(0xFFFFDADF),
    tertiary = Color(0xFF5CE09D),
    onTertiary = DarkBackground,
    background = DarkBackground,
    onBackground = PureWhiteText,
    surface = DarkSurface,
    onSurface = PureWhiteText,
    surfaceVariant = DarkCardContainer,
    onSurfaceVariant = DarkMutedText,
    outline = DarkHairline,
    outlineVariant = DarkSubtleOutline,
    error = SoftRoseError,
    onError = DarkBackground,
)

private val DawoodShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun DawoodDesignersTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = DawoodShapes,
        content = content,
    )
}
