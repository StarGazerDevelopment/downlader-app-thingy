package com.stargazer.silo.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.stargazer.silo.data.MediaItem
import com.stargazer.silo.data.MediaKind
import com.stargazer.silo.ui.components.Artwork
import com.stargazer.silo.ui.components.EmptyState
import com.stargazer.silo.ui.components.MediaRow
import com.stargazer.silo.ui.components.MenuAction
import com.stargazer.silo.ui.components.PlaylistPickerSheet
import com.stargazer.silo.ui.theme.Background
import com.stargazer.silo.ui.theme.Outline
import com.stargazer.silo.ui.theme.Pure
import com.stargazer.silo.ui.theme.Surface
import com.stargazer.silo.ui.theme.SurfaceHigh
import com.stargazer.silo.ui.theme.TextPrimary
import com.stargazer.silo.ui.theme.TextSecondary
import com.stargazer.silo.ui.theme.TextTertiary
import com.stargazer.silo.util.formatDuration
import com.stargazer.silo.util.formatRelative
import com.stargazer.silo.util.formatSize

private enum class LibraryFilter { ALL, AUDIO, VIDEO }

private enum class LibrarySort(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest"),
    TITLE("Title"),
    LARGEST("Largest"),
}

@Composable
fun LibraryScreen(onOpenPlayer: () -> Unit) {
    val library = AppGraph.library
    val playback = AppGraph.playback
    val media by library.media.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(LibraryFilter.ALL) }
    var sort by remember { mutableStateOf(LibrarySort.NEWEST) }
    var grid by remember { mutableStateOf(false) }
    var pickerFor by remember { mutableStateOf<List<String>?>(null) }
    var renameTarget by remember { mutableStateOf<MediaItem?>(null) }

    val filtered = remember(media, query, filter, sort) {
        media.asSequence()
            .filter { item ->
                when (filter) {
                    LibraryFilter.ALL -> true
                    LibraryFilter.AUDIO -> item.kind == MediaKind.AUDIO
                    LibraryFilter.VIDEO -> item.kind == MediaKind.VIDEO
                }
            }
            .filter { item ->
                query.isBlank() || item.title.contains(query, ignoreCase = true) ||
                    item.uploader?.contains(query, ignoreCase = true) == true
            }
            .let { seq ->
                when (sort) {
                    LibrarySort.NEWEST -> seq.sortedByDescending { it.addedAt }
                    LibrarySort.OLDEST -> seq.sortedBy { it.addedAt }
                    LibrarySort.TITLE -> seq.sortedBy { it.title.lowercase() }
                    LibrarySort.LARGEST -> seq.sortedByDescending { it.sizeBytes }
                }
            }
            .toList()
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Library", style = MaterialTheme.typography.displaySmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                Text(
                    "${media.size} items · ${media.sumOf { it.sizeBytes }.formatSize()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextTertiary,
                )
            }
            IconButton(onClick = { grid = !grid }) {
                Icon(
                    if (grid) Icons.Rounded.ViewList else Icons.Rounded.GridView,
                    contentDescription = "Toggle layout",
                    tint = TextSecondary,
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            placeholder = { Text("Search your silo", color = TextTertiary) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextTertiary) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Pure,
                unfocusedBorderColor = Outline,
                focusedContainerColor = Surface,
                unfocusedContainerColor = Surface,
                cursorColor = Pure,
            ),
        )

        Spacer(Modifier.height(12.dp))

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LibraryFilter.entries.forEach { f ->
                FilterChip(
                    selected = filter == f,
                    onClick = { filter = f },
                    label = { Text(f.name.lowercase().replaceFirstChar { it.uppercase() }) },
                    shape = RoundedCornerShape(12.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Pure,
                        selectedLabelColor = Background,
                        containerColor = SurfaceHigh,
                        labelColor = TextSecondary,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = filter == f,
                        borderColor = Outline,
                        selectedBorderColor = Pure,
                    ),
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                sort.label,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable {
                        val next = LibrarySort.entries[(sort.ordinal + 1) % LibrarySort.entries.size]
                        sort = next
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
            Icon(Icons.Rounded.FilterList, contentDescription = null, tint = TextTertiary, modifier = Modifier.size(16.dp))
        }

        Spacer(Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState(
                    icon = Icons.Rounded.LibraryMusic,
                    title = if (media.isEmpty()) "Nothing here yet" else "No matches",
                    subtitle = if (media.isEmpty()) "Downloads land here automatically once they finish."
                    else "Try a different search or filter.",
                )
            }
        } else if (grid) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize().animateContentSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp, top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(filtered, key = { it.id }) { item ->
                    GridCard(
                        item = item,
                        onPlay = {
                            playback.playQueue(filtered, filtered.indexOf(item))
                            onOpenPlayer()
                        },
                        onAddToPlaylist = { pickerFor = listOf(item.id) },
                        onDelete = { library.deleteMedia(item.id) },
                    )
                }
            }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(filtered, key = { it.id }) { item ->
                    MediaRow(
                        item = item,
                        subtitle = item.uploader ?: item.addedAt.formatRelative(),
                        onClick = {
                            playback.playQueue(filtered, filtered.indexOf(item))
                            onOpenPlayer()
                        },
                        actions = listOf(
                            MenuAction("Play", Icons.Rounded.PlayArrow) {
                                playback.playQueue(filtered, filtered.indexOf(item))
                                onOpenPlayer()
                            },
                            MenuAction("Add to playlist", Icons.Rounded.PlaylistAdd) { pickerFor = listOf(item.id) },
                            MenuAction("Rename", Icons.Rounded.DriveFileRenameOutline) { renameTarget = item },
                            MenuAction("Delete", Icons.Rounded.Delete) { library.deleteMedia(item.id) },
                        ),
                    )
                }
            }
        }
    }

    pickerFor?.let { ids ->
        PlaylistPickerSheet(mediaIds = ids, onDismiss = { pickerFor = null })
    }

    renameTarget?.let { target ->
        RenameDialog(
            initial = target.title,
            onDismiss = { renameTarget = null },
            onConfirm = {
                AppGraph.library.renameMedia(target.id, it)
                renameTarget = null
            },
        )
    }
}

@Composable
private fun GridCard(
    item: MediaItem,
    onPlay: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(Modifier.animateContentSize()) {
        Box {
            Artwork(
                item = item,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f).clickable(onClick = onPlay),
                corner = 16.dp,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            item.title,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                listOfNotNull(
                    if (item.durationMs > 0) item.durationMs.formatDuration() else null,
                    item.addedAt.formatRelative(),
                ).joinToString("  ·  "),
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Box(
                Modifier.size(28.dp).clip(RoundedCornerShape(50)).clickable(onClick = onAddToPlaylist),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.PlaylistAdd, contentDescription = "Add to playlist", tint = TextSecondary, modifier = Modifier.size(16.dp))
            }
            Box(
                Modifier.size(28.dp).clip(RoundedCornerShape(50)).clickable(onClick = onDelete),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = TextSecondary, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
fun RenameDialog(initial: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface,
        title = { Text("Rename", color = TextPrimary) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Pure,
                    unfocusedBorderColor = Outline,
                    cursorColor = Pure,
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = { if (value.isNotBlank()) onConfirm(value) }) {
                Text("Save", color = Pure)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        },
    )
}
