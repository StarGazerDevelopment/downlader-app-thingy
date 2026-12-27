package com.stargazer.silo.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stargazer.silo.AppGraph
import com.stargazer.silo.data.AudioFormat
import com.stargazer.silo.data.DownloadMode
import com.stargazer.silo.data.VideoQuality
import com.stargazer.silo.ui.components.SectionHeader
import com.stargazer.silo.ui.theme.Background
import com.stargazer.silo.ui.theme.Outline
import com.stargazer.silo.ui.theme.Pure
import com.stargazer.silo.ui.theme.Surface
import com.stargazer.silo.ui.theme.SurfaceHigh
import com.stargazer.silo.ui.theme.TextPrimary
import com.stargazer.silo.ui.theme.TextSecondary
import com.stargazer.silo.ui.theme.TextTertiary
import com.stargazer.silo.util.formatSize

@Composable
fun SettingsScreen() {
    val prefs = AppGraph.prefs
    val library = AppGraph.library
    val downloads = AppGraph.downloads
    val media by library.media.collectAsStateWithLifecycle()

    var mode by remember { mutableStateOf(prefs.defaultMode) }
    var format by remember { mutableStateOf(prefs.audioFormat) }
    var quality by remember { mutableStateOf(prefs.videoQuality) }
    var concurrency by remember { mutableStateOf(prefs.concurrency) }

    LazyColumn(Modifier.fillMaxWidth().background(Background)) {
        item {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 8.dp)) {
                Text("Settings", style = MaterialTheme.typography.displaySmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                Text("Tune how Silo fetches and stores your media.", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
            }
        }

        item { SectionHeader("Downloads") }
        item {
            SettingsCard {
                Label("Default mode")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DownloadMode.entries.forEach { m ->
                        Chip(m.label, mode == m) {
                            mode = m
                            prefs.defaultMode = m
                        }
                    }
                }
            }
        }
        item {
            SettingsCard {
                Label("Audio format")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AudioFormat.entries.forEach { f ->
                        Chip(f.label, format == f) {
                            format = f
                            prefs.audioFormat = f
                        }
                    }
                }
            }
        }
        item {
            SettingsCard {
                Label("Video quality")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VideoQuality.entries.forEach { q ->
                        Chip(q.label, quality == q) {
                            quality = q
                            prefs.videoQuality = q
                        }
                    }
                }
            }
        }
        item {
            SettingsCard {
                Label("Parallel downloads")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Stepper(
                        value = concurrency,
                        onDec = { concurrency = (concurrency - 1).coerceAtLeast(1); prefs.concurrency = concurrency },
                        onInc = { concurrency = (concurrency + 1).coerceAtMost(4); prefs.concurrency = concurrency },
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "Higher is faster but heavier on your connection.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        item { SectionHeader("Storage") }
        item {
            SettingsCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${media.size} items", color = TextPrimary, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            media.sumOf { it.sizeBytes }.formatSize() + " used",
                            color = TextTertiary,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        }
        item {
            SettingsCard {
                Row(
                    Modifier.clickable { downloads.clearFinished() },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = TextSecondary)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Clear finished downloads", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                        Text("Removes completed items from the queue list", color = TextTertiary, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        item { SectionHeader("About") }
        item {
            SettingsCard {
                Text("Silo", color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Offline media library powered by yt-dlp. Paste a link, keep it forever.",
                    color = TextTertiary,
                    style = MaterialTheme.typography.labelSmall,
                )
                Spacer(Modifier.height(8.dp))
                Text("Version 0.1.0", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
            }
        }
        item { Spacer(Modifier.height(32.dp)) }
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Surface)
            .padding(16.dp),
    ) {
        content()
    }
}

@Composable
private fun Label(text: String) {
    Text(text, color = TextTertiary, style = MaterialTheme.typography.labelSmall)
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        shape = RoundedCornerShape(12.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = Pure,
            selectedLabelColor = Background,
            containerColor = SurfaceHigh,
            labelColor = TextSecondary,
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
private fun Stepper(value: Int, onDec: () -> Unit, onInc: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(SurfaceHigh),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(36.dp).clickable(onClick = onDec), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Remove, contentDescription = "Decrease", tint = TextSecondary, modifier = Modifier.size(18.dp))
        }
        Text("$value", color = TextPrimary, style = MaterialTheme.typography.titleSmall)
        Box(Modifier.size(36.dp).clickable(onClick = onInc), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Add, contentDescription = "Increase", tint = TextSecondary, modifier = Modifier.size(18.dp))
        }
    }
}
