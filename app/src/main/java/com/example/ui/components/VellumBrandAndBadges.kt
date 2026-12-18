package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AvatarStyle
import com.example.model.IntegrationBadge
import com.example.ui.theme.BotanicalSage
import com.example.ui.theme.DeepForestSage
import com.example.ui.theme.MutedOchre
import com.example.ui.theme.MutedSlateBlue
import com.example.ui.theme.MutedTerracotta
import com.example.ui.theme.OchreWash
import com.example.ui.theme.SageMist
import com.example.ui.theme.SlateBlueWash
import com.example.ui.theme.VellumMonoFamily
import com.example.ui.theme.VellumSansFamily
import com.example.ui.theme.VellumTheme

@Composable
fun VellumPrismLogo(
    size: Dp = 26.dp,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val ink = VellumTheme.palette.primaryInk
    val surface = VellumTheme.palette.workspaceSurface
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { this.contentDescription = contentDescription }
    ) {
        val w = this.size.width
        val h = this.size.height

        fun drawCube(center: Offset, r: Float) {
            val top = Path().apply {
                moveTo(center.x, center.y - r)
                lineTo(center.x + r * 0.86f, center.y - r * 0.5f)
                lineTo(center.x, center.y)
                lineTo(center.x - r * 0.86f, center.y - r * 0.5f)
                close()
            }
            val left = Path().apply {
                moveTo(center.x - r * 0.86f, center.y - r * 0.5f)
                lineTo(center.x, center.y)
                lineTo(center.x, center.y + r)
                lineTo(center.x - r * 0.86f, center.y + r * 0.5f)
                close()
            }
            val right = Path().apply {
                moveTo(center.x + r * 0.86f, center.y - r * 0.5f)
                lineTo(center.x + r * 0.86f, center.y + r * 0.5f)
                lineTo(center.x, center.y + r)
                lineTo(center.x, center.y)
                close()
            }
            drawPath(top, color = surface)
            drawPath(left, color = ink)
            drawPath(right, color = ink.copy(alpha = 0.85f))
            val stroke = Stroke(width = w * 0.065f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(top, color = ink, style = stroke)
            drawPath(left, color = ink, style = stroke)
            drawPath(right, color = ink, style = stroke)
        }

        val r = w * 0.21f
        drawCube(Offset(w * 0.50f, h * 0.30f), r)
        drawCube(Offset(w * 0.31f, h * 0.66f), r)
        drawCube(Offset(w * 0.69f, h * 0.66f), r)
    }
}

@Composable
fun IntegrationBadgeStrip(
    badges: List<IntegrationBadge>,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy((-4).dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        badges.take(3).forEach { badge ->
            IntegrationBadgeDot(badge = badge)
        }
    }
}

@Composable
private fun IntegrationBadgeDot(badge: IntegrationBadge) {
    val palette = VellumTheme.palette
    val containerColor = when (badge) {
        IntegrationBadge.DRIVE -> Color(0xFF282D2F)
        IntegrationBadge.NOTION -> Color(0xFF202426)
        IntegrationBadge.SLACK -> Color(0xFF2F463B)
        IntegrationBadge.WORD -> MutedSlateBlue
        IntegrationBadge.SLIDES -> MutedTerracotta
        IntegrationBadge.VELLUM_INK -> BotanicalSage
    }
    Box(
        modifier = Modifier
            .size(19.dp)
            .shadow(2.dp, CircleShape, ambientColor = palette.shadowTint.copy(alpha = 0.25f))
            .clip(CircleShape)
            .background(containerColor)
            .border(1.2.dp, palette.workspaceSurface.copy(alpha = 0.9f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        when (badge) {
            IntegrationBadge.DRIVE -> {
                Canvas(modifier = Modifier.size(10.dp)) {
                    val w = size.width
                    val h = size.height
                    val tri = Path().apply {
                        moveTo(w * 0.5f, h * 0.14f)
                        lineTo(w * 0.88f, h * 0.82f)
                        lineTo(w * 0.12f, h * 0.82f)
                        close()
                    }
                    drawPath(tri, color = Color(0xFFD5B26B), style = Stroke(width = 2.2f, join = StrokeJoin.Round))
                }
            }
            IntegrationBadge.NOTION -> {
                Text(
                    text = "N",
                    color = Color(0xFFF6F4EE),
                    fontFamily = VellumMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp
                )
            }
            IntegrationBadge.SLACK -> {
                Text(
                    text = "S",
                    color = Color(0xFFDCE6E0),
                    fontFamily = VellumSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp
                )
            }
            IntegrationBadge.WORD -> {
                Text(
                    text = "W",
                    color = Color(0xFFF6F4EE),
                    fontFamily = VellumSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp
                )
            }
            IntegrationBadge.SLIDES -> {
                Text(
                    text = "P",
                    color = Color(0xFFF6F4EE),
                    fontFamily = VellumSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp
                )
            }
            IntegrationBadge.VELLUM_INK -> {
                Text(
                    text = "V",
                    color = Color(0xFFF6F4EE),
                    fontFamily = VellumMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp
                )
            }
        }
    }
}

@Composable
fun OwnerAvatarBadge(
    initials: String,
    style: AvatarStyle,
    modifier: Modifier = Modifier
) {
    val palette = VellumTheme.palette
    when (style) {
        AvatarStyle.PORTRAIT_PHOTO -> {
            // Illustrated warm editorial portrait avatar
            Box(
                modifier = modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFD8D2C6))
                    .border(1.dp, palette.hairlineRule, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(26.dp)) {
                    val w = size.width
                    val h = size.height
                    // Coat / shoulders
                    drawCircle(
                        color = Color(0xFF3E4649),
                        radius = w * 0.36f,
                        center = Offset(w * 0.5f, h * 0.96f)
                    )
                    // Face
                    drawCircle(
                        color = Color(0xFFCFA88C),
                        radius = w * 0.21f,
                        center = Offset(w * 0.5f, h * 0.44f)
                    )
                    // Hair
                    drawArc(
                        color = Color(0xFF2B2F31),
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(w * 0.28f, h * 0.21f),
                        size = Size(w * 0.44f, h * 0.32f)
                    )
                }
            }
        }
        AvatarStyle.SAGE_INITIAL -> {
            InitialCircle(initials = initials, bg = SageMist, fg = DeepForestSage, modifier = modifier)
        }
        AvatarStyle.OCHRE_INITIAL -> {
            InitialCircle(initials = initials, bg = OchreWash, fg = MutedOchre, modifier = modifier)
        }
        AvatarStyle.SLATE_INITIAL -> {
            InitialCircle(initials = initials, bg = SlateBlueWash, fg = MutedSlateBlue, modifier = modifier)
        }
    }
}

@Composable
private fun InitialCircle(
    initials: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials.take(1),
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = VellumSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp
            ),
            color = fg,
            modifier = Modifier.padding(bottom = 0.5.dp)
        )
    }
}
