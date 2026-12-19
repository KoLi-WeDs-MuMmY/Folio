package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import com.example.R
import com.example.feature.library.model.FolderUiModel
import com.example.feature.library.model.SidebarFilterMode
import com.example.feature.library.model.TagUiModel
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.VellumMonoFamily
import com.example.ui.theme.VellumTheme

@Composable
fun KnowledgeBaseSidebar(
    folderTree: List<FolderUiModel>,
    allDocumentsCount: Int,
    unfiledCount: Int,
    trashedCount: Int,
    tags: List<TagUiModel>,
    currentFolderId: String?,
    isUnfiledSelected: Boolean,
    isTrashSelected: Boolean,
    expandedFolderIds: Set<String>,
    filterMode: SidebarFilterMode,
    searchQuery: String,
    selectedTag: String?,
    onSearchQueryChange: (String) -> Unit,
    onFilterModeChange: (SidebarFilterMode) -> Unit,
    onSelectAllLibrary: () -> Unit,
    onSelectUnfiled: () -> Unit,
    onSelectTrash: () -> Unit,
    onTrashLongClick: () -> Unit,
    onSelectFolder: (String?) -> Unit,
    onToggleExpand: (String) -> Unit,
    onSelectTag: (String) -> Unit,
    onAddClick: () -> Unit,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier,
    onFolderLongClick: (FolderUiModel, Rect?) -> Unit = { _, _ -> },
    highlightedDropKey: String? = null,
    onRowBoundsChanged: (key: String, bounds: Rect) -> Unit = { _, _ -> },
    showBottomBrandFooter: Boolean = true
) {
    val palette = VellumTheme.palette

    Column(
        modifier = modifier
            .fillMaxHeight()
            .padding(vertical = 4.dp)
    ) {
        // Header row: "Library" (tap resets to root overview) + "+" button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(start = 18.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.label_library),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = EditorialSerifFamily,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = if (currentFolderId == null && !isUnfiledSelected && !isTrashSelected) {
                    palette.primaryInk
                } else {
                    palette.primaryInk.copy(alpha = 0.88f)
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onSelectAllLibrary)
                    .padding(vertical = 8.dp)
                    .testTag("tree_folder_root")
            )
            IconButton(
                onClick = onAddClick,
                modifier = Modifier.testTag("sidebar_add_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.cd_add_item),
                    tint = palette.secondaryInk,
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        // Recessed 3D search field
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .height(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(palette.recessedWell.copy(alpha = if (palette.isDark) 0.92f else 0.95f))
                .border(
                    width = 1.dp,
                    color = if (palette.isDark) Color.White.copy(alpha = 0.06f) else palette.cardBorder,
                    shape = RoundedCornerShape(14.dp)
                )
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = stringResource(R.string.cd_search_icon),
                tint = palette.mutedInk,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = stringResource(R.string.hint_search),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.mutedInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.primaryInk),
                    cursorBrush = SolidColor(palette.sageAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sidebar_search_input")
                )
            }
            if (searchQuery.isNotEmpty()) {
                IconButton(
                    onClick = { onSearchQueryChange("") },
                    modifier = Modifier.testTag("clear_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_clear_search),
                        tint = palette.secondaryInk,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        SegmentedFoldersTagsControl(
            selectedMode = filterMode,
            onModeSelected = onFilterModeChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        AnimatedContent(
            targetState = filterMode,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "sidebar_mode_switch",
            modifier = Modifier.weight(1f)
        ) { mode ->
            when (mode) {
                SidebarFilterMode.FOLDERS -> {
                    FolderTreeList(
                        folderTree = folderTree,
                        unfiledCount = unfiledCount,
                        trashedCount = trashedCount,
                        currentFolderId = currentFolderId,
                        isUnfiledSelected = isUnfiledSelected,
                        isTrashSelected = isTrashSelected,
                        expandedFolderIds = expandedFolderIds,
                        highlightedDropKey = highlightedDropKey,
                        onRowBoundsChanged = onRowBoundsChanged,
                        onSelectUnfiled = onSelectUnfiled,
                        onSelectTrash = onSelectTrash,
                        onTrashLongClick = onTrashLongClick,
                        onSelectFolder = onSelectFolder,
                        onToggleExpand = onToggleExpand,
                        onFolderLongClick = onFolderLongClick
                    )
                }
                SidebarFilterMode.TAGS -> {
                    TagFilterList(
                        tags = tags,
                        selectedTag = selectedTag,
                        onSelectTag = onSelectTag
                    )
                }
            }
        }

        // Bottom-left anchor for Settings gear + Vellum V-folio logo (both landscape sidebar & portrait drawer)
        if (showBottomBrandFooter) {
            HorizontalDivider(
                thickness = 1.dp,
                color = if (palette.isDark) Color.White.copy(alpha = 0.06f) else palette.cardBorder.copy(alpha = 0.8f),
                modifier = Modifier.padding(horizontal = 14.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 16.dp, top = 6.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("bottom_left_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.cd_open_settings),
                        tint = palette.secondaryInk,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                VellumFolioLogo(
                    size = 24.dp,
                    contentDescription = stringResource(R.string.cd_brand_logo)
                )
                Spacer(modifier = Modifier.width(9.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = EditorialSerifFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = palette.secondaryInk,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = allDocumentsCount.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily),
                    color = palette.mutedInk
                )
            }
        }
    }
}

@Composable
private fun SegmentedFoldersTagsControl(
    selectedMode: SidebarFilterMode,
    onModeSelected: (SidebarFilterMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VellumTheme.palette
    val wellBg = if (palette.isDark) Color(0xFF090B0E) else Color(0xFFE6ECF3)
    BoxWithConstraints(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(wellBg)
            .border(
                width = 1.dp,
                color = if (palette.isDark) Color.White.copy(alpha = 0.06f) else palette.cardBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .padding(3.dp)
    ) {
        val segmentWidth = maxWidth / 2
        val indicatorOffset by animateDpAsState(
            targetValue = if (selectedMode == SidebarFilterMode.FOLDERS) 0.dp else segmentWidth,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            label = "segmented_thumb_offset"
        )

        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .shadow(
                    elevation = if (palette.isDark) 6.dp else 5.dp,
                    shape = RoundedCornerShape(10.dp),
                    ambientColor = palette.shadowColor,
                    spotColor = palette.shadowColor
                )
                .clip(RoundedCornerShape(10.dp))
                .background(palette.cardSurface)
                .border(
                    width = 1.dp,
                    color = if (palette.isDark) Color.White.copy(alpha = 0.09f) else palette.cardBorder,
                    shape = RoundedCornerShape(10.dp)
                )
        )

        Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onModeSelected(SidebarFilterMode.FOLDERS) }
                    .testTag("filter_tab_folders"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.tab_folders),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selectedMode == SidebarFilterMode.FOLDERS) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = if (selectedMode == SidebarFilterMode.FOLDERS) palette.primaryInk else palette.secondaryInk
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onModeSelected(SidebarFilterMode.TAGS) }
                    .testTag("filter_tab_tags"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.tab_tags),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selectedMode == SidebarFilterMode.TAGS) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = if (selectedMode == SidebarFilterMode.TAGS) palette.primaryInk else palette.secondaryInk
                )
            }
        }
    }
}

