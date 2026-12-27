package com.stargazer.silo.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stargazer.silo.AppGraph
import com.stargazer.silo.ui.components.Artwork
import com.stargazer.silo.ui.components.EmptyState
import com.stargazer.silo.ui.theme.Background
import com.stargazer.silo.ui.theme.Outline
import com.stargazer.silo.ui.theme.Pure
import com.stargazer.silo.ui.theme.SurfaceHigh
import com.stargazer.silo.ui.theme.TextPrimary
import com.stargazer.silo.ui.theme.TextSecondary
import com.stargazer.silo.ui.theme.TextTertiary

@Composable
fun PlaylistsScreen(onOpenPlaylist: (String) -> Unit, onOpenPlayer: () -> Unit) {
    val library = AppGraph.library
    val playlists by library.playlists.collectAsStateWithLifecycle()
    val media by library.media.collectAsStateWithLifecycle()
    var createOpen by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<String?>(null) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 96.dp)) {
            item {
                Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp)) {
                    Text("Playlists", style = MaterialTheme.typography.displaySmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                    Text("${playlists.size} collections", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                }
            }
            if (playlists.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Rounded.QueueMusic,
                        title = "No playlists yet",
                        subtitle = "Group your downloads into playlists for the perfect offline queue.",
                        action = {
                            com.stargazer.silo.ui.components.PillButton("Create playlist") { createOpen = true }
                        },
                    )
                }
            } else {
                items(playlists, key = { it.id }) { playlist ->
                    val items = playlist.itemIds.mapNotNull { id -> media.firstOrNull { it.id == id } }
                    PlaylistCard(
                        name = playlist.name,
                        count = playlist.itemIds.size,
                        thumbnails = items.mapNotNull { it.thumbPath ?: it.filePath }.take(4),
                        first = items.firstOrNull(),
                        onClick = { onOpenPlaylist(playlist.id) },
                        onPlay = {
                            if (items.isNotEmpty()) {
                                AppGraph.playback.playQueue(items, 0)
                                onOpenPlayer()
                            }
                        },
                        onRename = { renameTarget = playlist.id },
                        onDelete = { library.deletePlaylist(playlist.id) },
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = { createOpen = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp),
            containerColor = Pure,
            contentColor = Background,
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Create playlist")
        }
    }

    if (createOpen) {
        NameDialog(
            title = "New playlist",
            initial = "",
            confirmLabel = "Create",
            onDismiss = { createOpen = false },
            onConfirm = {
                AppGraph.library.createPlaylist(it)
                createOpen = false
            },
        )
    }

    renameTarget?.let { id ->
        val current = library.playlistById(id)?.name.orEmpty()
        NameDialog(
            title = "Rename playlist",
            initial = current,
            confirmLabel = "Save",
            onDismiss = { renameTarget = null },
            onConfirm = {
                library.renamePlaylist(id, it)
                renameTarget = null
            },
        )
    }
}

@Composable
private fun PlaylistCard(
    name: String,
    count: Int,
    thumbnails: List<String>,
    first: com.stargazer.silo.data.MediaItem?,
    onClick: () -> Unit,
    onPlay: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(com.stargazer.silo.ui.theme.Surface)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)).background(SurfaceHigh)) {
            if (first != null) {
                Artwork(first, Modifier.fillMaxSize(), corner = 14.dp, badge = false)
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = TextTertiary)
                }
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("$count items", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
        }
        IconButton(onClick = onPlay, enabled = count > 0) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = if (count > 0) Pure else TextTertiary)
        }
        Box {
            IconButton(onClick = { menu = true }) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "More", tint = TextSecondary)
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text("Rename") },
                    leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = null) },
                    onClick = { menu = false; onRename() },
                )
                DropdownMenuItem(
                    text = { Text("Delete") },
                    leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
                    onClick = { menu = false; onDelete() },
                )
            }
        }
    }
}

@Composable
fun NameDialog(
    title: String,
    initial: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = com.stargazer.silo.ui.theme.Surface,
        title = { Text(title, color = TextPrimary) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                singleLine = true,
                placeholder = { Text("Playlist name", color = TextTertiary) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Pure,
                    unfocusedBorderColor = Outline,
                    cursorColor = Pure,
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = { if (value.isNotBlank()) onConfirm(value) }) { Text(confirmLabel, color = Pure) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) } },
    )
}
