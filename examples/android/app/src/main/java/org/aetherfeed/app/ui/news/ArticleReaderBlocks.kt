package org.aetherfeed.app.ui.news

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.aetherfeed.app.R
import org.aetherfeed.app.domain.Article
import org.aetherfeed.app.news.ReaderMode
import org.aetherfeed.app.remote.ReaderRemoteView
import org.aetherfeed.app.remote.RemoteBridge
import org.aetherfeed.app.ui.theme.SpacingLg
import org.aetherfeed.app.ui.theme.SpacingMd
import org.aetherfeed.shared.domain.news.ReaderBlock
import org.aetherfeed.shared.domain.news.ReaderDisplay

@Composable
fun ReaderModeBar(
    mode: ReaderMode,
    onMode: (ReaderMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    androidx.compose.foundation.layout.Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = SpacingMd).testTag("reader-mode-bar"),
        horizontalArrangement = Arrangement.spacedBy(SpacingMd),
    ) {
        ReaderMode.entries.forEach { entry ->
            FilterChip(
                selected = mode == entry,
                onClick = { onMode(entry) },
                label = { Text(stringResource(modeLabel(entry))) },
                modifier = Modifier.testTag("reader-mode-${entry.name.lowercase()}"),
            )
        }
    }
}

@Composable
fun ArticleReaderBlocks(
    article: Article,
    pageHtml: String?,
    pageLoaded: Boolean = pageHtml != null,
    mode: ReaderMode,
    showImages: Boolean,
    bodyScale: Float,
    modifier: Modifier = Modifier,
) {
    val result =
        remember(pageHtml, article.id, mode, showImages) {
            ReaderDisplay.build(
                pageHtml,
                if (mode == ReaderMode.READING) article.summary else null,
                article.url,
                showImages,
            )
        }
    val loading = !pageLoaded && result.blocks.isEmpty() && mode != ReaderMode.WEB

    SideEffect {
        RemoteBridge.readerView =
            ReaderRemoteView(
                open = true,
                mode = mode.name,
                title = article.title,
                blocks = result.blocks.size,
                photos = result.blocks.count { it is ReaderBlock.Photo },
            )
    }
    DisposableEffect(Unit) {
        onDispose { RemoteBridge.readerView = ReaderRemoteView() }
    }

    Box(modifier = modifier.fillMaxSize().testTag("article-reader-blocks")) {
        when {
            loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            result.blocks.isEmpty() ->
                Text(
                    text = stringResource(R.string.feed_reader_empty),
                    modifier = Modifier.padding(SpacingMd),
                )
            else ->
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(
                        modifier =
                            Modifier.widthIn(max = 680.dp)
                                .fillMaxWidth()
                                .padding(horizontal = SpacingMd, vertical = SpacingLg),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = article.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("reader-title"),
                        )
                        result.blocks.forEach { block ->
                            when (block) {
                                is ReaderBlock.Heading ->
                                    Text(
                                        text = block.text,
                                        style =
                                            if (block.level <= 2) {
                                                MaterialTheme.typography.titleLarge
                                            } else {
                                                MaterialTheme.typography.titleMedium
                                            },
                                        fontWeight = FontWeight.SemiBold,
                                        modifier =
                                            Modifier.padding(top = 8.dp).testTag("reader-heading"),
                                    )
                                is ReaderBlock.Paragraph ->
                                    Text(
                                        text = block.text,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontSize = (17 * bodyScale).sp,
                                        lineHeight = (17 * bodyScale * 1.6f).sp,
                                        modifier = Modifier.testTag("reader-paragraph"),
                                    )
                                is ReaderBlock.Quote ->
                                    Row(
                                        modifier =
                                            Modifier.height(IntrinsicSize.Min).testTag("reader-quote"),
                                    ) {
                                        Box(
                                            modifier =
                                                Modifier.width(3.dp)
                                                    .fillMaxHeight()
                                                    .background(MaterialTheme.colorScheme.primary),
                                        )
                                        Text(
                                            text = block.text,
                                            fontStyle = FontStyle.Italic,
                                            modifier = Modifier.padding(start = 12.dp),
                                        )
                                    }
                                is ReaderBlock.Photo ->
                                    ReaderPhoto(photo = block, referer = article.url)
                            }
                        }
                    }
                }
        }
    }
}

internal fun modeLabel(mode: ReaderMode): Int =
    when (mode) {
        ReaderMode.READING -> R.string.feed_reader_mode_reading
        ReaderMode.FULL -> R.string.feed_reader_mode_full
        ReaderMode.WEB -> R.string.feed_reader_mode_web
    }
