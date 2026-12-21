package org.aetherfeed.desktop.podcast

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.io.File
import org.aetherfeed.shared.domain.podcast.EpisodeRecap
import org.aetherfeed.shared.domain.podcast.ListeningEvent
import org.aetherfeed.shared.domain.podcast.ListeningRecap
import org.aetherfeed.shared.domain.podcast.ListeningRecapCalculator

/** Local-first TSV log of desktop podcast listening sessions (no network, no telemetry). */
object DesktopListeningLog {
    private fun defaultFile(): File =
        File(System.getProperty("user.home", "."), ".aetherfeed/listening-log.tsv")

    fun load(file: File = defaultFile()): List<ListeningEvent> {
        if (!file.isFile) return emptyList()
        return runCatching {
            file.readLines().mapNotNull(::parseLine)
        }.getOrDefault(emptyList())
    }

    fun append(event: ListeningEvent, file: File = defaultFile()) {
        if (event.listenedMs <= 0L) return
        runCatching {
            file.parentFile?.mkdirs()
            file.appendText(formatLine(event) + "\n")
        }
    }

    internal fun formatLine(event: ListeningEvent): String =
        listOf(
            clean(event.episodeId),
            clean(event.showTitle),
            clean(event.episodeTitle),
            clean(event.enclosureUrl),
            event.listenedMs.toString(),
            event.finishedAtMs.toString(),
        ).joinToString("\t")

    internal fun parseLine(line: String): ListeningEvent? {
        val parts = line.split("\t")
        if (parts.size < 6) return null
        val listenedMs = parts[4].toLongOrNull() ?: return null
        val finishedAtMs = parts[5].toLongOrNull() ?: return null
        if (parts[0].isBlank() || listenedMs <= 0L) return null
        return ListeningEvent(
            episodeId = parts[0],
            showTitle = parts[1],
            episodeTitle = parts[2],
            enclosureUrl = parts[3],
            listenedMs = listenedMs,
            finishedAtMs = finishedAtMs,
        )
    }

    private fun clean(text: String): String = text.replace("\t", " ").replace("\r", " ").replace("\n", " ")
}

@Composable
fun DesktopListeningRecapPanel(
    recap: ListeningRecap,
    onClose: () -> Unit,
    onReplayEpisode: (EpisodeRecap) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Playback ${recap.year} Recap",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onClose) { Text("Close") }
        }
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = ListeningRecapCalculator.formatTotalTime(recap.totalListenedMs),
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = "${recap.episodeCount} episodes listened across ${recap.topShows.size} top shows",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (recap.topShows.isEmpty()) {
            Text(
                text = "Play podcast episodes to build your ${recap.year} listening recap locally.",
                style = MaterialTheme.typography.bodyLarge,
            )
            return
        }
        LazyColumn(modifier = Modifier.weight(1f)) {
            item {
                Text("Top Shows", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 4.dp))
            }
            items(recap.topShows, key = { "show:${it.showTitle}" }) { show ->
                ListItem(
                    headlineContent = { Text(show.showTitle) },
                    supportingContent = { Text("${show.episodeCount} episodes") },
                    trailingContent = { Text(ListeningRecapCalculator.formatTotalTime(show.totalMs)) },
                )
            }
            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text("Jump Back In", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 4.dp))
            }
            items(recap.episodes, key = { "ep:${it.episodeId}" }) { ep ->
                ListItem(
                    headlineContent = { Text(ep.episodeTitle) },
                    supportingContent = { Text("${ep.showTitle} · ${ListeningRecapCalculator.formatTotalTime(ep.totalMs)}") },
                    trailingContent = { Text("▶ Play", color = MaterialTheme.colorScheme.primary) },
                    modifier = Modifier.clickable { onReplayEpisode(ep) },
                )
            }
        }
    }
}
