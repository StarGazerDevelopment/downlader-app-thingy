package com.stargazer.silo.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.stargazer.silo.AppGraph
import com.stargazer.silo.data.MediaKind
import com.stargazer.silo.ui.components.Artwork
import com.stargazer.silo.ui.components.SectionHeader
import com.stargazer.silo.ui.theme.Ash
import com.stargazer.silo.ui.theme.Background
import com.stargazer.silo.ui.theme.Outline
import com.stargazer.silo.ui.theme.Pure
import com.stargazer.silo.ui.theme.Surface
import com.stargazer.silo.ui.theme.SurfaceHigh
import com.stargazer.silo.ui.theme.TextPrimary
import com.stargazer.silo.ui.theme.TextSecondary
import com.stargazer.silo.ui.theme.TextTertiary
import com.stargazer.silo.util.formatClock

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(onBack: () -> Unit) {
    val playback = AppGraph.playback
    val current by playback.current.collectAsStateWithLifecycle()
    val isPlaying by playback.isPlaying.collectAsStateWithLifecycle()
    val position by playback.position.collectAsStateWithLifecycle()
    val durationFlow by playback.duration.collectAsStateWithLifecycle()
    val repeat by playback.repeatMode.collectAsStateWithLifecycle()
    val shuffle by playback.shuffle.collectAsStateWithLifecycle()
    val buffering by playback.buffering.collectAsStateWithLifecycle()
    val queue by playback.queue.collectAsStateWithLifecycle()

    var sliderPos by remember { mutableStateOf<Float?>(null) }
    var queueSheet by remember { mutableStateOf(false) }
    var speedSheet by remember { mutableStateOf(false) }
    var speed by remember { mutableStateOf(1f) }

    val media = current
    val duration = if (durationFlow > 0) durationFlow else (media?.durationMs ?: 0L)

    Column(Modifier.fillMaxSize().background(Background)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Text(
                "Now playing",
                style = MaterialTheme.typography.labelMedium,
                color = TextTertiary,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
            )
            IconButton(onClick = { queueSheet = true }) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "Queue", tint = TextPrimary)
            }
        }

        if (media == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Nothing is playing", color = TextTertiary)
            }
            return@Column
        }

        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (media.kind == MediaKind.VIDEO) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            setShutterBackgroundColor(android.graphics.Color.BLACK)
                            player = playback.player
                        }
                    },
                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(16.dp)),
                    onRelease = { it.player = null },
                )
            } else {
                Artwork(
                    item = media,
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(24.dp)),
                    corner = 24.dp,
                    badge = false,
                )
            }
        }

        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
            Text(
                media.title,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                media.uploader ?: if (media.kind == MediaKind.VIDEO) "Video" else "Audio",
                style = MaterialTheme.typography.bodySmall,
                color = TextTertiary,
                maxLines = 1,
            )

            Spacer(Modifier.height(14.dp))

            val sliderValue = sliderPos ?: if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
            Slider(
                value = sliderValue,
                onValueChange = { sliderPos = it },
                onValueChangeFinished = {
                    sliderPos?.let { playback.seekTo((it * duration).toLong()) }
                    sliderPos = null
                },
                colors = SliderDefaults.colors(
                    thumbColor = Pure,
                    activeTrackColor = Pure,
                    inactiveTrackColor = Ash,
                ),
            )
            Row(Modifier.fillMaxWidth()) {
                Text(
                    formatClock(((sliderPos ?: sliderValue) * duration).toLong()),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    formatClock(duration),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { playback.toggleShuffle() }) {
                    Icon(
                        Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (shuffle) Pure else TextTertiary,
                    )
                }
                IconButton(onClick = { playback.previous() }) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = TextPrimary, modifier = Modifier.size(36.dp))
                }
                Box(
                    Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(Pure)
                        .clickable { playback.togglePlayPause() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Background,
                        modifier = Modifier.size(36.dp),
                    )
                }
                IconButton(onClick = { playback.next() }) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = TextPrimary, modifier = Modifier.size(36.dp))
                }
                IconButton(onClick = { playback.cycleRepeat() }) {
                    when (repeat) {
                        Player.REPEAT_MODE_ONE -> Icon(Icons.Rounded.RepeatOne, contentDescription = "Repeat one", tint = Pure)
                        Player.REPEAT_MODE_ALL -> Icon(Icons.Rounded.Repeat, contentDescription = "Repeat all", tint = Pure)
                        else -> Icon(Icons.Rounded.Repeat, contentDescription = "Repeat off", tint = TextTertiary)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                Modifier.fillMaxWidth().padding(bottom = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ChipSmall(
                    icon = Icons.Rounded.Speed,
                    label = if (speed == 1f) "1.0×" else "${speed}×",
                    onClick = { speedSheet = true },
                )
                Spacer(Modifier.width(8.dp))
                ChipSmall(
                    icon = Icons.Rounded.Headphones,
                    label = "${queue.size} in queue" + if (buffering) " · buffering" else "",
                    onClick = { queueSheet = true },
                )
                Spacer(Modifier.weight(1f))
            }
        }
    }

    if (queueSheet) {
        ModalBottomSheet(onDismissRequest = { queueSheet = false }, containerColor = Surface, dragHandle = null) {
            Column(Modifier.padding(20.dp)) {
                Text("Queue", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(10.dp))
                LazyColumn(Modifier.height(420.dp)) {
                    items(queue, key = { it.id }) { item ->
                        val index = queue.indexOf(item)
                        val isCurrent = item.id == media?.id
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isCurrent) SurfaceHigh else Background)
                                .clickable {
                                    playback.playQueue(queue, index)
                                    queueSheet = false
                                }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Artwork(item, Modifier.size(44.dp), corner = 10.dp, badge = false)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    item.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isCurrent) Pure else TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(item.uploader ?: "", style = MaterialTheme.typography.labelSmall, color = TextTertiary, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }

    if (speedSheet) {
        ModalBottomSheet(onDismissRequest = { speedSheet = false }, containerColor = Surface, dragHandle = null) {
            Column(Modifier.padding(20.dp)) {
                SectionHeader("Playback speed")
                listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f).forEach { s ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                speed = s
                                playback.setSpeed(s)
                                speedSheet = false
                            }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${s}×",
                            color = if (speed == s) Pure else TextSecondary,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChipSmall(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
    }
}
