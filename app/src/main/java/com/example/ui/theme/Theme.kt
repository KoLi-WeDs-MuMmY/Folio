package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.core.settings.AccentPreset

@Immutable
data class VellumPalette(
    val isDark: Boolean,
    val rootBackdrop: Color,
    val islandTop: Color,
    val islandBottom: Color,
    val bottomSheetSurface: Color,
    val cardSurface: Color,
    val cardBorder: Color,
    val recessedWell: Color,
    val selectedRowSurface: Color,
    val treeConnector: Color,
    val primaryInk: Color,
    val secondaryInk: Color,
    val mutedInk: Color,
    val sageAccent: Color,
    val sageActive: Color,
    val sageChipBg: Color,
    val sageBorder: Color,
    val onPrimaryContainer: Color,
    val errorRed: Color,
    val fileSheetTop: Color,
    val fileSheetBottom: Color,
    val fileStack1Top: Color,
    val fileStack1Bottom: Color,
    val fileStack2Top: Color,
    val fileStack2Bottom: Color,
    val specularTop: Color,
    val specularBottom: Color,
    val shadowColor: Color
)

private fun buildPalette(isDark: Boolean, accentPreset: AccentPreset): VellumPalette {
    val (accent, active, chip, onChip) = when (accentPreset) {
        AccentPreset.SAGE -> listOf(
            AccentSagePrimary,
            if (isDark) AccentSageActive else AccentSagePrimary,
            if (isDark) AccentSageChipDark.copy(alpha = 0.55f) else AccentSageChipLight,
            if (isDark) AccentSageOnChipDark else AccentSageOnChipLight
        )
        AccentPreset.SLATE_BLUE -> listOf(
            AccentSlateBluePrimary,
            if (isDark) AccentSlateBlueActive else AccentSlateBluePrimary,
            if (isDark) AccentSlateBlueChipDark.copy(alpha = 0.65f) else AccentSlateBlueChipLight,
            if (isDark) Color(0xFFBAE6FD) else Color(0xFF1E3A5F)
        )
        AccentPreset.WARM_OCHRE -> listOf(
            AccentOchrePrimary,
            if (isDark) AccentOchreActive else AccentOchrePrimary,
            if (isDark) AccentOchreChipDark.copy(alpha = 0.65f) else AccentOchreChipLight,
            if (isDark) Color(0xFFF5E6D3) else Color(0xFF543B1B)
        )
        AccentPreset.TERRACOTTA -> listOf(
            AccentTerracottaPrimary,
            if (isDark) AccentTerracottaActive else AccentTerracottaPrimary,
            if (isDark) AccentTerracottaChipDark.copy(alpha = 0.72f) else AccentTerracottaChipLight,
            if (isDark) Color(0xFFFCA5A5) else Color(0xFF7F1D1D)
        )
    }

    return if (isDark) {
        VellumPalette(
            isDark = true,
            rootBackdrop = AmoledPureBlack,
            islandTop = IslandGradientTopDark,
            islandBottom = IslandGradientBottomDark,
            bottomSheetSurface = BottomSheetSurfaceDark,
            cardSurface = DarkCardSurface,
            cardBorder = DarkCardBorder,
            recessedWell = DarkInputSurface,
            selectedRowSurface = DarkSelectedRow,
            treeConnector = DarkCardBorder,
            primaryInk = DarkTextPrimary,
            secondaryInk = DarkTextSecondary,
            mutedInk = DarkTextMuted,
            sageAccent = accent,
            sageActive = active,
            sageChipBg = chip,
            sageBorder = accent.copy(alpha = 0.45f),
            onPrimaryContainer = onChip,
            errorRed = StitchErrorDark,
            fileSheetTop = Color(0xFF181C24),
            fileSheetBottom = Color(0xFF101319),
            fileStack1Top = Color(0xFF191D26),
            fileStack1Bottom = Color(0xFF11141B),
            fileStack2Top = Color(0xFF13161D),
            fileStack2Bottom = Color(0xFF0D0F14),
            specularTop = Color.White.copy(alpha = 0.16f),
            specularBottom = Color.White.copy(alpha = 0.03f),
            shadowColor = Color.Black.copy(alpha = 0.90f)
        )
    } else {
        VellumPalette(
            isDark = false,
            rootBackdrop = LightPureBackdrop,
            islandTop = LightIslandTop,
            islandBottom = LightIslandBottom,
            bottomSheetSurface = LightBottomSheetSurface,
            cardSurface = LightCardSurface,
            cardBorder = LightCardBorder,
            recessedWell = LightInputSurface,
            selectedRowSurface = LightSelectedRow,
            treeConnector = Color(0xFFD2DAE4),
            primaryInk = LightTextPrimary,
            secondaryInk = LightTextSecondary,
            mutedInk = LightTextMuted,
            sageAccent = accent,
            sageActive = active,
            sageChipBg = chip,
            sageBorder = accent.copy(alpha = 0.34f),
            onPrimaryContainer = onChip,
            errorRed = StitchErrorLight,
            fileSheetTop = Color(0xFFFFFFFF),
            fileSheetBottom = Color(0xFFFAFBFD),
            fileStack1Top = Color(0xFFF8FAFC),
            fileStack1Bottom = Color(0xFFF1F5F9),
            fileStack2Top = Color(0xFFF1F5F9),
            fileStack2Bottom = Color(0xFFE8EEF5),
            specularTop = Color.White.copy(alpha = 0.96f),
            specularBottom = Color(0xFF0F172A).copy(alpha = 0.09f),
            shadowColor = Color(0xFF0F172A).copy(alpha = 0.14f)
        )
    }
}

