package org.aetherfeed.app.ui.news

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.aetherfeed.app.R
import org.aetherfeed.app.images.AndroidImageLoader
import org.aetherfeed.app.images.ImageResult
import org.aetherfeed.shared.domain.news.ReaderBlock

@Composable
fun ReaderPhoto(
    photo: ReaderBlock.Photo,
    referer: String,
    modifier: Modifier = Modifier,
) {
    var result by remember(photo.url) { mutableStateOf<ImageResult?>(null) }
    LaunchedEffect(photo.url) {
        result = AndroidImageLoader.load(photo.url, referer, 1600)
    }
    Column(modifier = modifier) {
        when (val current = result) {
            null ->
                Box(
                    modifier =
                        Modifier.fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            is ImageResult.Ready ->
                Image(
                    bitmap = current.bitmap.asImageBitmap(),
                    contentDescription = photo.alt,
                    contentScale = ContentScale.FillWidth,
                    modifier =
                        Modifier.fillMaxWidth()
                            .aspectRatio(current.bitmap.width.toFloat() / current.bitmap.height)
                            .clip(RoundedCornerShape(8.dp))
                            .testTag("reader-photo"),
                )
            is ImageResult.Failed ->
                Text(
                    text = stringResource(R.string.media_unavailable),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("reader-photo-failed"),
                )
        }
        photo.caption?.let { caption ->
            Text(
                text = caption,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("reader-photo-caption"),
            )
        }
    }
}
