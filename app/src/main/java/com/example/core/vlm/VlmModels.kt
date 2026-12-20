package com.example.core.vlm

import com.example.core.database.PageTemplate
import java.io.File

enum class VlmBackgroundType {
    NONE,
    PDF_PAGE
}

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

data class VlmStrokePoint(
    val x: Float,
    val y: Float,
    val pressure: Float = 1f
)

enum class VlmPenStyle {
    BALLPOINT,
    FOUNTAIN,
    HIGHLIGHTER,
    PENCIL,
    DASHED,
    DOTTED
}

data class VlmStroke(
    val id: String,
    val points: List<VlmStrokePoint>,
    val colorHex: String = "#1E2325",
    val strokeWidth: Float = 4.5f,
    val isHighlighter: Boolean = false,
    val penStyle: VlmPenStyle = VlmPenStyle.BALLPOINT,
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

    data class Unknown(
        override val id: String,
        val type: String,
        val rawJson: String
    ) : VlmEmbed()
}

data class VlmPageJson(
    val width: Float = 1000f,
    val height: Float = 1150f,
    val template: PageTemplate = PageTemplate.RULED,
    val background: VlmBackgroundType = VlmBackgroundType.NONE,
    val templateSpacing: Float = 44f,
    val strokes: List<VlmStroke> = emptyList(),
    val tapeMasks: List<VlmTapeMask> = emptyList(),
    val embeds: List<VlmEmbed> = emptyList()
)

data class VlmLazyHeader(
    val manifest: VlmManifest,
    val thumbnailFile: File?
)
