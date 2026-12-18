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
import com.example.ui.theme.AccentOchrePrimary
import com.example.ui.theme.AccentSlateBluePrimary
import com.example.ui.theme.AccentTerracottaPrimary
import com.example.ui.theme.VellumMonoFamily
import com.example.ui.theme.VellumSansFamily
import com.example.ui.theme.VellumTheme

/**
 * Custom Vellum V-Folio vector emblem: folded architectural V-folio with a muted sage bookmark tab.
 */
@Composable
fun VellumFolioLogo(
    size: Dp = 26.dp,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val palette = VellumTheme.palette
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { this.contentDescription = contentDescription }
    ) {
        val w = this.size.width
        val h = this.size.height
        val radius = w * 0.22f

        // Outer folio cover
        drawRoundRect(
            color = palette.cardSurface,
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = CornerRadius(radius, radius)
        )
        drawRoundRect(
            color = palette.cardBorder,
            topLeft = Offset(0.5.dp.toPx(), 0.5.dp.toPx()),
            size = Size(w - 1.dp.toPx(), h - 1.dp.toPx()),
            cornerRadius = CornerRadius(radius, radius),
            style = Stroke(width = 1.1.dp.toPx())
        )

        // Muted sage bookmark ribbon tucked on upper-right folio wing
        val ribbonPath = Path().apply {
            moveTo(w * 0.62f, h * 0.16f)
            lineTo(w * 0.78f, h * 0.16f)
            lineTo(w * 0.78f, h * 0.46f)
            lineTo(w * 0.70f, h * 0.39f)
            lineTo(w * 0.62f, h * 0.46f)
            close()
        }
        drawPath(ribbonPath, color = palette.sageAccent)

        // Architectural folded "V" folio spine
        val vPath = Path().apply {
            moveTo(w * 0.24f, h * 0.27f)
            lineTo(w * 0.50f, h * 0.76f)
            lineTo(w * 0.76f, h * 0.27f)
        }
        drawPath(
            path = vPath,
            color = palette.primaryInk,
            style = Stroke(
                width = w * 0.115f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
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
        IntegrationBadge.WORD -> AccentSlateBluePrimary
        IntegrationBadge.SLIDES -> AccentTerracottaPrimary
        IntegrationBadge.VELLUM_INK -> palette.sageAccent
    }
    Box(
        modifier = Modifier
            .size(19.dp)
            .clip(CircleShape)
            .background(containerColor)
            .border(1.dp, palette.cardBorder, CircleShape),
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
                    color = Color(0xFFF2F0EB),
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
                    color = Color(0xFFF2F0EB),
                    fontFamily = VellumSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp
                )
            }
            IntegrationBadge.SLIDES -> {
                Text(
                    text = "P",
                    color = Color(0xFFF2F0EB),
                    fontFamily = VellumSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp
                )
            }
            IntegrationBadge.VELLUM_INK -> {
                Text(
                    text = "V",
                    color = Color(0xFFF2F0EB),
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
            Box(
                modifier = modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2B3038))
                    .border(1.dp, palette.cardBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(26.dp)) {
                    val w = size.width
                    val h = size.height
                    drawCircle(
                        color = Color(0xFF434B56),
                        radius = w * 0.36f,
                        center = Offset(w * 0.5f, h * 0.96f)
                    )
                    drawCircle(
                        color = Color(0xFFCFA88C),
                        radius = w * 0.21f,
                        center = Offset(w * 0.5f, h * 0.44f)
                    )
                    drawArc(
                        color = Color(0xFF1E2228),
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
            InitialCircle(initials = initials, bg = palette.sageChipBg, fg = palette.sageActive, modifier = modifier)
        }
        AvatarStyle.OCHRE_INITIAL -> {
            InitialCircle(initials = initials, bg = AccentOchrePrimary.copy(alpha = 0.22f), fg = AccentOchrePrimary, modifier = modifier)
        }
        AvatarStyle.SLATE_INITIAL -> {
            InitialCircle(initials = initials, bg = AccentSlateBluePrimary.copy(alpha = 0.25f), fg = palette.primaryInk, modifier = modifier)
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
