package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class VellumPalette(
    val isDark: Boolean,
    val canvasBackground: Color,
    val railSidebarSurface: Color,
    val cardSurface: Color,
    val cardElevatedSurface: Color,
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
    val folderFront: Color,
    val folderBack: Color,
    val folderHighlight: Color,
    val folderPage: Color,
    val folderPageEdge: Color,
    val cardShadowElevation: Dp,
    val shadowTint: Color
)

private val DarkVellumPalette = VellumPalette(
    isDark = true,
    canvasBackground = DarkCanvasBg,
    railSidebarSurface = DarkRailSidebar,
    cardSurface = DarkCardSurface,
    cardElevatedSurface = DarkCardSurface,
    cardBorder = DarkCardBorder,
    recessedWell = DarkCanvasBg,
    selectedRowSurface = DarkSelectedRow,
    treeConnector = DarkCardBorder,
    primaryInk = DarkTextPrimary,
    secondaryInk = DarkTextSecondary,
    mutedInk = DarkTextMuted,
    sageAccent = DarkSagePrimary,
    sageActive = DarkSageActive,
    sageChipBg = DarkSageChipBg,
    sageBorder = DarkSagePrimary.copy(alpha = 0.45f),
    folderFront = DarkFolderFront,
    folderBack = DarkFolderBack,
    folderHighlight = DarkFolderHighlight,
    folderPage = DarkFolderPage,
    folderPageEdge = DarkFolderPageEdge,
    cardShadowElevation = 0.dp,
    shadowTint = Color.Transparent
)

private val LightVellumPalette = VellumPalette(
    isDark = false,
    canvasBackground = LightWorkspaceSurface,
    railSidebarSurface = LightRailSidebar,
    cardSurface = LightWorkspaceSurface,
    cardElevatedSurface = LightCardHover,
    cardBorder = LightCardBorder,
    recessedWell = LightRecessedWell,
    selectedRowSurface = LightSelectedRow,
    treeConnector = LightTreeConnector,
    primaryInk = LightTextPrimary,
    secondaryInk = LightTextSecondary,
    mutedInk = LightTextMuted,
    sageAccent = LightSagePrimary,
    sageActive = LightSageActive,
    sageChipBg = LightSageChipBg,
    sageBorder = LightSagePrimary.copy(alpha = 0.35f),
    folderFront = LightFolderFront,
    folderBack = LightFolderBack,
    folderHighlight = LightFolderHighlight,
    folderPage = LightFolderPage,
    folderPageEdge = LightFolderPageEdge,
    cardShadowElevation = 4.dp,
    shadowTint = LightTextPrimary
)

val LocalVellumPalette = staticCompositionLocalOf { DarkVellumPalette }

private val DarkColorScheme = darkColorScheme(
    primary = DarkSagePrimary,
    onPrimary = DarkTextPrimary,
    primaryContainer = DarkSageChipBg,
    onPrimaryContainer = DarkTextPrimary,
    secondary = DarkTextSecondary,
    onSecondary = DarkCanvasBg,
    secondaryContainer = DarkSelectedRow,
    onSecondaryContainer = DarkTextPrimary,
    tertiary = DarkSageActive,
    onTertiary = DarkCanvasBg,
    background = DarkCanvasBg,
    onBackground = DarkTextPrimary,
    surface = DarkCardSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkRailSidebar,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkCardBorder,
    outlineVariant = DarkCardBorder
)

private val LightColorScheme = lightColorScheme(
    primary = LightSagePrimary,
    onPrimary = LightWorkspaceSurface,
    primaryContainer = LightSageChipBg,
    onPrimaryContainer = LightTextPrimary,
    secondary = LightTextSecondary,
    onSecondary = LightWorkspaceSurface,
    secondaryContainer = LightSelectedRow,
    onSecondaryContainer = LightTextPrimary,
    tertiary = MutedOchre,
    onTertiary = LightWorkspaceSurface,
    background = LightCanvasBg,
    onBackground = LightTextPrimary,
    surface = LightWorkspaceSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightRailSidebar,
    onSurfaceVariant = LightTextSecondary,
    outline = LightCardBorder,
    outlineVariant = LightTreeConnector
)

object VellumTheme {
    val palette: VellumPalette
        @Composable
        get() = LocalVellumPalette.current
}

@Composable
fun VellumAppTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val vellumPalette = if (darkTheme) DarkVellumPalette else LightVellumPalette

    CompositionLocalProvider(LocalVellumPalette provides vellumPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VellumTypography,
            content = content
        )
    }
}
