package org.aetherfeed.app.news

import android.content.Context
import android.util.Log
import kotlinx.coroutines.runBlocking
import org.aetherfeed.shared.domain.Feed
import org.aetherfeed.shared.domain.ModuleKind
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/**
 * Utility to populate a fresh Android install with sample fixtures from the assets/scripts folder.
 */
object SampleFeedImporter {
    private const val TAG = "SampleImporter"

    /**
     * Load sample fixtures from assets.
     */
    private val SAMPLE_FIXTURES = listOf(
        Triple("Sample RSS", "news_rss.xml", ModuleKind.News),
        Triple("Sample Atom", "news_atom.xml", ModuleKind.News),
        Triple("Sample JSON", "news_json.json", ModuleKind.News),
        Triple("Sample Podcast", "podcast_rss.xml", ModuleKind.Podcast),
    )

    fun importAll(context: Context, newsRepository: NewsRepository) {
        Log.i(TAG, "Importing sample fixtures from assets...")
        runBlocking {
            SAMPLE_FIXTURES.forEachIndexed { index, triple ->
                val (title, fixtureName, kind) = triple
                try {
                    Log.d(TAG, "Loading $title from $fixtureName")
                    val assetManager = context.assets
                    val content = assetManager.open("fixtures/$fixtureName").use { input ->
                        BufferedReader(InputStreamReader(input)).readText()
                    }
                    
                    val url = "asset://$fixtureName"
                    val doc = parseFeed(content.toByteArray(Charsets.UTF_8), "application/rss+xml", url)
                    val feed = Feed(
                        id = UUID.randomUUID().toString(),
                        title = title,
                        url = url,
                        kind = kind,
                        updatedAt = System.currentTimeMillis()
                    )
                    
                    // Subscribe and optionally store articles
                    newsRepository.subscribe(feed)
                    Log.i(TAG, "✓ $title: ${doc.articles.size} articles parsed")
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to import $title", e)
                }
            }
        }
        Log.i(TAG, "Sample import complete.")
    }
}
