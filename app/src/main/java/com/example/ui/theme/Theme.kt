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
    val specularTop: Color,
    val specularBottom: Color,
    val shadowColor: Color
)

private fun buildPalette(isDark: Boolean, accentPreset: AccentPreset): VellumPalette {
    val (accent, active, chip) = when (accentPreset) {
        AccentPreset.SAGE -> Triple(
            AccentSagePrimary,
            if (isDark) AccentSageActive else AccentSagePrimary,
            if (isDark) AccentSageChipDark else AccentSageChipLight
        )
        AccentPreset.SLATE_BLUE -> Triple(
            AccentSlateBluePrimary,
            if (isDark) AccentSlateBlueActive else AccentSlateBluePrimary,
            if (isDark) AccentSlateBlueChipDark else AccentSlateBlueChipLight
        )
        AccentPreset.WARM_OCHRE -> Triple(
            AccentOchrePrimary,
            if (isDark) AccentOchreActive else AccentOchrePrimary,
            if (isDark) AccentOchreChipDark else AccentOchreChipLight
        )
        AccentPreset.TERRACOTTA -> Triple(
            AccentTerracottaPrimary,
            if (isDark) AccentTerracottaActive else AccentTerracottaPrimary,
            if (isDark) AccentTerracottaChipDark else AccentTerracottaChipLight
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
            recessedWell = AmoledPureBlack,
            selectedRowSurface = DarkSelectedRow,
            treeConnector = DarkCardBorder,
            primaryInk = DarkTextPrimary,
            secondaryInk = DarkTextSecondary,
            mutedInk = DarkTextMuted,
            sageAccent = accent,
            sageActive = active,
            sageChipBg = chip,
            sageBorder = accent.copy(alpha = 0.45f),
            specularTop = Color.White.copy(alpha = 0.16f),
            specularBottom = Color.White.copy(alpha = 0.03f),
            shadowColor = Color.Black.copy(alpha = 0.85f)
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
            recessedWell = LightPureBackdrop.copy(alpha = 0.65f),
            selectedRowSurface = LightSelectedRow,
            treeConnector = LightCardBorder,
            primaryInk = LightTextPrimary,
            secondaryInk = LightTextSecondary,
            mutedInk = LightTextMuted,
            sageAccent = accent,
            sageActive = active,
            sageChipBg = chip,
            sageBorder = accent.copy(alpha = 0.35f),
            specularTop = Color.White.copy(alpha = 0.85f),
            specularBottom = Color.Black.copy(alpha = 0.08f),
            shadowColor = Color.Black.copy(alpha = 0.16f)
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
            onPrimary = DarkTextPrimary,
            primaryContainer = vellumPalette.sageChipBg,
            onPrimaryContainer = DarkTextPrimary,
            secondary = DarkTextSecondary,
            onSecondary = AmoledPureBlack,
            secondaryContainer = DarkSelectedRow,
            onSecondaryContainer = DarkTextPrimary,
            tertiary = vellumPalette.sageActive,
            onTertiary = AmoledPureBlack,
            background = AmoledPureBlack,
            onBackground = DarkTextPrimary,
            surface = IslandGradientTopDark,
            onSurface = DarkTextPrimary,
            surfaceVariant = IslandGradientBottomDark,
            onSurfaceVariant = DarkTextSecondary,
            outline = DarkCardBorder,
            outlineVariant = DarkCardBorder
        )
    } else {
        lightColorScheme(
            primary = vellumPalette.sageAccent,
            onPrimary = LightCardSurface,
            primaryContainer = vellumPalette.sageChipBg,
            onPrimaryContainer = LightTextPrimary,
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
            outlineVariant = LightCardBorder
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
