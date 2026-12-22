package org.aetherfeed.app

import org.aetherfeed.app.domain.LibraryRepository
import org.aetherfeed.app.news.NewsFeedRefresh
import org.aetherfeed.app.notify.ArticleNotificationPoster
import org.aetherfeed.app.notify.notifyOnUnreadDelta
import org.aetherfeed.app.sync.LanPoolSync
import org.aetherfeed.app.sync.ReadReceiptSync
import org.aetherfeed.app.sync.SubscriptionPoolSync

/** Local feed change: publish to the Hermes pool, then push to the desktop LAN hub. */
fun feedChangeHandler(
    publishToPool: suspend () -> Unit,
    syncLan: suspend () -> Unit,
): suspend () -> Unit = {
    publishToPool()
    syncLan()
}

/** Shared pull/refresh/notify sequence for [MainActivity] onCreate/onResume. */
suspend fun runLibrarySyncPass(
    libraryRepository: LibraryRepository,
    subscriptionPoolSync: SubscriptionPoolSync,
    lanPoolSync: LanPoolSync,
    readReceiptSync: ReadReceiptSync,
    articleNotificationPoster: ArticleNotificationPoster,
    httpClient: org.aetherfeed.shared.domain.NewsHttpClient,
) {
    subscriptionPoolSync.pullAndMerge()
    lanPoolSync.syncNow()
    val unreadBefore = libraryRepository.unreadCount()
    NewsFeedRefresh.refresh(libraryRepository, httpClient)
    notifyOnUnreadDelta(libraryRepository, unreadBefore, articleNotificationPoster)
    readReceiptSync.pullAndApply()
    lanPoolSync.syncNow()
}
