package org.aetherfeed.app.remote

import org.junit.Assert.assertEquals
import org.junit.Test

class RemoteStatusTest {

    @Test
    fun `200 gives OK`() {
        assertEquals("200 OK", RemoteStatus.line(200))
    }

    @Test
    fun `400 gives Bad Request`() {
        assertEquals("400 Bad Request", RemoteStatus.line(400))
    }

    @Test
    fun `404 gives Not Found`() {
        assertEquals("404 Not Found", RemoteStatus.line(404))
    }

    @Test
    fun `500 gives Internal Server Error`() {
        assertEquals("500 Internal Server Error", RemoteStatus.line(500))
    }

    @Test
    fun `418 gives Unknown`() {
        assertEquals("418 Unknown", RemoteStatus.line(418))
    }
}
