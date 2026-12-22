package org.aetherfeed.app.sync

import kotlinx.coroutines.runBlocking
import org.aetherfeed.app.feedChangeHandler
import org.junit.Assert.assertEquals
import org.junit.Test

class FeedChangeHandlerTest {
    @Test
    fun feedChangePublishesToPoolThenSyncsLan() =
        runBlocking {
            val calls = mutableListOf<String>()
            val notifier = FeedChangeNotifier()
            notifier.listener =
                feedChangeHandler(
                    publishToPool = { calls += "pool" },
                    syncLan = { calls += "lan" },
                )
            notifier.notifyChanged()
            assertEquals(listOf("pool", "lan"), calls)
        }

    @Test
    fun suppressedChangesDoNotTriggerSync() =
        runBlocking {
            val calls = mutableListOf<String>()
            val notifier = FeedChangeNotifier()
            notifier.listener =
                feedChangeHandler(
                    publishToPool = { calls += "pool" },
                    syncLan = { calls += "lan" },
                )
            notifier.suppress { notifier.notifyChanged() }
            assertEquals(emptyList<String>(), calls)
        }
}
