package org.aetherfeed.shared.domain

import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NewsHttpTest {

    @Test
    fun budgetAllowsTwelveThenRejects() {
        var now = 0L
        val budget = NewsFetchBudget(capacity = 12, windowMs = 12_000, clock = { now })
        repeat(12) { assertTrue(budget.tryAcquire(), "fetch ${it + 1} should be inside budget") }
        assertFalse(budget.tryAcquire(), "13th fetch inside window must be throttled")
    }

    @Test
    fun budgetResetsAfterWindowElapses() {
        var now = 0L
        val budget = NewsFetchBudget(capacity = 2, windowMs = 12_000, clock = { now })
        assertTrue(budget.tryAcquire())
        assertTrue(budget.tryAcquire())
        assertFalse(budget.tryAcquire())
        now = 12_001
        assertTrue(budget.tryAcquire(), "fetch budget renews after 12s window")
    }

    @Test
    fun constantsStayLocked() {
        assertEquals(12_000L, NEWS_HTTP_TIMEOUT_MS)
        assertEquals("AetherFeed/1", NEWS_HTTP_USER_AGENT)
        assertEquals(12, NEWS_HTTP_FEED_CAP)
    }

    @Test
    fun clientRejectsBudgetExhaustionBeforeAnyConnection() {
        val budget = NewsFetchBudget(capacity = 1, windowMs = 60_000)
        val client = JdkNewsHttpClient(budget)
        assertTrue(budget.tryAcquire())
        val thrown = runCatching { client.fetch("https://example.invalid/feed.xml") }
        assertTrue(thrown.isFailure)
        assertEquals(IOException::class, thrown.exceptionOrNull()!!::class)
    }
}