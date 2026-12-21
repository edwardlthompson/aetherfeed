package org.aetherfeed.desktop.podcast

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun DesktopNowPlayingBar(
    title: String,
    statusText: String,
    playing: Boolean,
    positionMs: Long,
    durationMs: Long,
    canPrev: Boolean,
    canNext: Boolean,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val duration = durationMs.coerceAtLeast(1L)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        IconButton(onClick = onPrev, enabled = canPrev) {
            Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous")
        }
        IconButton(onClick = onPlayPause) {
            Icon(
                imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (playing) "Pause" else "Play"
            )
        }
        IconButton(onClick = onNext, enabled = canNext) {
            Icon(Icons.Filled.SkipNext, contentDescription = "Next")
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = title.ifBlank { "Nothing playing" },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.W500,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Slider(
                    value = if (durationMs > 0) (positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f,
                    onValueChange = { onSeek((it * duration).toLong()) },
                    enabled = durationMs > 0,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (statusText.isNotBlank()) statusText else "${formatClock(positionMs)} / ${formatClock(durationMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
    }
}