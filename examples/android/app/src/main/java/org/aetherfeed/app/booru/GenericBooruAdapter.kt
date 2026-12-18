package org.aetherfeed.app.booru

import org.aetherfeed.app.domain.BooruPost
import org.json.JSONArray
import org.json.JSONObject

class GenericBooruAdapter : BooruAdapter {
    override fun mapPosts(rawJson: String, sourceId: String): List<BooruPost> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return emptyList()
        
        val array = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else if (trimmed.startsWith("{")) {
            val obj = JSONObject(trimmed)
            obj.optJSONArray("posts") ?: JSONArray().put(obj)
        } else {
            return emptyList()
        }

        return buildList(array.length()) {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                mapOne(item, sourceId)?.let(::add)
            }
        }
    }

    private fun mapOne(item: JSONObject, sourceId: String): BooruPost? {
        val remoteId = item.optLong("id", -1L).takeIf { it >= 0 }?.toString()
            ?: item.optString("id").takeIf { it.isNotBlank() }
            ?: return null
        
        val fileUrl = item.optString("file_url").takeIf { it.isNotBlank() } ?: return null
        val preview = item.optString("preview_url").takeIf { it.isNotBlank() } ?: ""
        
        val tags = item.optString("tags")
            .split(' ')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        return BooruPost(
            id = "$sourceId:$remoteId",
            sourceId = sourceId,
            remoteId = remoteId,
            fileUrl = fileUrl,
            previewUrl = preview,
            tags = tags,
        )
    }

    companion object {
        fun gelbooruSearchUrl(baseUrl: String, query: BooruSearchQuery): String {
            val tagsPart = if (query.tags.isNotEmpty()) "&tags=${query.tags.joinToString("+")}" else ""
            // Gelbooru uses zero-based pid
            val pid = (query.page - 1).coerceAtLeast(0)
            return "$baseUrl/index.php?page=dapi&s=post&q=index&json=1&limit=${query.limit}&pid=$pid$tagsPart"
        }

        fun moebooruSearchUrl(baseUrl: String, query: BooruSearchQuery): String {
            val params = mutableListOf<String>()
            params.add("limit=${query.limit}")
            params.add("page=${query.page}")
            if (query.tags.isNotEmpty()) {
                params.add("tags=${query.tags.joinToString("+")}")
            }
            return "$baseUrl/post.json?${params.joinToString("&")}"
        }
    }
}
