package org.aetherfeed.app.booru

import org.aetherfeed.app.domain.BooruPost
import org.aetherfeed.shared.domain.booru.imageUrl as sharedImageUrl
import org.aetherfeed.shared.domain.booru.saveFileName as sharedSaveFileName

typealias BooruImageSize = org.aetherfeed.shared.domain.booru.BooruImageSize

fun BooruPost.imageUrl(size: BooruImageSize): String? = sharedImageUrl(size)

fun saveFileName(post: BooruPost): String = sharedSaveFileName(post)
