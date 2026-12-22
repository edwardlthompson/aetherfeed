package org.aetherfeed.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Bright, high-contrast yellow for a starred item (readable on light and dark surfaces). */
val StarYellow = Color(0xFFFFD600)

/** Starred = bright yellow; unstarred = full-contrast onSurface so the outline stays visible. */
@Composable
fun starTint(starred: Boolean): Color =
    if (starred) StarYellow else MaterialTheme.colorScheme.onSurface
