package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.ViewSidebar
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.FolderNode
import com.example.model.SidebarFilterMode
import com.example.model.WorkspaceTag
import com.example.ui.theme.VellumMonoFamily
import com.example.ui.theme.VellumTheme

@Composable
fun KnowledgeBaseSidebar(
    folders: List<FolderNode>,
    tags: List<WorkspaceTag>,
    activeFolderId: String,
    expandedFolderIds: Set<String>,
    filterMode: SidebarFilterMode,
    searchQuery: String,
    selectedTag: String?,
    onSearchQueryChange: (String) -> Unit,
    onFilterModeChange: (SidebarFilterMode) -> Unit,
    onSelectFolder: (String) -> Unit,
    onToggleExpand: (String) -> Unit,
    onSelectTag: (String) -> Unit,
    onAddClick: () -> Unit,
    onToggleSidebar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VellumTheme.palette

    Column(
        modifier = modifier
            .background(palette.sidebarSurface)
            .fillMaxHeight()
    ) {
        // Header row: "Knowledge Base" + "+" + sidebar toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .padding(start = 18.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.label_knowledge_base),
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 15.5.sp),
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
            IconButton(
                onClick = onToggleSidebar,
                modifier = Modifier.testTag("sidebar_toggle_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.ViewSidebar,
                    contentDescription = stringResource(R.string.cd_toggle_sidebar),
                    tint = palette.secondaryInk,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        HorizontalDivider(thickness = 1.dp, color = palette.hairlineRule)

        // Search Bar row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .background(palette.workspaceSurface.copy(alpha = 0.65f))
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = stringResource(R.string.cd_search_icon),
                tint = palette.tertiaryInk,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = stringResource(R.string.hint_search),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.tertiaryInk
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

        HorizontalDivider(thickness = 1.dp, color = palette.hairlineRule)

        Spacer(modifier = Modifier.height(12.dp))

        // Segmented Pill: Folders | Tags
        SegmentedFoldersTagsControl(
            selectedMode = filterMode,
            onModeSelected = onFilterModeChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Scrollable Tree or Tags list
        AnimatedContent(
            targetState = filterMode,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "sidebar_mode_switch",
            modifier = Modifier.weight(1f)
        ) { mode ->
            when (mode) {
                SidebarFilterMode.FOLDERS -> {
                    FolderTreeList(
                        folders = folders,
                        activeFolderId = activeFolderId,
                        expandedFolderIds = expandedFolderIds,
                        onSelectFolder = onSelectFolder,
                        onToggleExpand = onToggleExpand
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
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(palette.recessedWell)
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

        // Elevated white thumb with soft depth shadow
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .shadow(
                    elevation = 3.dp,
                    shape = RoundedCornerShape(8.dp),
                    ambientColor = palette.shadowTint.copy(alpha = 0.14f),
                    spotColor = palette.shadowTint.copy(alpha = 0.18f)
                )
                .clip(RoundedCornerShape(8.dp))
                .background(palette.workspaceSurface)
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
    folders: List<FolderNode>,
    activeFolderId: String,
    expandedFolderIds: Set<String>,
    onSelectFolder: (String) -> Unit,
    onToggleExpand: (String) -> Unit
) {
    val rootFolders = folders.filter { it.parentId == null }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 2.dp)
    ) {
        rootFolders.forEach { folder ->
            FolderTreeBranch(
                folder = folder,
                allFolders = folders,
                depth = 0,
                activeFolderId = activeFolderId,
                expandedFolderIds = expandedFolderIds,
                onSelectFolder = onSelectFolder,
                onToggleExpand = onToggleExpand
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun FolderTreeBranch(
    folder: FolderNode,
    allFolders: List<FolderNode>,
    depth: Int,
    activeFolderId: String,
    expandedFolderIds: Set<String>,
    onSelectFolder: (String) -> Unit,
    onToggleExpand: (String) -> Unit
) {
    val palette = VellumTheme.palette
    val children = allFolders.filter { it.parentId == folder.id }
    val isExpanded = folder.id in expandedFolderIds
    val isSelected = folder.id == activeFolderId

    val connectorColor = palette.treeConnector
    val indentDp = (depth * 24).dp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .drawBehind {
                if (depth > 0) {
                    val strokePx = 1.2.dp.toPx()
                    // Draw vertical trunk for each ancestor level
                    for (level in 0 until depth - 1) {
                        val x = (level * 24 + 14).dp.toPx()
                        drawLine(
                            color = connectorColor,
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = strokePx
                        )
                    }
                    // Draw curved architectural elbow connector into this row
                    val parentX = ((depth - 1) * 24 + 14).dp.toPx()
                    val targetX = parentX + 12.dp.toPx()
                    val midY = size.height / 2f
                    val path = Path().apply {
                        moveTo(parentX, 0f)
                        lineTo(parentX, midY - 6.dp.toPx())
                        quadraticTo(parentX, midY, parentX + 6.dp.toPx(), midY)
                        lineTo(targetX, midY)
                    }
                    drawPath(
                        path = path,
                        color = connectorColor,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    // Continue vertical line below for sibling clarity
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
            .background(if (isSelected) palette.selectedRowSurface else palette.sidebarSurface.copy(alpha = 0f))
            .clickable {
                onSelectFolder(folder.id)
                if (children.isNotEmpty() && !isExpanded) {
                    onToggleExpand(folder.id)
                }
            }
            .padding(horizontal = 10.dp)
            .testTag("tree_folder_${folder.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (isSelected) Icons.Rounded.Folder else Icons.Outlined.Folder,
            contentDescription = null,
            tint = if (isSelected) palette.primaryInk else palette.secondaryInk,
            modifier = Modifier
                .size(18.dp)
                .clickable(enabled = children.isNotEmpty()) {
                    onToggleExpand(folder.id)
                }
        )
        Spacer(modifier = Modifier.width(10.dp))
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
        if (folder.treeBadgeCount != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = CircleShape,
                color = if (isSelected) palette.workspaceSurface else palette.recessedWell,
                shadowElevation = if (isSelected) 1.dp else 0.dp
            ) {
                Text(
                    text = folder.treeBadgeCount.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = VellumMonoFamily,
                        fontWeight = FontWeight.Medium
                    ),
                    color = if (isSelected) palette.primaryInk else palette.secondaryInk,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
    }

    AnimatedVisibility(
        visible = isExpanded && children.isNotEmpty(),
        enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
        exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            children.forEach { child ->
                FolderTreeBranch(
                    folder = child,
                    allFolders = allFolders,
                    depth = depth + 1,
                    activeFolderId = activeFolderId,
                    expandedFolderIds = expandedFolderIds,
                    onSelectFolder = onSelectFolder,
                    onToggleExpand = onToggleExpand
                )
            }
        }
    }
}

@Composable
private fun TagFilterList(
    tags: List<WorkspaceTag>,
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
        tags.forEach { tag ->
            val isSelected = selectedTag == tag.name
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) palette.sageSoft else palette.sidebarSurface)
                    .clickable { onSelectTag(tag.name) }
                    .padding(horizontal = 12.dp)
                    .testTag("tag_row_${tag.name}"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tag,
                    contentDescription = null,
                    tint = if (isSelected) palette.sageAccent else palette.secondaryInk,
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
                    color = if (isSelected) palette.workspaceSurface else palette.recessedWell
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
