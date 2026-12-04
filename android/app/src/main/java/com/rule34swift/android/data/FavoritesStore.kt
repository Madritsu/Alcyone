package com.rule34swift.android.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class FavoritesStore {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true; prettyPrint = true; encodeDefaults = true }

    @Serializable
    private data class Snapshot(val items: List<Post>)

    @Serializable
    private data class LegacyFavorite(
        val id: String? = null,
        val file_url: String? = null,
        val preview_url: String? = null,
        val sample_url: String? = null,
        val tags: String? = null,
        val score: String? = null,
        val width: String? = null,
        val height: String? = null
    ) {
        fun toPost(): Post? {
            val file = file_url?.takeIf(String::isNotBlank)
            val preview = preview_url?.takeIf(String::isNotBlank)
            val postId = id?.takeIf(String::isNotBlank) ?: file ?: preview ?: return null
            return Post(postId, file, preview, sample_url, tags.orEmpty(), score, width, height)
        }
    }

    fun import(data: ByteArray, current: List<Post>): ImportResult {
        val imported = decodeCompatible(data).map(::fromInterchange)
        require(imported.isNotEmpty()) { "Favorites file is empty or has an invalid format" }
        val seen = current.mapTo(mutableSetOf(), ::key)
        val additions = imported.filter { seen.add(key(it)) }
        return ImportResult((additions + current).distinctBy(::key), additions.size)
    }

    /** Exports in the same format as iOS/macOS (`source_mode`: "API" or "rule34.xxx"). */
    fun export(items: List<Post>): ByteArray =
        json.encodeToString(Snapshot(items.map(::toInterchange))).toByteArray(Charsets.UTF_8)

    /** iOS names -> Android names. Favorites without a source were saved through the API. */
    private fun fromInterchange(post: Post) = post.copy(source_mode = when (post.source_mode) {
        "rule34.xxx", "booru" -> "booru"
        else -> "api"
    })

    private fun toInterchange(post: Post) = post.copy(source_mode = if (post.isBooru) "rule34.xxx" else "API")

    private fun decodeCompatible(data: ByteArray): List<Post> {
        val text = data.toString(Charsets.UTF_8)
        runCatching { json.decodeFromString<Snapshot>(text).items }.getOrNull()?.let { return it }
        runCatching { json.decodeFromString<List<Post>>(text) }.getOrNull()?.let { return it }
        runCatching { json.decodeFromString<List<LegacyFavorite>>(text).mapNotNull { it.toPost() } }.getOrNull()?.let { return it }
        @Serializable data class LegacySnapshot(val items: List<LegacyFavorite> = emptyList())
        runCatching { json.decodeFromString<LegacySnapshot>(text).items.mapNotNull { it.toPost() } }.getOrNull()?.let { return it }
        throw IllegalArgumentException("Could not read favorites.json")
    }

    private fun key(post: Post) = post.id.ifBlank { post.file_url.orEmpty() }

    data class ImportResult(val items: List<Post>, val addedCount: Int)
}
