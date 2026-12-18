package org.aetherfeed.desktop.remote

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RemoteRoutesTest {
    @Test
    fun parsesNavRequestLine() {
        // Requirement: parse '/nav?target=news' like an HTTP request line.
        val route = parseRoute("POST", "/nav?target=news")
        assertEquals("nav", route?.kind)
        assertEquals("news", route?.target)
    }

    @Test
    fun parsesActionRequestLine() {
        val route = parseRoute("POST", "/action?cmd=play_pause")
        assertEquals("action", route?.kind)
        assertEquals("play_pause", route?.cmd)
    }

    @Test
    fun parsesReadRoutes() {
        assertEquals("health", parseRoute("GET", "/health")?.kind)
        assertEquals("state", parseRoute("GET", "/state")?.kind)
        assertEquals("index", parseRoute("GET", "/")?.kind)
    }

    @Test
    fun rejectsUnknownAndWrongMethodRoutes() {
        assertNull(parseRoute("GET", "/nav?target=news"))
        assertNull(parseRoute("POST", "/health"))
        assertNull(parseRoute("POST", "/nav?target=unknown"))
        assertNull(parseRoute("POST", "/nav"))
        assertNull(parseRoute("POST", "/action?cmd=explode"))
        assertNull(parseRoute("GET", "/favicon.ico"))
    }

    @Test
    fun caseInsensitiveMethodAndQueryOrder() {
        assertEquals("nav", parseRoute("post", "/nav?target=settings")?.kind)
        val reordered = parseRoute("POST", "/nav?x=1&target=podcasts")
        assertEquals("podcasts", reordered?.target)
        assertEquals("1", reordered?.params?.get("x"))
    }

    @Test
    fun decodesUrlEncodedValues() {
        val route = parseRoute("POST", "/action?cmd=play%5Fpause")
        assertEquals("play_pause", route?.cmd)
        val plus = parseRoute("POST", "/nav?target=news&note=a+b")
        assertEquals("a b", plus?.params?.get("note"))
    }

    @Test
    fun importDecodesPercentEncodedUrl() {
        val route = parseRoute("POST", "/import?url=https%3A%2F%2Fxkcd.com%2Fatom.xml")
        assertEquals("import", route?.kind)
        assertEquals("https://xkcd.com/atom.xml", route?.target)
    }

    @Test
    fun importAcceptsRawUrl() {
        val route = parseRoute("POST", "/import?url=https://xkcd.com/atom.xml")
        assertEquals("import", route?.kind)
        assertEquals("https://xkcd.com/atom.xml", route?.target)
    }

    @Test
    fun importDecodesEncodedUrlWithOwnQuery() {
        val route = parseRoute("POST", "/import?url=https%3A%2F%2Fexample.com%2Ffeed%3Fa%3D1%26b%3D2")
        assertEquals("import", route?.kind)
        assertEquals("https://example.com/feed?a=1&b=2", route?.target)
    }

    @Test
    fun controlPageCoversAllTargetsAndCommands() {
        val html = controlPageHtml(8755)
        NAV_TARGETS.forEach { assertTrue(html.contains("target=$it"), "missing nav $it") }
        ACTION_COMMANDS.forEach { assertTrue(html.contains("cmd=$it"), "missing action $it") }
        assertTrue(html.contains("http://127.0.0.1:8755"))
    }
}