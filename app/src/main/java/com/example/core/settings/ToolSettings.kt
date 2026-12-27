package com.example.core.settings

import com.example.core.vlm.VlmPenStyle
import org.json.JSONArray
import org.json.JSONObject

enum class TipShape(val label: String) {
    ROUND("Round"),
    CHISEL("Chisel"),
    TAPERED("Tapered")
}

enum class LassoMode(val label: String) {
    FREEDOM("Freedom"),
    BOXED("Boxed")
}

data class LassoTypeFilters(
    val handwrite: Boolean = true,
    val highlighter: Boolean = true,
    val text: Boolean = true,
    val image: Boolean = true,
    val voiceNote: Boolean = true,
    val tape: Boolean = true
) {
    fun allowsAnyStroke(): Boolean = handwrite || highlighter
}

/**
 * Independent per-pen settings dictionary entry persisted in DataStore so adjusting one
 * pen never alters another tool's size, opacity, stabilization, nib angle, or presets.
 */
data class PerToolSettings(
    val size: Float = 5.5f,
    val opacity: Float = 1f,
    val stabilization: Float = 0.55f,
    val pressureSensitivity: Float = 1f,
    val nibAngleDeg: Float = 40f,
    val tipShape: TipShape = TipShape.ROUND,
    val colorHex: String = "#1E2325",
    val colorPresets: List<String> = DEFAULT_PRESETS
) {
    companion object {
        val DEFAULT_PRESETS = listOf(
            "#1E2325", "#2C4D3E", "#4A6B8A", "#B06756", "#D99B52", "#6366F1"
        )

        fun defaultFor(style: VlmPenStyle): PerToolSettings = when (style) {
            VlmPenStyle.FOUNTAIN -> PerToolSettings(
                size = 5.4f,
                opacity = 1f,
                stabilization = 0f,
                pressureSensitivity = 1.25f,
                tipShape = TipShape.TAPERED,
                colorHex = "#1E2325"
            )
            VlmPenStyle.BALLPOINT -> PerToolSettings(
                size = 3.8f,
                opacity = 1f,
                stabilization = 0f,
                pressureSensitivity = 0.7f,
                tipShape = TipShape.ROUND,
                colorHex = "#1E2325"
            )
            VlmPenStyle.PENCIL -> PerToolSettings(
                size = 6.4f,
                opacity = 0.96f,
                stabilization = 0f,
                pressureSensitivity = 1.1f,
                tipShape = TipShape.TAPERED,
                colorHex = "#E66A2C"
            )
            VlmPenStyle.CALLIGRAPHY -> PerToolSettings(
                size = 7.8f,
                opacity = 1f,
                stabilization = 0f,
                pressureSensitivity = 1.15f,
                nibAngleDeg = 42f,
                tipShape = TipShape.CHISEL,
                colorHex = "#1E2325"
            )
            VlmPenStyle.BRUSH -> PerToolSettings(
                size = 9.2f,
                opacity = 0.95f,
                stabilization = 0f,
                pressureSensitivity = 1.32f,
                tipShape = TipShape.TAPERED,
                colorHex = "#A26D7C"
            )
            VlmPenStyle.HIGHLIGHTER -> PerToolSettings(
                size = 7.5f, // Multiplied by 3.4x on canvas
                opacity = 0.34f,
                stabilization = 0f,
                pressureSensitivity = 0.35f,
                tipShape = TipShape.CHISEL,
                colorHex = "#FDE047",
                colorPresets = listOf("#FDE047", "#86EFAC", "#93C5FD", "#F9A8D4", "#FDBA74", "#C4B5FD")
            )
            VlmPenStyle.MARKER -> PerToolSettings(
                size = 8.5f,
                opacity = 0.92f,
                stabilization = 0f,
                pressureSensitivity = 0.7f,
                tipShape = TipShape.CHISEL,
                colorHex = "#B06756"
            )
            VlmPenStyle.MAGIC -> PerToolSettings(
                size = 6.2f,
                opacity = 1f,
                stabilization = 0f,
                pressureSensitivity = 1.0f,
                tipShape = TipShape.ROUND,
                colorHex = "#6366F1",
                colorPresets = listOf("#6366F1", "#EC4899", "#38BDF8", "#34D399", "#FDE047", "#F97316")
            )
            VlmPenStyle.DASHED -> PerToolSettings(
                size = 3.8f,
                opacity = 1f,
                stabilization = 0f,
                pressureSensitivity = 0.5f,
                tipShape = TipShape.ROUND,
                colorHex = "#4A6B8A"
            )
            VlmPenStyle.DOTTED -> PerToolSettings(
                size = 4.4f,
                opacity = 1f,
                stabilization = 0f,
                pressureSensitivity = 0.5f,
                tipShape = TipShape.ROUND,
                colorHex = "#4A6B8A"
            )
        }

        fun defaultMap(): Map<VlmPenStyle, PerToolSettings> =
            VlmPenStyle.entries.associateWith { defaultFor(it) }
    }
}

