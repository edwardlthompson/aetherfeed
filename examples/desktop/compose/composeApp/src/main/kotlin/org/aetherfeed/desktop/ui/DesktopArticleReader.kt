package org.aetherfeed.desktop.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.aetherfeed.desktop.remote.RemoteBridge
import org.aetherfeed.shared.domain.Article
import org.aetherfeed.shared.domain.ReaderSettings
import org.aetherfeed.shared.domain.net.TextFetch
import org.aetherfeed.shared.domain.net.TextFetcher
import org.aetherfeed.shared.domain.news.HtmlText
import org.aetherfeed.shared.domain.news.ReaderBlock
import org.aetherfeed.shared.domain.news.ReaderDisplay

/** Plain-text body of a news article for the in-app reader. */
fun readerBodyText(article: Article): String = HtmlText.toPlainText(article.summary)

/** Returns (previous, next) articles around [currentId] in the visible list. */
fun articleNeighbors(articles: List<Article>, currentId: String): Pair<Article?, Article?> {
    val index = articles.indexOfFirst { it.id == currentId }
    if (index < 0) return null to null
    return articles.getOrNull(index - 1) to articles.getOrNull(index + 1)
}

/**
 * In-app article reader. Fetches the article page, turns it into reading blocks and
 * shows them in a centered column. Falls back to the feed summary when the page is
 * unavailable, and to a hint when the feed supplies no text at all.
 */
@Composable
fun DesktopArticleReader(
    article: Article,
    settings: ReaderSettings,
    onBack: () -> Unit,
    onOpenLink: () -> Unit,
    onPrev: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var pageHtml by remember(article.id) { mutableStateOf<String?>(null) }
    var pageLoaded by remember(article.id) { mutableStateOf(false) }

    LaunchedEffect(article.id) {
        val fetched = withContext(Dispatchers.IO) {
            (TextFetcher.fetch(article.url) as? TextFetch.Ok)?.text
        }
        pageHtml = fetched
        pageLoaded = true
    }

    val showPhotos = settings.imagePolicy.allowImages(online = true, wifi = true)
    val shown = remember(pageHtml, article.id, showPhotos) {
        ReaderDisplay.build(pageHtml, article.summary, article.url, showPhotos)
    }

    SideEffect {
        RemoteBridge.readerBlocks = shown.blocks.size
        RemoteBridge.readerPhotos = shown.blocks.count { it is ReaderBlock.Photo }
    }

    DisposableEffect(Unit) {
        onDispose {
            RemoteBridge.readerBlocks = 0
            RemoteBridge.readerPhotos = 0
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onBack) { Text("Back") }
            TextButton(onClick = { onPrev?.invoke() }, enabled = onPrev != null) { Text("Prev") }
            TextButton(onClick = { onNext?.invoke() }, enabled = onNext != null) { Text("Next") }
            Spacer(modifier = Modifier.weight(1f))
            Button(onClick = onOpenLink) { Text("Open link") }
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                shown.blocks.isEmpty() && !pageLoaded -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                shown.blocks.isEmpty() && pageLoaded -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "This feed item has no text. Use Open link to read it on the site.",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }

                else -> DesktopReaderContent(
                    title = article.title,
                    article = shown,
                    referer = article.url,
                    bodyScale = settings.bodyScale,
                )
            }
        }
    }
}
