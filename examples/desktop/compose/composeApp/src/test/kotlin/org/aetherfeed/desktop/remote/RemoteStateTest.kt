package org.aetherfeed.desktop.remote

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.aetherfeed.desktop.audio.PlayerEpisode
import org.aetherfeed.desktop.audio.PlayerState
import org.aetherfeed.desktop.audio.PlayerStatus
import org.aetherfeed.shared.domain.media.ImageStatsSnapshot

class RemoteStateTest {
    private val url = "http://127.0.0.1:8755"

    @Test
    fun nullReaderKeepsEveryLegacyKeyAndAddsNewOnes() {
        val json = buildStateJson(
            overlay = "none",
            destination = "news",
            unread = 0,
            articles = 7,
            feeds = 2,
            remoteUrl = url,
            readerTitle = null,
            readerChars = 0,
            read = 2,
        )
        assertTrue(json.contains("\"reader\":null"), json)
        assertTrue(json.contains("\"readerChars\":0"), json)
        assertTrue(json.contains("\"articles\":7"), json)
        assertTrue(json.contains("\"read\":2"), json)
        assertTrue(json.contains("\"ok\":true"), json)
        assertTrue(json.contains("\"overlay\":\"none\""), json)
        assertTrue(json.contains("\"destination\":\"news\""), json)
        assertTrue(json.contains("\"unread\":0"), json)
        assertTrue(json.contains("\"feeds\":2"), json)
        assertTrue(json.contains("\"remoteUrl\":\"$url\""), json)
    }

    @Test
    fun quotesTitleAndReportsReaderChars() {
        val json = buildStateJson(
            overlay = "none",
            destination = "news",
            unread = 3,
            articles = 7,
            feeds = 1,
            remoteUrl = url,
            readerTitle = "He said \"hi\"",
            readerChars = 42,
            read = 2,
        )
        assertTrue(json.contains("\"reader\":\"He said \\\"hi\\\"\""), json)
        assertTrue(json.contains("\"readerChars\":42"), json)
        assertTrue(json.contains("\"articles\":7"), json)
        assertTrue(json.contains("\"read\":2"), json)
        assertTrue(json.contains("\"ok\":true"), json)
        assertTrue(json.contains("\"overlay\":\"none\""), json)
    }

    @Test
    fun defaultsReportZeroReaderBlocksPhotosAndImages() {
        val json = buildStateJson(
            overlay = "none",
            destination = "news",
            unread = 0,
            articles = 0,
            feeds = 0,
            remoteUrl = url,
            readerTitle = null,
            readerChars = 0,
            read = 0,
        )
        assertTrue(json.contains("\"readerBlocks\":0"), json)
        assertTrue(json.contains("\"readerPhotos\":0"), json)
        assertTrue(
            json.contains(
                "\"images\":{\"loaded\":0,\"failed\":0,\"inFlight\":0,\"lastFailure\":\"\"}",
            ),
            json,
        )
    }

    @Test
    fun givenReaderCountsAndImageStatsComeOutAsWritten() {
        val json = buildStateJson(
            overlay = "none",
            destination = "news",
            unread = 1,
            articles = 3,
            feeds = 1,
            remoteUrl = url,
            readerTitle = "Story",
            readerChars = 120,
            read = 4,
            readerBlocks = 9,
            readerPhotos = 2,
            images = ImageStatsSnapshot(loaded = 5, failed = 1, inFlight = 2),
        )
        assertTrue(json.contains("\"readerBlocks\":9"), json)
        assertTrue(json.contains("\"readerPhotos\":2"), json)
        assertTrue(
            json.contains(
                "\"images\":{\"loaded\":5,\"failed\":1,\"inFlight\":2,\"lastFailure\":\"\"}",
            ),
            json,
        )
    }

    @Test
    fun defaultBooruViewReportsZerosAndEmptyTexts() {
        val json = buildStateJson(
            overlay = "none",
            destination = "booru",
            unread = 0,
            articles = 0,
            feeds = 0,
            remoteUrl = url,
            readerTitle = null,
            readerChars = 0,
            read = 0,
        )
        assertTrue(
            json.contains(
                "\"booru\":{\"posts\":0,\"loading\":false,\"detail\":\"\",\"saved\":\"\",\"failure\":\"\"}",
            ),
            json,
        )
    }

    @Test
    fun givenBooruValuesComeOutAsWritten() {
        val json = buildStateJson(
            overlay = "none",
            destination = "booru",
            unread = 0,
            articles = 0,
            feeds = 0,
            remoteUrl = url,
            readerTitle = null,
            readerChars = 0,
            read = 0,
            booru = BooruView(
                posts = 12,
                loading = true,
                detail = "42",
                saved = "Saved booru-42.jpg",
                failure = "konachan",
            ),
        )
        assertTrue(
            json.contains(
                "\"booru\":{\"posts\":12,\"loading\":true,\"detail\":\"42\",\"saved\":\"Saved booru-42.jpg\",\"failure\":\"konachan\"}",
            ),
            json,
        )
    }

    @Test
    fun booruSavedAndFailureQuotesAreEscaped() {
        val json = buildStateJson(
            overlay = "none",
            destination = "booru",
            unread = 0,
            articles = 0,
            feeds = 0,
            remoteUrl = url,
            readerTitle = null,
            readerChars = 0,
            read = 0,
            booru = BooruView(
                saved = "Saved \"hero\".jpg",
                failure = "bad \"board\"",
            ),
        )
        assertTrue(json.contains("\"saved\":\"Saved \\\"hero\\\".jpg\""), json)
        assertTrue(json.contains("\"failure\":\"bad \\\"board\\\"\""), json)
    }

