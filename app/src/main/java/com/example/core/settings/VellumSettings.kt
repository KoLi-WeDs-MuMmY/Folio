package com.example.core.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.database.PageTemplate
import com.example.feature.library.model.LibraryViewMode
import com.example.feature.library.model.SortOrder
import com.example.core.vlm.VlmPenStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vellumSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "vellum_settings"
)

enum class AccentPreset(val label: String, val hex: String) {
    SAGE("Sage", "#5B7E6C"),
    SLATE_BLUE("Slate Blue", "#4A6B8A"),
    WARM_OCHRE("Warm Ochre", "#8C6B43"),
    TERRACOTTA("Terracotta", "#B06756");

    companion object {
        fun fromHex(hex: String?): AccentPreset {
            return when (hex?.trim()?.uppercase()) {
                "#5B7E6C", "#7EB396", "#2C4D3E" -> SAGE
                "#4A6B8A", "#4C6478", "#7BA6D4" -> SLATE_BLUE
                "#8C6B43", "#A68449", "#D99B52" -> WARM_OCHRE
                "#B06756", "#C87B69" -> TERRACOTTA
                else -> SAGE
            }
        }
    }
}

enum class AppThemeStyle(val label: String, val description: String) {
    AMOLED("AMOLED Black", "Deep true-black dark canvas"),
    LIGHT("Cool Slate", "Bright airy daylight surfaces"),
    LIQUID_GLASS("Liquid Glass", "Iridescent glass with liquid motion")
}

enum class CardSizeMode(
    val label: String,
    val shortLabel: String,
    val webKey: String,
    val description: String
) {
    SIZE_1(
        label = "Size 1",
        shortLabel = "Size 1",
        webKey = "size-1",
        description = "Compact 144–158px cards with tight 16–20px gaps"
    ),
    SIZE_2(
        label = "Size 2",
        shortLabel = "Size 2",
        webKey = "size-2",
        description = "Balanced 170–182px cards with 24px grid gaps"
    ),
    SIZE_3(
        label = "Size 3",
        shortLabel = "Size 3",
        webKey = "size-3",
        description = "Standard 196×222 squircle cards with 32px grid gaps"
    ),
    SIZE_4(
        label = "Size 4",
        shortLabel = "Size 4",
        webKey = "size-4",
        description = "Showcase 224–240px cards with wide 36px grid gaps"
    );

    companion object {
        fun fromStoredName(raw: String?): CardSizeMode {
            return when (raw?.trim()?.uppercase()) {
                "SIZE_1", "COMPACT" -> SIZE_1
                "SIZE_2" -> SIZE_2
                "SIZE_3", "LARGE" -> SIZE_3
                "SIZE_4" -> SIZE_4
                else -> SIZE_3
            }
        }
    }
}

enum class PressureCurve(val label: String) {
    SOFT("Soft"),
    BALANCED("Balanced"),
    FIRM("Firm")
}

enum class AutoSyncCadence(val label: String) {
    REALTIME("Real-time"),
    WIFI_ONLY("Wi-Fi Only"),
    MANUAL("Manual")
}

enum class SettingsCategory(val label: String) {
    APPEARANCE("Appearance"),
    CANVAS_STYLUS("Canvas & Stylus"),
    LIBRARY_FOLDERS("Library & Folders"),
    SYNC_BACKUP("Sync & Backup"),
    STORAGE_ABOUT("Storage & About")
}

data class VellumSettingsState(
    val isAmoledDark: Boolean = true,
    val themeStyle: AppThemeStyle = AppThemeStyle.AMOLED,
    val accentPreset: AccentPreset = AccentPreset.SAGE,
    val frostedBlurEnabled: Boolean = true,
    val frostedGlassIntensity: Float = 0.72f,
    val palmRejection: Boolean = false,
    val pressureCurve: PressureCurve = PressureCurve.BALANCED,
    val defaultTemplate: PageTemplate = PageTemplate.RULED,
    val autoCollapseToolbar: Boolean = false,
    val defaultViewMode: LibraryViewMode = LibraryViewMode.GRID,
    val defaultSortOrder: SortOrder = SortOrder.MODIFIED,
    val cardSizeMode: CardSizeMode = CardSizeMode.SIZE_3,
    val liveFolderPreviews: Boolean = true,
    val cloudProviderStatus: String = "Vellum Cloud · Connected",
    val autoSyncCadence: AutoSyncCadence = AutoSyncCadence.WIFI_ONLY,
    val lastBackupLabel: String = "Not backed up yet",
    val launchSoundEnabled: Boolean = true,
    val toolSettings: Map<VlmPenStyle, PerToolSettings> = PerToolSettings.defaultMap(),
    val recentColors: List<String> = listOf(
        "#1E2325", "#2C4D3E", "#4A6B8A", "#B06756", "#D99B52", "#6366F1", "#EC4899", "#FDE047"
    ),
    val toolbarConfig: ToolbarConfig = ToolbarConfig()
)

