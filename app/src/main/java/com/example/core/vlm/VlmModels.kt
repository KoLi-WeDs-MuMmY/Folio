package com.example.core.vlm

import com.example.core.database.PageTemplate
import com.example.core.settings.NoteFont
import com.example.core.settings.TipShape
import java.io.File

enum class VlmBackgroundType {
    NONE,
    PDF_PAGE,
    IMAGE
}

enum class VlmLineStyle {
    SOLID,
    DASHED,
    DOTTED
}

enum class VlmCanvasMode {
    PAGED,
    INFINITE
}

enum class VlmBgFitMode {
    COVER,
    CONTAIN,
    STRETCH
}

data class VlmTemplateConfig(
    val columns: Int = 0,          // 0 = auto from spacingX
    val rows: Int = 0,             // 0 = auto from spacingY
    val spacingX: Float = 44f,
    val spacingY: Float = 44f,
    val strokeThicknessPx: Float = 1.15f,
    val dotRadiusPx: Float = 1.8f,
    val marginTop: Float = 70f,
    val marginBottom: Float = 50f,
    val marginLeft: Float = 45f,
    val marginRight: Float = 45f,
    val headerHeight: Float = 0f,
    val lineStyle: VlmLineStyle = VlmLineStyle.SOLID,
    val accentEveryN: Int = 0,     // 0 = off; e.g. 5 = major line every 5 rows/cols
    val accentColorHex: String = "#5B7E6C",
    val bgFitMode: VlmBgFitMode = VlmBgFitMode.COVER,
    val bgOpacity: Float = 1f,
    val paperGrain: Float = 0.55f
)

data class VlmStrokePoint(
    val x: Float,
    val y: Float,
    val pressure: Float = 1f,
    val tiltX: Float = 0f,
    val tiltY: Float = 0f,
    val timeMs: Long = 0L
)

enum class VlmPenStyle {
    FOUNTAIN,
    BALLPOINT,
    BRUSH,
    PENCIL,
    CALLIGRAPHY,
    MAGIC,
    HIGHLIGHTER,
    MARKER,
    DASHED,
    DOTTED
}

data class VlmLayer(
    val id: String = DEFAULT_LAYER_ID,
    val name: String = "Layer 1",
    val visible: Boolean = true,
    val locked: Boolean = false,
    val opacity: Float = 1f
) {
    companion object {
        const val DEFAULT_LAYER_ID = "layer_default"
    }
}

data class VlmTextBox(
    val id: String,
    val x: Float,
    val y: Float,
    val width: Float = 260f,
    val text: String,
    val colorHex: String = "#1E2325",
    val fontSizeSp: Float = 18f,
    val isBold: Boolean = false,
    val bgTintHex: String? = null,
    val layerId: String = VlmLayer.DEFAULT_LAYER_ID,
    val rotationDeg: Float = 0f,
    val align: String = "LEFT",
    val groupId: String? = null
)

data class VlmManifest(
    val schemaVersion: Int = 1,
    val id: String,
    val title: String,
    val createdAt: Long,
    val lastModified: Long,
    val folderId: String?,
    val accentColorHex: String = "#5B7E6C",
    val tags: List<String> = emptyList(),
    val pageOrder: List<String> = listOf("page_001.json"),
    val sourcePdfAsset: String? = null
)

data class VlmStroke(
    val id: String,
    val points: List<VlmStrokePoint>,
    val colorHex: String = "#1E2325",
    val strokeWidth: Float = 4.5f,
    val isHighlighter: Boolean = false,
    val penStyle: VlmPenStyle = VlmPenStyle.FOUNTAIN,
    val layerId: String = VlmLayer.DEFAULT_LAYER_ID,
    val nibAngleDeg: Float = 40f,
    val opacity: Float = 1f,
    val groupId: String? = null,
    val audioRefId: String? = null,
    val audioOffsetMs: Long? = null,
    val tipShape: TipShape = TipShape.ROUND
)

data class VlmTapeMask(
    val id: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val label: String = "Active Recall",
    val isRevealed: Boolean = false,
    val groupId: String? = null
)

sealed class VlmEmbed {
    abstract val id: String

    data class AudioWaveform(
        override val id: String,
        val assetFile: String,
        val durationMs: Long,
        val waveformPeaks: List<Float>,
        val createdAt: Long,
        val x: Float = 64f,
        val y: Float = 86f,
        val width: Float = 360f,
        val title: String = "Voice Note",
        val groupId: String? = null
    ) : VlmEmbed()

    data class Model3dGlb(
        override val id: String,
        val assetFile: String,
        val label: String,
        val x: Float,
        val y: Float,
        val width: Float,
        val height: Float,
        val yaw: Float,
        val pitch: Float,
        val zoom: Float,
        val groupId: String? = null
    ) : VlmEmbed()

    data class ImageEmbed(
        override val id: String,
        val assetFile: String,
        val x: Float,
        val y: Float,
        val width: Float,
        val height: Float,
        val layerId: String = VlmLayer.DEFAULT_LAYER_ID,
        val cropLeft: Float = 0f,
        val cropTop: Float = 0f,
        val cropRight: Float = 1f,
        val cropBottom: Float = 1f,
        val rotationDeg: Float = 0f,
        val groupId: String? = null
    ) : VlmEmbed()

    data class WebClip(
        override val id: String,
        val title: String,
        val url: String,
        val x: Float = 120f,
        val y: Float = 180f,
        val width: Float = 340f,
        val groupId: String? = null
    ) : VlmEmbed()

    data class VideoEmbed(
        override val id: String,
        val assetFile: String,
        val title: String = "Video",
        val durationMs: Long = 0L,
        val x: Float = 120f,
        val y: Float = 220f,
        val width: Float = 380f,
        val height: Float = 240f,
        val groupId: String? = null
    ) : VlmEmbed()

    data class Unknown(
        override val id: String,
        val type: String,
        val rawJson: String
    ) : VlmEmbed()
}

data class VlmPageJson(
    val width: Float = 1000f,
    val height: Float = 1294f,
    val template: PageTemplate = PageTemplate.DOTTED,
    val background: VlmBackgroundType = VlmBackgroundType.NONE,
    val templateSpacing: Float = 44f,
    val paperColorHex: String = "#FAF8F3",
    val lineColorHex: String? = null,
    val lineOpacity: Float = 0.85f,
    val showMargin: Boolean = true,
    val marginColorHex: String = "#B06756",
    val bgImageAsset: String? = null,
    val customTemplateId: String? = null,
    val templateConfig: VlmTemplateConfig? = null,
    val layers: List<VlmLayer> = listOf(VlmLayer()),
    val strokes: List<VlmStroke> = emptyList(),
    val textBoxes: List<VlmTextBox> = emptyList(),
    val tapeMasks: List<VlmTapeMask> = emptyList(),
    val embeds: List<VlmEmbed> = emptyList(),
    val canvasMode: VlmCanvasMode = VlmCanvasMode.PAGED,
    val noteFont: NoteFont = NoteFont.SANS
)

data class VlmLazyHeader(
    val manifest: VlmManifest,
    val thumbnailFile: File?
)
