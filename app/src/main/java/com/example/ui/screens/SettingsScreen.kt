package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PanTool
import androidx.compose.material.icons.outlined.Preview
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.core.settings.CardSizeMode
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

private sealed interface SettingsPage {
    val depth: Int get() = when (this) {
        Hub -> 0
        is Category -> 1
        is Detail -> 2
    }

    data object Hub : SettingsPage
    data class Category(val category: SettingsCategory) : SettingsPage
    data class Detail(val detail: SettingsDetailPage) : SettingsPage
}

private enum class SettingsDetailPage(
    val parent: SettingsCategory,
    val title: String,
    val subtitle: String,
    val icon: ImageVector
) {
    THEME(
        SettingsCategory.APPEARANCE,
        "Surface Theme",
        "Choose between AMOLED pure black and cool slate paper.",
        Icons.Outlined.DarkMode
    ),
    ACCENT_PALETTE(
        SettingsCategory.APPEARANCE,
        "Accent Palette",
        "Pick the editorial color highlight used across controls.",
        Icons.Outlined.ColorLens
    ),
    LAUNCH_AUDIO(
        SettingsCategory.APPEARANCE,
        "Launch Sound",
        "Control the soft opening chime played on media volume.",
        Icons.AutoMirrored.Outlined.VolumeUp
    ),
    PALM_REJECTION(
        SettingsCategory.CANVAS_STYLUS,
        "Palm Rejection",
        "Filter resting palm touches while writing with a stylus.",
        Icons.Outlined.PanTool
    ),
    PRESSURE_CURVE(
        SettingsCategory.CANVAS_STYLUS,
        "Pressure Curve",
        "Tune ink thickness response from light taps to firm strokes.",
        Icons.Outlined.Speed
    ),
    PAPER_TEMPLATE(
        SettingsCategory.CANVAS_STYLUS,
        "Default Paper Template",
        "Set the starting ruling for newly created notebooks.",
        Icons.Outlined.Description
    ),
    TOOLBAR_BEHAVIOR(
        SettingsCategory.CANVAS_STYLUS,
        "Toolbar Behavior",
        "Control whether the ink toolbar collapses automatically.",
        Icons.Outlined.Tune
    ),
    FILES_VIEW(
        SettingsCategory.LIBRARY_FOLDERS,
        "Default Files View",
        "Display notebooks as large cover cards or compact rows.",
        Icons.Outlined.GridView
    ),
    CARD_SIZE(
        SettingsCategory.LIBRARY_FOLDERS,
        "Card Size",
        "Switch between Large (196×222) and Compact (158px) grid cards.",
        Icons.Outlined.AutoAwesomeMosaic
    ),
    SORT_ORDER(
        SettingsCategory.LIBRARY_FOLDERS,
        "Default Sort Order",
        "Choose how folders and files are ordered in the library.",
        Icons.AutoMirrored.Outlined.Sort
    ),
    FOLDER_PREVIEWS(
        SettingsCategory.LIBRARY_FOLDERS,
        "Live Folder Previews",
        "Show recent front-page covers peeking out of frosted folders.",
        Icons.Outlined.Preview
    ),
    SYNC_CADENCE(
        SettingsCategory.SYNC_BACKUP,
        "Cloud Sync Cadence",
        "Manage connection status and automatic syncing frequency.",
        Icons.Outlined.Sync
    ),
    BACKUP_EXPORT(
        SettingsCategory.SYNC_BACKUP,
        "Backup & Export",
        "Share or save a complete offline .vlm library archive.",
        Icons.Outlined.Backup
    ),
    STORAGE_BREAKDOWN(
        SettingsCategory.STORAGE_ABOUT,
        "Storage Breakdown",
        "Inspect local package usage and clear thumbnail caches.",
        Icons.Outlined.Storage
    ),
    ABOUT_VELLUM(
        SettingsCategory.STORAGE_ABOUT,
        "About Vellum",
        "Workspace engine, edition details, and brand mark.",
        Icons.Outlined.Info
    )
}