data class StorageBreakdown(
    val vlmPackagesBytes: Long = 0L,
    val workspacesBytes: Long = 0L,
    val thumbnailCacheBytes: Long = 0L
) {
    val totalBytes: Long get() = vlmPackagesBytes + workspacesBytes + thumbnailCacheBytes
}

class SettingsRepository(private val appContext: Context) {

    private object Keys {
        val IS_AMOLED_DARK = booleanPreferencesKey("is_amoled_dark")
        val THEME_STYLE = stringPreferencesKey("theme_style")
        val ACCENT_COLOR_HEX = stringPreferencesKey("accent_color_hex")
        val FROSTED_BLUR_ENABLED = booleanPreferencesKey("frosted_blur_enabled")
        val FROSTED_GLASS_INTENSITY = floatPreferencesKey("frosted_glass_intensity")
        val PALM_REJECTION = booleanPreferencesKey("palm_rejection")
        val PRESSURE_CURVE = stringPreferencesKey("pressure_curve")
        val DEFAULT_TEMPLATE = stringPreferencesKey("default_template")
        val AUTO_COLLAPSE_TOOLBAR = booleanPreferencesKey("auto_collapse_toolbar")
        val DEFAULT_VIEW_MODE = stringPreferencesKey("default_view_mode")
        val DEFAULT_SORT_ORDER = stringPreferencesKey("default_sort_order")
        val CARD_SIZE_MODE = stringPreferencesKey("card_size_mode")
        val LIVE_FOLDER_PREVIEWS = booleanPreferencesKey("live_folder_previews")
        val CLOUD_PROVIDER_STATUS = stringPreferencesKey("cloud_provider_status")
        val AUTO_SYNC_CADENCE = stringPreferencesKey("auto_sync_cadence")
        val LAST_BACKUP_LABEL = stringPreferencesKey("last_backup_label")
        val LAUNCH_SOUND_ENABLED = booleanPreferencesKey("launch_sound_enabled")
        val TOOL_SETTINGS_JSON = stringPreferencesKey("tool_settings_json")
        val RECENT_COLORS_JSON = stringPreferencesKey("recent_colors_json")
        val TOOLBAR_CONFIG_JSON = stringPreferencesKey("toolbar_config_json")
    }

    val settingsFlow: Flow<VellumSettingsState> = appContext.vellumSettingsDataStore.data.map { prefs ->
        VellumSettingsState(
            isAmoledDark = prefs[Keys.IS_AMOLED_DARK] ?: true,
            themeStyle = prefs[Keys.THEME_STYLE]?.let { name ->
                AppThemeStyle.entries.firstOrNull { it.name == name }
            } ?: AppThemeStyle.AMOLED,
            accentPreset = AccentPreset.fromHex(prefs[Keys.ACCENT_COLOR_HEX]),
            frostedBlurEnabled = prefs[Keys.FROSTED_BLUR_ENABLED] ?: true,
            frostedGlassIntensity = (prefs[Keys.FROSTED_GLASS_INTENSITY] ?: 0.72f).coerceIn(0.25f, 1f),
            palmRejection = prefs[Keys.PALM_REJECTION] ?: false,
            pressureCurve = prefs[Keys.PRESSURE_CURVE]?.let { name ->
                PressureCurve.entries.firstOrNull { it.name == name }
            } ?: PressureCurve.BALANCED,
            defaultTemplate = prefs[Keys.DEFAULT_TEMPLATE]?.let { name ->
                PageTemplate.entries.firstOrNull { it.name == name }
            } ?: PageTemplate.RULED,
            autoCollapseToolbar = prefs[Keys.AUTO_COLLAPSE_TOOLBAR] ?: false,
            defaultViewMode = prefs[Keys.DEFAULT_VIEW_MODE]?.let { name ->
                LibraryViewMode.entries.firstOrNull { it.name == name }
            } ?: LibraryViewMode.GRID,
            defaultSortOrder = prefs[Keys.DEFAULT_SORT_ORDER]?.let { name ->
                SortOrder.entries.firstOrNull { it.name == name }
            } ?: SortOrder.MODIFIED,
            cardSizeMode = CardSizeMode.fromStoredName(prefs[Keys.CARD_SIZE_MODE]),
            liveFolderPreviews = prefs[Keys.LIVE_FOLDER_PREVIEWS] ?: true,
            cloudProviderStatus = prefs[Keys.CLOUD_PROVIDER_STATUS] ?: "Vellum Cloud · Connected",
            autoSyncCadence = prefs[Keys.AUTO_SYNC_CADENCE]?.let { name ->
                AutoSyncCadence.entries.firstOrNull { it.name == name }
            } ?: AutoSyncCadence.WIFI_ONLY,
            lastBackupLabel = prefs[Keys.LAST_BACKUP_LABEL] ?: "Not backed up yet",
            launchSoundEnabled = prefs[Keys.LAUNCH_SOUND_ENABLED] ?: true,
            toolSettings = ToolSettingsCodec.decodeMap(prefs[Keys.TOOL_SETTINGS_JSON]),
            recentColors = ToolSettingsCodec.decodeRecentColors(prefs[Keys.RECENT_COLORS_JSON]),
            toolbarConfig = ToolSettingsCodec.decodeToolbarConfig(prefs[Keys.TOOLBAR_CONFIG_JSON])
        )
    }

