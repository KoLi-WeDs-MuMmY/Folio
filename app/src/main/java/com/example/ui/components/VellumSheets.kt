package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.FileKind
import com.example.model.NoteFileItem
import com.example.ui.theme.DarkCanvasBg
import com.example.ui.theme.DarkCardSurface
import com.example.ui.theme.DarkSagePrimary
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.LightSagePrimary
import com.example.ui.theme.LightWorkspaceSurface
import com.example.ui.theme.VellumMonoFamily
import com.example.ui.theme.VellumTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NotePreviewBottomSheet(
    file: NoteFileItem,
    onDismiss: () -> Unit
) {
    val palette = VellumTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val kindIcon = when (file.kind) {
        FileKind.PDF -> Icons.Outlined.PictureAsPdf
        FileKind.DOCX -> Icons.Outlined.Description
        FileKind.NOTE -> Icons.Outlined.EditNote
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.cardSurface,
        contentColor = palette.primaryInk,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.sageChipBg,
                    modifier = Modifier.border(1.dp, palette.sageBorder, RoundedCornerShape(8.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = kindIcon,
                            contentDescription = null,
                            tint = palette.sageActive,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${file.kind.name} · ${file.pageCount} pages",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = VellumMonoFamily),
                            color = palette.sageActive
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "Modified ${file.modifiedRelative}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily),
                    color = palette.secondaryInk
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_preview_sheet")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet),
                        tint = palette.secondaryInk
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            StaggeredWordRevealText(
                text = file.previewHeading,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontFamily = EditorialSerifFamily,
                    fontSize = 26.sp,
                    lineHeight = 32.sp
                ),
                color = palette.primaryInk
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = file.name,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = VellumMonoFamily),
                color = palette.mutedInk
            )

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (!palette.isDark) {
                            Modifier.shadow(
                                elevation = palette.cardShadowElevation,
                                shape = RoundedCornerShape(14.dp),
                                ambientColor = palette.shadowTint.copy(alpha = 0.08f)
                            )
                        } else {
                            Modifier
                        }
                    )
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp)),
                shape = RoundedCornerShape(14.dp),
                color = palette.railSidebarSurface
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = file.previewSummary,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.primaryInk
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = palette.cardBorder)
                    Spacer(modifier = Modifier.height(14.dp))

                    file.previewSections.forEachIndexed { idx, section ->
                        AnimatedVisibility(
                            visible = true,
                            enter = fadeIn() + slideInVertically { (idx + 1) * 12 }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 6.dp)
                                        .size(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(palette.sageActive)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = section,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.secondaryInk
                                )
                            }
                        }
                    }
                }
            }

            if (file.tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    file.tags.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = palette.recessedWell,
                            modifier = Modifier.border(1.dp, palette.cardBorder, RoundedCornerShape(20.dp))
                        ) {
                            Text(
                                text = "#$tag",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = VellumMonoFamily),
                                color = palette.secondaryInk,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateItemBottomSheet(
    activeFolderName: String,
    onCreateFolder: (String) -> Unit,
    onCreateNote: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = VellumTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isCreatingNote by remember { mutableStateOf(true) }
    var titleInput by remember { mutableStateOf("") }
    var summaryInput by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.cardSurface,
        contentColor = palette.primaryInk,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Add to $activeFolderName",
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = EditorialSerifFamily),
                        color = palette.primaryInk
                    )
                    Text(
                        text = "Create a new note or nested folder",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryInk
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet),
                        tint = palette.secondaryInk
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModeChip(
                    selected = isCreatingNote,
                    icon = Icons.Outlined.EditNote,
                    label = "New Note",
                    onClick = { isCreatingNote = true },
                    modifier = Modifier.weight(1f).testTag("create_mode_note")
                )
                ModeChip(
                    selected = !isCreatingNote,
                    icon = Icons.Outlined.CreateNewFolder,
                    label = "New Folder",
                    onClick = { isCreatingNote = false },
                    modifier = Modifier.weight(1f).testTag("create_mode_folder")
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = titleInput,
                onValueChange = { titleInput = it },
                singleLine = true,
                label = { Text(if (isCreatingNote) "Note title" else "Folder name") },
                placeholder = { Text(if (isCreatingNote) "Architecture-Sketch" else "Design Reviews") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.sageAccent,
                    unfocusedBorderColor = palette.cardBorder,
                    focusedLabelColor = palette.sageActive,
                    unfocusedLabelColor = palette.secondaryInk,
                    focusedTextColor = palette.primaryInk,
                    unfocusedTextColor = palette.primaryInk
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_title_input")
            )

            if (isCreatingNote) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = summaryInput,
                    onValueChange = { summaryInput = it },
                    minLines = 2,
                    maxLines = 3,
                    label = { Text("Opening summary (optional)") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.sageAccent,
                        unfocusedBorderColor = palette.cardBorder,
                        focusedLabelColor = palette.sageActive,
                        unfocusedLabelColor = palette.secondaryInk,
                        focusedTextColor = palette.primaryInk,
                        unfocusedTextColor = palette.primaryInk
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    if (isCreatingNote) {
                        onCreateNote(titleInput, summaryInput)
                    } else {
                        onCreateFolder(titleInput)
                    }
                },
                enabled = titleInput.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.sageAccent,
                    contentColor = Color(0xFFF2F0EB)
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("create_confirm_button")
            ) {
                Text(
                    text = if (isCreatingNote) "Create Note" else "Create Folder",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
    isDarkTheme: Boolean,
    onSelectDarkTheme: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = VellumTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.cardSurface,
        contentColor = palette.primaryInk,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.label_settings),
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = EditorialSerifFamily),
                    color = palette.primaryInk,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_settings_sheet")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet),
                        tint = palette.secondaryInk
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(thickness = 1.dp, color = palette.cardBorder)
            Spacer(modifier = Modifier.height(18.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Palette,
                    contentDescription = null,
                    tint = palette.sageActive,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.label_themes),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.primaryInk
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Choose your studio workspace appearance.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.secondaryInk
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ThemeOptionCard(
                    title = "Dark Slate",
                    subtitle = "Default · #0E0F11",
                    icon = Icons.Outlined.DarkMode,
                    swatchBg = DarkCanvasBg,
                    swatchCard = DarkCardSurface,
                    swatchAccent = DarkSagePrimary,
                    selected = isDarkTheme,
                    onClick = { onSelectDarkTheme(true) },
                    modifier = Modifier.weight(1f).testTag("theme_option_dark")
                )
                ThemeOptionCard(
                    title = "Warm Alabaster",
                    subtitle = "Paper · #FCFBF8",
                    icon = Icons.Outlined.LightMode,
                    swatchBg = LightWorkspaceSurface,
                    swatchCard = Color(0xFFF6F4EE),
                    swatchAccent = LightSagePrimary,
                    selected = !isDarkTheme,
                    onClick = { onSelectDarkTheme(false) },
                    modifier = Modifier.weight(1f).testTag("theme_option_light")
                )
            }
        }
    }
}

@Composable
private fun ThemeOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    swatchBg: Color,
    swatchCard: Color,
    swatchAccent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VellumTheme.palette
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) palette.selectedRowSurface else palette.railSidebarSurface)
            .border(
                width = 1.dp,
                color = if (selected) palette.sageAccent else palette.cardBorder,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Color swatch preview
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(swatchBg)
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(6.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(swatchCard)
                )
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(swatchAccent)
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            if (selected) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = palette.sageActive,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.mutedInk,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = palette.primaryInk
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily),
            color = palette.secondaryInk
        )
    }
}

@Composable
private fun ModeChip(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VellumTheme.palette
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) palette.sageChipBg else palette.recessedWell)
            .border(
                width = 1.dp,
                color = if (selected) palette.sageBorder else palette.cardBorder,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) palette.sageActive else palette.secondaryInk,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) palette.primaryInk else palette.secondaryInk
        )
    }
}
