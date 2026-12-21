package org.aetherfeed.desktop.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

@Composable
internal fun DesktopAppState.NewsPane() {
    val reading = openArticle
    if (reading != null) {
        val (prevArticle, nextArticle) = articleNeighbors(visibleNews, reading.id)
        DesktopArticleReader(
            article = reading,
            settings = readerSettings,
            onBack = { openArticle = null },
            onPrev = prevArticle?.let { target ->
                {
                    vaultManager.markRead(target.id)
                    readIds = vaultManager.loadRead()
                    openArticle = target
                }
            },
            onNext = nextArticle?.let { target ->
                {
                    vaultManager.markRead(target.id)
                    readIds = vaultManager.loadRead()
                    openArticle = target
                }
            },
            onOpenLink = {
                val link = reading.url
                if ((link.startsWith("http://") || link.startsWith("https://")) &&
                    java.awt.Desktop.isDesktopSupported()
                ) {
                    runCatching { java.awt.Desktop.getDesktop().browse(java.net.URI(link)) }
                }
            },
        )
    } else {
        val newsNodes = DesktopBrowseLogic.newsTree(
            feeds = allFeeds,
            articles = newsArticles,
            readIds = readIds,
            starredIds = starredIds,
            unreadOnly = newsUnreadOnly,
        )
        DesktopBrowseBar(
            nodes = newsNodes,
            selectedId = newsNodeId,
            onSelect = { newsNodeId = it },
            unreadOnly = newsUnreadOnly,
            onUnreadOnly = { newsUnreadOnly = it },
            sort = newsSort,
            onSort = { newsSort = it },
            modifier = Modifier.fillMaxSize(),
        ) {
            DesktopNewsList(
                articles = visibleNews, starredIds = starredIds,
                unreadIds = unreadIdsFor(newsArticles, readIds),
                emptyLabel = "News — $unreadTotal unread. Add a feed to get started.",
                onArticleOpen = { article ->
                    vaultManager.markRead(article.id)
                    readIds = vaultManager.loadRead()
                    openArticle = article
                },
                onToggleStar = { article ->
                    vaultManager.toggleStar(article.id)
                    starredIds = vaultManager.loadStars()
                },
            )
        }
    }
}