val LocalVellumPalette = staticCompositionLocalOf { buildPalette(isDark = true, accentPreset = AccentPreset.SAGE) }

object VellumTheme {
    val palette: VellumPalette
        @Composable
        get() = LocalVellumPalette.current
}

@Composable
fun VellumAppTheme(
    darkTheme: Boolean = true,
    accentPreset: AccentPreset = AccentPreset.SAGE,
    content: @Composable () -> Unit
) {
    val vellumPalette = buildPalette(isDark = darkTheme, accentPreset = accentPreset)
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = vellumPalette.sageAccent,
            onPrimary = AmoledPureBlack,
            primaryContainer = AccentSageChipDark,
            onPrimaryContainer = AccentSageOnChipDark,
            secondary = DarkTextSecondary,
            onSecondary = AmoledPureBlack,
            secondaryContainer = DarkSelectedRow,
            onSecondaryContainer = DarkTextPrimary,
            tertiary = vellumPalette.sageActive,
            onTertiary = AmoledPureBlack,
            background = AmoledPureBlack,
            onBackground = DarkTextPrimary,
            surface = StitchSurfaceDark,
            onSurface = DarkTextPrimary,
            surfaceVariant = IslandGradientBottomDark,
            onSurfaceVariant = DarkTextSecondary,
            outline = DarkTextMuted,
            outlineVariant = DarkCardBorder,
            error = StitchErrorDark,
            onError = Color(0xFF070707)
        )
    } else {
        lightColorScheme(
            primary = vellumPalette.sageAccent,
            onPrimary = LightCardSurface,
            primaryContainer = vellumPalette.sageChipBg,
            onPrimaryContainer = vellumPalette.onPrimaryContainer,
            secondary = LightTextSecondary,
            onSecondary = LightCardSurface,
            secondaryContainer = LightSelectedRow,
            onSecondaryContainer = LightTextPrimary,
            tertiary = vellumPalette.sageActive,
            onTertiary = LightCardSurface,
            background = LightPureBackdrop,
            onBackground = LightTextPrimary,
            surface = LightIslandTop,
            onSurface = LightTextPrimary,
            surfaceVariant = LightIslandBottom,
            onSurfaceVariant = LightTextSecondary,
            outline = LightCardBorder,
            outlineVariant = LightCardBorder,
            error = StitchErrorLight,
            onError = LightCardSurface
        )
    }

    CompositionLocalProvider(LocalVellumPalette provides vellumPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VellumTypography,
            content = content
        )
    }
}
