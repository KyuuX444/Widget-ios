package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.AlbumEntity
import com.example.data.PhotoEntity
import com.example.data.WidgetDisplayMode
import java.io.File

@Composable
fun AlbumGallerySection(
    albums: List<AlbumEntity>,
    selectedAlbum: AlbumEntity?,
    albumPhotoCounts: Map<Long, Int>,
    totalPhotoCount: Int,
    currentAlbumPhotos: List<PhotoEntity>,
    activePhotoId: Long,
    displayMode: WidgetDisplayMode,
    onSelectAlbum: (Long) -> Unit,
    onCreateAlbum: (String, String) -> Unit,
    onRenameAlbum: (AlbumEntity, String) -> Unit,
    onDeleteAlbum: (Long) -> Unit,
    onPickFromGallery: () -> Unit,
    onPickFromFilesSaf: () -> Unit,
    onSelectPhotoForWidget: (PhotoEntity) -> Unit,
    onMovePhotoOrder: (PhotoEntity, Int) -> Unit,
    onDeletePhoto: (PhotoEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateAlbumDialog by remember { mutableStateOf(false) }
    var albumToRename by remember { mutableStateOf<AlbumEntity?>(null) }
    var isEditingPhotos by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. iOS MY ALBUMS INSET GROUPED LIST
        IosGroupedSection(
            title = "My Albums ($totalPhotoCount Photos)",
            trailingHeaderContent = {
                Text(
                    text = "New Album",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { showCreateAlbumDialog = true }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .testTag("new_album_button")
                )
            }
        ) {
            albums.forEachIndexed { index, album ->
                val isSelected = album.id == selectedAlbum?.id
                val count = albumPhotoCounts[album.id] ?: 0

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clickable { onSelectAlbum(album.id) }
                        .padding(horizontal = 16.dp, vertical = 11.dp)
                        .testTag("album_pill_${album.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoLibrary,
                                contentDescription = album.name,
                                tint = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(13.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = album.name,
                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$count photo${if (count == 1) "" else "s"}",
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isSelected) {
                            IconButton(
                                onClick = { albumToRename = album },
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("rename_album_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DriveFileRenameOutline,
                                    contentDescription = "Rename Album",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (albums.size > 1) {
                                IconButton(
                                    onClick = { onDeleteAlbum(album.id) },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("delete_album_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete Album",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Selected Album",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                if (index < albums.lastIndex) {
                    IosHairlineDivider(startIndent = 61.dp)
                }
            }

            IosHairlineDivider(startIndent = 16.dp)

            // Inline iOS Blue "+ Create New Album..." action cell
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable { showCreateAlbumDialog = true }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "Create New Album",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Create New Album...",
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Normal
                )
            }
        }

        // 2. AUTHENTIC iOS PHOTOS CAMERA ROLL GRID (3 Columns + Edit Toggle)
        IosGroupedSection(
            title = "${selectedAlbum?.name ?: "Album"} · ${currentAlbumPhotos.size} Photos",
            footer = if (displayMode == WidgetDisplayMode.MANUAL) {
                "Tap any photo to feature it immediately on your Home Screen widget. Tap \"Edit\" to reorder or remove photos."
            } else {
                "Tap \"Edit\" to rearrange slideshow sequence or remove photos. All images stay 100% offline on your device."
            },
            trailingHeaderContent = {
                if (currentAlbumPhotos.isNotEmpty()) {
                    Text(
                        text = if (isEditingPhotos) "Done" else "Edit",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { isEditingPhotos = !isEditingPhotos }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .testTag("toggle_edit_photos_button")
                    )
                }
            }
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (currentAlbumPhotos.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onPickFromGallery)
                            .padding(vertical = 36.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoLibrary,
                            contentDescription = "Empty Album",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(38.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No Photos",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Add photos from your library to display in this widget album.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    // Clean 3-column iOS Camera Roll Grid
                    val rows = currentAlbumPhotos.chunked(3)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rows.forEach { rowPhotos ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowPhotos.forEach { photo ->
                                    val globalIndex = currentAlbumPhotos.indexOfFirst { it.id == photo.id }
                                    val isActive = photo.id == activePhotoId
                                    IosPhotoTile(
                                        photo = photo,
                                        index = globalIndex,
                                        totalCount = currentAlbumPhotos.size,
                                        isActiveOnWidget = isActive,
                                        isEditMode = isEditingPhotos,
                                        onSelect = { onSelectPhotoForWidget(photo) },
                                        onMoveLeft = { onMovePhotoOrder(photo, -1) },
                                        onMoveRight = { onMovePhotoOrder(photo, 1) },
                                        onDelete = { onDeletePhoto(photo) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(3 - rowPhotos.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                IosHairlineDivider(startIndent = 16.dp)

                // iOS Native Blue Action Cell: Add Photos from Library
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onPickFromGallery)
                        .padding(horizontal = 16.dp, vertical = 13.dp)
                        .testTag("add_photos_gallery_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AddPhotoAlternate,
                        contentDescription = "Add Photos",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Add Photos from Library...",
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }

                IosHairlineDivider(startIndent = 48.dp)

                // iOS Native Blue Action Cell: Import from Files (SAF)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onPickFromFilesSaf)
                        .padding(horizontal = 16.dp, vertical = 13.dp)
                        .testTag("add_photos_saf_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FolderOpen,
                        contentDescription = "Import from Files",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Import from Files...",
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        }
    }

    if (showCreateAlbumDialog) {
        CreateOrRenameAlbumDialog(
            title = "New Album",
            initialName = "",
            confirmLabel = "Save",
            onDismiss = { showCreateAlbumDialog = false },
            onConfirm = { name ->
                onCreateAlbum(name, "Custom Collection")
                showCreateAlbumDialog = false
            }
        )
    }

    albumToRename?.let { targetAlbum ->
        CreateOrRenameAlbumDialog(
            title = "Rename Album",
            initialName = targetAlbum.name,
            confirmLabel = "Save",
            onDismiss = { albumToRename = null },
            onConfirm = { newName ->
                onRenameAlbum(targetAlbum, newName)
                albumToRename = null
            }
        )
    }
}

@Composable
private fun IosPhotoTile(
    photo: PhotoEntity,
    index: Int,
    totalCount: Int,
    isActiveOnWidget: Boolean,
    isEditMode: Boolean,
    onSelect: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tileShape = RoundedCornerShape(10.dp)

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(tileShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .then(
                if (isActiveOnWidget) {
                    Modifier.border(
                        width = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                        shape = tileShape
                    )
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onSelect)
            .testTag("photo_card_${photo.id}")
    ) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(File(photo.localFilePath))
                .crossfade(true)
                .build(),
            contentDescription = photo.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle sequence number pill on top-left (or iOS Red Minus Delete circle in Edit Mode)
        if (isEditMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFF3B30))
                    .border(1.5.dp, Color.White, CircleShape)
                    .clickable(onClick = onDelete)
                    .testTag("delete_photo_${photo.id}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Remove,
                    contentDescription = "Delete Photo",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.48f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "${index + 1}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Authentic iOS Blue Checkmark Circle on Top-Right for the active widget photo
        if (isActiveOnWidget) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .border(1.5.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Active Widget Photo",
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
            }
        }

        // Bottom translucent reorder bar when Edit mode is active
        AnimatedVisibility(
            visible = isEditMode,
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.62f))
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(enabled = index > 0, onClick = onMoveLeft)
                        .testTag("move_prev_${photo.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                        contentDescription = "Move Earlier",
                        tint = if (index > 0) Color.White else Color.White.copy(alpha = 0.3f),
                        modifier = Modifier.size(18.dp)
                    )
                }

                Text(
                    text = "#${index + 1}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )

                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(enabled = index < totalCount - 1, onClick = onMoveRight)
                        .testTag("move_next_${photo.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = "Move Later",
                        tint = if (index < totalCount - 1) Color.White else Color.White.copy(alpha = 0.3f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CreateOrRenameAlbumDialog(
    title: String,
    initialName: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember(initialName) { mutableStateOf(initialName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(16.dp),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Album Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("album_name_input")
            )
        },
        confirmButton = {
            TextButton(
                onClick = { if (text.isNotBlank()) onConfirm(text.trim()) },
                enabled = text.isNotBlank(),
                modifier = Modifier.testTag("confirm_album_dialog_button")
            ) {
                Text(confirmLabel, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
