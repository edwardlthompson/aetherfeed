package org.aetherfeed.desktop.images

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.aetherfeed.shared.domain.media.ByteBudgetLru
import org.aetherfeed.shared.domain.media.ImageFetch
import org.aetherfeed.shared.domain.media.ImageFetcher
import org.aetherfeed.shared.domain.media.ImageStats
import org.jetbrains.skia.FilterMipmap
import org.jetbrains.skia.FilterMode
import org.jetbrains.skia.Image
import org.jetbrains.skia.MipmapMode
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Rect
import org.jetbrains.skia.Surface

sealed interface DesktopImageResult {
    class Ready(val bitmap: ImageBitmap) : DesktopImageResult
    data class Failed(val reason: String) : DesktopImageResult
}

object DesktopImageLoader {
    const val CACHE_BYTES = 64L * 1024L * 1024L

    private val cache = ByteBudgetLru<String, ImageBitmap>(CACHE_BYTES) { bitmap ->
        bitmap.width * bitmap.height * 4
    }

    fun keyFor(url: String, maxEdge: Int): String = "$maxEdge|$url"

    fun decode(bytes: ByteArray, maxEdge: Int): ImageBitmap? = runCatching {
        val decoded = Image.makeFromEncoded(bytes)
        val width = decoded.width
        val height = decoded.height
        val longest = maxOf(width, height)
        if (maxEdge > 0 && longest > maxEdge) {
            val scale = maxEdge.toFloat() / longest.toFloat()
            val targetWidth = (width * scale).toInt().coerceAtLeast(1)
            val targetHeight = (height * scale).toInt().coerceAtLeast(1)
            val surface = Surface.makeRasterN32Premul(targetWidth, targetHeight)
            val sampling = FilterMipmap(FilterMode.LINEAR, MipmapMode.NEAREST)
            surface.canvas.drawImageRect(
                decoded,
                Rect.makeWH(width.toFloat(), height.toFloat()),
                Rect.makeWH(targetWidth.toFloat(), targetHeight.toFloat()),
                sampling,
                Paint(),
                true,
            )
            surface.makeImageSnapshot().toComposeImageBitmap()
        } else {
            decoded.toComposeImageBitmap()
        }
    }.getOrNull()

    fun cached(key: String): ImageBitmap? = cache.get(key)

    fun cachePut(key: String, bitmap: ImageBitmap) {
        cache.put(key, bitmap)
    }

    fun cacheClear() {
        cache.clear()
    }

    suspend fun load(
        url: String,
        referer: String? = null,
        maxEdge: Int = 1600,
    ): DesktopImageResult {
        val key = keyFor(url, maxEdge)
        cached(key)?.let { return DesktopImageResult.Ready(it) }
        ImageStats.started()
        var finished = false
        return try {
            val fetched = withContext(Dispatchers.IO) { ImageFetcher.fetch(url, referer) }
            when (fetched) {
                is ImageFetch.Failed -> {
                    ImageStats.finished(false, fetched.reason)
                    finished = true
                    DesktopImageResult.Failed(fetched.reason)
                }
                is ImageFetch.Ok -> {
                    val bitmap = decode(fetched.bytes, maxEdge)
                    if (bitmap == null) {
                        ImageStats.finished(false, "could not decode")
                        finished = true
                        DesktopImageResult.Failed("could not decode")
                    } else {
                        cachePut(key, bitmap)
                        ImageStats.finished(true)
                        finished = true
                        DesktopImageResult.Ready(bitmap)
                    }
                }
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            if (!finished) {
                ImageStats.finished(false)
                finished = true
            }
            throw e
        } catch (e: Exception) {
            val reason = "error: ${e.javaClass.simpleName}"
            if (!finished) {
                ImageStats.finished(false, reason)
                finished = true
            }
            DesktopImageResult.Failed(reason)
        } finally {
            if (!finished) {
                ImageStats.finished(false)
                finished = true
            }
        }
    }
}

@Composable
fun DesktopRemoteImage(
    url: String,
    referer: String?,
    maxEdge: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.FillWidth,
    fill: Boolean = false,
) {
    val key = DesktopImageLoader.keyFor(url, maxEdge)
    val state = remember(url, maxEdge) {
        mutableStateOf<DesktopImageResult>(
            DesktopImageLoader.cached(key)?.let { DesktopImageResult.Ready(it) }
                ?: DesktopImageResult.Failed(""),
        )
    }
    val result = state.value
    if (result is DesktopImageResult.Failed && result.reason.isEmpty()) {
        LaunchedEffect(url) {
            state.value = DesktopImageLoader.load(url, referer, maxEdge)
        }
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {}
    } else if (result is DesktopImageResult.Failed) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                text = "Photo unavailable",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    } else {
        val bitmap = (result as DesktopImageResult.Ready).bitmap
        val ratio = bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1).toFloat()
        val imageModifier = if (fill) {
            modifier.fillMaxSize()
        } else {
            modifier
                .fillMaxWidth()
                .aspectRatio(ratio)
        }
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = imageModifier,
        )
    }
}
