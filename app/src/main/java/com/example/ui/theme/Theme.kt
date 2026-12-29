package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.local.ThemeMode

private val HushCallDarkScheme = darkColorScheme(
    primary = EmeraldMint,
    onPrimary = ObsidianCanvas,
    primaryContainer = EmeraldMintDim,
    onPrimaryContainer = EmeraldMint,
    secondary = CarrierBlue,
    onSecondary = ObsidianCanvas,
    secondaryContainer = CarrierBlueContainerDark,
    onSecondaryContainer = CarrierBlue,
    tertiary = CautionAmber,
    onTertiary = ObsidianCanvas,
    tertiaryContainer = CautionAmberContainerDark,
    onTertiaryContainer = CautionAmber,
    error = SignalCoral,
    onError = ObsidianCanvas,
    errorContainer = SignalCoralContainerDark,
    onErrorContainer = SignalCoral,
    background = ObsidianCanvas,
    onBackground = EmeraldTextOnDark,
    surface = ObsidianSurface,
    onSurface = EmeraldTextOnDark,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = SageMutedOnDark,
    surfaceContainerLowest = ObsidianCanvas,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    surfaceContainerHighest = ObsidianSurfaceHighest,
    outline = DarkHairline,
    outlineVariant = DarkHairline
)

private val HushCallLightScheme = lightColorScheme(
    primary = ForestEmerald,
    onPrimary = AlabasterSurface,
    primaryContainer = ForestEmeraldSoft,
    onPrimaryContainer = ForestEmerald,
    secondary = CarrierBlueDarkText,
    onSecondary = AlabasterSurface,
    secondaryContainer = CarrierBlueContainerLight,
    onSecondaryContainer = CarrierBlueDarkText,
    tertiary = CautionAmberDarkText,
    onTertiary = AlabasterSurface,
    tertiaryContainer = CautionAmberContainerLight,
    onTertiaryContainer = CautionAmberDarkText,
    error = SignalCoralDarkText,
    onError = AlabasterSurface,
    errorContainer = SignalCoralContainerLight,
    onErrorContainer = SignalCoralDarkText,
    background = AlabasterCanvas,
    onBackground = InkOnLight,
    surface = AlabasterSurface,
    onSurface = InkOnLight,
    surfaceVariant = AlabasterSurfaceHigh,
    onSurfaceVariant = SlateMutedOnLight,
    surfaceContainerLowest = AlabasterSurface,
    surfaceContainerLow = AlabasterCanvas,
    surfaceContainer = AlabasterSurfaceHigh,
    surfaceContainerHigh = AlabasterSurfaceHighest,
    surfaceContainerHighest = AlabasterSurfaceHighest,
    outline = LightHairline,
    outlineVariant = LightHairline
)

val HushCallShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun HushCallTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    val colorScheme = if (useDark) HushCallDarkScheme else HushCallLightScheme
    val extras = if (useDark) DarkPaletteExtras else LightPaletteExtras
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !useDark
            insetsController.isAppearanceLightNavigationBars = !useDark
        }
    }

    CompositionLocalProvider(LocalHushCallExtras provides extras) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = HushCallTypography,
            shapes = HushCallShapes,
            content = content
        )
    }
}
