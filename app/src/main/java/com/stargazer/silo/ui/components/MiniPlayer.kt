package com.stargazer.silo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stargazer.silo.AppGraph
import com.stargazer.silo.ui.theme.Ash
import com.stargazer.silo.ui.theme.Pure
import com.stargazer.silo.ui.theme.Surface
import com.stargazer.silo.ui.theme.SurfaceHigher
import com.stargazer.silo.ui.theme.TextPrimary
import com.stargazer.silo.ui.theme.TextTertiary

@Composable
fun MiniPlayer(onOpen: () -> Unit) {
    val playback = AppGraph.playback
    val item by playback.current.collectAsStateWithLifecycle()
    val isPlaying by playback.isPlaying.collectAsStateWithLifecycle()
    val position by playback.position.collectAsStateWithLifecycle()
    val duration by playback.duration.collectAsStateWithLifecycle()
    val media = item ?: return

    Column(
        Modifier
            .fillMaxWidth()
            .background(Surface)
            .clickable(onClick = onOpen),
    ) {
        LinearProgressIndicator(
            progress = { if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f },
            modifier = Modifier.fillMaxWidth(),
            color = Pure,
            trackColor = Ash,
            drawStopIndicator = {},
        )
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Artwork(media, Modifier.size(46.dp), corner = 10.dp, badge = false)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    media.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    media.uploader ?: if (media.kind == com.stargazer.silo.data.MediaKind.VIDEO) "Video" else "Audio",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = { playback.togglePlayPause() }) {
                Icon(
                    if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = Pure,
                    modifier = Modifier.size(28.dp),
                )
            }
            IconButton(onClick = { playback.next() }) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Pure)
            }
        }
    }
}
