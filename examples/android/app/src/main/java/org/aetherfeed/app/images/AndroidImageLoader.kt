package org.aetherfeed.app.images

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.aetherfeed.shared.domain.media.ByteBudgetLru
import org.aetherfeed.shared.domain.media.ImageFetch
import org.aetherfeed.shared.domain.media.ImageFetcher
import org.aetherfeed.shared.domain.media.ImageStats

sealed interface ImageResult {
    class Ready(val bitmap: Bitmap) : ImageResult
    data class Failed(val reason: String) : ImageResult
}

object AndroidImageLoader {
    private const val CACHE_BYTES = 64L * 1024L * 1024L
    private val cache =
        ByteBudgetLru<String, Bitmap>(CACHE_BYTES) { it.allocationByteCount }

    suspend fun load(url: String, referer: String? = null, maxEdge: Int = 1024): ImageResult =
        withContext(Dispatchers.IO) {
            val key = "$maxEdge|$url"
            cache.get(key)?.let { return@withContext ImageResult.Ready(it) }
            ImageStats.started()
            var finished = false
            try {
                val result = fetchAndDecode(url, referer, maxEdge, key)
                ImageStats.finished(
                    result is ImageResult.Ready,
                    (result as? ImageResult.Failed)?.reason,
                )
                finished = true
                result
            } finally {
                if (!finished) ImageStats.finished(false)
            }
        }

    private fun fetchAndDecode(
        url: String,
        referer: String?,
        maxEdge: Int,
        key: String,
    ): ImageResult = when (val fetched = ImageFetcher.fetch(url, referer)) {
        is ImageFetch.Failed -> ImageResult.Failed(fetched.reason)
        is ImageFetch.Ok -> {
            val bytes = fetched.bytes
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val options = BitmapFactory.Options().apply {
                inSampleSize = ImageSampling.sampleSize(bounds.outWidth, bounds.outHeight, maxEdge)
            }
            try {
                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
                    ?: return ImageResult.Failed("could not decode")
                cache.put(key, bitmap)
                ImageResult.Ready(bitmap)
            } catch (_: OutOfMemoryError) {
                cache.clear()
                ImageResult.Failed("too big to decode")
            }
        }
    }
}