    @Test
    fun lastFailureQuoteIsEscaped() {
        val json = buildStateJson(
            overlay = "none",
            destination = "news",
            unread = 0,
            articles = 0,
            feeds = 0,
            remoteUrl = url,
            readerTitle = null,
            readerChars = 0,
            read = 0,
            images = ImageStatsSnapshot(0, 1, 0, lastFailure = "bad \"quote\""),
        )
        assertTrue(json.contains("\"lastFailure\":\"bad \\\"quote\\\"\""), json)
    }

    @Test
    fun defaultPlayerAndPodcastsReportTheExactDefaultText() {
        val json = buildStateJson(
            overlay = "none",
            destination = "podcasts",
            unread = 0,
            articles = 0,
            feeds = 0,
            remoteUrl = url,
            readerTitle = null,
            readerChars = 0,
            read = 0,
        )
        assertTrue(
            json.contains(
                "\"player\":{\"status\":\"Idle\",\"title\":\"\",\"show\":\"\",\"positionMs\":0,\"durationMs\":0,\"downloadPercent\":0,\"error\":\"\",\"queueIndex\":-1,\"queueSize\":0}," +
                    "\"podcasts\":{\"shows\":0,\"openShow\":\"\",\"status\":\"idle\",\"episodes\":0}"
            ),
            json,
        )
    }

    @Test
    fun givenPlayerAndPodcastsValuesComeOutAsWritten() {
        val json = buildStateJson(
            overlay = "none",
            destination = "podcasts",
            unread = 0,
            articles = 0,
            feeds = 0,
            remoteUrl = url,
            readerTitle = null,
            readerChars = 0,
            read = 0,
            player = PlayerView(
                status = "Paused",
                title = "Ep 1",
                show = "Show",
                positionMs = 1000,
                durationMs = 3000,
                downloadPercent = 42,
                error = "oops",
                queueIndex = 1,
                queueSize = 3,
            ),
            podcasts = PodcastView(shows = 2, openShow = "My Show", status = "loaded", episodes = 7),
        )
        assertTrue(
            json.contains(
                "\"player\":{\"status\":\"Paused\",\"title\":\"Ep 1\",\"show\":\"Show\",\"positionMs\":1000,\"durationMs\":3000,\"downloadPercent\":42,\"error\":\"oops\",\"queueIndex\":1,\"queueSize\":3}"
            ),
            json,
        )
        assertTrue(
            json.contains(
                "\"podcasts\":{\"shows\":2,\"openShow\":\"My Show\",\"status\":\"loaded\",\"episodes\":7}"
            ),
            json,
        )
    }

    @Test
    fun booruSavedMessageIsClearedWhenDestinationChanges() {
        val json1 = buildStateJson(
            overlay = "none",
            destination = "booru",
            unread = 0,
            articles = 0,
            feeds = 0,
            remoteUrl = url,
            readerTitle = null,
            readerChars = 0,
            read = 0,
            booru = BooruView(saved = "Saved test.jpg"),
        )
        assertTrue(json1.contains("\"saved\":\"Saved test.jpg\""), json1)

        val json2 = buildStateJson(
            overlay = "none",
            destination = "news",
            unread = 0,
            articles = 0,
            feeds = 0,
            remoteUrl = url,
            readerTitle = null,
            readerChars = 0,
            read = 0,
        )
        assertTrue(json2.contains("\"saved\":\"\""), json2)
    }

    @Test
    fun playerTitleAndErrorQuotesAndBackslashesAreEscaped() {
        val json = buildStateJson(
            overlay = "none",
            destination = "podcasts",
            unread = 0,
            articles = 0,
            feeds = 0,
            remoteUrl = url,
            readerTitle = null,
            readerChars = 0,
            read = 0,
            player = PlayerView(title = "He said \"hi\" C:\\tmp", error = "bad \"quote\" \\path"),
            podcasts = PodcastView(openShow = "A \"show\" \\here"),
        )
        assertTrue(json.contains("\"title\":\"He said \\\"hi\\\" C:\\\\tmp\""), json)
        assertTrue(json.contains("\"error\":\"bad \\\"quote\\\" \\\\path\""), json)
        assertTrue(json.contains("\"openShow\":\"A \\\"show\\\" \\\\here\""), json)
    }

    @Test
    fun defaultPlayerStateMapsToDefaultPlayerView() {
        assertEquals(PlayerView(), PlayerState().toView())
    }

    @Test
    fun playingPlayerStateMapsEveryFieldToPlayerView() {
        val state = PlayerState(
            status = PlayerStatus.Playing,
            episode = PlayerEpisode("e1", "Title", "http://x.test/a.mp3", "Show"),
            positionMs = 1000,
            durationMs = 3000,
            downloadPercent = 25,
            error = "",
            queueIndex = 1,
            queueSize = 3,
        )
        assertEquals(
            PlayerView(
                status = "Playing",
                title = "Title",
                show = "Show",
                positionMs = 1000,
                durationMs = 3000,
                downloadPercent = 25,
                error = "",
                queueIndex = 1,
                queueSize = 3,
            ),
            state.toView(),
        )
    }

    @Test
    fun reportsAddFeedOpenFlag() {
        val closed = buildStateJson("none", "news", 0, 0, 0, url, null, 0, 0)
        assertTrue(closed.contains("\"addFeedOpen\":false"), closed)
        val open = buildStateJson("none", "news", 0, 0, 0, url, null, 0, 0, addFeedOpen = true)
        assertTrue(open.contains("\"addFeedOpen\":true"), open)
    }
}
