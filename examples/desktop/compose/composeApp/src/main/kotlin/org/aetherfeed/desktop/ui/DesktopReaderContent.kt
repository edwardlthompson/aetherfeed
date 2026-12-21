package org.aetherfeed.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.aetherfeed.desktop.images.DesktopRemoteImage
import org.aetherfeed.shared.domain.news.ReaderArticle
import org.aetherfeed.shared.domain.news.ReaderBlock

/**
 * Shared-width reading column used by the desktop reader. The scroll lives on the
 * full-width column so the side margins still scroll with the content.
 */
@Composable
fun DesktopReaderContent(
    title: String,
    article: ReaderArticle,
    referer: String,
    bodyScale: Float,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            for (block in article.blocks) {
                when (block) {
                    is ReaderBlock.Heading -> Text(
                        text = block.text,
                        style = if (block.level == 2) {
                            MaterialTheme.typography.titleLarge
                        } else {
                            MaterialTheme.typography.titleMedium
                        },
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 8.dp),
                    )

                    is ReaderBlock.Paragraph -> {
                        val size = 17 * bodyScale
                        Text(
                            text = block.text,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = size.sp,
                                lineHeight = (size * 1.6f).sp,
                            ),
                        )
                    }

                    is ReaderBlock.Quote -> Row(
                        modifier = Modifier.height(IntrinsicSize.Min),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.primary),
                        )
                        Text(
                            text = block.text,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontStyle = FontStyle.Italic,
                            ),
                            modifier = Modifier.padding(start = 12.dp),
                        )
                    }

                    is ReaderBlock.Photo -> Column {
                        DesktopRemoteImage(
                            url = block.url,
                            referer = referer,
                            maxEdge = 1600,
                            contentDescription = block.alt,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp)),
                        )
                        val caption = block.caption
                        if (caption != null) {
                            Text(
                                text = caption,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
