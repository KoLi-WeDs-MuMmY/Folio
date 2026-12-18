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
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
    tags: List<TagUiModel>,
    currentFolderId: String?,
    isUnfiledSelected: Boolean,
    expandedFolderIds: Set<String>,
    filterMode: SidebarFilterMode,
    searchQuery: String,
    selectedTag: String?,
    onSearchQueryChange: (String) -> Unit,
    onFilterModeChange: (SidebarFilterMode) -> Unit,
    onSelectAllLibrary: () -> Unit,
    onSelectUnfiled: () -> Unit,
    onSelectFolder: (String?) -> Unit,
    onToggleExpand: (String) -> Unit,
    onSelectTag: (String) -> Unit,
    onAddClick: () -> Unit,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier,
    onFolderLongClick: (FolderUiModel) -> Unit = {},
    showBottomBrandFooter: Boolean = false
) {
    val palette = VellumTheme.palette
    val unfiledCount = (allDocumentsCount - folderTree.sumOf { it.fileCount }).coerceAtLeast(0)

    Column(
        modifier = modifier
            .fillMaxHeight()
            .padding(vertical = 4.dp)
    ) {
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
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.primaryInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onAddClick,
                modifier = Modifier.testTag("sidebar_add_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.cd_add_item),
                    tint = palette.secondaryInk,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .height(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.recessedWell.copy(alpha = if (palette.isDark) 0.85f else 0.92f))
                .border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp))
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
                        color = palette.mutedInk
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

        Spacer(modifier = Modifier.height(12.dp))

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
                        allDocumentsCount = allDocumentsCount,
                        unfiledCount = unfiledCount,
                        currentFolderId = currentFolderId,
                        isUnfiledSelected = isUnfiledSelected,
                        expandedFolderIds = expandedFolderIds,
                        onSelectAllLibrary = onSelectAllLibrary,
                        onSelectUnfiled = onSelectUnfiled,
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

        // Bottom-left anchor for Settings gear + Vellum V-folio logo (Portrait drawer)
        if (showBottomBrandFooter) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 16.dp, top = 6.dp, bottom = 10.dp),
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
                    color = palette.secondaryInk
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
    BoxWithConstraints(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.recessedWell)
            .border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp))
            .padding(4.dp)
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
                    elevation = 4.dp,
                    shape = RoundedCornerShape(8.dp),
                    ambientColor = palette.shadowColor,
                    spotColor = palette.shadowColor
                )
                .clip(RoundedCornerShape(8.dp))
                .background(palette.cardSurface)
                .border(1.dp, palette.cardBorder, RoundedCornerShape(8.dp))
        )

        Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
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
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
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
    allDocumentsCount: Int,
    unfiledCount: Int,
    currentFolderId: String?,
    isUnfiledSelected: Boolean,
    expandedFolderIds: Set<String>,
    onSelectAllLibrary: () -> Unit,
    onSelectUnfiled: () -> Unit,
    onSelectFolder: (String?) -> Unit,
    onToggleExpand: (String) -> Unit,
    onFolderLongClick: (FolderUiModel) -> Unit
) {
    val palette = VellumTheme.palette
    val isAllLibrarySelected = currentFolderId == null && !isUnfiledSelected
    val isUnfiledBucketSelected = currentFolderId == null && isUnfiledSelected

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 2.dp)
    ) {
        // Bucket 1: All Library
        SidebarBucketRow(
            icon = Icons.Outlined.FolderSpecial,
            label = "All Library",
            count = allDocumentsCount,
            selected = isAllLibrarySelected,
            onClick = onSelectAllLibrary,
            testTag = "tree_folder_root"
        )

        Spacer(modifier = Modifier.height(2.dp))

        // Bucket 2: Unfiled (synced to real DB root-note count)
        SidebarBucketRow(
            icon = Icons.Outlined.Inbox,
            label = stringResource(R.string.label_unfiled),
            count = unfiledCount,
            selected = isUnfiledBucketSelected,
            onClick = onSelectUnfiled,
            testTag = "tree_bucket_unfiled"
        )

        Spacer(modifier = Modifier.height(6.dp))

        folderTree.forEach { folder ->
            FolderTreeBranch(
                folder = folder,
                depth = 0,
                currentFolderId = currentFolderId,
                expandedFolderIds = expandedFolderIds,
                onSelectFolder = { id -> onSelectFolder(id) },
                onToggleExpand = onToggleExpand,
                onFolderLongClick = onFolderLongClick
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun SidebarBucketRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = VellumTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) palette.selectedRowSurface else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) palette.sageActive else palette.secondaryInk,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(9.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) palette.primaryInk else palette.secondaryInk,
            modifier = Modifier.weight(1f)
        )
        Surface(
            shape = CircleShape,
            color = if (selected) palette.sageChipBg else palette.cardSurface,
            modifier = if (!selected) Modifier.border(1.dp, palette.cardBorder, CircleShape) else Modifier
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily),
                color = if (selected) palette.sageActive else palette.secondaryInk,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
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
    onSelectFolder: (String) -> Unit,
    onToggleExpand: (String) -> Unit,
    onFolderLongClick: (FolderUiModel) -> Unit
) {
    val palette = VellumTheme.palette
    val hasChildren = folder.children.isNotEmpty()
    val isExpanded = folder.id in expandedFolderIds
    val isSelected = folder.id == currentFolderId
    val folderAccent = runCatching { Color(folder.accentColorHex.toColorInt()) }.getOrElse { palette.sageActive }

    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 90f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "chevron_rotation_${folder.id}"
    )

    val connectorColor = palette.treeConnector
    val indentDp = (depth * 20).dp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .drawBehind {
                if (depth > 0) {
                    val strokePx = 1.dp.toPx()
                    for (level in 0 until depth - 1) {
                        val x = (level * 20 + 16).dp.toPx()
                        drawLine(
                            color = connectorColor,
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = strokePx
                        )
                    }
                    val parentX = ((depth - 1) * 20 + 16).dp.toPx()
                    val targetX = parentX + 10.dp.toPx()
                    val midY = size.height / 2f
                    val path = Path().apply {
                        moveTo(parentX, 0f)
                        lineTo(parentX, midY - 5.dp.toPx())
                        quadraticTo(parentX, midY, parentX + 5.dp.toPx(), midY)
                        lineTo(targetX, midY)
                    }
                    drawPath(
                        path = path,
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
            .padding(start = indentDp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) palette.selectedRowSurface else Color.Transparent)
            .combinedClickable(
                onClick = { onSelectFolder(folder.id) },
                onLongClick = { onFolderLongClick(folder) }
            )
            .padding(start = 6.dp, end = 8.dp)
            .testTag("tree_folder_${folder.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (hasChildren) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(24.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onToggleExpand(folder.id) }
                    .testTag("tree_chevron_${folder.id}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = stringResource(R.string.cd_expand_folder),
                    tint = if (isSelected) palette.primaryInk else palette.secondaryInk,
                    modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer { rotationZ = chevronRotation }
                )
            }
        } else {
            Spacer(modifier = Modifier.width(24.dp))
        }

        Spacer(modifier = Modifier.width(4.dp))

        Icon(
            imageVector = if (isSelected) Icons.Rounded.Folder else Icons.Outlined.Folder,
            contentDescription = null,
            tint = if (isSelected) folderAccent else palette.secondaryInk,
            modifier = Modifier.size(18.dp)
        )

        Spacer(modifier = Modifier.width(9.dp))

        Text(
            text = folder.name,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (isSelected) palette.primaryInk else palette.secondaryInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        Spacer(modifier = Modifier.width(6.dp))

        Surface(
            shape = CircleShape,
            color = if (isSelected) palette.sageChipBg else palette.cardSurface,
            modifier = if (!isSelected) {
                Modifier.border(1.dp, palette.cardBorder, CircleShape)
            } else {
                Modifier
            }
        ) {
            Text(
                text = folder.fileCount.toString(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = VellumMonoFamily,
                    fontWeight = FontWeight.Medium
                ),
                color = if (isSelected) palette.sageActive else palette.secondaryInk,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
            )
        }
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
                        .clip(RoundedCornerShape(10.dp))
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
