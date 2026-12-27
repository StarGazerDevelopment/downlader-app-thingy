package com.stargazer.silo.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stargazer.silo.AppGraph
import com.stargazer.silo.data.DownloadManager
import com.stargazer.silo.data.DownloadMode
import com.stargazer.silo.data.DownloadStatus
import com.stargazer.silo.data.DownloadTask
import com.stargazer.silo.data.VideoQuality
import com.stargazer.silo.ui.components.EmptyState
import com.stargazer.silo.ui.components.MediaRow
import com.stargazer.silo.ui.components.ProgressRing
import com.stargazer.silo.ui.components.SectionHeader
import com.stargazer.silo.ui.components.StatPill
import com.stargazer.silo.ui.theme.Ash
import com.stargazer.silo.ui.theme.Background
import com.stargazer.silo.ui.theme.ErrorRed
import com.stargazer.silo.ui.theme.Outline
import com.stargazer.silo.ui.theme.Pure
import com.stargazer.silo.ui.theme.Surface
import com.stargazer.silo.ui.theme.SurfaceHigh
import com.stargazer.silo.ui.theme.TextPrimary
import com.stargazer.silo.ui.theme.TextSecondary
import com.stargazer.silo.ui.theme.TextTertiary

private val URL_REGEX = Regex("https?://\\S+")

@Composable
fun HomeScreen(initialUrl: String?, onOpenPlayer: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val downloads = AppGraph.downloads
    val library = AppGraph.library

    var url by rememberSaveable { mutableStateOf(initialUrl.orEmpty()) }
    var mode by rememberSaveable { mutableStateOf(AppGraph.prefs.defaultMode.name) }
    var quality by rememberSaveable { mutableStateOf(AppGraph.prefs.videoQuality.name) }
    var qualityMenu by remember { mutableStateOf(false) }

    val tasks by downloads.tasks.collectAsStateWithLifecycle()
    val engine by downloads.engineState.collectAsStateWithLifecycle()
    val media by library.media.collectAsStateWithLifecycle()

    val activeTasks = tasks.filter { it.isActive }
    val recentlyAdded = media.take(4)
    val looksLikePlaylist = remember(url) {
        url.contains("list=") || url.contains("/playlist") || url.contains("/sets/") || url.contains("/album/")
    }

    LazyColumn(
        Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
    ) {
        item {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp)) {
                Text(
                    "Silo",
                    style = MaterialTheme.typography.displaySmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "Paste any link. Keep it forever.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextTertiary,
                )
            }
        }

        item {
            Column(
                Modifier
                    .padding(horizontal = 20.dp, vertical = 18.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Surface)
                    .padding(16.dp),
            ) {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("https://youtube.com/watch?v=…", color = TextTertiary) },
                    leadingIcon = {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = TextTertiary)
                    },
                    trailingIcon = {
                        if (url.isNotEmpty()) {
                            IconButton(onClick = { url = "" }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "Clear", tint = TextTertiary)
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                    singleLine = false,
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Pure,
                        unfocusedBorderColor = Outline,
                        focusedContainerColor = SurfaceHigh,
                        unfocusedContainerColor = SurfaceHigh,
                        cursorColor = Pure,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                )

                Spacer(Modifier.height(12.dp))

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PasteChip(onClick = {
                        val clip = clipboard.getText()?.text
                        val found = clip?.let { URL_REGEX.find(it)?.value ?: it }
                        if (!found.isNullOrBlank()) url = found
                    })
                    if (looksLikePlaylist) {
                        StatPill("Playlist detected")
                    }
                    Spacer(Modifier.weight(1f))
                }

                Spacer(Modifier.height(14.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModeChip(
                        label = "Audio",
                        icon = Icons.Rounded.MusicNote,
                        selected = mode == DownloadMode.AUDIO.name,
                        onClick = { mode = DownloadMode.AUDIO.name },
                    )
                    ModeChip(
                        label = "Video",
                        icon = Icons.Rounded.Videocam,
                        selected = mode == DownloadMode.VIDEO.name,
                        onClick = { mode = DownloadMode.VIDEO.name },
                    )
                    if (mode == DownloadMode.VIDEO.name) {
                        Box {
                            ModeChip(
                                label = VideoQuality.valueOf(quality).label,
                                icon = Icons.Rounded.GraphicEq,
                                selected = true,
                                onClick = { qualityMenu = true },
                            )
                            DropdownMenu(expanded = qualityMenu, onDismissRequest = { qualityMenu = false }) {
                                VideoQuality.entries.forEach { q ->
                                    DropdownMenuItem(
                                        text = { Text(q.label) },
                                        onClick = {
                                            quality = q.name
                                            qualityMenu = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                val canFetch = url.isNotBlank() && engine == DownloadManager.EngineState.READY
                Button(
                    onClick = {
                        downloads.enqueue(
                            url = url,
                            mode = DownloadMode.valueOf(mode),
                            videoQuality = VideoQuality.valueOf(quality),
                        )
                        url = ""
                    },
                    enabled = canFetch,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Pure,
                        contentColor = Background,
                        disabledContainerColor = SurfaceHigh,
                        disabledContentColor = TextTertiary,
                    ),
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Fetch", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                }

                Spacer(Modifier.height(10.dp))
                EngineStatus(engine = engine, error = downloads.lastError) { AppGraph.retryEngine() }
            }
        }

        if (activeTasks.isNotEmpty()) {
            item { SectionHeader("Downloading") }
            items(activeTasks) { task ->
                DownloadCard(task = task, onCancel = { downloads.cancel(task.id) })
            }
        }

        if (activeTasks.isEmpty() && tasks.isNotEmpty()) {
            item { SectionHeader("Recent") }
            items(tasks.filter { it.status == DownloadStatus.DONE || it.status == DownloadStatus.FAILED }.take(5)) { task ->
                CompletedRow(task = task, onRemove = { downloads.removeTask(task.id) })
            }
        }

        item { SectionHeader("Recently added") }
        if (recentlyAdded.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.PlayArrow,
                    title = "Your silo is empty",
                    subtitle = "Paste a YouTube, SoundCloud or any media link above to start filling it up.",
                )
            }
        } else {
            items(recentlyAdded) { item ->
                MediaRow(
                    item = item,
                    subtitle = item.uploader,
                    onClick = {
                        AppGraph.playback.playSingle(item)
                        onOpenPlayer()
                    },
                )
            }
        }
    }
}

@Composable
private fun PasteChip(onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .border(1.dp, Outline, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Paste", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
    }
}

@Composable
private fun ModeChip(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
        shape = RoundedCornerShape(12.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = Pure,
            selectedLabelColor = Background,
            selectedLeadingIconColor = Background,
            containerColor = SurfaceHigh,
            labelColor = TextSecondary,
            iconColor = TextSecondary,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = Outline,
            selectedBorderColor = Pure,
        ),
    )
}

@Composable
private fun EngineStatus(engine: DownloadManager.EngineState, error: String?, onRetry: () -> Unit) {
    when (engine) {
        DownloadManager.EngineState.READY -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).clip(RoundedCornerShape(50)).background(TextSecondary))
                Spacer(Modifier.width(8.dp))
                Text(
                    "Engine ready · yt-dlp supports 1000+ sites",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                )
            }
        }
        DownloadManager.EngineState.LOADING -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 2.dp,
                    color = TextSecondary,
                )
                Spacer(Modifier.width(8.dp))
                Text("Starting engine…", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
            }
        }
        DownloadManager.EngineState.FAILED -> {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Engine failed to start",
                        style = MaterialTheme.typography.labelSmall,
                        color = ErrorRed,
                    )
                }
                if (!error.isNullOrBlank()) {
                    Text(
                        error,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Tap to retry",
                    style = MaterialTheme.typography.labelMedium,
                    color = Pure,
                    modifier = Modifier.clickable(onClick = onRetry),
                )
            }
        }
    }
}

