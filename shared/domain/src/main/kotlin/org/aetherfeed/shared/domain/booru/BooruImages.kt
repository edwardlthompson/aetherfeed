package org.aetherfeed.shared.domain.booru

import org.aetherfeed.shared.domain.BooruPost

enum class BooruImageSize { Thumb, Detail }

private fun usable(value: String?): String? = value?.trim()?.takeIf { it.isNotEmpty() }

fun BooruPost.imageUrl(size: BooruImageSize): String? =
    when (size) {
        BooruImageSize.Thumb ->
            usable(previewUrl) ?: usable(sampleUrl) ?: usable(fileUrl)
        BooruImageSize.Detail ->
            usable(sampleUrl) ?: usable(fileUrl) ?: usable(previewUrl)
    }

private val SAFE_BASE = Regex("[^A-Za-z0-9._-]")

private val VALID_EXT = Regex("[A-Za-z0-9]{2,5}")

fun saveFileName(post: BooruPost): String {
    val base = (post.sourceId + "-" + post.remoteId).replace(SAFE_BASE, "_")
    val address = post.fileUrl.substringBefore("?").substringBefore("#")
    val lastSegment = address.substringAfterLast('/')
    val ext = lastSegment.substringAfterLast('.', "")
    val safeExt = if (VALID_EXT.matches(ext)) ext.lowercase() else "jpg"
    return "$base.$safeExt"
}
