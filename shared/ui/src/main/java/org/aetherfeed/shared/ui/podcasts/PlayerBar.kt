package org.aetherfeed.shared.ui.podcasts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.aetherfeed.shared.ui.theme.SpacingSm

/**
 * Compact podcast player bar (DESIGN_BRIEF §4). Wire to Media3/AVPlayer actuals in later sprints.
 * Accessible names come from callers until shared string resources land with chrome port.
 */
@Composable
fun PodcastPlayerBar(
    playing: Boolean,
    positionMs: Long,
    durationMs: Long,
    onPlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    playPauseContentDescription: String,
    modifier: Modifier = Modifier,
    speed: Float = 1f,
    onSpeedChange: ((Float) -> Unit)? = null,
    onSkip: ((Long) -> Unit)? = null,
    artwork: (@Composable () -> Unit)? = null,
) {
    val duration = durationMs.coerceAtLeast(1L)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(SpacingSm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SpacingSm),
    ) {
        artwork?.invoke()
        if (onSkip != null) {
            TextButton(onClick = { onSkip(-SKIP_BACK_MS) }, modifier = Modifier.testTag("player-skip-back")) {
                Text("-10s")
            }
        }
        IconButton(onClick = onPlayPause) {
            Icon(
                imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = playPauseContentDescription,
            )
        }
        if (onSkip != null) {
            TextButton(onClick = { onSkip(SKIP_FORWARD_MS) }, modifier = Modifier.testTag("player-skip-forward")) {
                Text("+30s")
            }
        }
        Slider(
            value = (positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f),
            onValueChange = { onSeek((it * duration).toLong()) },
            modifier = Modifier.weight(1f),
        )
        if (onSpeedChange != null) {
            TextButton(
                onClick = { onSpeedChange(nextSpeed(speed)) },
                modifier = Modifier.testTag("player-speed"),
            ) {
                Text(formatSpeed(speed))
            }
        }
    }
}

const val SKIP_BACK_MS = 10_000L
const val SKIP_FORWARD_MS = 30_000L

val PLAYBACK_SPEEDS: List<Float> = listOf(0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)

/** Next speed in the cycle; unknown values reset to 1x. */
fun nextSpeed(current: Float): Float {
    val index = PLAYBACK_SPEEDS.indexOfFirst { kotlin.math.abs(it - current) < 0.01f }
    return if (index < 0) 1f else PLAYBACK_SPEEDS[(index + 1) % PLAYBACK_SPEEDS.size]
}

fun formatSpeed(speed: Float): String {
    val text = if (speed % 1f == 0f) speed.toInt().toString() else speed.toString().trimEnd('0')
    return "${text}x"
}
