package org.aetherfeed.app.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LanPairUriTest {

    @Test
    fun isPrivateLanHostAccepts10Addresses() {
        assertTrue(LanPairUri.isPrivateLanHost("10.0.0.7"))
        assertTrue(LanPairUri.isPrivateLanHost("10.255.255.255"))
    }

    @Test
    fun isPrivateLanHostAccepts192168Addresses() {
        assertTrue(LanPairUri.isPrivateLanHost("192.168.1.5"))
        assertTrue(LanPairUri.isPrivateLanHost("192.168.0.1"))
        assertTrue(LanPairUri.isPrivateLanHost("192.168.255.255"))
    }

    @Test
    fun isPrivateLanHostAccepts17216To31Addresses() {
        assertTrue(LanPairUri.isPrivateLanHost("172.16.0.1"))
        assertTrue(LanPairUri.isPrivateLanHost("172.31.255.255"))
    }

    @Test
    fun isPrivateLanHostAcceptsLoopbackAddresses() {
        assertTrue(LanPairUri.isPrivateLanHost("127.0.0.1"))
        assertTrue(LanPairUri.isPrivateLanHost("localhost"))
        assertTrue(LanPairUri.isPrivateLanHost("::1"))
    }

    @Test
    fun isPrivateLanHostAcceptsLocalAddresses() {
        assertTrue(LanPairUri.isPrivateLanHost("desktop.local"))
        assertTrue(LanPairUri.isPrivateLanHost("aetherfeed.local"))
    }

    @Test
    fun isPrivateLanHostRejectsPublicIpAddresses() {
        assertFalse(LanPairUri.isPrivateLanHost("8.8.8.8"))
        assertFalse(LanPairUri.isPrivateLanHost("1.2.3.4"))
        assertFalse(LanPairUri.isPrivateLanHost("203.0.113.1"))
    }

    @Test
    fun isPrivateLanHostRejects17215OutOfRange() {
        assertFalse(LanPairUri.isPrivateLanHost("172.15.255.255"))
    }

    @Test
    fun isPrivateLanHostRejects17232OutOfRange() {
        assertFalse(LanPairUri.isPrivateLanHost("172.32.0.1"))
    }

    @Test
    fun isPrivateLanHostRejectsEmptyString() {
        assertFalse(LanPairUri.isPrivateLanHost(""))
    }

    @Test
    fun parseAcceptsValid10AddressPairingUri() {
        val uri = "aetherfeed://pair?hub=http://10.0.0.7:8797&pass=secret123"
        val config = LanPairUri.parse(uri)
        assertNotNull(config)
        assertEquals("http://10.0.0.7:8797", config!!.hubUrl)
        assertEquals("secret123", config.passphrase)
    }

    @Test
    fun parseAcceptsValid192168AddressPairingUri() {
        val uri = "aetherfeed://pair?hub=http://192.168.1.5:8797&pass=mysecret"
        val config = LanPairUri.parse(uri)
        assertNotNull(config)
        assertEquals("http://192.168.1.5:8797", config!!.hubUrl)
        assertEquals("mysecret", config.passphrase)
    }

    @Test
    fun parseAcceptsValid127001PairingUri() {
        val uri = "aetherfeed://pair?hub=http://127.0.0.1:8797&pass=localhost"
        val config = LanPairUri.parse(uri)
        assertNotNull(config)
        assertEquals("http://127.0.0.1:8797", config!!.hubUrl)
        assertEquals("localhost", config.passphrase)
    }

    @Test
    fun parseAcceptsValidLocalhostPairingUri() {
        val uri = "aetherfeed://pair?hub=http://localhost:8797&pass=test"
        val config = LanPairUri.parse(uri)
        assertNotNull(config)
        assertEquals("http://localhost:8797", config!!.hubUrl)
        assertEquals("test", config.passphrase)
    }

    @Test
    fun parseAcceptsValidLocalPairingUri() {
        val uri = "aetherfeed://pair?hub=http://desktop.local:8797&pass=secret"
        val config = LanPairUri.parse(uri)
        assertNotNull(config)
        assertEquals("http://desktop.local:8797", config!!.hubUrl)
        assertEquals("secret", config.passphrase)
    }

    @Test
    fun parseAcceptsHttpsSchemeForHubUrl() {
        val uri = "aetherfeed://pair?hub=https://192.168.1.100:8797&pass=secure"
        val config = LanPairUri.parse(uri)
        assertNotNull(config)
        assertEquals("https://192.168.1.100:8797", config!!.hubUrl)
    }

    @Test
    fun parseRejectsPublicHostInHubUrl() {
        val uri = "aetherfeed://pair?hub=https://evil.example/pair&pass=secret"
        val config = LanPairUri.parse(uri)
        assertNull(config)
    }

    @Test
    fun parseRejectsMissingPassphrase() {
        val uri = "aetherfeed://pair?hub=http://192.168.1.1:8797"
        val config = LanPairUri.parse(uri)
        assertNull(config)
    }

    @Test
    fun parseRejectsEmptyPassphrase() {
        val uri = "aetherfeed://pair?hub=http://192.168.1.1:8797&pass="
        val config = LanPairUri.parse(uri)
        assertNull(config)
    }

    @Test
    fun parseRejectsWrongScheme() {
        val uri = "https://pair?hub=http://192.168.1.1:8797&pass=secret"
        val config = LanPairUri.parse(uri)
        assertNull(config)
    }

    @Test
    fun parseRejectsWrongHost() {
        val uri = "aetherfeed://connect?hub=http://192.168.1.1:8797&pass=secret"
        val config = LanPairUri.parse(uri)
        assertNull(config)
    }

    @Test
    fun parseRejectsMissingHubUrl() {
        val uri = "aetherfeed://pair?pass=secret"
        val config = LanPairUri.parse(uri)
        assertNull(config)
    }

    @Test
    fun parseRejectsInvalidUriFormat() {
        val uri = "not-a-uri-at-all"
        val config = LanPairUri.parse(uri)
        assertNull(config)
    }

    @Test
    fun parseTrimsWhitespaceFromHubUrl() {
        val uri = "aetherfeed://pair?hub=http://192.168.1.1:8797/&pass=secret"
        val config = LanPairUri.parse(uri)
        assertNotNull(config)
        assertEquals("http://192.168.1.1:8797", config!!.hubUrl)
    }

    @Test
    fun parseRejectsNonHttpHubScheme() {
        val uri = "aetherfeed://pair?hub=ftp://192.168.1.1:8797&pass=secret"
        val config = LanPairUri.parse(uri)
        assertNull(config)
    }
}
