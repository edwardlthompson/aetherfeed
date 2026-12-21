package org.aetherfeed.desktop.vault

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.aetherfeed.shared.vault.InMemoryVaultKeychain

class DesktopVaultManagerReadTest {
    @Test
    fun markReadAddsIdToLoadRead() {
        val manager = DesktopVaultManager(InMemoryVaultKeychain())
        manager.markRead("article-1")
        assertEquals(setOf("article-1"), manager.loadRead())
    }

    @Test
    fun markingSameIdTwiceKeepsOneEntry() {
        val manager = DesktopVaultManager(InMemoryVaultKeychain())
        manager.markRead("article-1")
        manager.markRead("article-1")
        assertEquals(1, manager.loadRead().size)
        assertEquals(setOf("article-1"), manager.loadRead())
    }

    @Test
    fun clearAllEmptiesReadSet() {
        val manager = DesktopVaultManager(InMemoryVaultKeychain())
        manager.markRead("article-1")
        manager.markRead("article-2")
        manager.clearAll()
        assertTrue(manager.loadRead().isEmpty())
    }
}
