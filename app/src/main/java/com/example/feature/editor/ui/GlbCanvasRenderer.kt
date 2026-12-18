package com.example.feature.editor.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.core.vlm.GlbMeshData
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure Jetpack Compose 3D mesh renderer for binary glTF (.glb) models.
 * Applies 3D yaw/pitch/zoom rotation, backface culling / painter depth sorting,
 * directional shading, and crisp architectural wireframe edges.
 */
@Composable
fun GlbCanvasRenderer(
    mesh: GlbMeshData,
    yawDegrees: Float,
    pitchDegrees: Float,
    zoom: Float,
    accentColor: Color,
    isDarkPaper: Boolean = false,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val verts = mesh.vertices
        val tris = mesh.triangles
        if (verts.size < 9 || tris.size < 3) return@Canvas

        val yawRad = Math.toRadians(yawDegrees.toDouble())
        val pitchRad = Math.toRadians(pitchDegrees.toDouble())
        val cosY = cos(yawRad).toFloat()
        val sinY = sin(yawRad).toFloat()
        val cosP = cos(pitchRad).toFloat()
        val sinP = sin(pitchRad).toFloat()

        val vertexCount = verts.size / 3
        val transformedX = FloatArray(vertexCount)
        val transformedY = FloatArray(vertexCount)
        val transformedZ = FloatArray(vertexCount)
        val screenX = FloatArray(vertexCount)
        val screenY = FloatArray(vertexCount)

        val cx = size.width / 2f
        val cy = size.height / 2f
        val baseScale = min(size.width, size.height) * 0.34f * zoom.coerceIn(0.6f, 2.4f)

        for (i in 0 until vertexCount) {
            val vx = verts[i * 3]
            val vy = verts[i * 3 + 1]
            val vz = verts[i * 3 + 2]

            // Rotate around Y (yaw)
            val rx = vx * cosY + vz * sinY
            val rz1 = -vx * sinY + vz * cosY

            // Rotate around X (pitch)
            val ry = vy * cosP - rz1 * sinP
            val rz = vy * sinP + rz1 * cosP

            val perspective = 3.2f / (3.2f - rz.coerceIn(-2.0f, 2.0f))
            transformedX[i] = rx
            transformedY[i] = ry
            transformedZ[i] = rz
            screenX[i] = cx + rx * baseScale * perspective
            screenY[i] = cy - ry * baseScale * perspective
        }

        data class ProjectedFace(
            val i0: Int,
            val i1: Int,
            val i2: Int,
            val avgZ: Float,
            val light: Float
        )

        val faces = ArrayList<ProjectedFace>(tris.size / 3)
        var t = 0
        while (t + 2 < tris.size) {
            val i0 = tris[t].coerceIn(0, vertexCount - 1)
            val i1 = tris[t + 1].coerceIn(0, vertexCount - 1)
            val i2 = tris[t + 2].coerceIn(0, vertexCount - 1)

            val ux = transformedX[i1] - transformedX[i0]
            val uy = transformedY[i1] - transformedY[i0]
            val uz = transformedZ[i1] - transformedZ[i0]

            val vx = transformedX[i2] - transformedX[i0]
            val vy = transformedY[i2] - transformedY[i0]
            val vz = transformedZ[i2] - transformedZ[i0]

            val nx = uy * vz - uz * vy
            val ny = uz * vx - ux * vz
            val nz = ux * vy - uy * vx
            val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.0001f)
            val dotLight = ((nx / len) * 0.38f + (ny / len) * 0.65f + (nz / len) * 0.66f)
                .coerceIn(0.18f, 1.0f)

            val avgZ = (transformedZ[i0] + transformedZ[i1] + transformedZ[i2]) / 3f
            faces.add(ProjectedFace(i0, i1, i2, avgZ, dotLight))
            t += 3
        }

        faces.sortBy { it.avgZ }

        val edgeStrokeColor = if (isDarkPaper) Color(0xFFF2F0EB) else Color(0xFF1E2325)
        faces.forEach { face ->
            val path = Path().apply {
                moveTo(screenX[face.i0], screenY[face.i0])
                lineTo(screenX[face.i1], screenY[face.i1])
                lineTo(screenX[face.i2], screenY[face.i2])
                close()
            }
            val shadedColor = accentColor.copy(alpha = (0.18f + face.light * 0.42f).coerceIn(0.15f, 0.70f))
            drawPath(path = path, color = shadedColor, style = Fill)
            drawPath(
                path = path,
                color = edgeStrokeColor.copy(alpha = 0.72f),
                style = Stroke(width = 1.25.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        // Subtle vertex anchors
        for (i in 0 until vertexCount) {
            drawCircle(
                color = accentColor,
                radius = 2.6.dp.toPx(),
                center = Offset(screenX[i], screenY[i])
            )
        }
    }
}
