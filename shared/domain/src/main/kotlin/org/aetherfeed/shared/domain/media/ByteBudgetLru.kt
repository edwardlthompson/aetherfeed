package org.aetherfeed.shared.domain.media

class ByteBudgetLru<K : Any, V : Any>(
    private val maxBytes: Long,
    private val weigh: (V) -> Int,
) {
    private val map = LinkedHashMap<K, V>(16, 0.75f, true)
    private var total = 0L

    private fun weight(value: V): Long = weigh(value).coerceAtLeast(0).toLong()

    @Synchronized
    fun get(key: K): V? = map[key]

    @Synchronized
    fun put(key: K, value: V) {
        val old = map.remove(key)
        if (old !== null) {
            total -= weight(old)
        }
        val w = weight(value)
        if (w > maxBytes) return
        map[key] = value
        total += w
        while (total > maxBytes) {
            val eldest = map.entries.iterator().next()
            val evicted = map.remove(eldest.key)
            if (evicted != null) total -= weight(evicted)
        }
    }

    @Synchronized
    fun remove(key: K) {
        val old = map.remove(key) ?: return
        total -= weight(old)
    }

    @Synchronized
    fun clear() {
        map.clear()
        total = 0L
    }

    val size: Int
        @Synchronized get() = map.size

    val bytes: Long
        @Synchronized get() = total
}
