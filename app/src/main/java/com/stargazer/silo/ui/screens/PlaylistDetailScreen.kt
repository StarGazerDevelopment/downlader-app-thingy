package com.stargazer.silo.ui.screens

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
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import com.stargazer.silo.ui.components.MediaRow
import com.stargazer.silo.ui.components.MenuAction
import com.stargazer.silo.ui.theme.Background
import com.stargazer.silo.ui.theme.Outline
import com.stargazer.silo.ui.theme.Pure
import com.stargazer.silo.ui.theme.Surface
import com.stargazer.silo.ui.theme.SurfaceHigh
import com.stargazer.silo.ui.theme.TextPrimary
import com.stargazer.silo.ui.theme.TextSecondary
import com.stargazer.silo.ui.theme.TextTertiary
import com.stargazer.silo.util.formatSize

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailScreen(playlistId: String, onBack: () -> Unit, onOpenPlayer: () -> Unit) {
    val library = AppGraph.library
    val playback = AppGraph.playback
    val playlists by library.playlists.collectAsStateWithLifecycle()
    val allMedia by library.media.collectAsStateWithLifecycle()
    val playlist = playlists.firstOrNull { it.id == playlistId }
    val items = remember(playlist, allMedia) {
        playlist?.itemIds?.mapNotNull { id -> allMedia.firstOrNull { it.id == id } } ?: emptyList()
    }
    var addOpen by remember { mutableStateOf(false) }

    if (playlist == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Playlist not found", color = TextTertiary)
        }
        return
    }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(start = 8.dp, end = 20.dp, top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(96.dp).clip(RoundedCornerShape(20.dp)).background(SurfaceHigh)) {
                    val first = items.firstOrNull()
                    if (first != null) {
                        Artwork(first, Modifier.fillMaxSize(), corner = 20.dp, badge = false)
                    } else {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = TextTertiary, modifier = Modifier.size(32.dp))
                        }
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        playlist.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${items.size} items · ${items.sumOf { it.sizeBytes }.formatSize()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary,
                    )
                }
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        if (items.isNotEmpty()) {
                            playback.playQueue(items, 0, shuffle = false)
                            onOpenPlayer()
                        }
                    },
                    enabled = items.isNotEmpty(),
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Pure,
                        contentColor = Background,
                        disabledContainerColor = SurfaceHigh,
                        disabledContentColor = TextTertiary,
                    ),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Play", fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = {
                        if (items.isNotEmpty()) {
                            playback.playQueue(items, 0, shuffle = true)
                            onOpenPlayer()
                        }
                    },
                    enabled = items.isNotEmpty(),
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Outline),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Shuffle")
                }
            }
        }

        if (items.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.PlayArrow,
                    title = "Empty playlist",
                    subtitle = "Add tracks from your library to build this playlist.",
                    action = {
                        com.stargazer.silo.ui.components.PillButton("Add songs") { addOpen = true }
                    },
                )
            }
        } else {
            items(items, key = { it.id }) { item ->
                MediaRow(
                    item = item,
                    subtitle = item.uploader,
                    onClick = {
                        playback.playQueue(items, items.indexOf(item))
                        onOpenPlayer()
                    },
                    actions = listOf(
                        MenuAction("Remove from playlist", Icons.Rounded.RemoveCircleOutline) {
                            library.removeFromPlaylist(playlist.id, item.id)
                        },
                    ),
                )
            }
            item {
                Row(
                    Modifier.fillMaxWidth().clickable { addOpen = true }.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = TextSecondary)
                    Spacer(Modifier.width(10.dp))
                    Text("Add more songs", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }

    if (addOpen) {
        ModalBottomSheet(onDismissRequest = { addOpen = false }, containerColor = Surface, dragHandle = null) {
            Column(Modifier.padding(20.dp)) {
                Text("Add to ${playlist.name}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(12.dp))
                if (allMedia.isEmpty()) {
                    Text("Your library is empty.", color = TextTertiary, style = MaterialTheme.typography.bodySmall)
                } else {
                    LazyColumn(Modifier.height(420.dp)) {
                        items(allMedia, key = { it.id }) { item ->
                            val included = playlist.itemIds.contains(item.id)
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        if (included) library.removeFromPlaylist(playlist.id, item.id)
                                        else library.addToPlaylist(playlist.id, item.id)
                                    }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Artwork(item, Modifier.size(46.dp), corner = 12.dp, badge = false)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        item.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        item.uploader ?: "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextTertiary,
                                        maxLines = 1,
                                    )
                                }
                                Box(
                                    Modifier
                                        .size(26.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(if (included) Pure else SurfaceHigh),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = if (included) Background else TextTertiary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
