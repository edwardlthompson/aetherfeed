package org.aetherfeed.app.ui.booru

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import org.aetherfeed.app.R
import org.aetherfeed.app.booru.BooruImageSize
import org.aetherfeed.app.booru.imageUrl
import org.aetherfeed.app.booru.saveFileName
import org.aetherfeed.app.domain.BooruPost
import org.aetherfeed.app.images.RemoteImage
import org.aetherfeed.app.news.ArticleOpen
import org.aetherfeed.app.ui.theme.SpacingMd
import org.aetherfeed.app.ui.theme.SpacingSm

@Composable
internal fun BooruPostDetail(
    post: BooruPost,
    posts: List<BooruPost>,
    currentIndex: Int,
    starred: Boolean,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onToggleStar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val label = stringResource(R.string.booru_post_label, post.remoteId)
    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("booru-detail")
            .padding(SpacingMd)
            .pointerInput(Unit) {
                var offsetX = 0f
                detectHorizontalDragGestures(
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        offsetX += dragAmount
                    },
                    onDragEnd = {
                        if (offsetX > 50 && currentIndex < posts.lastIndex) {
                            onNext()
                        } else if (offsetX < -50 && currentIndex > 0) {
                            onPrev()
                        }
                        offsetX = 0f
                    },
                )
            },
    ) {
        ListItem(
            leadingContent = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("booru-back"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.booru_back_cd),
                    )
                }
            },
            headlineContent = {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            trailingContent = {
                IconButton(
                    onClick = onToggleStar,
                    modifier = Modifier.testTag("booru-detail-star"),
                ) {
                    Icon(
                        imageVector = if (starred) Icons.Filled.Star else Icons.Outlined.Star,
                        contentDescription = stringResource(
                            if (starred) R.string.booru_star_remove_cd else R.string.booru_star_add_cd,
                        ),
                    )
                }
            },
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            RemoteImage(
                url = post.imageUrl(BooruImageSize.Detail),
                contentDescription = label,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
                maxEdge = 2048,
            )
        }
        Text(
            text = stringResource(R.string.booru_detail_tags_heading),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(top = SpacingSm),
        )
        Text(
            text = post.tags.joinToString(" "),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 4,
            modifier = Modifier
                .padding(top = SpacingSm)
                .testTag("booru-detail-tags"),
        )
        // Position indicator
        Text(
            text = stringResource(R.string.booru_gallery_position, currentIndex + 1, posts.size),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier
                .padding(top = SpacingSm)
                .testTag("booru-position"),
        )
        Row(
            modifier = Modifier.padding(top = SpacingSm),
            horizontalArrangement = Arrangement.spacedBy(SpacingSm),
        ) {
            Button(
                onClick = onPrev,
                enabled = currentIndex > 0,
                modifier = Modifier.testTag("booru-prev"),
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                Text(stringResource(R.string.booru_prev_cd))
            }
            Button(
                onClick = onNext,
                enabled = currentIndex < posts.lastIndex,
                modifier = Modifier.testTag("booru-next"),
            ) {
                Text(stringResource(R.string.booru_next_cd))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, null)
            }
        }
        Row(
            modifier = Modifier.padding(top = SpacingSm),
            horizontalArrangement = Arrangement.spacedBy(SpacingSm),
        ) {
            Button(
                onClick = { ArticleOpen.openBrowser(context, post.fileUrl) },
                modifier = Modifier.testTag("booru-open-original"),
            ) {
                Text(stringResource(R.string.booru_open_original))
            }
            Button(
                onClick = { savePost(context, post) },
                modifier = Modifier.testTag("booru-save"),
            ) {
                Text(stringResource(R.string.booru_save))
            }
        }
    }
}

private fun savePost(context: Context, post: BooruPost) {
    val name = saveFileName(post)
    val request = DownloadManager.Request(Uri.parse(post.fileUrl))
        .setTitle(name)
        .setNotificationVisibility(
            DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED,
        )
        .setDestinationInExternalPublicDir(
            Environment.DIRECTORY_PICTURES,
            "AetherFeed/$name",
        )
    runCatching {
        context.getSystemService(DownloadManager::class.java).enqueue(request)
    }
    Toast.makeText(context, R.string.booru_saving, Toast.LENGTH_SHORT).show()
}
