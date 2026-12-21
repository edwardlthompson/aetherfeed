package org.aetherfeed.desktop.remote

import kotlin.test.Test
import kotlin.test.assertEquals

class RemoteJsonTest {
    @Test
    fun quotesPlainText() {
        assertEquals("\"Plain\"", jsonQuote("Plain"))
    }

    @Test
    fun escapesQuoteInsideText() {
        assertEquals("\"He said \\\"hi\\\"\"", jsonQuote("He said \"hi\""))
    }

    @Test
    fun escapesBackslash() {
        assertEquals("\"a\\\\b\"", jsonQuote("a\\b"))
    }

    @Test
    fun escapesNewlineAndTab() {
        assertEquals("\"a\\nb\"", jsonQuote("a\nb"))
        assertEquals("\"a\\tb\"", jsonQuote("a\tb"))
    }

    @Test
    fun escapesControlCharacterAsSixCharacterUnicodeEscape() {
        val backslash = '\\'
        val expected = "\"" + backslash + "u0001" + "\""
        assertEquals(expected, jsonQuote(Char(1).toString()))
    }

    @Test
    fun leavesNonAsciiTextUnchanged() {
        assertEquals("\"caf\u00e9\"", jsonQuote("caf\u00e9"))
    }
}
