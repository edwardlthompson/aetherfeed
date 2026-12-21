package org.aetherfeed.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.aetherfeed.desktop.images.DesktopRemoteImage
import org.aetherfeed.shared.domain.BooruPost
import org.aetherfeed.shared.domain.booru.BooruImageSize
import org.aetherfeed.shared.domain.booru.imageUrl
import org.aetherfeed.shared.domain.browse.ContentFilter
import org.aetherfeed.shared.domain.browse.SortOrder

@Composable
private fun StarButton(
    post: BooruPost,
    starred: Boolean,
    onToggleStar: (BooruPost) -> Unit,
    modifier: Modifier = Modifier,
    darkCircle: Boolean = false,
) {
    IconButton(
        onClick = { onToggleStar(post) },
        modifier = modifier.then(
            if (darkCircle) {
                Modifier.background(Color.Black.copy(alpha = 0.45f), CircleShape)
            } else {
                Modifier
            },
        ),
    ) {
        Icon(
            imageVector = if (starred) Icons.Filled.Star else Icons.Outlined.Star,
            contentDescription = if (starred) "Remove star" else "Add star",
            tint = if (starred) MaterialTheme.colorScheme.primary else Color.White,
        )
    }
}

@Composable
fun DesktopBooruScreen(
    posts: List<BooruPost>,
    loading: Boolean,
    failure: String,
    starredIds: Set<String>,
    selected: BooruPost?,
    saveStatus: String,
    onSelect: (BooruPost?) -> Unit,
    onToggleStar: (BooruPost) -> Unit,
    onSave: (BooruPost) -> Unit,
    onOpenOriginal: (BooruPost) -> Unit,
    selectedTag: String = "",
    onSelectTag: (String) -> Unit = {},
    unreadOnly: Boolean = false,
    onUnreadOnly: (Boolean) -> Unit = {},
    sort: SortOrder = SortOrder.Newest,
    onSort: (SortOrder) -> Unit = {},
    viewedIds: Set<String> = emptySet(),
    modifier: Modifier = Modifier,
) {
    val current = selected
    if (current == null) {
        val tagNodes = ContentFilter.booruTagTree(posts = posts, starredIds = starredIds)
        val visiblePosts =
            DesktopBrowseLogic.filterBooruPosts(
                posts = posts,
                nodeId = selectedTag,
                unreadOnly = unreadOnly,
                sort = sort,
                starredIds = starredIds,
                viewedIds = viewedIds,
            )
        DesktopBrowseBar(
            nodes = tagNodes,
            selectedId = selectedTag,
            onSelect = onSelectTag,
            unreadOnly = unreadOnly,
            onUnreadOnly = onUnreadOnly,
            sort = sort,
            onSort = onSort,
            unreadLabel = "Unviewed only",
            modifier = modifier.fillMaxSize(),
        ) {
            if (visiblePosts.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (loading) {
                            CircularProgressIndicator()
                        } else {
                            Text("No posts loaded.", style = MaterialTheme.typography.bodyLarge)
                            if (failure.isNotBlank()) {
                                Text(
                                    text = failure,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(150.dp),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(visiblePosts, key = { it.id }) { post ->
                        Column(Modifier.fillMaxWidth().clickable { onSelect(post) }) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.8f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                            ) {
                                val url = post.imageUrl(BooruImageSize.Thumb)
                                if (url != null) {
                                    DesktopRemoteImage(
                                        url = url,
                                        referer = null,
                                        maxEdge = 480,
                                        contentDescription = "Post ${post.remoteId}",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop,
                                        fill = true,
                                    )
                                }
                                StarButton(
                                    post = post,
                                    starred = post.id in starredIds,
                                    onToggleStar = onToggleStar,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(32.dp),
                                    darkCircle = true,
                                )
                            }
                            Text(
                                text = post.tags.take(3).joinToString(", "),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
        return
    }

    Column(modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { onSelect(null) }) { Text("Back") }
            Text(
                text = "Post ${current.remoteId}",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            StarButton(
                post = current,
                starred = current.id in starredIds,
                onToggleStar = onToggleStar,
            )
        }
        Box(Modifier.fillMaxWidth().weight(1f)) {
            val url = current.imageUrl(BooruImageSize.Detail)
            if (url != null) {
                DesktopRemoteImage(
                    url = url,
                    referer = null,
                    maxEdge = 2048,
                    contentDescription = "Post ${current.remoteId}",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                    fill = true,
                )
            }
        }
        Text("Tags", style = MaterialTheme.typography.labelLarge)
        Text(
            text = current.tags.joinToString(" "),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 4,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = { onOpenOriginal(current) }) { Text("Open original") }
            Button(onClick = { onSave(current) }) { Text("Save") }
            if (saveStatus.isNotBlank()) {
                Text(
                    text = saveStatus,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
        }
    }
}
