package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = SaffronPrimary,
    onPrimary = SaffronOnPrimary,
    primaryContainer = MarigoldContainer,
    onPrimaryContainer = MarigoldOnContainer,
    secondary = TempleGoldSecondary,
    onSecondary = TempleGoldOnSecondary,
    secondaryContainer = BrassContainer,
    onSecondaryContainer = BrassOnContainer,
    tertiary = PeacockTertiary,
    onTertiary = PeacockOnTertiary,
    tertiaryContainer = PeacockContainer,
    onTertiaryContainer = PeacockOnContainer,
    background = IvoryBackground,
    onBackground = SandalwoodCharcoal,
    surface = WarmParchmentSurface,
    onSurface = SandalwoodCharcoal,
    surfaceVariant = SoftCreamVariant,
    onSurfaceVariant = WarmUmberVariant,
    surfaceContainerLowest = androidx.compose.ui.graphics.Color(0xFFFFFFFF),
    surfaceContainerLow = androidx.compose.ui.graphics.Color(0xFFFDF5EC),
    surfaceContainer = androidx.compose.ui.graphics.Color(0xFFF7ECE0),
    surfaceContainerHigh = androidx.compose.ui.graphics.Color(0xFFF1E3D3),
    surfaceContainerHighest = androidx.compose.ui.graphics.Color(0xFFEAD9C6),
    outline = SandalwoodOutline,
    outlineVariant = SandalwoodOutlineVariant,
    error = SacredCrimson
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkSaffronPrimary,
    onPrimary = DarkSaffronOnPrimary,
    primaryContainer = DarkEmberContainer,
    onPrimaryContainer = DarkEmberOnContainer,
    secondary = DarkBrassSecondary,
    onSecondary = DarkBrassOnSecondary,
    secondaryContainer = DarkBrassContainer,
    onSecondaryContainer = DarkBrassOnContainer,
    tertiary = DarkPeacockTertiary,
    onTertiary = DarkPeacockOnTertiary,
    tertiaryContainer = DarkPeacockContainer,
    onTertiaryContainer = DarkPeacockOnContainer,
    background = ObsidianMaroonBg,
    onBackground = CreamOnDark,
    surface = DarkUmberSurface,
    onSurface = CreamOnDark,
    surfaceVariant = DarkCardSurface,
    onSurfaceVariant = WarmTanVariant,
    surfaceContainerLowest = androidx.compose.ui.graphics.Color(0xFF110B08),
    surfaceContainerLow = androidx.compose.ui.graphics.Color(0xFF1F1611),
    surfaceContainer = DarkCardSurface,
    surfaceContainerHigh = DarkCardElevated,
    surfaceContainerHighest = androidx.compose.ui.graphics.Color(0xFF3E2C22),
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant
)

val BhaktiShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

enum class AppThemeMode(val labelMarathi: String) {
    SYSTEM("सिस्टीम"),
    LIGHT("दिवस (उबदार)"),
    DARK("संध्या (गडद)")
}

@Composable
fun BhaktiNaadTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = BhaktiTypography,
        shapes = BhaktiShapes,
        content = content
    )
}
