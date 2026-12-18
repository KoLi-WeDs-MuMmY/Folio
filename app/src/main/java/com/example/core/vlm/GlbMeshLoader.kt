package com.example.core.vlm

import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max

data class GlbMeshData(
    val vertices: FloatArray,
    val triangles: IntArray
)

enum class BundledGlbPreset(val fileName: String, val displayLabel: String) {
    POLYHEDRON("Study_Polyhedron.glb", "Octahedron Study"),
    CRYSTAL("Molecular_Crystal.glb", "Crystal Lattice"),
    PRISM("Orbital_Prism.glb", "Archival Prism")
}

/**
 * Pure Kotlin binary glTF 2.0 (.glb) parser and bundled starter .glb generator.
 * Extracts normalized 3D vertex positions and triangle indices without native/WebView dependencies.
 */
object GlbMeshLoader {

    private const val GLB_MAGIC = 0x46546C67 // "glTF"
    private const val CHUNK_JSON = 0x4E4F534A // "JSON"
    private const val CHUNK_BIN = 0x004E4942 // "BIN\0"

    fun loadMesh(glbFile: File?): GlbMeshData {
        if (glbFile != null && glbFile.exists()) {
            val parsed = runCatching { parseGlbBytes(glbFile.readBytes()) }.getOrNull()
            if (parsed != null && parsed.vertices.size >= 9) {
                return parsed
            }
        }
        return buildOctahedronFallback()
    }

    fun parseGlbBytes(bytes: ByteArray): GlbMeshData? {
        if (bytes.size < 20) return null
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val magic = buffer.int
        val version = buffer.int
        buffer.int // total length
        if (magic != GLB_MAGIC || version != 2) return null

        var jsonText: String? = null
        var binBytes: ByteArray? = null

        while (buffer.remaining() >= 8) {
            val chunkLength = buffer.int
            val chunkType = buffer.int
            if (chunkLength < 0 || chunkLength > buffer.remaining()) break
            val chunkData = ByteArray(chunkLength)
            buffer.get(chunkData)
            when (chunkType) {
                CHUNK_JSON -> jsonText = String(chunkData, Charsets.UTF_8).trim()
                CHUNK_BIN -> binBytes = chunkData
            }
        }

        val root = JSONObject(jsonText ?: return null)
        val bin = binBytes ?: return null
        val meshes = root.optJSONArray("meshes") ?: return null
        if (meshes.length() == 0) return null

        val primitive = meshes.getJSONObject(0)
            .getJSONArray("primitives")
            .getJSONObject(0)
        val attributes = primitive.getJSONObject("attributes")
        if (!attributes.has("POSITION")) return null
        val posAccessorIdx = attributes.getInt("POSITION")

        val accessors = root.getJSONArray("accessors")
        val bufferViews = root.getJSONArray("bufferViews")

        val posAccessor = accessors.getJSONObject(posAccessorIdx)
        val posView = bufferViews.getJSONObject(posAccessor.getInt("bufferView"))
        val posCount = posAccessor.getInt("count")
        val posOffset = posView.optInt("byteOffset", 0) + posAccessor.optInt("byteOffset", 0)
        val posStride = posView.optInt("byteStride", 12).coerceAtLeast(12)

        val vertices = FloatArray(posCount * 3)
        val binBuf = ByteBuffer.wrap(bin).order(ByteOrder.LITTLE_ENDIAN)
        var maxExtent = 0.0001f
        for (i in 0 until posCount) {
            val offset = posOffset + i * posStride
            if (offset + 12 > bin.size) break
            val x = binBuf.getFloat(offset)
            val y = binBuf.getFloat(offset + 4)
            val z = binBuf.getFloat(offset + 8)
            vertices[i * 3] = x
            vertices[i * 3 + 1] = y
            vertices[i * 3 + 2] = z
            maxExtent = max(maxExtent, max(abs(x), max(abs(y), abs(z))))
        }
        for (i in vertices.indices) {
            vertices[i] /= maxExtent
        }

        val triangles = if (primitive.has("indices")) {
            val idxAccessor = accessors.getJSONObject(primitive.getInt("indices"))
            val idxView = bufferViews.getJSONObject(idxAccessor.getInt("bufferView"))
            val count = idxAccessor.getInt("count")
            val componentType = idxAccessor.getInt("componentType")
            val offset = idxView.optInt("byteOffset", 0) + idxAccessor.optInt("byteOffset", 0)
            IntArray(count) { i ->
                when (componentType) {
                    5123 -> { // UNSIGNED_SHORT
                        val pos = offset + i * 2
                        if (pos + 2 <= bin.size) binBuf.getShort(pos).toInt() and 0xFFFF else 0
                    }
                    5125 -> { // UNSIGNED_INT
                        val pos = offset + i * 4
                        if (pos + 4 <= bin.size) binBuf.getInt(pos) else 0
                    }
                    else -> {
                        val pos = offset + i
                        if (pos < bin.size) bin[pos].toInt() and 0xFF else 0
                    }
                }
            }
        } else {
            IntArray(posCount) { it }
        }

        return GlbMeshData(vertices = vertices, triangles = triangles)
    }

    fun writeBundledGlb(preset: BundledGlbPreset, outputFile: File): File {
        val mesh = when (preset) {
            BundledGlbPreset.POLYHEDRON -> buildOctahedronFallback()
            BundledGlbPreset.CRYSTAL -> buildCrystalLatticeMesh()
            BundledGlbPreset.PRISM -> buildPrismMesh()
        }
        val glbBytes = encodeGlb(mesh)
        outputFile.parentFile?.mkdirs()
        outputFile.writeBytes(glbBytes)
        return outputFile
    }

