package org.aetherfeed.app.remote

import org.aetherfeed.app.podcasts.PlaybackSnapshot
import org.aetherfeed.shared.domain.media.ImageStatsSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteStateJsonTest {

    /** The shared tail of every default call: images with lastFailure + reader block. */
    private val defaultTail =
        ",\"images\":{\"loaded\":0,\"failed\":0,\"inFlight\":0,\"lastFailure\":\"\"}" +
            ",\"reader\":{\"open\":false,\"mode\":\"\",\"title\":\"\",\"blocks\":0,\"photos\":0}}"

    private val defaultBooru = ",\"booru\":{\"posts\":0,\"detail\":\"\"}"

    private val defaultPlayer =
        ",\"player\":{\"episodeId\":\"\",\"title\":\"\",\"show\":\"\",\"state\":\"idle\"," +
            "\"playing\":false,\"positionMs\":0,\"durationMs\":0,\"error\":\"\"}"

    @Test
    fun defaultViewProducesExactJson() {
        val expected =
            "{\"ok\":true,\"nav\":\"news\",\"action\":\"\",\"podcasts\":{" +
                "\"shows\":0,\"openShow\":\"\",\"status\":\"idle\"," +
                "\"episodes\":0,\"lastPicked\":\"\"}" +
                defaultPlayer + defaultBooru + defaultTail
        assertEquals(expected, RemoteStateJson.build("news", "", PodcastRemoteView()))
    }

    @Test
    fun defaultCallEndsWithImagesLastFailureAndReader() {
        val json = RemoteStateJson.build("news", "", PodcastRemoteView())
        assertTrue(json.endsWith(defaultTail))
    }

    @Test
    fun allNumericFieldsArePresent() {
        val json =
            RemoteStateJson.build(
                "podcasts",
                "reload",
                PodcastRemoteView(
                    shows = 3,
                    openShow = "Show",
                    status = "loaded",
                    episodes = 12,
                    lastPicked = "Episode",
                ),
            )
        assertEquals(
            "{\"ok\":true,\"nav\":\"podcasts\",\"action\":\"reload\",\"podcasts\":{" +
                "\"shows\":3,\"openShow\":\"Show\",\"status\":\"loaded\"," +
                "\"episodes\":12,\"lastPicked\":\"Episode\"}" +
                defaultPlayer + defaultBooru + defaultTail,
            json,
        )
    }

    @Test
    fun escapesQuotesBackslashesAndControlCharacters() {
        val raw = "He said \"hi\"\nC:\\tmp\tend\r\u0001"
        val json = RemoteStateJson.build("news", "", PodcastRemoteView(openShow = raw))
        val expected =
            "{\"ok\":true,\"nav\":\"news\",\"action\":\"\",\"podcasts\":{" +
                "\"shows\":0,\"openShow\":\"He said \\\"hi\\\"\\nC:\\\\tmp\\tend\\r\\u0001\"," +
                "\"status\":\"idle\",\"episodes\":0,\"lastPicked\":\"\"}" +
                defaultPlayer + defaultBooru + defaultTail
        assertEquals(expected, json)
    }

    @Test
    fun escapesNavAndActionToo() {
        val json = RemoteStateJson.build("ne\nws", "a\\b", PodcastRemoteView())
        assertEquals(
            "{\"ok\":true,\"nav\":\"ne\\nws\",\"action\":\"a\\\\b\",\"podcasts\":{" +
                "\"shows\":0,\"openShow\":\"\",\"status\":\"idle\"," +
                "\"episodes\":0,\"lastPicked\":\"\"}" +
                defaultPlayer + defaultBooru + defaultTail,
            json,
        )
    }

    @Test
    fun readerValuesAreEscapedLikeBooruDetail() {
        val json =
            RemoteStateJson.build(
                "news",
                "",
                PodcastRemoteView(),
                reader = ReaderRemoteView(true, "READING", "A \"quoted\" title", 12, 3),
            )
        assertTrue(
            json.contains(
                "\"reader\":{\"open\":true,\"mode\":\"READING\"," +
                    "\"title\":\"A \\\"quoted\\\" title\",\"blocks\":12,\"photos\":3}",
            ),
        )
    }

    @Test
    fun lastFailureShowsTheReason() {
        val json =
            RemoteStateJson.build(
                "news",
                "",
                PodcastRemoteView(),
                images = ImageStatsSnapshot(0, 1, 0, "HTTP 403"),
            )
        assertTrue(json.contains("\"lastFailure\":\"HTTP 403\""))
    }

    @Test
    fun defaultPlayerObjectIsExact() {
        val json = RemoteStateJson.build("news", "", PodcastRemoteView())
        assertTrue(
            json.contains(
                "\"player\":{\"episodeId\":\"\",\"title\":\"\",\"show\":\"\",\"state\":\"idle\"," +
                    "\"playing\":false,\"positionMs\":0,\"durationMs\":0,\"error\":\"\"}",
            ),
        )
    }

    @Test
    fun playingSnapshotIncludesRealNumbers() {
        val json =
            RemoteStateJson.build(
                "podcasts",
                "play_pause",
                PodcastRemoteView(),
                PlaybackSnapshot(
                    episodeId = "e1",
                    title = "Episode",
                    show = "Show",
                    state = "ready",
                    playing = true,
                    positionMs = 125_000,
                    durationMs = 280_000,
                    error = "",
                ),
            )
        assertTrue(json.contains("\"player\":{"))
        assertTrue(json.contains("\"episodeId\":\"e1\""))
        assertTrue(json.contains("\"state\":\"ready\""))
        assertTrue(json.contains("\"playing\":true"))
        assertTrue(json.contains("\"positionMs\":125000"))
        assertTrue(json.contains("\"durationMs\":280000"))
    }

    @Test
    fun escapesTitleAndErrorInPlayerObject() {
        val json =
            RemoteStateJson.build(
                "news",
                "",
                PodcastRemoteView(),
                PlaybackSnapshot(
                    episodeId = "e2",
                    title = "He said \"hi\"\nC:\\tmp",
                    error = "bad\u0001thing",
                ),
            )
        assertTrue(json.contains("\"title\":\"He said \\\"hi\\\"\\nC:\\\\tmp\""))
        assertTrue(json.contains("\"error\":\"bad\\u0001thing\""))
    }

    @Test
    fun oldThreeArgumentCallStillWorks() {
        val json = RemoteStateJson.build("news", "", PodcastRemoteView())
        assertTrue(json.startsWith("{\"ok\":true,\"nav\":\"news\",\"action\":\"\",\"podcasts\":{"))
        assertTrue(json.endsWith(defaultTail))
    }

    @Test
    fun booruAndImagesBlocksShowTheirNumbers() {
        val json =
            RemoteStateJson.build(
                "booru",
                "",
                PodcastRemoteView(),
                booru = BooruRemoteView(40, "101"),
                images = ImageStatsSnapshot(12, 1, 3),
            )
        assertTrue(json.contains("\"booru\":{\"posts\":40,\"detail\":\"101\"}"))
        assertTrue(
            json.contains(
                "\"images\":{\"loaded\":12,\"failed\":1,\"inFlight\":3,\"lastFailure\":\"\"}",
            ),
        )
    }

    @Test
    fun booruDetailIsEscaped() {
        val json =
            RemoteStateJson.build(
                "booru",
                "",
                PodcastRemoteView(),
                booru = BooruRemoteView(1, "a\"b\\c\nd"),
            )
        assertTrue(json.contains("\"detail\":\"a\\\"b\\\\c\\nd\""))
    }

    @Test
    fun oldFourArgumentCallStillWorks() {
        val json =
            RemoteStateJson.build("news", "", PodcastRemoteView(), PlaybackSnapshot())
        assertTrue(json.endsWith(defaultTail))
    }
}
