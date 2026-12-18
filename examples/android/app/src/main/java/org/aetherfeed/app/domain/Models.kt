package org.aetherfeed.app.domain

typealias ModuleKind = org.aetherfeed.shared.domain.ModuleKind
typealias ReadStatus = org.aetherfeed.shared.domain.ReadStatus
typealias Feed = org.aetherfeed.shared.domain.Feed
typealias Article = org.aetherfeed.shared.domain.Article
typealias PodcastShow = org.aetherfeed.shared.domain.PodcastShow
typealias Episode = org.aetherfeed.shared.domain.Episode
typealias BooruPost = org.aetherfeed.shared.domain.BooruPost

/** Sprint 79: the normalized parse result now lives in shared/domain (news pipeline cutover). */
typealias FeedDocument = org.aetherfeed.shared.domain.news.FeedDocument
