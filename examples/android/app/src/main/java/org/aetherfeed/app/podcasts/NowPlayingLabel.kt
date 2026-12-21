package org.aetherfeed.app.podcasts

/** Label for the mini-player. Pure Kotlin so it can be unit tested. */
fun nowPlayingLabel(s: PlaybackSnapshot): String {
    if (s.episodeId.isBlank()) return ""
    return if (s.show.isBlank()) s.title else s.title + " \u00b7 " + s.show
}
