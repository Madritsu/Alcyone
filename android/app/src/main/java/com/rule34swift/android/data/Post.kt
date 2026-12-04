package com.rule34swift.android.data

import kotlinx.serialization.Serializable

@Serializable
data class Post(
    val id: String,
    val file_url: String? = null,
    val preview_url: String? = null,
    val sample_url: String? = null,
    val tags: String = "",
    val score: String? = null,
    val width: String? = null,
    val height: String? = null,
    val created_at: String? = null,
    val tag_types: Map<String, String> = emptyMap(),
    @kotlinx.serialization.SerialName("source_mode") val source_mode: String? = null
) {
    /** Same value is used by iOS ("rule34.xxx") and Android ("booru"). */
    val isBooru: Boolean get() = source_mode == "booru" || source_mode == "rule34.xxx"

    /** Booru list cards only carry placeholder names (video.mp4 / animated.gif) instead of a real file URL. */
    val needsBooruMediaResolution: Boolean get() = isBooru && (file_url.isNullOrBlank() ||
        file_url.substringAfterLast('/').substringBefore('?').lowercase() in setOf("video.mp4", "animated.gif"))

    fun urlForQuality(quality: String): String? {
        val usableFile = if (needsBooruMediaResolution) null else file_url?.takeIf(String::isNotBlank)
        return when (quality.lowercase()) {
            "low" -> preview_url ?: sample_url ?: usableFile
            "medium" -> sample_url ?: preview_url ?: usableFile
            else -> usableFile ?: sample_url ?: preview_url
        }
    }

    /** Very tall comic pages are always shown in original quality (same rule as the macOS app). */
    val isTallComic: Boolean get() {
        val w = width?.toDoubleOrNull() ?: return false
        val h = height?.toDoubleOrNull() ?: return false
        return w > 0 && h / w >= 2.5
    }
    private val classificationUrl: String get() = file_url ?: sample_url ?: preview_url ?: ""
    private val classificationPath: String get() = classificationUrl.substringBefore('?').substringBefore('#').lowercase()
    val isVideo: Boolean get() = classificationPath.endsWith(".mp4") || classificationPath.endsWith(".webm") || classificationPath == "video.mp4"
    val isGif: Boolean get() = classificationPath.endsWith(".gif") || classificationPath == "animated.gif"
    val isVideoPlaceholder: Boolean get() = isBooru && file_url?.substringAfterLast('/')?.substringBefore('?') == "video.mp4"
    val mediaType: PostMediaType get() = when {
        isVideo -> PostMediaType.Video
        isGif -> PostMediaType.Gif
        else -> PostMediaType.Image
    }
    val tagList: List<String> get() = tags.split(Regex("\\s+")).filter(String::isNotBlank).distinct()
    val sizeLabel: String get() = if (!width.isNullOrBlank() && !height.isNullOrBlank()) "${width}×${height}" else ""
}

enum class PostMediaType { Image, Gif, Video }

@Serializable
data class PostComment(
    val id: String,
    val post_id: String? = null,
    val creator: String = "",
    val creator_id: String? = null,
    val created_at: String? = null,
    val body: String = ""
)

@Serializable
data class TagInfo(
    val id: String = "",
    val name: String = "",
    val count: String? = null,
    val tag: String? = null,
    val type: String? = null
) {
    val effectiveName: String get() = name.ifBlank { tag.orEmpty() }
    val category: TagCategory get() = when (type?.lowercase()) {
        "search" -> TagCategory.Search
        "copyright" -> TagCategory.Copyright
        "character" -> TagCategory.Character
        "artist" -> TagCategory.Artist
        "general", "gen" -> TagCategory.General
        "meta", "metadata" -> TagCategory.Meta
        else -> TagCategory.Other
    }
}

enum class TagCategory(@androidx.annotation.StringRes val titleRes: Int) {
    Search(com.rule34swift.android.R.string.category_search), Copyright(com.rule34swift.android.R.string.category_copyright),
    Character(com.rule34swift.android.R.string.category_character), Artist(com.rule34swift.android.R.string.category_artist),
    General(com.rule34swift.android.R.string.category_general), Meta(com.rule34swift.android.R.string.category_meta),
    Other(com.rule34swift.android.R.string.category_other)
}
