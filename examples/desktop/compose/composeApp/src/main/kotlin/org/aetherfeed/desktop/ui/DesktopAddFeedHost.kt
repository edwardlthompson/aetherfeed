package org.aetherfeed.desktop.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.aetherfeed.desktop.feeds.DesktopFeedImport

@Composable
internal fun DesktopAppState.AddFeedHost() {
    if (showAddFeed) {
        AddFeedDialog(
            onDismiss = { showAddFeed = false },
            onConfirm = { url, title, kind ->
                showAddFeed = false
                booruSaveScope.launch {
                    val result = withContext(Dispatchers.IO) { DesktopFeedImport.add(url, title, kind) }
                    val feed = result.feed
                    if (feed != null) {
                        vaultManager.upsertFeed(feed)
                        result.articles.forEach { vaultManager.upsertArticle(it) }
                        newsArticles = vaultManager.loadArticles()
                        allFeeds = vaultManager.loadFeeds()
                    }
                    snackbarHostState.showSnackbar(result.message)
                }
            },
        )
    }
}
