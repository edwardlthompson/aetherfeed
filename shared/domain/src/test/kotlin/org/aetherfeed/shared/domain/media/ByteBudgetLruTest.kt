package org.aetherfeed.shared.domain.media

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ByteBudgetLruTest {

    private fun newCache(budget: Long = 10L) =
        ByteBudgetLru<String, String>(budget) { it.length }

    @Test
    fun putAndGet() {
        val cache = newCache()
        cache.put("a", "aaaa")
        assertEquals("aaaa", cache.get("a"))
        assertEquals(1, cache.size)
        assertEquals(4L, cache.bytes)
    }

    @Test
    fun thirdPutEvictsOldest() {
        val cache = newCache()
        cache.put("a", "aaaa")
        cache.put("b", "bbbb")
        cache.put("c", "cccc")
        assertNull(cache.get("a"))
        assertEquals("bbbb", cache.get("b"))
        assertEquals("cccc", cache.get("c"))
        assertEquals(2, cache.size)
        assertEquals(8L, cache.bytes)
    }

    @Test
    fun hitOnOldestMakesSecondTheVictim() {
        val cache = newCache()
        cache.put("a", "aaaa")
        cache.put("b", "bbbb")
        assertEquals("aaaa", cache.get("a"))
        cache.put("c", "cccc")
        assertEquals("aaaa", cache.get("a"))
        assertNull(cache.get("b"))
        assertEquals("cccc", cache.get("c"))
        assertEquals(8L, cache.bytes)
    }

    @Test
    fun oversizedValueIsNotStoredAndEvictsNothing() {
        val cache = newCache()
        cache.put("a", "aaaa")
        cache.put("b", "bbbb")
        cache.put("huge", "x".repeat(11))
        assertNull(cache.get("huge"))
        assertEquals("aaaa", cache.get("a"))
        assertEquals("bbbb", cache.get("b"))
        assertEquals(2, cache.size)
        assertEquals(8L, cache.bytes)
    }

    @Test
    fun oversizedValueWithSameKeyRemovesOldValue() {
        val cache = newCache()
        cache.put("a", "aaaa")
        cache.put("a", "x".repeat(11))
        assertNull(cache.get("a"))
        assertEquals(0, cache.size)
        assertEquals(0L, cache.bytes)
    }

    @Test
    fun replacingKeyAdjustsBytes() {
        val cache = newCache()
        cache.put("a", "aaaa")
        cache.put("a", "aa")
        assertEquals("aa", cache.get("a"))
        assertEquals(1, cache.size)
        assertEquals(2L, cache.bytes)
    }

    @Test
    fun replaceThenEvictsLeastRecentlyUsed() {
        val cache = newCache()
        cache.put("a", "aaaa")
        cache.put("b", "bbbb")
        cache.put("a", "a".repeat(8))
        assertNull(cache.get("b"))
        assertEquals("a".repeat(8), cache.get("a"))
        assertEquals(8L, cache.bytes)
    }

    @Test
    fun puttingTheSameInstanceTwiceCountsItsWeightOnlyOnce() {
        val cache = newCache()
        val v = "aaaa"
        cache.put("a", v)
        cache.put("a", v)
        assertEquals(1, cache.size)
        assertEquals(4L, cache.bytes)
        cache.put("b", "bbbb")
        assertEquals("aaaa", cache.get("a"))
        assertEquals("bbbb", cache.get("b"))
        assertEquals(8L, cache.bytes)
    }

    @Test
    fun removeAndClear() {
        val cache = newCache()
        cache.put("a", "aaaa")
        cache.put("b", "bbbb")
        cache.remove("a")
        assertNull(cache.get("a"))
        assertEquals(4L, cache.bytes)
        cache.clear()
        assertNull(cache.get("b"))
        assertEquals(0, cache.size)
        assertEquals(0L, cache.bytes)
    }
}
