package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.feature.library.model.LibraryFilterChip
import com.example.ui.theme.VellumTheme

/**
 * Compact AMOLED / Light segmented toggle pill for the Top Bar Island.
 * Visual height is 36.dp inside a 48.dp minimum interactive touch target.
 */
@Composable
fun ThemeSegmentedPill(
    isAmoledDark: Boolean,
    compact: Boolean = false,
    onSelectDark: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VellumTheme.palette
    val wellBg = if (palette.isDark) Color(0xFF090B0E) else Color(0xFFE6ECF3)
    val thumbBg = if (palette.isDark) Color(0xFF1D222B) else Color(0xFFFFFFFF)
    val pillShape = RoundedCornerShape(12.dp)
    val thumbShape = RoundedCornerShape(9.dp)
    val segmentWidth = if (compact) 38.dp else 78.dp
    val totalWidth = segmentWidth * 2 + 6.dp
    val thumbOffset by animateDpAsState(
        targetValue = if (isAmoledDark) 0.dp else segmentWidth,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "topbar_theme_thumb_offset"
    )

    Box(
        modifier = modifier
            .height(48.dp)
            .testTag("topbar_theme_toggle_button"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(totalWidth)
                .height(36.dp)
                .clip(pillShape)
                .background(wellBg)
                .border(
                    width = 1.dp,
                    color = if (palette.isDark) Color.White.copy(alpha = 0.08f) else palette.cardBorder,
                    shape = pillShape
                )
                .padding(3.dp)
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .width(segmentWidth)
                    .fillMaxHeight()
                    .shadow(
                        elevation = if (palette.isDark) 4.dp else 3.dp,
                        shape = thumbShape,
                        ambientColor = Color.Black.copy(alpha = if (palette.isDark) 0.65f else 0.14f),
                        spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.65f else 0.14f)
                    )
                    .clip(thumbShape)
                    .background(thumbBg)
                    .border(
                        width = 1.dp,
                        color = if (palette.isDark) Color.White.copy(alpha = 0.12f) else Color.White,
                        shape = thumbShape
                    )
            )

            Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                ThemeSegmentItem(
                    icon = Icons.Outlined.DarkMode,
                    label = if (compact) null else stringResource(R.string.label_amoled),
                    selected = isAmoledDark,
                    contentDescription = stringResource(R.string.cd_toggle_theme),
                    onClick = { onSelectDark(true) },
                    modifier = Modifier
                        .width(segmentWidth)
                        .fillMaxHeight()
                        .testTag("theme_pill_amoled")
                )
                ThemeSegmentItem(
                    icon = Icons.Outlined.LightMode,
                    label = if (compact) null else stringResource(R.string.label_light),
                    selected = !isAmoledDark,
                    contentDescription = stringResource(R.string.cd_toggle_theme),
                    onClick = { onSelectDark(false) },
                    modifier = Modifier
                        .width(segmentWidth)
                        .fillMaxHeight()
                        .testTag("theme_pill_light")
                )
            }
        }
    }
}

@Composable
private fun ThemeSegmentItem(
    icon: ImageVector,
    label: String?,
    selected: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VellumTheme.palette
    val fgColor by animateColorAsState(
        targetValue = if (selected) palette.primaryInk else palette.mutedInk,
        label = "theme_segment_fg"
    )
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (selected) palette.sageActive else fgColor,
            modifier = Modifier.size(14.dp)
        )
        if (label != null) {
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = fgColor,
                maxLines = 1
            )
        }
    }
}

/**
 * Sage gradient primary action pill matching DESIGN_APP.md (`#668C78 -> #517261`, 1.dp top specular).
 */
@Composable
fun NewNoteGradientPill(
    compact: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VellumTheme.palette
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(48.dp)
            .clickable(onClick = onClick)
            .testTag("topbar_new_note_button"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .height(38.dp)
                .shadow(
                    elevation = if (palette.isDark) 8.dp else 6.dp,
                    shape = shape,
                    ambientColor = Color(0xFF517261).copy(alpha = 0.45f),
                    spotColor = Color(0xFF517261).copy(alpha = 0.45f)
                )
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF668C78), Color(0xFF517261))
                    )
                )
                .drawWithContent {
                    drawContent()
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.24f),
                                Color.Transparent
                            )
                        ),
                        start = Offset(14.dp.toPx(), 1.dp.toPx()),
                        end = Offset((size.width - 14.dp.toPx()).coerceAtLeast(14.dp.toPx()), 1.dp.toPx()),
                        strokeWidth = 1.dp.toPx()
                    )
                }
                .padding(horizontal = if (compact) 12.dp else 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                tint = Color(0xFFF5F5F7),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(if (compact) 4.dp else 6.dp))
            Text(
                text = if (compact) stringResource(R.string.action_note_short) else stringResource(R.string.action_new_note),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Color(0xFFF5F5F7),
                maxLines = 1
            )
        }
    }
}

