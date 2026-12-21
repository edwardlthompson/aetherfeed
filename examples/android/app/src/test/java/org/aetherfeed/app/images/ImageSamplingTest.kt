package org.aetherfeed.app.images

import org.junit.Assert.assertEquals
import org.junit.Test

class ImageSamplingTest {
    @Test
    fun sampleSizeForAllDocumentedCases() {
        assertEquals(1, ImageSampling.sampleSize(0, 0, 1024))
        assertEquals(1, ImageSampling.sampleSize(100, 100, 0))
        assertEquals(1, ImageSampling.sampleSize(-5, 100, 1024))
        assertEquals(1, ImageSampling.sampleSize(150, 99, 1024))
        assertEquals(1, ImageSampling.sampleSize(1024, 768, 1024))
        assertEquals(1, ImageSampling.sampleSize(2047, 1000, 1024))
        assertEquals(2, ImageSampling.sampleSize(2048, 1536, 1024))
        assertEquals(2, ImageSampling.sampleSize(2591, 3624, 1024))
        assertEquals(4, ImageSampling.sampleSize(5832, 3867, 1024))
        assertEquals(4, ImageSampling.sampleSize(8000, 6000, 1024))
        assertEquals(4, ImageSampling.sampleSize(4096, 100, 1024))
        assertEquals(4, ImageSampling.sampleSize(3000, 3000, 480))
    }
}
