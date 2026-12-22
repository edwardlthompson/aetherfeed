package org.aetherfeed.app.ui.news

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import org.aetherfeed.app.R
import org.aetherfeed.app.domain.Article
import org.aetherfeed.app.news.ArticleOpen
import org.aetherfeed.app.news.ArticleTarget
import org.aetherfeed.app.news.ReaderSettings
import org.aetherfeed.app.ui.theme.SpacingMd
import org.aetherfeed.app.ui.theme.starTint
import org.aetherfeed.app.images.RemoteImage
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import org.aetherfeed.shared.domain.news.HtmlText

/**
 * Scrollable article list for the news screen. Opening an article calls [onArticleOpen];
 * in launcher mode it also hands the article to [onOpenInReader], otherwise it opens the browser.
 */
@Composable
internal fun NewsArticleList(
    visible: List<Article>,
    starredIds: Set<String>,
    unreadIds: Set<String>,
    readerSettings: ReaderSettings,
    onArticleOpen: (Article) -> Unit,
    onToggleStar: (Article) -> Unit,
    onOpenInReader: (Article) -> Unit,
) {
    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("news-list"),
    ) {
        items(visible, key = { it.id }) { article ->
            val starred = starredIds.contains(article.id)
            val unread = unreadIds.contains(article.id)
            ListItem(
                modifier = Modifier
                    .testTag("news-article-${article.id}")
                    .clickable {
                        onArticleOpen(article)
                        if (readerSettings.target == ArticleTarget.LAUNCHER) {
                            onOpenInReader(article)
                        } else {
                            ArticleOpen.openBrowser(context, article.url)
                        }
                    },
                headlineContent = {
                    Text(
                        text = article.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (unread) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                },
                supportingContent = article.summary?.let { summary ->
                    val plain = HtmlText.toPlainText(summary)
                    if (plain.isNotEmpty()) {
                        {
                            Text(
                                text = plain,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 2,
                            )
                        }
                    } else {
                        null
                    }
                },
                leadingContent = if (unread || article.imageUrl != null) {
                    {
                        androidx.compose.foundation.layout.Row(
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        ) {
                            if (unread) {
                                Text(
                                    text = stringResource(R.string.news_unread_marker),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(end = SpacingMd),
                                )
                            }
                            if (article.imageUrl != null) {
                                RemoteImage(
                                    url = article.imageUrl,
                                    contentDescription = null,
                                    maxEdge = 256,
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .testTag("news-thumb-${article.id}"),
                                )
                            }
                        }
                    }
                } else {
                    null
                },
                trailingContent = {
                    IconButton(
                        onClick = { onToggleStar(article) },
                        modifier = Modifier.testTag("news-star-${article.id}"),
                    ) {
                        Icon(
                            imageVector = if (starred) Icons.Filled.Star else Icons.Outlined.Star,
                            contentDescription = stringResource(
                                if (starred) R.string.news_star_remove_cd else R.string.news_star_add_cd,
                            ),
                            tint = starTint(starred),
                        )
                    }
                },
            )
        }
    }
}
