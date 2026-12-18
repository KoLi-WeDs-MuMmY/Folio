package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class VellumPalette(
    val outerBackdrop: Color,
    val workspaceSurface: Color,
    val sidebarSurface: Color,
    val recessedWell: Color,
    val cardHoverSurface: Color,
    val selectedRowSurface: Color,
    val hairlineRule: Color,
    val treeConnector: Color,
    val primaryInk: Color,
    val secondaryInk: Color,
    val tertiaryInk: Color,
    val folderFront: Color,
    val folderBack: Color,
    val folderHighlight: Color,
    val folderPage: Color,
    val folderPageShadow: Color,
    val sageAccent: Color,
    val sageSoft: Color,
    val sageBorder: Color,
    val shadowTint: Color
)

private val LightVellumPalette = VellumPalette(
    outerBackdrop = AlabasterBackdrop,
    workspaceSurface = WarmPaperSurface,
    sidebarSurface = SidebarAlabaster,
    recessedWell = RecessedWell,
    cardHoverSurface = LinenHover,
    selectedRowSurface = SelectedPebble,
    hairlineRule = HairlineRule,
    treeConnector = TreeConnector,
    primaryInk = CharcoalInk,
    secondaryInk = SlateGraphite,
    tertiaryInk = MutedStoneInk,
    folderFront = FolderFrontSlate,
    folderBack = FolderBackSlate,
    folderHighlight = FolderRimHighlight,
    folderPage = FolderPageIvory,
    folderPageShadow = FolderPageEdge,
    sageAccent = BotanicalSage,
    sageSoft = SageMist,
    sageBorder = SageBorder,
    shadowTint = CharcoalInk
)

private val DarkVellumPalette = VellumPalette(
    outerBackdrop = ObsidianBackdrop,
    workspaceSurface = ObsidianSurface,
    sidebarSurface = ObsidianSidebar,
    recessedWell = ObsidianElevated,
    cardHoverSurface = ObsidianElevated,
    selectedRowSurface = Color(0xFF2D3336),
    hairlineRule = ObsidianBorder,
    treeConnector = Color(0xFF3F4649),
    primaryInk = AlabasterText,
    secondaryInk = WarmStoneSecondary,
    tertiaryInk = Color(0xFF7B8386),
    folderFront = Color(0xFF565C5F),
    folderBack = Color(0xFF3D4245),
    folderHighlight = Color(0xFF73797C),
    folderPage = Color(0xFFE7E3DA),
    folderPageShadow = Color(0xFF9C988E),
    sageAccent = SoftSageDark,
    sageSoft = DeepSageContainer,
    sageBorder = Color(0xFF425D50),
    shadowTint = Color.Black
)

val LocalVellumPalette = staticCompositionLocalOf { LightVellumPalette }

private val LightColorScheme = lightColorScheme(
    primary = BotanicalSage,
    onPrimary = WarmPaperSurface,
    primaryContainer = SageMist,
    onPrimaryContainer = DeepForestSage,
    secondary = SlateGraphite,
    onSecondary = WarmPaperSurface,
    secondaryContainer = SelectedPebble,
    onSecondaryContainer = CharcoalInk,
    tertiary = MutedOchre,
    onTertiary = WarmPaperSurface,
    tertiaryContainer = OchreWash,
    onTertiaryContainer = CharcoalInk,
    background = AlabasterBackdrop,
    onBackground = CharcoalInk,
    surface = WarmPaperSurface,
    onSurface = CharcoalInk,
    surfaceVariant = SidebarAlabaster,
    onSurfaceVariant = SlateGraphite,
    outline = HairlineRule,
    outlineVariant = TreeConnector
)

private val DarkColorScheme = darkColorScheme(
    primary = SoftSageDark,
    onPrimary = ObsidianBackdrop,
    primaryContainer = DeepSageContainer,
    onPrimaryContainer = AlabasterText,
    secondary = WarmStoneSecondary,
    onSecondary = ObsidianBackdrop,
    secondaryContainer = ObsidianElevated,
    onSecondaryContainer = AlabasterText,
    tertiary = MutedOchre,
    onTertiary = ObsidianBackdrop,
    background = ObsidianBackdrop,
    onBackground = AlabasterText,
    surface = ObsidianSurface,
    onSurface = AlabasterText,
    surfaceVariant = ObsidianSidebar,
    onSurfaceVariant = WarmStoneSecondary,
    outline = ObsidianBorder,
    outlineVariant = Color(0xFF3F4649)
)

object VellumTheme {
    val palette: VellumPalette
        @Composable
        get() = LocalVellumPalette.current
}

@Composable
fun VellumAppTheme(
    darkTheme: Boolean = false,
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
