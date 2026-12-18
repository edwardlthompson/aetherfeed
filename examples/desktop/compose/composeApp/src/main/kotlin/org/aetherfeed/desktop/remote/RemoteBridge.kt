package org.aetherfeed.desktop.remote

/**
 * App-scoped bridge between the loopback remote-control server and the
 * Compose state held by [org.aetherfeed.desktop.ui.DesktopApp].
 *
 * DesktopApp installs the callbacks during composition; the HTTP layer only
 * ever touches these plain (non-Composable) properties, so no Compose types
 * leak into the server.
 *
 * All callbacks may be invoked from server threads — DesktopApp wraps them
 * onto its own state and clears them in a DisposableEffect on dispose.
 */
object RemoteBridge {
    /** target: news | podcasts | booru | settings | about */
    @Volatile var onNav: ((String) -> Unit)? = null

    /** cmd: play_pause | next | prev | reload | quit */
    @Volatile var onAction: ((String) -> Unit)? = null

    /** Action callback for importing a feed via URL. */
    @Volatile var onImport: ((String) -> Int)? = null

    /** Cheap JSON snapshot of the current screen/mode, or null if unavailable. */
    @Volatile var stateSupplier: (() -> String)? = null

    /** True while DesktopApp has installed its callbacks. */
    val isAttached: Boolean
        get() = onNav != null || onAction != null

    fun clear() {
        onNav = null
        onAction = null
        onImport = null
        stateSupplier = null
    }
}