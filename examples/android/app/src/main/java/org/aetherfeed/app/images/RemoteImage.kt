package org.aetherfeed.app.images

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.aetherfeed.app.R

@Composable
fun RemoteImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    maxEdge: Int = 1024,
    referer: String? = null,
) {
    var result by remember(url, maxEdge) { mutableStateOf<ImageResult?>(null) }
    LaunchedEffect(url, maxEdge, referer) {
        result = if (url.isNullOrBlank()) {
            ImageResult.Failed("no address")
        } else {
            AndroidImageLoader.load(url, referer, maxEdge)
        }
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        when (val current = result) {
            null -> CircularProgressIndicator(
                Modifier.size(24.dp),
                strokeWidth = 2.dp,
            )
            is ImageResult.Failed -> Text(
                text = stringResource(R.string.media_unavailable),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("remote-img-failed"),
            )
            is ImageResult.Ready -> Image(
                bitmap = current.bitmap.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize().testTag("remote-img"),
            )
        }
    }
}
