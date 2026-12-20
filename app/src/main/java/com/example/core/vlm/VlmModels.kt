package com.example.core.vlm

import com.example.core.database.PageTemplate
import java.io.File

enum class VlmBackgroundType {
    NONE,
    PDF_PAGE,
    IMAGE
}

data class VlmStrokePoint(
    val x: Float,
    val y: Float,
    val pressure: Float = 1f
)

enum class VlmPenStyle {
    FOUNTAIN,
    BALLPOINT,
    BRUSH,
    PENCIL,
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
    val layerId: String = VlmLayer.DEFAULT_LAYER_ID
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
    val audioRefId: String? = null,
    val audioOffsetMs: Long? = null
)

data class VlmTapeMask(
    val id: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val label: String = "Active Recall",
    val isRevealed: Boolean = false
)

sealed class VlmEmbed {
    abstract val id: String

    data class AudioWaveform(
        override val id: String,
        val assetFile: String,
        val durationMs: Long,
        val waveformPeaks: List<Float>,
        val createdAt: Long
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
        val zoom: Float
    ) : VlmEmbed()

    data class ImageEmbed(
        override val id: String,
        val assetFile: String,
        val x: Float,
        val y: Float,
        val width: Float,
        val height: Float,
        val layerId: String = VlmLayer.DEFAULT_LAYER_ID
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
    val layers: List<VlmLayer> = listOf(VlmLayer()),
    val strokes: List<VlmStroke> = emptyList(),
    val textBoxes: List<VlmTextBox> = emptyList(),
    val tapeMasks: List<VlmTapeMask> = emptyList(),
    val embeds: List<VlmEmbed> = emptyList()
)

data class VlmLazyHeader(
    val manifest: VlmManifest,
    val thumbnailFile: File?
)