/** Customizable toolbar item keys for Freenotes-style hide/show/reorder. */
enum class ToolbarToolId(val label: String) {
    LASSO("Lasso"),
    TAPE("Tape"),
    SHAPES("Shapes"),
    IMAGE("Image"),
    TEXT("Text Box"),
    RULER("Ruler"),
    FOUNTAIN("Fountain Pen"),
    BALLPOINT("Ballpoint"),
    PENCIL("Textured Pencil"),
    CALLIGRAPHY("Calligraphy Nib"),
    BRUSH("Chinese Ink Brush"),
    HIGHLIGHTER("Highlighter"),
    MARKER("Marker"),
    MAGIC("Magic Pen"),
    DASHED("Dashed Pen"),
    DOTTED("Dotted Pen"),
    ERASER("Eraser");

    companion object {
        val DEFAULT_ORDER: List<ToolbarToolId> = entries.toList()
    }
}

data class ToolbarConfig(
    val order: List<ToolbarToolId> = ToolbarToolId.DEFAULT_ORDER,
    val hidden: Set<ToolbarToolId> = emptySet()
)

object ToolSettingsCodec {
    fun encodeToolbarConfig(config: ToolbarConfig): String {
        val root = JSONObject()
        root.put("order", JSONArray(config.order.map { it.name }))
        root.put("hidden", JSONArray(config.hidden.map { it.name }))
        return root.toString()
    }

    fun decodeToolbarConfig(raw: String?): ToolbarConfig {
        if (raw.isNullOrBlank()) return ToolbarConfig()
        return runCatching {
            val root = JSONObject(raw)
            val orderArr = root.optJSONArray("order")
            val parsedOrder = if (orderArr != null) {
                buildList {
                    for (i in 0 until orderArr.length()) {
                        ToolbarToolId.entries.find { it.name == orderArr.optString(i) }?.let { if (it !in this) add(it) }
                    }
                    ToolbarToolId.entries.forEach { if (it !in this) add(it) }
                }
            } else ToolbarToolId.DEFAULT_ORDER
            val hiddenArr = root.optJSONArray("hidden")
            val hidden = if (hiddenArr != null) {
                buildSet {
                    for (i in 0 until hiddenArr.length()) {
                        ToolbarToolId.entries.find { it.name == hiddenArr.optString(i) }?.let { add(it) }
                    }
                }
            } else emptySet()
            ToolbarConfig(order = parsedOrder, hidden = hidden)
        }.getOrElse { ToolbarConfig() }
    }

    fun encodeMap(map: Map<VlmPenStyle, PerToolSettings>): String {
        val root = JSONObject()
        map.forEach { (style, s) ->
            root.put(style.name, JSONObject().apply {
                put("size", s.size.toDouble())
                put("opacity", s.opacity.toDouble())
                put("stabilization", s.stabilization.toDouble())
                put("pressureSensitivity", s.pressureSensitivity.toDouble())
                put("nibAngleDeg", s.nibAngleDeg.toDouble())
                put("tipShape", s.tipShape.name)
                put("colorHex", s.colorHex)
                put("colorPresets", JSONArray(s.colorPresets))
            })
        }
        return root.toString()
    }

    fun decodeMap(raw: String?): Map<VlmPenStyle, PerToolSettings> {
        val defaults = PerToolSettings.defaultMap().toMutableMap()
        if (raw.isNullOrBlank()) return defaults
        runCatching {
            val root = JSONObject(raw)
            VlmPenStyle.entries.forEach { style ->
                val obj = root.optJSONObject(style.name) ?: return@forEach
                val base = defaults[style] ?: PerToolSettings.defaultFor(style)
                val presetsArr = obj.optJSONArray("colorPresets")
                val presets = if (presetsArr != null && presetsArr.length() > 0) {
                    List(presetsArr.length()) { i -> presetsArr.optString(i, "#1E2325") }
                } else base.colorPresets
                defaults[style] = PerToolSettings(
                    size = obj.optDouble("size", base.size.toDouble()).toFloat().coerceIn(1.5f, 28f),
                    opacity = obj.optDouble("opacity", base.opacity.toDouble()).toFloat().coerceIn(0.1f, 1f),
                    stabilization = obj.optDouble("stabilization", base.stabilization.toDouble()).toFloat().coerceIn(0f, 1f),
                    pressureSensitivity = obj.optDouble("pressureSensitivity", base.pressureSensitivity.toDouble()).toFloat().coerceIn(0.2f, 1.8f),
                    nibAngleDeg = obj.optDouble("nibAngleDeg", base.nibAngleDeg.toDouble()).toFloat().coerceIn(0f, 90f),
                    tipShape = TipShape.entries.find { it.name == obj.optString("tipShape") } ?: base.tipShape,
                    colorHex = obj.optString("colorHex", base.colorHex).ifBlank { base.colorHex },
                    colorPresets = presets.take(8)
                )
            }
        }
        return defaults
    }

    fun encodeRecentColors(list: List<String>): String = JSONArray(list.take(12)).toString()

    fun decodeRecentColors(raw: String?): List<String> {
        if (raw.isNullOrBlank()) {
            return listOf("#1E2325", "#2C4D3E", "#4A6B8A", "#B06756", "#D99B52", "#6366F1", "#EC4899", "#FDE047")
        }
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { arr.optString(it) }.filter { it.startsWith("#") }.distinct().take(12)
        }.getOrElse { PerToolSettings.DEFAULT_PRESETS }
    }
}
