package org.aetherfeed.app.remote

data class ReaderRemoteView(
    val open: Boolean = false,
    val mode: String = "",
    val title: String = "",
    val blocks: Int = 0,
    val photos: Int = 0,
)
