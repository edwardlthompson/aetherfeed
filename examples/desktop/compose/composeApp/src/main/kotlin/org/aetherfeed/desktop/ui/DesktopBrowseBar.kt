package org.aetherfeed.desktop.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.aetherfeed.shared.domain.browse.SortOrder
import org.aetherfeed.shared.domain.browse.TreeNode

/** Desktop browse bar: folder/tag tree on the left, unread-only and Newest/Oldest toolbar on top. */
@Composable
fun DesktopBrowseBar(
    nodes: List<TreeNode>,
    selectedId: String,
    onSelect: (String) -> Unit,
    unreadOnly: Boolean,
    onUnreadOnly: (Boolean) -> Unit,
    sort: SortOrder,
    onSort: (SortOrder) -> Unit,
    unreadLabel: String = "Unread only",
    modifier: Modifier = Modifier,
    extraActions: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Row(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier =
                Modifier
                    .width(220.dp)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
        ) {
            nodes.forEach { node ->
                DesktopTreeRows(node = node, selectedId = selectedId, onSelect = onSelect, depth = 0)
            }
        }
        VerticalDivider()
        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { onUnreadOnly(!unreadOnly) },
                    ) {
                        Checkbox(checked = unreadOnly, onCheckedChange = onUnreadOnly)
                        Text(unreadLabel, style = MaterialTheme.typography.bodyMedium)
                    }
                    extraActions?.invoke()
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = sort == SortOrder.Newest,
                        onClick = { onSort(SortOrder.Newest) },
                        label = { Text("Newest") },
                    )
                    FilterChip(
                        selected = sort == SortOrder.Oldest,
                        onClick = { onSort(SortOrder.Oldest) },
                        label = { Text("Oldest") },
                    )
                }
            }
            HorizontalDivider()
            content()
        }
    }
}

@Composable
private fun DesktopTreeRows(
    node: TreeNode,
    selectedId: String,
    onSelect: (String) -> Unit,
    depth: Int,
) {
    val label =
        buildString {
            append(node.label.ifEmpty { "All" })
            if (node.unreadCount > 0) append(" (${node.unreadCount})")
        }
    Text(
        text = label,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style =
            if (node.unreadCount > 0) {
                MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
            } else {
                MaterialTheme.typography.bodyMedium
            },
        color =
            if (selectedId == node.id) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable { onSelect(node.id) }
                .padding(start = (12 * (depth + 1)).dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
    )
    node.children.forEach { child ->
        DesktopTreeRows(node = child, selectedId = selectedId, onSelect = onSelect, depth = depth + 1)
    }
}
