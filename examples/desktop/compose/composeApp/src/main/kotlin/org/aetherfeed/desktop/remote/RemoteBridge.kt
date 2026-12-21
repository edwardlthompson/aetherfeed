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

    /** Opens the article at the given index; returns its title, or null when out of range. */
    @Volatile var onOpen: ((Int) -> String?)? = null

    /** Cheap JSON snapshot of the current screen/mode, or null if unavailable. */
    @Volatile var stateSupplier: (() -> String)? = null

    /** Number of blocks the in-app reader is currently showing. */
    @Volatile var readerBlocks: Int = 0

    /** Number of photo blocks the in-app reader is currently showing. */
    @Volatile var readerPhotos: Int = 0

    /** True while DesktopApp has installed its callbacks. */
    val isAttached: Boolean
        get() = onNav != null || onAction != null

    fun clear() {
        onNav = null
        onAction = null
        onImport = null
        onOpen = null
        stateSupplier = null
        readerBlocks = 0
        readerPhotos = 0
    }
}