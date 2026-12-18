package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.database.PageTemplate
import com.example.core.settings.AccentPreset
import com.example.core.settings.AutoSyncCadence
import com.example.core.settings.PressureCurve
import com.example.core.settings.SettingsCategory
import com.example.core.settings.StorageBreakdown
import com.example.core.settings.VellumSettingsState
import com.example.feature.library.model.LibraryViewMode
import com.example.feature.library.model.SortOrder
import com.example.ui.components.FloatingIslandSurface
import com.example.ui.components.VellumFolioLogo
import com.example.ui.theme.AccentOchrePrimary
import com.example.ui.theme.AccentSagePrimary
import com.example.ui.theme.AccentSlateBluePrimary
import com.example.ui.theme.AccentTerracottaPrimary
import com.example.ui.theme.AmoledPureBlack
import com.example.ui.theme.DarkCardSurface
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.LightCardSurface
import com.example.ui.theme.LightPureBackdrop
import com.example.ui.theme.VellumMonoFamily
import com.example.ui.theme.VellumTheme
import kotlin.math.roundToInt

/**
 * Dedicated full-screen Settings route rendered on #000000 pure AMOLED black with detached
 * floating 3D islands in both Landscape (240.dp sidebar + detail pane) and Portrait (grouped R=22.dp cards).
 * Backed by DataStore preferences and real workspace storage stats.
 */
