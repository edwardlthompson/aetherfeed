package org.aetherfeed.app.remote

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
    var onImport: ((String) -> Int)? = null

    fun clear() {
        onNav = null
        onAction = null
        onImport = null
    }
}
