package org.aetherfeed.app.ui.booru

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.aetherfeed.app.R
import org.aetherfeed.app.browse.BrowsePrefs
import org.aetherfeed.app.browse.ContentFilter
import org.aetherfeed.app.browse.ModuleBrowseState
import org.aetherfeed.app.browse.TreeNode
import org.aetherfeed.app.booru.BooruImageSize
import org.aetherfeed.app.booru.imageUrl
import org.aetherfeed.app.domain.BooruPost
import org.aetherfeed.app.images.RemoteImage
import org.aetherfeed.app.remote.BooruRemoteView
import org.aetherfeed.app.remote.RemoteBridge
import org.aetherfeed.app.ui.browse.ReaderSplit
import org.aetherfeed.app.ui.theme.SpacingMd
import org.aetherfeed.app.ui.theme.SpacingSm

@Composable
fun BooruScreen(
    posts: List<BooruPost>,
    starredIds: Set<String>,
    onToggleStar: (BooruPost) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedIndex by remember { mutableStateOf<Int?>(null) }
    val visiblePosts = remember(posts, starredIds) { posts } // Use filtered list if needed
    val post = selectedIndex?.let { visiblePosts.getOrNull(it) }
    val view = BooruRemoteView(posts = posts.size, detail = post?.remoteId ?: "")
    SideEffect { RemoteBridge.booruView = view }
    val currentIdx = selectedIndex
    if (post != null && currentIdx != null) {
        BooruPostDetail(
            post = post,
            posts = visiblePosts,
            currentIndex = currentIdx,
            starred = starredIds.contains(post.id),
            onBack = { selectedIndex = null },
            onNext = {
                val nextIndex = (currentIdx + 1).coerceAtMost(visiblePosts.lastIndex)
                selectedIndex = nextIndex
            },
            onPrev = {
                val prevIndex = (currentIdx - 1).coerceAtLeast(0)
                selectedIndex = prevIndex
            },
            onToggleStar = { onToggleStar(post) },
            modifier = modifier,
        )
    } else {
        BooruPostGrid(
            posts = posts,
            starredIds = starredIds,
            onPostOpen = { post ->
                val index = visiblePosts.indexOfFirst { it.id == post.id }
                if (index >= 0) selectedIndex = index
            },
            onToggleStar = onToggleStar,
            modifier = modifier,
        )
    }
}

@Composable
private fun BooruPostGrid(
    posts: List<BooruPost>,
    starredIds: Set<String>,
    onPostOpen: (BooruPost) -> Unit,
    onToggleStar: (BooruPost) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val browsePrefs = remember { BrowsePrefs(context) }
    val browse by browsePrefs.moduleState("booru").collectAsState(ModuleBrowseState())
    val unreadOnly = browse.unreadOnly
    val nodeId = browse.nodeId
    val sort = browse.sort
    val starredLabel = stringResource(R.string.filter_starred)
    val tags =
        remember(posts, starredLabel) {
            listOf(TreeNode("", ""), TreeNode("starred", starredLabel)) +
                posts.flatMap { it.tags }.groupingBy { it }.eachCount().entries
                    .sortedByDescending { it.value }
                    .take(12)
                    .map { TreeNode(it.key, it.key) }
        }
    val visible =
        remember(posts, unreadOnly, nodeId, sort, starredIds) {
            ContentFilter.sortBy(
                ContentFilter.apply(
                    posts,
                    unreadOnly = false,
                    starredOnly = nodeId == "starred",
                    inCategory = { nodeId.isEmpty() || nodeId == "starred" || it.tags.contains(nodeId) },
                    isUnread = { true },
                    isStarred = { starredIds.contains(it.id) },
                ),
                sort,
            ) { 0L }
        }
    DisposableEffect(visible) {
        RemoteBridge.onOpen = { index ->
            scope.launch { visible.getOrNull(index)?.let(onPostOpen) }
        }
        onDispose { RemoteBridge.onOpen = null }
    }
    ReaderSplit(
        nodes = tags,
        selectedId = nodeId,
        onSelect = { id -> scope.launch { browsePrefs.setNodeId("booru", id) } },
        unreadOnly = unreadOnly,
        onUnreadOnly = { value -> scope.launch { browsePrefs.setUnreadOnly("booru", value) } },
        unreadLabel = stringResource(R.string.filter_unread),
        sort = sort,
        onSort = { next -> scope.launch { browsePrefs.setSort("booru", next) } },
        modifier = modifier.fillMaxSize(),
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 150.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("booru-grid"),
            contentPadding = PaddingValues(SpacingMd),
            horizontalArrangement = Arrangement.spacedBy(SpacingSm),
            verticalArrangement = Arrangement.spacedBy(SpacingSm),
        ) {
            items(visible, key = { it.id }) { post ->
                val starred = starredIds.contains(post.id)
                val label = stringResource(R.string.booru_post_label, post.remoteId)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("booru-post-${post.id}")
                        .clickable { onPostOpen(post) },
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.8f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        RemoteImage(
                            url = post.imageUrl(BooruImageSize.Thumb),
                            contentDescription = label,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            maxEdge = 480,
                        )
                        IconButton(
                            onClick = { onToggleStar(post) },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(SpacingSm)
                                .size(32.dp)
                                .background(
                                    Color.Black.copy(alpha = 0.45f),
                                    RoundedCornerShape(16.dp),
                                )
                                .testTag("booru-star-${post.id}"),
                        ) {
                            Icon(
                                imageVector = if (starred) Icons.Filled.Star else Icons.Outlined.Star,
                                contentDescription = stringResource(
                                    if (starred) {
                                        R.string.booru_star_remove_cd
                                    } else {
                                        R.string.booru_star_add_cd
                                    },
                                ),
                                tint = if (starred) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.White
                                },
                            )
                        }
                    }
                    Text(
                        text = post.tags.take(3).joinToString(", "),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("booru-tags-${post.id}"),
                    )
                }
            }
        }
    }
}