@Composable
fun SettingsScreen(
    settings: VellumSettingsState,
    storageBreakdown: StorageBreakdown,
    activeCategory: SettingsCategory,
    isLandscape: Boolean,
    onBack: () -> Unit,
    onSelectCategory: (SettingsCategory) -> Unit,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetAccentPreset: (AccentPreset) -> Unit,
    onSetFrostedBlurEnabled: (Boolean) -> Unit,
    onSetFrostedIntensity: (Float) -> Unit,
    onSetLaunchSoundEnabled: (Boolean) -> Unit = {},
    onSetPalmRejection: (Boolean) -> Unit,
    onSetPressureCurve: (PressureCurve) -> Unit,
    onSetPaperTemplate: (PageTemplate) -> Unit,
    onSetAutoCollapseToolbar: (Boolean) -> Unit,
    onSetDefaultViewMode: (LibraryViewMode) -> Unit,
    onSetDefaultSortOrder: (SortOrder) -> Unit,
    onSetLiveFolderPreviews: (Boolean) -> Unit,
    onSetAutoSyncCadence: (AutoSyncCadence) -> Unit,
    onShareBackupArchive: () -> Unit,
    onSaveBackupToDownloads: () -> Unit,
    onClearThumbnailCache: () -> Unit
) {
    val palette = VellumTheme.palette

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.rootBackdrop)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(12.dp)
            .testTag("settings_screen_root"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        FloatingIslandSurface(
            cornerRadius = 24.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back_to_library),
                        tint = palette.primaryInk
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.label_settings),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = EditorialSerifFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = palette.primaryInk,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.sageChipBg,
                    modifier = Modifier
                        .padding(end = 10.dp)
                        .border(1.dp, palette.sageBorder, RoundedCornerShape(14.dp))
                ) {
                    Text(
                        text = "v2.4 · Studio",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily),
                        color = palette.sageActive,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        if (isLandscape) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FloatingIslandSurface(
                    cornerRadius = 24.dp,
                    modifier = Modifier
                        .width(240.dp)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp)
                    ) {
                        Text(
                            text = "PREFERENCES",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = VellumMonoFamily,
                                letterSpacing = 1.2.sp
                            ),
                            color = palette.mutedInk,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        SettingsCategory.entries.forEach { category ->
                            val selected = activeCategory == category
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) palette.selectedRowSurface else Color.Transparent)
                                    .clickable { onSelectCategory(category) }
                                    .padding(horizontal = 12.dp)
                                    .testTag("settings_cat_${category.name.lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = categoryIcon(category),
                                    contentDescription = null,
                                    tint = if (selected) palette.sageActive else palette.secondaryInk,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = category.label,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (selected) palette.primaryInk else palette.secondaryInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VellumFolioLogo(
                                size = 24.dp,
                                contentDescription = stringResource(R.string.cd_brand_logo)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = EditorialSerifFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = palette.secondaryInk
                            )
                        }
                    }
                }

                FloatingIslandSurface(
                    cornerRadius = 24.dp,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    AnimatedContent(
                        targetState = activeCategory,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "settings_detail_pane",
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(28.dp)
                    ) { category ->
                        SettingsSectionContent(
                            category = category,
                            settings = settings,
                            storageBreakdown = storageBreakdown,
                            onSetDarkTheme = onSetDarkTheme,
                            onSetAccentPreset = onSetAccentPreset,
                            onSetFrostedBlurEnabled = onSetFrostedBlurEnabled,
                            onSetFrostedIntensity = onSetFrostedIntensity,
                            onSetLaunchSoundEnabled = onSetLaunchSoundEnabled,
                            onSetPalmRejection = onSetPalmRejection,
                            onSetPressureCurve = onSetPressureCurve,
                            onSetPaperTemplate = onSetPaperTemplate,
                            onSetAutoCollapseToolbar = onSetAutoCollapseToolbar,
                            onSetDefaultViewMode = onSetDefaultViewMode,
                            onSetDefaultSortOrder = onSetDefaultSortOrder,
                            onSetLiveFolderPreviews = onSetLiveFolderPreviews,
                            onSetAutoSyncCadence = onSetAutoSyncCadence,
                            onShareBackupArchive = onShareBackupArchive,
                            onSaveBackupToDownloads = onSaveBackupToDownloads,
                            onClearThumbnailCache = onClearThumbnailCache
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SettingsCategory.entries.forEach { category ->
                    FloatingIslandSurface(
                        cornerRadius = 22.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.padding(18.dp)) {
                            SettingsSectionContent(
                                category = category,
                                settings = settings,
                                storageBreakdown = storageBreakdown,
                                onSetDarkTheme = onSetDarkTheme,
                                onSetAccentPreset = onSetAccentPreset,
                                onSetFrostedBlurEnabled = onSetFrostedBlurEnabled,
                                onSetFrostedIntensity = onSetFrostedIntensity,
                                onSetLaunchSoundEnabled = onSetLaunchSoundEnabled,
                                onSetPalmRejection = onSetPalmRejection,
                                onSetPressureCurve = onSetPressureCurve,
                                onSetPaperTemplate = onSetPaperTemplate,
                                onSetAutoCollapseToolbar = onSetAutoCollapseToolbar,
                                onSetDefaultViewMode = onSetDefaultViewMode,
                                onSetDefaultSortOrder = onSetDefaultSortOrder,
                                onSetLiveFolderPreviews = onSetLiveFolderPreviews,
                                onSetAutoSyncCadence = onSetAutoSyncCadence,
                                onShareBackupArchive = onShareBackupArchive,
                                onSaveBackupToDownloads = onSaveBackupToDownloads,
                                onClearThumbnailCache = onClearThumbnailCache
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun SettingsSectionContent(
    category: SettingsCategory,
    settings: VellumSettingsState,
    storageBreakdown: StorageBreakdown,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetAccentPreset: (AccentPreset) -> Unit,
    onSetFrostedBlurEnabled: (Boolean) -> Unit,
    onSetFrostedIntensity: (Float) -> Unit,
    onSetLaunchSoundEnabled: (Boolean) -> Unit,
    onSetPalmRejection: (Boolean) -> Unit,
    onSetPressureCurve: (PressureCurve) -> Unit,
    onSetPaperTemplate: (PageTemplate) -> Unit,
    onSetAutoCollapseToolbar: (Boolean) -> Unit,
    onSetDefaultViewMode: (LibraryViewMode) -> Unit,
    onSetDefaultSortOrder: (SortOrder) -> Unit,
    onSetLiveFolderPreviews: (Boolean) -> Unit,
    onSetAutoSyncCadence: (AutoSyncCadence) -> Unit,
    onShareBackupArchive: () -> Unit,
    onSaveBackupToDownloads: () -> Unit,
    onClearThumbnailCache: () -> Unit
) {
    val palette = VellumTheme.palette

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        SettingsSectionHeader(
            icon = categoryIcon(category),
            title = category.label,
            subtitle = when (category) {
                SettingsCategory.APPEARANCE -> "AMOLED contrast, editorial accent swatches, and frosted pocket translucency."
                SettingsCategory.CANVAS_STYLUS -> "Stylus precision, palm filtering, and default archival sheet rulings."
                SettingsCategory.LIBRARY_FOLDERS -> "Organize default layout, sorting cadence, and static folder cover previews."
                SettingsCategory.SYNC_BACKUP -> "Cloud connection, auto-sync cadence, and full .vlm archive export."
                SettingsCategory.STORAGE_ABOUT -> "Real .vlm package footprint, thumbnail cache cleanup, and build details."
            }
        )

        when (category) {
            SettingsCategory.APPEARANCE -> {
                SettingBlockLabel("Surface Theme")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ThemeOptionTile(
                        title = "AMOLED Pure Black",
                        subtitle = "#000000 · Default",
                        icon = Icons.Outlined.DarkMode,
                        swatchBg = AmoledPureBlack,
                        swatchCard = DarkCardSurface,
                        swatchAccent = palette.sageAccent,
                        selected = settings.isAmoledDark,
                        onClick = { onSetDarkTheme(true) },
                        modifier = Modifier.weight(1f).testTag("theme_option_dark")
                    )
                    ThemeOptionTile(
                        title = "Cool Slate Paper",
                        subtitle = "#EEF1F5 · Light",
                        icon = Icons.Outlined.LightMode,
                        swatchBg = LightPureBackdrop,
                        swatchCard = LightCardSurface,
                        swatchAccent = palette.sageAccent,
                        selected = !settings.isAmoledDark,
                        onClick = { onSetDarkTheme(false) },
                        modifier = Modifier.weight(1f).testTag("theme_option_light")
                    )
                }

                SettingBlockLabel("Editorial Accent Swatch")
                AccentSwatchSelector(
                    selected = settings.accentPreset,
                    onSelect = onSetAccentPreset
                )

                SettingsToggleRow(
                    title = "Frosted Glass Blur",
                    subtitle = "Apply translucent frosted glass diffusion over peeking folder covers",
                    checked = settings.frostedBlurEnabled,
                    onCheckedChange = onSetFrostedBlurEnabled,
                    testTag = "settings_frosted_blur_switch"
                )

                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Frosted Glass Intensity",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.primaryInk
                            )
                            Text(
                                text = "Updates FrostedFolderCards across the Library immediately",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.secondaryInk
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.sageChipBg,
                            modifier = Modifier.border(1.dp, palette.sageBorder, RoundedCornerShape(10.dp))
                        ) {
                            Text(
                                text = "${(settings.frostedGlassIntensity * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = VellumMonoFamily),
                                color = palette.sageActive,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Slider(
                        value = settings.frostedGlassIntensity,
                        onValueChange = onSetFrostedIntensity,
                        valueRange = 0.25f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.sageActive,
                            activeTrackColor = palette.sageAccent,
                            inactiveTrackColor = palette.cardBorder
                        ),
                        modifier = Modifier.testTag("settings_frost_slider")
                    )
                }

                SettingsToggleRow(
                    title = "Launch Sound Effects",
                    subtitle = "Play soft editorial chime and stroke draw during app opening",
                    checked = settings.launchSoundEnabled,
                    onCheckedChange = onSetLaunchSoundEnabled,
                    testTag = "settings_launch_sound_switch"
                )
            }

            SettingsCategory.CANVAS_STYLUS -> {
                SettingsToggleRow(
                    title = "Palm Rejection",
                    subtitle = "Ignore resting hand touches while stylus ink is active",
                    checked = settings.palmRejection,
                    onCheckedChange = onSetPalmRejection,
                    testTag = "settings_palm_rejection_switch"
                )

                SettingBlockLabel("Pressure Sensitivity Curve")
                SegmentedChoiceRow(
                    options = PressureCurve.entries,
                    selected = settings.pressureCurve,
                    labelFor = { it.label },
                    onSelect = onSetPressureCurve,
                    tagPrefix = "pressure"
                )

                SettingBlockLabel("Default Paper Template")
                SegmentedChoiceRow(
                    options = PageTemplate.entries,
                    selected = settings.defaultTemplate,
                    labelFor = { it.name.lowercase().replaceFirstChar { c -> c.uppercase() } },
                    onSelect = onSetPaperTemplate,
                    tagPrefix = "template"
                )

                SettingsToggleRow(
                    title = "Auto-Collapse Toolbar",
                    subtitle = "Allow collapsing the canvas ink dock during focused writing",
                    checked = settings.autoCollapseToolbar,
                    onCheckedChange = onSetAutoCollapseToolbar,
                    testTag = "settings_autocollapse_switch"
                )
            }

            SettingsCategory.LIBRARY_FOLDERS -> {
                SettingBlockLabel("Default Files View")
                SegmentedChoiceRow(
                    options = LibraryViewMode.entries,
                    selected = settings.defaultViewMode,
                    labelFor = { if (it == LibraryViewMode.GRID) "Large Grid" else "Compact List" },
                    onSelect = onSetDefaultViewMode,
                    tagPrefix = "view_mode"
                )

                SettingBlockLabel("Default Sort Order")
                SegmentedChoiceRow(
                    options = SortOrder.entries,
                    selected = settings.defaultSortOrder,
                    labelFor = { it.label },
                    onSelect = onSetDefaultSortOrder,
                    tagPrefix = "sort_order"
                )

                SettingsToggleRow(
                    title = "Live Folder Previews",
                    subtitle = "Show last-saved page thumbnails peeking behind folders (updates when files are saved or added)",
                    checked = settings.liveFolderPreviews,
                    onCheckedChange = onSetLiveFolderPreviews,
                    testTag = "settings_live_previews_switch"
                )
            }

            SettingsCategory.SYNC_BACKUP -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.cardSurface)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.sageChipBg)
                            .border(1.dp, palette.sageBorder, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudDone,
                            contentDescription = null,
                            tint = palette.sageActive,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = settings.cloudProviderStatus,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.primaryInk
                        )
                        Text(
                            text = settings.lastBackupLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily),
                            color = palette.sageActive
                        )
                    }
                }

                SettingBlockLabel("Auto-Sync Cadence")
                SegmentedChoiceRow(
                    options = AutoSyncCadence.entries,
                    selected = settings.autoSyncCadence,
                    labelFor = { it.label },
                    onSelect = onSetAutoSyncCadence,
                    tagPrefix = "sync_cadence"
                )

                SettingBlockLabel("Export All as .vlm Backup")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onShareBackupArchive,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.sageAccent,
                            contentColor = Color(0xFFF5F5F7)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_share_backup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Share .vlm",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = onSaveBackupToDownloads,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_save_backup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = null,
                            tint = palette.sageActive,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Save Archive",
                            color = palette.primaryInk,
                            maxLines = 1
                        )
                    }
                }
            }

            SettingsCategory.STORAGE_ABOUT -> {
                val totalBytes = storageBreakdown.totalBytes.coerceAtLeast(1L).toFloat()
                val pkgWeight = (storageBreakdown.vlmPackagesBytes / totalBytes).coerceAtLeast(0.08f)
                val wsWeight = (storageBreakdown.workspacesBytes / totalBytes).coerceAtLeast(0.08f)
                val cacheWeight = (storageBreakdown.thumbnailCacheBytes / totalBytes).coerceAtLeast(0.04f)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.cardSurface)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Local Archival Footprint",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.primaryInk,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = formatBytesLabel(storageBreakdown.totalBytes),
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = VellumMonoFamily),
                            color = palette.secondaryInk
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(CircleShape)
                            .background(palette.recessedWell),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(pkgWeight)
                                .fillMaxHeight()
                                .background(palette.sageAccent)
                        )
                        Box(
                            modifier = Modifier
                                .weight(wsWeight)
                                .fillMaxHeight()
                                .background(AccentSlateBluePrimary)
                        )
                        if (storageBreakdown.thumbnailCacheBytes > 0L) {
                            Box(
                                modifier = Modifier
                                    .weight(cacheWeight)
                                    .fillMaxHeight()
                                    .background(AccentOchrePrimary)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        StorageLegendDot(".vlm ${formatBytesLabel(storageBreakdown.vlmPackagesBytes)}", palette.sageAccent)
                        StorageLegendDot("Media ${formatBytesLabel(storageBreakdown.workspacesBytes)}", AccentSlateBluePrimary)
                        StorageLegendDot("Cache ${formatBytesLabel(storageBreakdown.thumbnailCacheBytes)}", AccentOchrePrimary)
                    }
                }

                OutlinedButton(
                    onClick = onClearThumbnailCache,
                    enabled = storageBreakdown.thumbnailCacheBytes > 0L,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_clear_cache_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteSweep,
                        contentDescription = null,
                        tint = if (storageBreakdown.thumbnailCacheBytes > 0L) palette.primaryInk else palette.mutedInk,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (storageBreakdown.thumbnailCacheBytes > 0L) {
                            "Clear Thumbnail Cache (${formatBytesLabel(storageBreakdown.thumbnailCacheBytes)})"
                        } else {
                            "Thumbnail Cache Empty"
                        },
                        color = if (storageBreakdown.thumbnailCacheBytes > 0L) palette.primaryInk else palette.mutedInk
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.cardSurface)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VellumFolioLogo(
                        size = 28.dp,
                        contentDescription = stringResource(R.string.cd_brand_logo)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Vellum Knowledge Workspace",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.primaryInk
                        )
                        Text(
                            text = "Version 2.4.0 · .vlm Package Engine & AMOLED Islands",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily),
                            color = palette.secondaryInk
                        )
                    }
                }
            }
        }
    }
}