/**
 * Three-level hierarchical drill-down Settings experience used identically on all screen sizes:
 * Hub -> Category Page -> Sub-Setting Detail Page.
 * Both Frosted Glass Blur toggle and Intensity slider are intentionally removed so folders
 * always render the exact dynamic handoff blur spec.
 */
@Composable
fun SettingsScreen(
    settings: VellumSettingsState,
    storageBreakdown: StorageBreakdown,
    onBack: () -> Unit,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetAccentPreset: (AccentPreset) -> Unit,
    onSetLaunchSoundEnabled: (Boolean) -> Unit = {},
    onSetPalmRejection: (Boolean) -> Unit,
    onSetPressureCurve: (PressureCurve) -> Unit,
    onSetPaperTemplate: (PageTemplate) -> Unit,
    onSetAutoCollapseToolbar: (Boolean) -> Unit,
    onSetDefaultViewMode: (LibraryViewMode) -> Unit,
    onSetDefaultSortOrder: (SortOrder) -> Unit,
    onSetCardSizeMode: (CardSizeMode) -> Unit = {},
    onSetLiveFolderPreviews: (Boolean) -> Unit,
    onSetAutoSyncCadence: (AutoSyncCadence) -> Unit,
    onShareBackupArchive: () -> Unit,
    onSaveBackupToDownloads: () -> Unit,
    onClearThumbnailCache: () -> Unit
) {
    val palette = VellumTheme.palette
    var pageStack by remember { mutableStateOf(listOf<SettingsPage>(SettingsPage.Hub)) }
    val currentPage = pageStack.last()

    fun navigateBack() {
        if (pageStack.size > 1) {
            pageStack = pageStack.dropLast(1)
        } else {
            onBack()
        }
    }

    fun pushPage(page: SettingsPage) {
        pageStack = pageStack + page
    }

    BackHandler { navigateBack() }

    val headerTitle = when (currentPage) {
        SettingsPage.Hub -> stringResource(R.string.label_settings)
        is SettingsPage.Category -> currentPage.category.label
        is SettingsPage.Detail -> currentPage.detail.title
    }
    val breadcrumbLabel = when (currentPage) {
        SettingsPage.Hub -> null
        is SettingsPage.Category -> "Settings"
        is SettingsPage.Detail -> "Settings  ›  ${currentPage.detail.parent.label}"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.rootBackdrop)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(14.dp)
            .testTag("settings_screen_root"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Detached Top Bar Island (R=24.dp) with Back button + breadcrumb + title
        FloatingIslandSurface(
            cornerRadius = 24.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .height(64.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = ::navigateBack,
                    modifier = Modifier.testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back_to_library),
                        tint = palette.primaryInk
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    if (breadcrumbLabel != null) {
                        Text(
                            text = breadcrumbLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = VellumMonoFamily,
                                letterSpacing = 0.2.sp
                            ),
                            color = palette.mutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = EditorialSerifFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 21.sp
                        ),
                        color = palette.primaryInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.sageChipBg,
                    modifier = Modifier
                        .padding(end = 10.dp)
                        .border(1.dp, palette.sageBorder, RoundedCornerShape(14.dp))
                ) {
                    Text(
                        text = "v2.4",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily),
                        color = palette.sageActive,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Animated 3-level drill-down page surface (same clean hierarchy on phone and landscape)
        AnimatedContent(
            targetState = currentPage,
            transitionSpec = {
                val forward = targetState.depth >= initialState.depth
                if (forward) {
                    (slideInHorizontally(tween(220)) { it / 5 } + fadeIn(tween(180))) togetherWith
                        (slideOutHorizontally(tween(180)) { -it / 8 } + fadeOut(tween(140)))
                } else {
                    (slideInHorizontally(tween(220)) { -it / 8 } + fadeIn(tween(180))) togetherWith
                        (slideOutHorizontally(tween(180)) { it / 5 } + fadeOut(tween(140)))
                }
            },
            label = "settings_hierarchy_transition",
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 760.dp)
        ) { page ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (page) {
                    SettingsPage.Hub -> {
                        SettingsHubContent(
                            settings = settings,
                            storageBreakdown = storageBreakdown,
                            onOpenCategory = { category -> pushPage(SettingsPage.Category(category)) }
                        )
                    }

                    is SettingsPage.Category -> {
                        SettingsCategorySubList(
                            category = page.category,
                            settings = settings,
                            storageBreakdown = storageBreakdown,
                            onOpenDetail = { detail -> pushPage(SettingsPage.Detail(detail)) }
                        )
                    }

                    is SettingsPage.Detail -> {
                        SettingsDetailContent(
                            detail = page.detail,
                            settings = settings,
                            storageBreakdown = storageBreakdown,
                            onSetDarkTheme = onSetDarkTheme,
                            onSetAccentPreset = onSetAccentPreset,
                            onSetLaunchSoundEnabled = onSetLaunchSoundEnabled,
                            onSetPalmRejection = onSetPalmRejection,
                            onSetPressureCurve = onSetPressureCurve,
                            onSetPaperTemplate = onSetPaperTemplate,
                            onSetAutoCollapseToolbar = onSetAutoCollapseToolbar,
                            onSetDefaultViewMode = onSetDefaultViewMode,
                            onSetDefaultSortOrder = onSetDefaultSortOrder,
                            onSetCardSizeMode = onSetCardSizeMode,
                            onSetLiveFolderPreviews = onSetLiveFolderPreviews,
                            onSetAutoSyncCadence = onSetAutoSyncCadence,
                            onShareBackupArchive = onShareBackupArchive,
                            onSaveBackupToDownloads = onSaveBackupToDownloads,
                            onClearThumbnailCache = onClearThumbnailCache
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun SettingsHubContent(
    settings: VellumSettingsState,
    storageBreakdown: StorageBreakdown,
    onOpenCategory: (SettingsCategory) -> Unit
) {
    SettingsCategory.entries.forEach { category ->
        val (subtitle, valueBadge) = when (category) {
            SettingsCategory.APPEARANCE -> Pair(
                "Theme surface, editorial accent, and launch audio",
                if (settings.isAmoledDark) "AMOLED" else "Light"
            )
            SettingsCategory.CANVAS_STYLUS -> Pair(
                "Palm rejection, pressure curve, templates, and toolbar",
                settings.pressureCurve.label
            )
            SettingsCategory.LIBRARY_FOLDERS -> Pair(
                "Default layout, card size, sort order, and folder covers",
                "${if (settings.defaultViewMode == LibraryViewMode.GRID) "Grid" else "List"} · ${settings.cardSizeMode.shortLabel}"
            )
            SettingsCategory.SYNC_BACKUP -> Pair(
                "Cloud status, sync cadence, and .vlm archive export",
                settings.autoSyncCadence.label
            )
            SettingsCategory.STORAGE_ABOUT -> Pair(
                "Local footprint, cache cleanup, and app info",
                formatBytesLabel(storageBreakdown.totalBytes)
            )
        }

        FloatingIslandSurface(
            cornerRadius = 22.dp,
            shadowElevation = if (VellumTheme.palette.isDark) 14.dp else 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_hub_${category.name.lowercase()}")
        ) {
            BigSettingsNavCard(
                icon = categoryIcon(category),
                title = category.label,
                subtitle = subtitle,
                valueBadge = valueBadge,
                onClick = { onOpenCategory(category) }
            )
        }
    }
}

@Composable
private fun SettingsCategorySubList(
    category: SettingsCategory,
    settings: VellumSettingsState,
    storageBreakdown: StorageBreakdown,
    onOpenDetail: (SettingsDetailPage) -> Unit
) {
    val palette = VellumTheme.palette
    val items = SettingsDetailPage.entries.filter { it.parent == category }

    FloatingIslandSurface(
        cornerRadius = 22.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.sageChipBg)
                        .border(1.dp, palette.sageBorder, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = categoryIcon(category),
                        contentDescription = null,
                        tint = palette.sageActive,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = category.label,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = EditorialSerifFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = palette.primaryInk
                    )
                    Text(
                        text = "Select a setting below to open its dedicated page",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryInk
                    )
                }
            }
        }
    }

    items.forEach { detail ->
        val currentValue = when (detail) {
            SettingsDetailPage.THEME -> if (settings.isAmoledDark) "AMOLED" else "Light"
            SettingsDetailPage.ACCENT_PALETTE -> settings.accentPreset.label
            SettingsDetailPage.LAUNCH_AUDIO -> if (settings.launchSoundEnabled) "On" else "Muted"
            SettingsDetailPage.PALM_REJECTION -> if (settings.palmRejection) "On" else "Off"
            SettingsDetailPage.PRESSURE_CURVE -> settings.pressureCurve.label
            SettingsDetailPage.PAPER_TEMPLATE -> settings.defaultTemplate.name.lowercase().replaceFirstChar { it.uppercase() }
            SettingsDetailPage.TOOLBAR_BEHAVIOR -> if (settings.autoCollapseToolbar) "Auto" else "Pinned"
            SettingsDetailPage.FILES_VIEW -> if (settings.defaultViewMode == LibraryViewMode.GRID) "Grid" else "List"
            SettingsDetailPage.CARD_SIZE -> settings.cardSizeMode.shortLabel
            SettingsDetailPage.SORT_ORDER -> settings.defaultSortOrder.label
            SettingsDetailPage.FOLDER_PREVIEWS -> if (settings.liveFolderPreviews) "On" else "Off"
            SettingsDetailPage.SYNC_CADENCE -> settings.autoSyncCadence.label
            SettingsDetailPage.BACKUP_EXPORT -> ".vlm"
            SettingsDetailPage.STORAGE_BREAKDOWN -> formatBytesLabel(storageBreakdown.totalBytes)
            SettingsDetailPage.ABOUT_VELLUM -> "v2.4.0"
        }

        FloatingIslandSurface(
            cornerRadius = 20.dp,
            shadowElevation = if (palette.isDark) 12.dp else 9.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_sub_${detail.name.lowercase()}")
        ) {
            BigSettingsNavCard(
                icon = detail.icon,
                title = detail.title,
                subtitle = detail.subtitle,
                valueBadge = currentValue,
                onClick = { onOpenDetail(detail) }
            )
        }
    }
}

@Composable
private fun SettingsDetailContent(
    detail: SettingsDetailPage,
    settings: VellumSettingsState,
    storageBreakdown: StorageBreakdown,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetAccentPreset: (AccentPreset) -> Unit,
    onSetLaunchSoundEnabled: (Boolean) -> Unit,
    onSetPalmRejection: (Boolean) -> Unit,
    onSetPressureCurve: (PressureCurve) -> Unit,
    onSetPaperTemplate: (PageTemplate) -> Unit,
    onSetAutoCollapseToolbar: (Boolean) -> Unit,
    onSetDefaultViewMode: (LibraryViewMode) -> Unit,
    onSetDefaultSortOrder: (SortOrder) -> Unit,
    onSetCardSizeMode: (CardSizeMode) -> Unit,
    onSetLiveFolderPreviews: (Boolean) -> Unit,
    onSetAutoSyncCadence: (AutoSyncCadence) -> Unit,
    onShareBackupArchive: () -> Unit,
    onSaveBackupToDownloads: () -> Unit,
    onClearThumbnailCache: () -> Unit
) {
    val palette = VellumTheme.palette

    FloatingIslandSurface(
        cornerRadius = 24.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(palette.sageChipBg)
                        .border(1.dp, palette.sageBorder, RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = detail.icon,
                        contentDescription = null,
                        tint = palette.sageActive,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = detail.title,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = EditorialSerifFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = palette.primaryInk
                    )
                    Text(
                        text = detail.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryInk
                    )
                }
            }

            when (detail) {
                SettingsDetailPage.THEME -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ThemeOptionTile(
                            title = "AMOLED Black",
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
                            title = "Cool Slate",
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
                }

                SettingsDetailPage.ACCENT_PALETTE -> {
                    AccentSwatchSelector(
                        selected = settings.accentPreset,
                        onSelect = onSetAccentPreset
                    )
                }

                SettingsDetailPage.LAUNCH_AUDIO -> {
                    SettingsToggleRow(
                        title = "Launch Sound Effects",
                        subtitle = "Play soft editorial chime and stroke draw during app opening using media volume",
                        checked = settings.launchSoundEnabled,
                        onCheckedChange = onSetLaunchSoundEnabled,
                        testTag = "settings_launch_sound_switch"
                    )
                }

                SettingsDetailPage.PALM_REJECTION -> {
                    SettingsToggleRow(
                        title = "Palm Rejection",
                        subtitle = "Ignore resting hand touches while stylus ink is active",
                        checked = settings.palmRejection,
                        onCheckedChange = onSetPalmRejection,
                        testTag = "settings_palm_rejection_switch"
                    )
                }

                SettingsDetailPage.PRESSURE_CURVE -> {
                    VerticalChoiceList(
                        options = PressureCurve.entries,
                        selected = settings.pressureCurve,
                        titleFor = { it.label },
                        descriptionFor = {
                            when (it) {
                                PressureCurve.SOFT -> "Reaches full ink weight with gentle pressure"
                                PressureCurve.BALANCED -> "Natural fountain pen feel for daily writing"
                                PressureCurve.FIRM -> "Requires firmer pressure for thick strokes"
                            }
                        },
                        onSelect = onSetPressureCurve,
                        tagPrefix = "pressure"
                    )
                }

                SettingsDetailPage.PAPER_TEMPLATE -> {
                    VerticalChoiceList(
                        options = PageTemplate.entries,
                        selected = settings.defaultTemplate,
                        titleFor = {
                            it.name.replace('_', ' ')
                                .lowercase()
                                .split(' ')
                                .joinToString(" ") { w -> w.replaceFirstChar { c -> c.uppercase() } }
                        },
                        descriptionFor = {
                            when (it) {
                                PageTemplate.RULED -> "Classic horizontal writing lines"
                                PageTemplate.GRID -> "Even graph grid for diagrams and math"
                                PageTemplate.DOTTED -> "Subtle dotted matrix for structured sketches"
                                PageTemplate.BLANK -> "Open archival sheet with no guides"
                                PageTemplate.NARROW_RULED -> "Denser lines for compact handwriting"
                                PageTemplate.CORNELL -> "Cue column, notes area, and summary box"
                                PageTemplate.CHECKLIST -> "Actionable checkboxes aligned with ruled lines"
                                PageTemplate.ISOMETRIC -> "Triangular isometric grid for 3D sketching"
                            }
                        },
                        onSelect = onSetPaperTemplate,
                        tagPrefix = "template"
                    )
                }

                SettingsDetailPage.TOOLBAR_BEHAVIOR -> {
                    SettingsToggleRow(
                        title = "Auto-Collapse Toolbar",
                        subtitle = "Allow collapsing the canvas ink dock during focused writing",
                        checked = settings.autoCollapseToolbar,
                        onCheckedChange = onSetAutoCollapseToolbar,
                        testTag = "settings_autocollapse_switch"
                    )
                }

                SettingsDetailPage.FILES_VIEW -> {
                    VerticalChoiceList(
                        options = LibraryViewMode.entries,
                        selected = settings.defaultViewMode,
                        titleFor = { if (it == LibraryViewMode.GRID) "Large Grid" else "Compact List" },
                        descriptionFor = {
                            if (it == LibraryViewMode.GRID) {
                                "Showcase stacked cover cards with front-page previews"
                            } else {
                                "Tight rows for scanning long directories quickly"
                            }
                        },
                        onSelect = onSetDefaultViewMode,
                        tagPrefix = "view_mode"
                    )
                }

                SettingsDetailPage.CARD_SIZE -> {
                    VerticalChoiceList(
                        options = CardSizeMode.entries,
                        selected = settings.cardSizeMode,
                        titleFor = { it.label },
                        descriptionFor = { it.description },
                        onSelect = onSetCardSizeMode,
                        tagPrefix = "card_size"
                    )
                }

                SettingsDetailPage.SORT_ORDER -> {
                    VerticalChoiceList(
                        options = SortOrder.entries,
                        selected = settings.defaultSortOrder,
                        titleFor = { it.label },
                        descriptionFor = {
                            when (it) {
                                SortOrder.MODIFIED -> "Most recently edited items appear first"
                                SortOrder.NAME -> "Alphabetical ordering by title"
                                SortOrder.PAGES -> "Longest multi-page notebooks first"
                            }
                        },
                        onSelect = onSetDefaultSortOrder,
                        tagPrefix = "sort_order"
                    )
                }

                SettingsDetailPage.FOLDER_PREVIEWS -> {
                    SettingsToggleRow(
                        title = "Live Folder Previews",
                        subtitle = "Show cached front-page covers peeking behind frosted folders",
                        checked = settings.liveFolderPreviews,
                        onCheckedChange = onSetLiveFolderPreviews,
                        testTag = "settings_live_previews_switch"
                    )
                }

                SettingsDetailPage.SYNC_CADENCE -> {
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

                    VerticalChoiceList(
                        options = AutoSyncCadence.entries,
                        selected = settings.autoSyncCadence,
                        titleFor = { it.label },
                        descriptionFor = {
                            when (it) {
                                AutoSyncCadence.REALTIME -> "Sync edits immediately as you write"
                                AutoSyncCadence.WIFI_ONLY -> "Conserve cellular data and sync on Wi-Fi"
                                AutoSyncCadence.MANUAL -> "Only export or sync when triggered manually"
                            }
                        },
                        onSelect = onSetAutoSyncCadence,
                        tagPrefix = "sync_cadence"
                    )
                }

                SettingsDetailPage.BACKUP_EXPORT -> {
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

                SettingsDetailPage.STORAGE_BREAKDOWN -> {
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
                }

                SettingsDetailPage.ABOUT_VELLUM -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.cardSurface)
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VellumFolioLogo(
                            size = 40.dp,
                            contentDescription = stringResource(R.string.cd_brand_logo)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Vellum Knowledge Workspace",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = EditorialSerifFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = palette.primaryInk
                            )
                            Text(
                                text = "Version 2.4.0 · .vlm Package Engine",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily),
                                color = palette.secondaryInk
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.recessedWell)
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesomeMosaic,
                            contentDescription = null,
                            tint = palette.sageActive,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Offline-first library with adaptive frosted glass depth and tactile motion physics.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.secondaryInk
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BigSettingsNavCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    valueBadge: String,
    onClick: () -> Unit
) {
    val palette = VellumTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(palette.sageChipBg)
                .border(1.dp, palette.sageBorder, RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.sageActive,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.primaryInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.secondaryInk,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = palette.recessedWell,
            modifier = Modifier.border(1.dp, palette.cardBorder, RoundedCornerShape(10.dp))
        ) {
            Text(
                text = valueBadge,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = VellumMonoFamily,
                    fontWeight = FontWeight.Medium
                ),
                color = palette.secondaryInk,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = palette.mutedInk,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun <T> VerticalChoiceList(
    options: List<T>,
    selected: T,
    titleFor: (T) -> String,
    descriptionFor: (T) -> String,
    onSelect: (T) -> Unit,
    tagPrefix: String
) {
    val palette = VellumTheme.palette
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        options.forEach { option ->
            val isSelected = option == selected
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isSelected) palette.sageChipBg else palette.cardSurface)
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) palette.sageAccent else palette.cardBorder,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable { onSelect(option) }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("${tagPrefix}_${option.toString().lowercase()}"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = titleFor(option),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.primaryInk
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = descriptionFor(option),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryInk
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = palette.sageActive,
                        modifier = Modifier.size(20.dp)
                    )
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
                    .padding(horizontal = 14.dp)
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
            .padding(horizontal = 16.dp, vertical = 14.dp),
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
                uncheckedTrackColor = palette.recessedWell,
                uncheckedBorderColor = palette.cardBorder
            ),
            modifier = Modifier.testTag(testTag)
        )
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