@Composable
private fun FolderTreeList(
    folderTree: List<FolderUiModel>,
    unfiledCount: Int,
    trashedCount: Int,
    currentFolderId: String?,
    isUnfiledSelected: Boolean,
    isTrashSelected: Boolean,
    expandedFolderIds: Set<String>,
    highlightedDropKey: String?,
    onRowBoundsChanged: (key: String, bounds: Rect) -> Unit,
    onSelectUnfiled: () -> Unit,
    onSelectTrash: () -> Unit,
    onTrashLongClick: () -> Unit,
    onSelectFolder: (String?) -> Unit,
    onToggleExpand: (String) -> Unit,
    onFolderLongClick: (FolderUiModel, Rect?) -> Unit
) {
    val palette = VellumTheme.palette
    val isUnfiledBucketSelected = currentFolderId == null && isUnfiledSelected && !isTrashSelected
    val isTrashBucketSelected = currentFolderId == null && isTrashSelected

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 2.dp)
    ) {
        // Bucket 1: Unfiled (reference-matched top row)
        SidebarBucketRow(
            icon = Icons.Outlined.Inbox,
            label = stringResource(R.string.label_unfiled),
            count = unfiledCount,
            selected = isUnfiledBucketSelected,
            isDropHighlighted = highlightedDropKey == "unfiled",
            dropAccentColor = palette.sageActive,
            onClick = onSelectUnfiled,
            onLongClick = null,
            testTag = "tree_bucket_unfiled",
            modifier = Modifier.onGloballyPositioned { coords ->
                onRowBoundsChanged("unfiled", coords.boundsInRoot())
            }
        )

        Spacer(modifier = Modifier.height(2.dp))

        // Bucket 2: Trash (real soft-delete bucket with restore & empty)
        SidebarBucketRow(
            icon = if (isTrashBucketSelected) Icons.Rounded.Delete else Icons.Outlined.DeleteOutline,
            label = stringResource(R.string.label_trash),
            count = trashedCount,
            selected = isTrashBucketSelected,
            isDropHighlighted = highlightedDropKey == "trash",
            dropAccentColor = palette.errorRed,
            onClick = onSelectTrash,
            onLongClick = onTrashLongClick,
            testTag = "tree_bucket_trash",
            modifier = Modifier.onGloballyPositioned { coords ->
                onRowBoundsChanged("trash", coords.boundsInRoot())
            }
        )

        HorizontalDivider(
            thickness = 1.dp,
            color = if (palette.isDark) Color.White.copy(alpha = 0.08f) else palette.cardBorder,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
        )

        // Collapsible Folder Tree
        folderTree.forEach { folder ->
            FolderTreeBranch(
                folder = folder,
                depth = 0,
                currentFolderId = if (isTrashSelected) null else currentFolderId,
                expandedFolderIds = expandedFolderIds,
                highlightedDropKey = highlightedDropKey,
                onRowBoundsChanged = onRowBoundsChanged,
                onSelectFolder = { id -> onSelectFolder(id) },
                onToggleExpand = onToggleExpand,
                onFolderLongClick = onFolderLongClick
            )
            Spacer(modifier = Modifier.height(2.dp))
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SidebarBucketRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    count: Int,
    selected: Boolean,
    isDropHighlighted: Boolean,
    dropAccentColor: Color,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val palette = VellumTheme.palette
    val rowBg = when {
        isDropHighlighted -> dropAccentColor.copy(alpha = if (palette.isDark) 0.22f else 0.14f)
        selected -> palette.selectedRowSurface
        else -> Color.Transparent
    }
    val rowShape = RoundedCornerShape(12.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(rowShape)
            .background(rowBg)
            .then(
                when {
                    isDropHighlighted -> Modifier.border(1.5.dp, dropAccentColor, rowShape)
                    selected -> Modifier.border(
                        1.dp,
                        if (palette.isDark) Color.White.copy(alpha = 0.08f) else palette.cardBorder,
                        rowShape
                    )
                    else -> Modifier
                }
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = when {
                isDropHighlighted -> dropAccentColor
                selected -> if (testTag == "tree_bucket_trash") palette.errorRed else palette.sageActive
                else -> palette.secondaryInk
            },
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = if (selected || isDropHighlighted) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected || isDropHighlighted) palette.primaryInk else palette.secondaryInk,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        // Reference-matched circular count pill on Unfiled / Trash rows
        Surface(
            shape = CircleShape,
            color = when {
                isDropHighlighted -> dropAccentColor.copy(alpha = 0.25f)
                selected -> palette.cardSurface
                palette.isDark -> Color(0xFF1D212A)
                else -> palette.recessedWell
            }
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = VellumMonoFamily,
                    fontWeight = FontWeight.Medium
                ),
                color = if (selected) palette.primaryInk else palette.secondaryInk,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderTreeBranch(
    folder: FolderUiModel,
    depth: Int,
    currentFolderId: String?,
    expandedFolderIds: Set<String>,
    highlightedDropKey: String?,
    onRowBoundsChanged: (key: String, bounds: Rect) -> Unit,
    onSelectFolder: (String) -> Unit,
    onToggleExpand: (String) -> Unit,
    onFolderLongClick: (FolderUiModel, Rect?) -> Unit
) {
    val palette = VellumTheme.palette
    val hasChildren = folder.children.isNotEmpty()
    val isExpanded = folder.id in expandedFolderIds
    val isSelected = folder.id == currentFolderId
    val isDropHighlighted = highlightedDropKey == folder.id
    val folderAccent = runCatching { Color(folder.accentColorHex.toColorInt()) }.getOrElse { palette.sageActive }

    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 90f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "chevron_rotation_${folder.id}"
    )

    val connectorColor = if (palette.isDark) Color(0xFF282D37) else palette.treeConnector
    val rowShape = RoundedCornerShape(14.dp)
    val rowBg = when {
        isDropHighlighted -> folderAccent.copy(alpha = if (palette.isDark) 0.24f else 0.16f)
        isSelected || (depth == 0 && isExpanded && hasChildren) -> {
            if (palette.isDark) Color(0xFF1A1E26) else palette.selectedRowSurface
        }
        else -> Color.Transparent
    }

    // Indentation tailored to match reference screenshot:
    // depth 0 = root folder row (chevron + filled/outlined folder icon)
    // depth 1 = indented direct subfolder with straight vertical rail + colored dot indicator
    // depth >= 2 = curved L-shaped nested connector + smaller colored dot indicator
    val startIndent = when {
        depth == 0 -> 0.dp
        depth == 1 -> 26.dp
        else -> (26 + (depth - 1) * 18).dp
    }

    var rowBounds by remember(folder.id) { mutableStateOf<Rect?>(null) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .onGloballyPositioned { coords ->
                val bounds = coords.boundsInRoot()
                rowBounds = bounds
                onRowBoundsChanged(folder.id, bounds)
            }
            .drawBehind {
                if (depth > 0) {
                    val strokePx = 1.2.dp.toPx()
                    val firstRailX = 16.dp.toPx()
                    // Straight vertical rail for direct subfolders (depth == 1)
                    drawLine(
                        color = connectorColor,
                        start = Offset(firstRailX, 0f),
                        end = Offset(firstRailX, size.height),
                        strokeWidth = strokePx
                    )
                    if (depth >= 2) {
                        for (level in 1 until depth - 1) {
                            val railX = (16 + level * 18).dp.toPx()
                            drawLine(
                                color = connectorColor,
                                start = Offset(railX, 0f),
                                end = Offset(railX, size.height),
                                strokeWidth = strokePx
                            )
                        }
                        val parentX = (16 + (depth - 1) * 18).dp.toPx()
                        val targetX = parentX + 9.dp.toPx()
                        val midY = size.height / 2f
                        val curvePath = Path().apply {
                            moveTo(parentX, 0f)
                            lineTo(parentX, midY - 6.dp.toPx())
                            quadraticTo(parentX, midY, parentX + 6.dp.toPx(), midY)
                            lineTo(targetX, midY)
                        }
                        drawPath(
                            path = curvePath,
                            color = connectorColor,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                        drawLine(
                            color = connectorColor,
                            start = Offset(parentX, 0f),
                            end = Offset(parentX, size.height),
                            strokeWidth = strokePx
                        )
                    }
                }
            }
            .padding(start = startIndent)
            .clip(rowShape)
            .background(rowBg)
            .then(
                when {
                    isDropHighlighted -> Modifier.border(1.5.dp, folderAccent, rowShape)
                    isSelected -> Modifier.border(
                        1.dp,
                        if (palette.isDark) Color.White.copy(alpha = 0.08f) else palette.cardBorder,
                        rowShape
                    )
                    else -> Modifier
                }
            )
            .combinedClickable(
                onClick = { onSelectFolder(folder.id) },
                onLongClick = { onFolderLongClick(folder, rowBounds) }
            )
            .padding(start = 6.dp, end = 12.dp)
            .testTag("tree_folder_${folder.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (depth == 0) {
            if (hasChildren) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onToggleExpand(folder.id) }
                        .testTag("tree_chevron_${folder.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = stringResource(R.string.cd_expand_folder),
                        tint = if (isSelected || isExpanded) palette.primaryInk else palette.secondaryInk,
                        modifier = Modifier
                            .size(16.dp)
                            .graphicsLayer { rotationZ = chevronRotation }
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(22.dp))
            }

            Spacer(modifier = Modifier.width(4.dp))

            Icon(
                imageVector = if (isSelected || (isExpanded && hasChildren)) {
                    Icons.Rounded.Folder
                } else {
                    Icons.Outlined.Folder
                },
                contentDescription = null,
                tint = if (isSelected || (isExpanded && hasChildren)) folderAccent else palette.secondaryInk,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
        } else {
            // Subfolder row: optional chevron if it has nested children + colored dot matching reference
            if (hasChildren) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(18.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .clickable { onToggleExpand(folder.id) }
                        .testTag("tree_chevron_${folder.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = stringResource(R.string.cd_expand_folder),
                        tint = palette.secondaryInk,
                        modifier = Modifier
                            .size(14.dp)
                            .graphicsLayer { rotationZ = chevronRotation }
                    )
                }
                Spacer(modifier = Modifier.width(2.dp))
            } else {
                Spacer(modifier = Modifier.width(6.dp))
            }

            val dotSize = if (depth == 1) 8.5.dp else 7.dp
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(folderAccent)
            )
            Spacer(modifier = Modifier.width(10.dp))
        }

        Text(
            text = folder.name,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = if (isSelected || (depth == 0 && isExpanded && hasChildren)) {
                    FontWeight.SemiBold
                } else {
                    FontWeight.Medium
                }
            ),
            color = if (isSelected || (depth == 0 && isExpanded && hasChildren) || isDropHighlighted) {
                palette.primaryInk
            } else {
                palette.secondaryInk
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        Spacer(modifier = Modifier.width(6.dp))

        Text(
            text = folder.fileCount.toString(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = VellumMonoFamily,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (isSelected) palette.primaryInk else palette.mutedInk
        )
    }

    AnimatedVisibility(
        visible = isExpanded && hasChildren,
        enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
        exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            folder.children.forEach { child ->
                FolderTreeBranch(
                    folder = child,
                    depth = depth + 1,
                    currentFolderId = currentFolderId,
                    expandedFolderIds = expandedFolderIds,
                    highlightedDropKey = highlightedDropKey,
                    onRowBoundsChanged = onRowBoundsChanged,
                    onSelectFolder = onSelectFolder,
                    onToggleExpand = onToggleExpand,
                    onFolderLongClick = onFolderLongClick
                )
            }
        }
    }
}

@Composable
private fun TagFilterList(
    tags: List<TagUiModel>,
    selectedTag: String?,
    onSelectTag: (String) -> Unit
) {
    val palette = VellumTheme.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (tags.isEmpty()) {
            Text(
                text = "No tags indexed yet.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedInk,
                modifier = Modifier.padding(12.dp)
            )
        } else {
            tags.forEach { tag ->
                val isSelected = selectedTag == tag.name
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) palette.sageChipBg else Color.Transparent)
                        .clickable { onSelectTag(tag.name) }
                        .padding(horizontal = 12.dp)
                        .testTag("tag_row_${tag.name}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tag,
                        contentDescription = null,
                        tint = if (isSelected) palette.sageActive else palette.secondaryInk,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "#${tag.name}",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = VellumMonoFamily,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (isSelected) palette.primaryInk else palette.secondaryInk,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = CircleShape,
                        color = if (isSelected) palette.cardSurface else palette.recessedWell,
                        modifier = Modifier.border(1.dp, palette.cardBorder, CircleShape)
                    ) {
                        Text(
                            text = tag.count.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.secondaryInk,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}
