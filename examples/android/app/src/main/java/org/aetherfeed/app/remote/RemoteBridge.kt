package org.aetherfeed.app.remote

import org.aetherfeed.app.podcasts.PlaybackSnapshot

/**
 * Bridge between the loopback remote-control server and the Android app's 
 * navigation and action state.
 */
object RemoteBridge {
    @Volatile
    var lastNavTarget: String = "news"
    
    @Volatile
    var lastActionCmd: String = ""
    
    @Volatile
    var onNav: ((String) -> Unit)? = null
    
    @Volatile
    var onAction: ((String) -> Unit)? = null
    
    @Volatile
    var onImport: ((String, String) -> Int)? = null

    @Volatile
    var onOpen: ((Int) -> Unit)? = null

    @Volatile
    var onReaderAction: ((String) -> Boolean)? = null

    @Volatile
    var podcastView: PodcastRemoteView = PodcastRemoteView()

    @Volatile
    var playerProvider: (() -> PlaybackSnapshot)? = null

    @Volatile
    var booruView: BooruRemoteView = BooruRemoteView()

    @Volatile
    var readerView: ReaderRemoteView = ReaderRemoteView()

    fun clear() {
        onNav = null
        onAction = null
        onImport = null
        onOpen = null
        onReaderAction = null
        podcastView = PodcastRemoteView()
        playerProvider = null
        booruView = BooruRemoteView()
        readerView = ReaderRemoteView()
    }
}
