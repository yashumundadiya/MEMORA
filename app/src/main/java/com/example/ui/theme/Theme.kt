package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.data.local.ThemeMode

private val MemoraLightColorScheme = lightColorScheme(
    primary = DeepBrown,
    onPrimary = PureWhite,
    primaryContainer = SoftBeige,
    onPrimaryContainer = DeepBrownDark,
    secondary = MutedTerracotta,
    onSecondary = PureWhite,
    secondaryContainer = TerracottaSoft,
    onSecondaryContainer = DeepBrownDark,
    tertiary = MutedTerracotta,
    onTertiary = PureWhite,
    background = WarmCream,
    onBackground = DarkCharcoal,
    surface = WarmCream,
    onSurface = DarkCharcoal,
    surfaceVariant = SoftCream,
    onSurfaceVariant = MutedEspresso,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = SoftCream,
    surfaceContainer = SoftBeige,
    surfaceContainerHigh = SoftBeige,
    surfaceContainerHighest = WarmBorder,
    outline = WarmBorder,
    outlineVariant = SoftBeige,
    error = SoftRoseError,
    onError = PureWhite,
    errorContainer = RoseErrorContainer,
    onErrorContainer = SoftRoseError
)

private val MemoraDarkColorScheme = darkColorScheme(
    primary = SandPrimary,
    onPrimary = SandOnPrimary,
    primaryContainer = EspressoSurfaceVariant,
    onPrimaryContainer = WarmIvoryText,
    secondary = TerracottaDark,
    onSecondary = SandOnPrimary,
    secondaryContainer = TerracottaDarkContainer,
    onSecondaryContainer = WarmIvoryText,
    tertiary = TerracottaDark,
    onTertiary = SandOnPrimary,
    background = EspressoBackground,
    onBackground = WarmIvoryText,
    surface = EspressoSurface,
    onSurface = WarmIvoryText,
    surfaceVariant = EspressoSurfaceVariant,
    onSurfaceVariant = WarmMutedText,
    surfaceContainerLowest = EspressoCard,
    surfaceContainerLow = EspressoSurface,
    surfaceContainer = EspressoSurfaceVariant,
    surfaceContainerHigh = EspressoSurfaceVariant,
    surfaceContainerHighest = EspressoBorder,
    outline = EspressoBorder,
    outlineVariant = EspressoSurfaceVariant,
    error = DarkError,
    onError = SandOnPrimary,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkError
)

val MemoraShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MemoraTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) MemoraDarkColorScheme else MemoraLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MemoraTypography,
        shapes = MemoraShapes,
        content = content
    )
}