    suspend fun setAmoledDark(enabled: Boolean) {
        appContext.vellumSettingsDataStore.edit { it[Keys.IS_AMOLED_DARK] = enabled }
    }

    suspend fun setThemeStyle(style: AppThemeStyle) {
        appContext.vellumSettingsDataStore.edit { it[Keys.THEME_STYLE] = style.name }
    }

    suspend fun setAccentPreset(preset: AccentPreset) {
        appContext.vellumSettingsDataStore.edit { it[Keys.ACCENT_COLOR_HEX] = preset.hex }
    }

    suspend fun setFrostedBlurEnabled(enabled: Boolean) {
        appContext.vellumSettingsDataStore.edit {
            it[Keys.FROSTED_BLUR_ENABLED] = enabled
            if (!enabled) {
                it[Keys.FROSTED_GLASS_INTENSITY] = 0.25f
            } else if ((it[Keys.FROSTED_GLASS_INTENSITY] ?: 0.72f) < 0.45f) {
                it[Keys.FROSTED_GLASS_INTENSITY] = 0.72f
            }
        }
    }

    suspend fun setFrostedGlassIntensity(intensity: Float) {
        val clamped = intensity.coerceIn(0.25f, 1f)
        appContext.vellumSettingsDataStore.edit {
            it[Keys.FROSTED_GLASS_INTENSITY] = clamped
            it[Keys.FROSTED_BLUR_ENABLED] = clamped > 0.30f
        }
    }

    suspend fun setPalmRejection(enabled: Boolean) {
        appContext.vellumSettingsDataStore.edit { it[Keys.PALM_REJECTION] = enabled }
    }

    suspend fun setPressureCurve(curve: PressureCurve) {
        appContext.vellumSettingsDataStore.edit { it[Keys.PRESSURE_CURVE] = curve.name }
    }

    suspend fun setDefaultTemplate(template: PageTemplate) {
        appContext.vellumSettingsDataStore.edit { it[Keys.DEFAULT_TEMPLATE] = template.name }
    }

    suspend fun setAutoCollapseToolbar(enabled: Boolean) {
        appContext.vellumSettingsDataStore.edit { it[Keys.AUTO_COLLAPSE_TOOLBAR] = enabled }
    }

    suspend fun setDefaultViewMode(mode: LibraryViewMode) {
        appContext.vellumSettingsDataStore.edit { it[Keys.DEFAULT_VIEW_MODE] = mode.name }
    }

    suspend fun setDefaultSortOrder(order: SortOrder) {
        appContext.vellumSettingsDataStore.edit { it[Keys.DEFAULT_SORT_ORDER] = order.name }
    }

    suspend fun setLiveFolderPreviews(enabled: Boolean) {
        appContext.vellumSettingsDataStore.edit { it[Keys.LIVE_FOLDER_PREVIEWS] = enabled }
    }

    suspend fun setAutoSyncCadence(cadence: AutoSyncCadence) {
        appContext.vellumSettingsDataStore.edit { it[Keys.AUTO_SYNC_CADENCE] = cadence.name }
    }

    suspend fun setLastBackupLabel(label: String) {
        appContext.vellumSettingsDataStore.edit { it[Keys.LAST_BACKUP_LABEL] = label }
    }

    suspend fun setCardSizeMode(mode: CardSizeMode) {
        appContext.vellumSettingsDataStore.edit { it[Keys.CARD_SIZE_MODE] = mode.name }
    }

    suspend fun setLaunchSoundEnabled(enabled: Boolean) {
        appContext.vellumSettingsDataStore.edit { it[Keys.LAUNCH_SOUND_ENABLED] = enabled }
    }

    suspend fun saveToolSettings(map: Map<VlmPenStyle, PerToolSettings>) {
        appContext.vellumSettingsDataStore.edit {
            it[Keys.TOOL_SETTINGS_JSON] = ToolSettingsCodec.encodeMap(map)
        }
    }

    suspend fun saveRecentColors(colors: List<String>) {
        appContext.vellumSettingsDataStore.edit {
            it[Keys.RECENT_COLORS_JSON] = ToolSettingsCodec.encodeRecentColors(colors)
        }
    }

    suspend fun saveToolbarConfig(config: ToolbarConfig) {
        appContext.vellumSettingsDataStore.edit {
            it[Keys.TOOLBAR_CONFIG_JSON] = ToolSettingsCodec.encodeToolbarConfig(config)
        }
    }
}
