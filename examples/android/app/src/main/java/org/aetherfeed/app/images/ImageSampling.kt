package org.aetherfeed.app.images

object ImageSampling {
    fun sampleSize(width: Int, height: Int, maxEdge: Int): Int {
        if (width <= 0 || height <= 0 || maxEdge <= 0) return 1
        val longest = maxOf(width, height).toLong()
        val edge = maxEdge.toLong()
        var n = 1L
        while (longest / (n * 2L) >= edge && n < (1L shl 30)) {
            n *= 2L
        }
        return n.toInt()
    }
}