    private fun encodeGlb(mesh: GlbMeshData): ByteArray {
        val vertexBytesCount = mesh.vertices.size * 4
        val indexBytesCount = mesh.triangles.size * 2
        val rawBinLength = vertexBytesCount + indexBytesCount
        val paddedBinLength = (rawBinLength + 3) and 3.inv()

        val binBuffer = ByteBuffer.allocate(paddedBinLength).order(ByteOrder.LITTLE_ENDIAN)
        mesh.vertices.forEach { binBuffer.putFloat(it) }
        mesh.triangles.forEach { binBuffer.putShort(it.toShort()) }
        val binArray = binBuffer.array()

        val vertexCount = mesh.vertices.size / 3
        val indexCount = mesh.triangles.size
        val json = """
            {"asset":{"version":"2.0","generator":"VellumGLB"},"scene":0,"scenes":[{"nodes":[0]}],"nodes":[{"mesh":0}],"meshes":[{"primitives":[{"attributes":{"POSITION":0},"indices":1}]}],"buffers":[{"byteLength":$rawBinLength}],"bufferViews":[{"buffer":0,"byteOffset":0,"byteLength":$vertexBytesCount,"target":34962},{"buffer":0,"byteOffset":$vertexBytesCount,"byteLength":$indexBytesCount,"target":34963}],"accessors":[{"bufferView":0,"componentType":5126,"count":$vertexCount,"type":"VEC3"},{"bufferView":1,"componentType":5123,"count":$indexCount,"type":"SCALAR"}]}
        """.trimIndent()
        val rawJsonBytes = json.toByteArray(Charsets.UTF_8)
        val paddedJsonLength = (rawJsonBytes.size + 3) and 3.inv()
        val jsonArray = ByteArray(paddedJsonLength) { 0x20 }
        System.arraycopy(rawJsonBytes, 0, jsonArray, 0, rawJsonBytes.size)

        val totalLength = 12 + 8 + paddedJsonLength + 8 + paddedBinLength
        val out = ByteArrayOutputStream(totalLength)
        val header = ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN)
        header.putInt(GLB_MAGIC)
        header.putInt(2)
        header.putInt(totalLength)
        out.write(header.array())

        val jsonChunkHeader = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN)
        jsonChunkHeader.putInt(paddedJsonLength)
        jsonChunkHeader.putInt(CHUNK_JSON)
        out.write(jsonChunkHeader.array())
        out.write(jsonArray)

        val binChunkHeader = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN)
        binChunkHeader.putInt(paddedBinLength)
        binChunkHeader.putInt(CHUNK_BIN)
        out.write(binChunkHeader.array())
        out.write(binArray)

        return out.toByteArray()
    }

    private fun buildOctahedronFallback(): GlbMeshData {
        val verts = floatArrayOf(
            0f, 1f, 0f,
            1f, 0f, 0f,
            0f, 0f, 1f,
            -1f, 0f, 0f,
            0f, 0f, -1f,
            0f, -1f, 0f
        )
        val tris = intArrayOf(
            0, 1, 2, 0, 2, 3, 0, 3, 4, 0, 4, 1,
            5, 2, 1, 5, 3, 2, 5, 4, 3, 5, 1, 4
        )
        return GlbMeshData(verts, tris)
    }

    private fun buildCrystalLatticeMesh(): GlbMeshData {
        val verts = floatArrayOf(
            0f, 1.1f, 0f,
            0.7f, 0.35f, 0.4f,
            -0.7f, 0.35f, 0.4f,
            -0.7f, 0.35f, -0.4f,
            0.7f, 0.35f, -0.4f,
            0.55f, -0.6f, 0.3f,
            -0.55f, -0.6f, 0.3f,
            -0.55f, -0.6f, -0.3f,
            0.55f, -0.6f, -0.3f,
            0f, -1.1f, 0f
        )
        val tris = intArrayOf(
            0, 1, 2, 0, 2, 3, 0, 3, 4, 0, 4, 1,
            1, 5, 2, 2, 5, 6, 2, 6, 3, 3, 6, 7,
            3, 7, 4, 4, 7, 8, 4, 8, 1, 1, 8, 5,
            9, 6, 5, 9, 7, 6, 9, 8, 7, 9, 5, 8
        )
        return GlbMeshData(verts, tris)
    }

    private fun buildPrismMesh(): GlbMeshData {
        val verts = floatArrayOf(
            -0.75f, -0.75f, 0.75f,
            0.75f, -0.75f, 0.75f,
            0.75f, 0.75f, 0.75f,
            -0.75f, 0.75f, 0.75f,
            -0.75f, -0.75f, -0.75f,
            0.75f, -0.75f, -0.75f,
            0.75f, 0.75f, -0.75f,
            -0.75f, 0.75f, -0.75f
        )
        val tris = intArrayOf(
            0, 1, 2, 0, 2, 3,
            5, 4, 7, 5, 7, 6,
            4, 0, 3, 4, 3, 7,
            1, 5, 6, 1, 6, 2,
            3, 2, 6, 3, 6, 7,
            4, 5, 1, 4, 1, 0
        )
        return GlbMeshData(verts, tris)
    }
}
