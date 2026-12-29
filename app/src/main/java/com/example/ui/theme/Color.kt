package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Dark Obsidian-Emerald Palette
val ObsidianCanvas = Color(0xFF0A110F)
val ObsidianSurface = Color(0xFF111A17)
val ObsidianSurfaceHigh = Color(0xFF172420)
val ObsidianSurfaceHighest = Color(0xFF20312B)
val EmeraldMint = Color(0xFF2ED59C)
val EmeraldMintDim = Color(0xFF153D30)
val EmeraldTextOnDark = Color(0xFFEAF5F0)
val SageMutedOnDark = Color(0xFF8EA79E)
val DarkHairline = Color(0xFF22342E)

// Light Alabaster-Sage Palette
val AlabasterCanvas = Color(0xFFF3F7F5)
val AlabasterSurface = Color(0xFFFFFFFF)
val AlabasterSurfaceHigh = Color(0xFFEBF2EF)
val AlabasterSurfaceHighest = Color(0xFFE0EAE6)
val ForestEmerald = Color(0xFF006D51)
val ForestEmeraldSoft = Color(0xFFCDEEE2)
val InkOnLight = Color(0xFF10201B)
val SlateMutedOnLight = Color(0xFF526860)
val LightHairline = Color(0xFFD3DFDA)

// Semantic Accents
val SignalCoral = Color(0xFFFF6B6B)
val SignalCoralContainerDark = Color(0xFF3E1C1C)
val SignalCoralContainerLight = Color(0xFFFFE5E5)
val SignalCoralDarkText = Color(0xFFB32626)

val CautionAmber = Color(0xFFFFB454)
val CautionAmberContainerDark = Color(0xFF382812)
val CautionAmberContainerLight = Color(0xFFFFF0D9)
val CautionAmberDarkText = Color(0xFF9A5B00)

val CarrierBlue = Color(0xFF69B4FF)
val CarrierBlueContainerDark = Color(0xFF162C42)
val CarrierBlueContainerLight = Color(0xFFE0F0FF)
val CarrierBlueDarkText = Color(0xFF10579E)

@Immutable
data class HushCallPaletteExtras(
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val cardBorder: Color,
    val heroScrimStart: Color,
    val heroScrimEnd: Color
)

val DarkPaletteExtras = HushCallPaletteExtras(
    success = EmeraldMint,
    successContainer = EmeraldMintDim,
    warning = CautionAmber,
    warningContainer = CautionAmberContainerDark,
    danger = SignalCoral,
    dangerContainer = SignalCoralContainerDark,
    info = CarrierBlue,
    infoContainer = CarrierBlueContainerDark,
    cardBorder = DarkHairline,
    heroScrimStart = Color(0xCC0A110F),
    heroScrimEnd = Color(0xF50A110F)
)

val LightPaletteExtras = HushCallPaletteExtras(
    success = ForestEmerald,
    successContainer = ForestEmeraldSoft,
    warning = CautionAmberDarkText,
    warningContainer = CautionAmberContainerLight,
    danger = SignalCoralDarkText,
    dangerContainer = SignalCoralContainerLight,
    info = CarrierBlueDarkText,
    infoContainer = CarrierBlueContainerLight,
    cardBorder = LightHairline,
    heroScrimStart = Color(0xB80A1C16),
    heroScrimEnd = Color(0xE80A1C16)
)

val LocalHushCallExtras = staticCompositionLocalOf { DarkPaletteExtras }