private fun formatBytesLabel(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024f
    if (kb < 1024f) return "${kb.roundToInt()} KB"
    val mb = kb / 1024f
    return "%.1f MB".format(mb)
}

private fun categoryIcon(category: SettingsCategory): ImageVector = when (category) {
    SettingsCategory.APPEARANCE -> Icons.Outlined.Palette
    SettingsCategory.CANVAS_STYLUS -> Icons.Outlined.Draw
    SettingsCategory.LIBRARY_FOLDERS -> Icons.Outlined.FolderCopy
    SettingsCategory.SYNC_BACKUP -> Icons.Outlined.Sync
    SettingsCategory.STORAGE_ABOUT -> Icons.Outlined.Storage
}

@Composable
private fun SettingsSectionHeader(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    val palette = VellumTheme.palette
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.sageChipBg)
                .border(1.dp, palette.sageBorder, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.sageActive,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = EditorialSerifFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.primaryInk
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.secondaryInk
            )
        }
    }
}

@Composable
private fun SettingBlockLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        color = VellumTheme.palette.secondaryInk
    )
}

@Composable
private fun ThemeOptionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    swatchBg: Color,
    swatchCard: Color,
    swatchAccent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VellumTheme.palette
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) palette.selectedRowSurface else palette.cardSurface)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) palette.sageAccent else palette.cardBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(swatchBg)
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(6.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(swatchCard)
                )
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(swatchAccent)
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            Icon(
                imageVector = if (selected) Icons.Outlined.CheckCircle else icon,
                contentDescription = null,
                tint = if (selected) palette.sageActive else palette.mutedInk,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = palette.primaryInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily),
            color = palette.secondaryInk,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccentSwatchSelector(
    selected: AccentPreset,
    onSelect: (AccentPreset) -> Unit
) {
    val palette = VellumTheme.palette
    val entries = listOf(
        AccentPreset.SAGE to AccentSagePrimary,
        AccentPreset.SLATE_BLUE to AccentSlateBluePrimary,
        AccentPreset.WARM_OCHRE to AccentOchrePrimary,
        AccentPreset.TERRACOTTA to AccentTerracottaPrimary
    )

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        entries.forEach { (preset, swatchColor) ->
            val isSelected = selected == preset
            Row(
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) palette.selectedRowSurface else palette.cardSurface)
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) swatchColor else palette.cardBorder,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelect(preset) }
                    .padding(horizontal = 12.dp)
                    .testTag("accent_swatch_${preset.name.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(swatchColor),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            tint = Color(0xFFF5F5F7),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = preset.label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = palette.primaryInk
                )
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val palette = VellumTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.cardSurface)
            .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = palette.primaryInk
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.secondaryInk
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFFF5F5F7),
                checkedTrackColor = palette.sageAccent,
                uncheckedThumbColor = palette.secondaryInk,
                uncheckedTrackColor = palette.recessedWell
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun <T> SegmentedChoiceRow(
    options: List<T>,
    selected: T,
    labelFor: (T) -> String,
    onSelect: (T) -> Unit,
    tagPrefix: String
) {
    val palette = VellumTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.recessedWell)
            .border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (isSelected) palette.selectedRowSurface else Color.Transparent)
                    .then(
                        if (isSelected) {
                            Modifier.border(1.dp, palette.sageBorder, RoundedCornerShape(9.dp))
                        } else {
                            Modifier
                        }
                    )
                    .clickable { onSelect(option) }
                    .testTag("${tagPrefix}_${labelFor(option).lowercase().replace(' ', '_')}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = labelFor(option),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = if (isSelected) palette.primaryInk else palette.secondaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun StorageLegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily),
            color = VellumTheme.palette.secondaryInk
        )
    }
}
