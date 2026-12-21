package org.aetherfeed.desktop.vault

import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Runs [action] once, [delayMs] after the first [schedule] call in a burst, on a daemon thread.
 * Calls made while a run is pending are coalesced into that run.
 */
internal class DebouncedFlusher(
    private val delayMs: Long,
    private val action: () -> Unit,
) {
    private val lock = Any()
    private val pending = AtomicBoolean(false)
    private var executor: ScheduledExecutorService? = null

    fun schedule() {
        if (!pending.compareAndSet(false, true)) return
        val exec = synchronized(lock) {
            executor ?: Executors.newSingleThreadScheduledExecutor { runnable ->
                Thread(runnable, "aetherfeed-vault-flush").apply { isDaemon = true }
            }.also { executor = it }
        }
        try {
            exec.schedule(
                {
                    pending.set(false)
                    action()
                },
                delayMs,
                TimeUnit.MILLISECONDS,
            )
        } catch (_: RejectedExecutionException) {
            pending.set(false)
        }
    }

    /** Stop the scheduler thread; any pending run is dropped (callers flush first). */
    fun shutdown() {
        val exec = synchronized(lock) { executor }
        exec?.shutdownNow()
    }
}
