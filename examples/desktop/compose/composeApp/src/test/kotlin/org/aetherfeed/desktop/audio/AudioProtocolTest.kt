package org.aetherfeed.desktop.audio

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AudioProtocolTest {
    @Test
    fun readyAndEndedAreRecognisedExactly() {
        assertEquals(AudioEvent.Ready, AudioProtocol.parseEvent("ready"))
        assertEquals(AudioEvent.Ready, AudioProtocol.parseEvent("  ready  "))
        assertEquals(AudioEvent.Ended, AudioProtocol.parseEvent("ended"))
        assertEquals(AudioEvent.Ended, AudioProtocol.parseEvent("\tended\n"))
        assertNull(AudioProtocol.parseEvent("READY"))
        assertNull(AudioProtocol.parseEvent("Ended"))
        assertNull(AudioProtocol.parseEvent("ready now"))
    }

    @Test
    fun openedParsesDurationIncludingMinusOne() {
        assertEquals(AudioEvent.Opened(3000), AudioProtocol.parseEvent("opened 3000"))
        assertEquals(AudioEvent.Opened(-1), AudioProtocol.parseEvent("  opened -1  "))
        assertEquals(AudioEvent.Opened(0), AudioProtocol.parseEvent("opened 0"))
        assertNull(AudioProtocol.parseEvent("opened abc"))
        assertNull(AudioProtocol.parseEvent("OPENED 3000"))
        assertNull(AudioProtocol.parseEvent("opened"))
        assertNull(AudioProtocol.parseEvent("opened 3000 extra"))
    }

    @Test
    fun stateParsesAllFiveFields() {
        assertEquals(
            AudioEvent.State(1000, 5000, true, 75),
            AudioProtocol.parseEvent("state 1000 5000 1 75"),
        )
        assertEquals(
            AudioEvent.State(0, -1, false, 0),
            AudioProtocol.parseEvent("state 0 -1 0 0"),
        )
        assertEquals(
            AudioEvent.State(12, 34, false, 99),
            AudioProtocol.parseEvent("state 12 34 2 99"),
        )
        assertNull(AudioProtocol.parseEvent("state 1000 5000 1"))
        assertNull(AudioProtocol.parseEvent("state 1000 5000 1 abc"))
        assertNull(AudioProtocol.parseEvent("state a 5000 1 75"))
        assertNull(AudioProtocol.parseEvent("STATE 1000 5000 1 75"))
        assertNull(AudioProtocol.parseEvent("state 1000 5000 1 75 extra"))
    }

    @Test
    fun failedCarriesTextAndDefaultsToUnknownError() {
        assertEquals(AudioEvent.Failed("disk full"), AudioProtocol.parseEvent("failed disk full"))
        assertEquals(
            AudioEvent.Failed("could not open file: bad path"),
            AudioProtocol.parseEvent("  failed   could not open file: bad path  "),
        )
        assertEquals(AudioEvent.Failed("unknown error"), AudioProtocol.parseEvent("failed"))
        assertEquals(AudioEvent.Failed("unknown error"), AudioProtocol.parseEvent("  failed   "))
        assertNull(AudioProtocol.parseEvent("FAILED disk full"))
    }

    @Test
    fun unknownAndDebugLinesAreIgnored() {
        assertNull(AudioProtocol.parseEvent(""))
        assertNull(AudioProtocol.parseEvent("   \t "))
        assertNull(AudioProtocol.parseEvent("hello world"))
        assertNull(AudioProtocol.parseEvent("[helper] starting engine"))
        assertNull(AudioProtocol.parseEvent("verbose: opened 3000"))
        assertNull(AudioProtocol.parseEvent("state"))
        assertNull(AudioProtocol.parseEvent("opened"))
    }

    @Test
    fun openCommandReplacesCarriageReturnsAndLineFeeds() {
        assertEquals("open C:\\music\\ep.mp3", AudioProtocol.openCommand("C:\\music\\ep.mp3"))
        assertEquals("open a  b", AudioProtocol.openCommand("a\r\nb"))
        assertEquals("open a b c", AudioProtocol.openCommand("a\nb\rc"))
    }

    @Test
    fun seekCommandClampsNegativeValuesToZero() {
        assertEquals("seek 5000", AudioProtocol.seekCommand(5000))
        assertEquals("seek 0", AudioProtocol.seekCommand(0))
        assertEquals("seek 0", AudioProtocol.seekCommand(-10))
    }

    @Test
    fun volumeCommandCoercesIntoRange() {
        assertEquals("volume 50", AudioProtocol.volumeCommand(50))
        assertEquals("volume 0", AudioProtocol.volumeCommand(0))
        assertEquals("volume 100", AudioProtocol.volumeCommand(100))
        assertEquals("volume 0", AudioProtocol.volumeCommand(-5))
        assertEquals("volume 100", AudioProtocol.volumeCommand(150))
    }

    @Test
    fun constantsAreTheExpectedWords() {
        assertEquals("play", AudioProtocol.PLAY)
        assertEquals("pause", AudioProtocol.PAUSE)
        assertEquals("quit", AudioProtocol.QUIT)
    }
}