@Composable
private fun DownloadCard(task: DownloadTask, onCancel: () -> Unit) {
    val progress by animateFloatAsState(task.progress.coerceIn(0f, 1f), label = "progress")
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Surface)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProgressRing(progress = progress, size = 40.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                task.title,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                buildString {
                    append(statusLabel(task.status))
                    if (task.totalItems > 1) append("  ${task.finishedItems}/${task.totalItems}")
                    if (task.eta.isNotBlank()) append("  ·  ETA ${task.eta}")
                },
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary,
                maxLines = 1,
            )
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(50)),
                color = Pure,
                trackColor = Ash,
                drawStopIndicator = {},
            )
        }
        Spacer(Modifier.width(8.dp))
        IconButton(onClick = onCancel) {
            Icon(Icons.Rounded.Clear, contentDescription = "Cancel", tint = TextSecondary)
        }
    }
}

private fun statusLabel(status: DownloadStatus): String = when (status) {
    DownloadStatus.QUEUED -> "Queued"
    DownloadStatus.FETCHING -> "Reading metadata…"
    DownloadStatus.DOWNLOADING -> "Downloading"
    DownloadStatus.CONVERTING -> "Processing audio…"
    DownloadStatus.DONE -> "Done"
    DownloadStatus.FAILED -> "Failed"
    DownloadStatus.CANCELED -> "Canceled"
}

@Composable
private fun CompletedRow(task: DownloadTask, onRemove: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (task.status == DownloadStatus.FAILED) Icons.Rounded.ErrorOutline else Icons.Rounded.PlayArrow,
            contentDescription = null,
            tint = if (task.status == DownloadStatus.FAILED) ErrorRed else TextSecondary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                task.title,
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                task.error ?: statusLabel(task.status),
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onRemove) {
            Icon(Icons.Rounded.Clear, contentDescription = "Dismiss", tint = TextTertiary, modifier = Modifier.size(18.dp))
        }
    }
}
