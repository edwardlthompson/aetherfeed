package org.aetherfeed.desktop.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.aetherfeed.shared.domain.Article
import org.aetherfeed.shared.domain.Feed
import org.aetherfeed.shared.domain.news.HtmlText

/**
 * Real desktop list bodies backed by shared-domain models (Sprint 80 item 3).
 *
 * Replaces the stub `Text("News — N unread (stub list)")` placeholders in [DesktopApp] with
 * list rendering over `org.aetherfeed.shared.domain.Article` / `Feed` — the same models the
 * Android app and the SQLDelight vault use — so desktop reads/writes go through one domain.
 */
@Composable
fun DesktopNewsList(
    articles: List<Article>,
    starredIds: Set<String>,
    unreadIds: Set<String>,
    emptyLabel: String,
    onArticleOpen: (Article) -> Unit,
    onToggleStar: (Article) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (articles.isEmpty()) {
        Text(
            text = emptyLabel,
            style = MaterialTheme.typography.bodyLarge,
            modifier = modifier.fillMaxSize().padding(16.dp),
        )
        return
    }
    LazyColumn(modifier = modifier.fillMaxSize()) {
        items(articles, key = { it.id }) { article ->
            val starred = article.id in starredIds
            val unread = article.id in unreadIds
            val summaryText = HtmlText.toPlainText(article.summary)
            ListItem(
                modifier = Modifier.clickable { onArticleOpen(article) },
                headlineContent = {
                    Text(
                        text = article.title,
                        style = MaterialTheme.typography.titleMedium,
                        color =
                            if (unread) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                    )
                },
                supportingContent =
                    if (summaryText.isEmpty()) {
                        null
                    } else {
                        { Text(text = summaryText, style = MaterialTheme.typography.bodyMedium, maxLines = 2) }
                    },
                leadingContent =
                    if (unread) {
                        {
                            Text(
                                text = "●",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(end = 8.dp),
                            )
                        }
                    } else {
                        null
                    },
                trailingContent = {
                    IconButton(onClick = { onToggleStar(article) }) {
                        Icon(
                            imageVector = if (starred) Icons.Filled.Star else Icons.Outlined.Star,
                            contentDescription = if (starred) "Remove star" else "Add star",
                            tint =
                                if (starred) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                        )
                    }
                },
            )
        }
    }
}

/** Podcast show list backed by shared-domain [Feed] rows (Sprint 80 item 3). */
@Composable
fun DesktopPodcastList(
    shows: List<Feed>,
    emptyLabel: String,
    modifier: Modifier = Modifier,
) {
    if (shows.isEmpty()) {
        Text(
            text = emptyLabel,
            style = MaterialTheme.typography.bodyLarge,
            modifier = modifier.fillMaxSize().padding(16.dp),
        )
        return
    }
    LazyColumn(modifier = modifier.fillMaxSize()) {
        items(shows, key = { it.id }) { show ->
            ListItem(
                headlineContent = { Text(show.title) },
                supportingContent = { Text(show.url) },
            )
        }
    }
}