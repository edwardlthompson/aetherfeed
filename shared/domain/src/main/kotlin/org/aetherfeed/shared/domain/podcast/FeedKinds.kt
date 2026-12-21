package org.aetherfeed.shared.domain.podcast

import org.aetherfeed.shared.domain.ModuleKind
import org.aetherfeed.shared.domain.news.FeedDocument

/**
 * If the raw feed text contains an audio enclosure (looksLikePodcast),
 * changes the kind of every feed in the document to Podcast, otherwise returns
 * the document unchanged.
 */
fun withPodcastKind(doc: FeedDocument, rawText: String): FeedDocument =
    if (looksLikePodcast(rawText)) {
        doc.copy(feeds = doc.feeds.map { it.copy(kind = ModuleKind.Podcast) })
    } else {
        doc
    }