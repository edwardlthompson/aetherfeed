package org.aetherfeed.shared.domain.media

import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ImageStatsTest {

    @BeforeTest
    fun setUp() {
        ImageStats.reset()
    }

    @Test
    fun afterResetEverythingIsZero() {
        assertEquals(ImageStatsSnapshot(0, 0, 0), ImageStats.snapshot())
    }

    @Test
    fun startedTwiceAndOneSuccess() {
        ImageStats.started()
        ImageStats.started()
        ImageStats.finished(true)
        assertEquals(ImageStatsSnapshot(1, 0, 1), ImageStats.snapshot())
    }

    @Test
    fun failureWithNothingInFlightKeepsInFlightAtZero() {
        ImageStats.finished(false)
        assertEquals(ImageStatsSnapshot(0, 1, 0), ImageStats.snapshot())
    }

    @Test
    fun finishedTrueWithNothingInFlightAlsoClamps() {
        ImageStats.finished(true)
        assertEquals(ImageStatsSnapshot(1, 0, 0), ImageStats.snapshot())
    }

    @Test
    fun aFailureWithAReasonIsRemembered() {
        ImageStats.started()
        ImageStats.finished(false, "HTTP 403")
        assertEquals("HTTP 403", ImageStats.snapshot().lastFailure)
    }

    @Test
    fun aLaterFailureReplacesTheLastFailure() {
        ImageStats.finished(false, "HTTP 403")
        ImageStats.finished(false, "timeout")
        assertEquals("timeout", ImageStats.snapshot().lastFailure)
    }

    @Test
    fun aSuccessOrAFailureWithoutAReasonLeavesTheLastFailure() {
        ImageStats.finished(false, "timeout")
        ImageStats.started()
        ImageStats.finished(true)
        assertEquals("timeout", ImageStats.snapshot().lastFailure)
        ImageStats.finished(false, null)
        assertEquals("timeout", ImageStats.snapshot().lastFailure)
        ImageStats.finished(false, "   ")
        assertEquals("timeout", ImageStats.snapshot().lastFailure)
    }

    @Test
    fun aLongReasonIsCutToEightyCharactersAndTrimmed() {
        ImageStats.finished(false, "  " + "x".repeat(200) + "  ")
        val value = ImageStats.snapshot().lastFailure
        assertEquals(80, value.length)
        assertEquals("x".repeat(80), value)
    }

    @Test
    fun aBlankReasonIsIgnored() {
        ImageStats.finished(false, "\t\n ")
        assertEquals("", ImageStats.snapshot().lastFailure)
    }

    @Test
    fun resetClearsTheLastFailure() {
        ImageStats.finished(false, "HTTP 403")
        ImageStats.reset()
        assertEquals(ImageStatsSnapshot(0, 0, 0), ImageStats.snapshot())
        assertEquals("", ImageStats.snapshot().lastFailure)
    }
}