/**
 * Horizontal row of tactile Quick Tool pills directly above the Library WebView.
 * "Ask AI" is intentionally a visual placeholder with a coming-soon snackbar notice.
 */
@Composable
fun QuickToolsStrip(
    onQuickNoteClick: () -> Unit,
    onVoiceNoteClick: () -> Unit,
    onImportClick: () -> Unit,
    onAskAiClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item(key = "quick_note") {
            QuickToolGlassPill(
                icon = Icons.Outlined.EditNote,
                label = stringResource(R.string.tool_quick_note),
                tintedSage = false,
                onClick = onQuickNoteClick,
                testTag = "quick_tool_note"
            )
        }
        item(key = "voice_note") {
            QuickToolGlassPill(
                icon = Icons.Outlined.Mic,
                label = stringResource(R.string.tool_voice_note),
                tintedSage = false,
                onClick = onVoiceNoteClick,
                testTag = "quick_tool_voice"
            )
        }
        item(key = "import_pdf_vlm") {
            QuickToolGlassPill(
                icon = Icons.Outlined.FileOpen,
                label = stringResource(R.string.tool_import_pdf_vlm),
                tintedSage = false,
                onClick = onImportClick,
                testTag = "quick_tool_import"
            )
        }
        item(key = "ask_ai") {
            QuickToolGlassPill(
                icon = Icons.Outlined.AutoAwesome,
                label = stringResource(R.string.tool_ask_ai),
                tintedSage = true,
                onClick = onAskAiClick,
                testTag = "quick_tool_ask_ai"
            )
        }
    }
}

@Composable
private fun QuickToolGlassPill(
    icon: ImageVector,
    label: String,
    tintedSage: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = VellumTheme.palette
    val shape = RoundedCornerShape(14.dp)
    val bgColor = when {
        tintedSage && palette.isDark -> Color(0xFF2C4D3E).copy(alpha = 0.28f)
        tintedSage -> Color(0xFFE2EFE8)
        palette.isDark -> Color(0xFF14161B)
        else -> Color(0xFFF8FAFC)
    }
    val borderColor = when {
        tintedSage && palette.isDark -> Color(0xFF7EB396).copy(alpha = 0.34f)
        tintedSage -> Color(0xFF2C4D3E).copy(alpha = 0.22f)
        palette.isDark -> Color.White.copy(alpha = 0.10f)
        else -> Color.White.copy(alpha = 0.90f)
    }
    val iconTint = when {
        tintedSage && palette.isDark -> Color(0xFF7EB396)
        tintedSage -> Color(0xFF2C4D3E)
        else -> palette.secondaryInk
    }
    val textColor = when {
        tintedSage && palette.isDark -> Color(0xFFCDE7D8)
        tintedSage -> Color(0xFF223D31)
        else -> palette.primaryInk
    }

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .height(38.dp)
                .shadow(
                    elevation = if (palette.isDark) 4.dp else 3.dp,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = if (palette.isDark) 0.45f else 0.08f),
                    spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.45f else 0.08f)
                )
                .clip(shape)
                .background(bgColor)
                .border(1.dp, borderColor, shape)
                .padding(horizontal = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Filter chips row (`All`, `Notes`, `PDFs`, `Voice`) controlling the WebView snapshot filter.
 * Visual height 32.dp inside a 48.dp minimum interactive touch target.
 */
@Composable
fun LibraryFilterChipsRow(
    activeChip: LibraryFilterChip,
    onSelectChip: (LibraryFilterChip) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VellumTheme.palette
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(LibraryFilterChip.entries, key = { it.name }) { chip ->
            val selected = chip == activeChip
            val bgColor = when {
                selected && palette.isDark -> Color(0xFF1F2A25)
                selected -> Color(0xFFE2EFE8)
                palette.isDark -> Color(0xFF111318)
                else -> Color(0xFFF1F5F9)
            }
            val borderColor = when {
                selected && palette.isDark -> Color(0xFF7EB396).copy(alpha = 0.45f)
                selected -> Color(0xFF2C4D3E).copy(alpha = 0.30f)
                palette.isDark -> Color.White.copy(alpha = 0.07f)
                else -> palette.cardBorder
            }
            val fgColor = when {
                selected && palette.isDark -> Color(0xFFCDE7D8)
                selected -> Color(0xFF223D31)
                else -> palette.secondaryInk
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable { onSelectChip(chip) }
                    .testTag("filter_chip_${chip.name.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(bgColor)
                        .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                        .padding(horizontal = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = chip.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = fgColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
