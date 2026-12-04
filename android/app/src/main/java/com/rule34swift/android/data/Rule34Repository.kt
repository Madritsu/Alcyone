package com.rule34swift.android.data

import android.content.Context
import android.webkit.CookieManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.jsoup.Jsoup
import org.jsoup.parser.Parser
import org.xml.sax.Attributes
import org.xml.sax.helpers.DefaultHandler
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import javax.xml.parsers.SAXParserFactory

data class SearchResult(val posts: List<Post>, val total: Int)

@Serializable
data class TagSuggestion(
    val value: String,
    val label: String? = null,
    val type: String? = null
)

/** rule34.xxx asks for a CAPTCHA. [html] is the challenge page that must be shown in a WebView. */
class CaptchaRequiredException(val html: String) : Exception("Rule34 CAPTCHA verification required")

class AgeVerificationException : Exception("Rule34 requires age verification in this region. Check the VPN region.")

/** User-Agent captured from the verification WebView (the site ties its clearance cookie to it). */
fun sessionUserAgent(context: Context): String =
    context.applicationContext.getSharedPreferences(SESSION_PREFS, Context.MODE_PRIVATE)
        .getString(KEY_UA, null)?.takeIf(String::isNotBlank) ?: DEFAULT_UA

private const val SESSION_PREFS = "rule34_session"
private const val KEY_UA = "user_agent"
private const val KEY_COOKIES = "cookies"
private const val DEFAULT_UA = "Rule34Swift/1.0"
private const val BASE = "https://rule34.xxx"

class Rule34Repository(context: Context) {
    private val session = context.applicationContext.getSharedPreferences(SESSION_PREFS, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }

    /** Called after the CAPTCHA WebView succeeds: keep its cookies and User-Agent for later requests. */
    fun saveSession(userAgent: String?) {
        val manager = CookieManager.getInstance()
        manager.flush()
        val cookies = manager.getCookie(BASE)
        saveSession(cookies, userAgent)
    }

    /** Save the exact Cookie header captured from the verified WebView origin. */
    fun saveSession(cookieHeader: String?, userAgent: String?) {
        session.edit().apply {
            if (!cookieHeader.isNullOrBlank()) putString(KEY_COOKIES, cookieHeader)
            if (!userAgent.isNullOrBlank()) putString(KEY_UA, userAgent)
        }.apply()
    }

    // ───────────────────────── Public API ─────────────────────────

    suspend fun search(
        tags: String,
        page: Int,
        blacklist: String,
        hideAi: Boolean,
        userId: String,
        apiKey: String,
        searchMode: String = "booru"
    ): SearchResult = withContext(Dispatchers.IO) {
        if (searchMode == "booru") {
            // The site applies its AI filter through the `filter_ai` cookie, not through a search tag.
            val query = (normalizeBooruTagQuery(tags) + blockedTags(blacklist).joinToString("") { " -$it" }).trim()
            val posts = fetchBooruPosts(query, page, hideAi)
            return@withContext SearchResult(posts, posts.size)
        }
        require(userId.isNotBlank() && apiKey.isNotBlank()) { "Add your User ID and API key in Settings" }
        val query = (normalizeTags(tags) + blockedTags(blacklist).joinToString("") { " -$it" } +
            if (hideAi) " -ai_generated" else "").trim()
        val posts = fetchPosts(query, page, userId.trim(), apiKey.trim())
        val total = runCatching { fetchTotal(query, userId.trim(), apiKey.trim()) }.getOrDefault(posts.size)
        SearchResult(posts, maxOf(total, posts.size))
    }

    /** Search by the public API without credentials (used for account uploads). */
    suspend fun searchPublic(tags: String, page: Int): List<Post> = withContext(Dispatchers.IO) {
        fetchPosts(normalizeTags(tags), page, "", "")
    }

    suspend fun fetchPost(id: String, userId: String, apiKey: String): Post? = withContext(Dispatchers.IO) {
        require(userId.isNotBlank() && apiKey.isNotBlank()) { "Add your User ID and API key in Settings" }
        fetchPosts("id:$id", 0, userId.trim(), apiKey.trim()).firstOrNull()
    }

    suspend fun fetchComments(postId: String, userId: String = "", apiKey: String = ""): List<PostComment> =
        withContext(Dispatchers.IO) {
            val parameters = linkedMapOf("s" to "comment", "q" to "index", "post_id" to postId)
            if (userId.isNotBlank() && apiKey.isNotBlank()) {
                parameters["user_id"] = userId.trim()
                parameters["api_key"] = apiKey.trim()
            }
            val body = request(dapiUrl(parameters)).toString(Charsets.UTF_8)
            parseXmlComments(body)
                ?: runCatching { json.decodeFromString<List<PostComment>>(body) }.getOrNull()
                ?: emptyList()
        }

    suspend fun fetchBooruPost(id: String): Post? = withContext(Dispatchers.IO) {
        parseBooruPostDetail(booruPostHtml(id), id)
    }

    suspend fun fetchBooruComments(id: String): List<PostComment> = withContext(Dispatchers.IO) {
        parseBooruComments(booruPostHtml(id), id)
    }

    suspend fun fetchTagInfo(name: String): TagInfo? = withContext(Dispatchers.IO) {
        for (parameter in listOf("name", "tags")) {
            val body = request(dapiUrl(mapOf("s" to "tag", "q" to "index", parameter to name))).toString(Charsets.UTF_8)
            runCatching { json.decodeFromString<TagInfo>(body) }.getOrNull()?.let { if (it.effectiveName.isNotBlank()) return@withContext it }
            runCatching { json.decodeFromString<List<TagInfo>>(body).firstOrNull() }.getOrNull()?.let { return@withContext it }
            runCatching { json.decodeFromString<WrappedTags>(body).items.firstOrNull() }.getOrNull()?.let { return@withContext it }
            parseXmlTag(body)?.let { return@withContext it }
        }
        null
    }

    suspend fun autocomplete(query: String): List<TagSuggestion> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()
        val url = "https://api.rule34.xxx/autocomplete.php?q=${encode(clean)}"
        runCatching { json.decodeFromString<List<TagSuggestion>>(request(url).toString(Charsets.UTF_8)) }
            .getOrDefault(emptyList())
            .map { it.copy(value = decode(it.value), label = it.label?.let(::decode)) }
    }

    // ───────────────────────── Fetching ─────────────────────────

    private fun booruPostHtml(id: String): String =
        request("$BASE/index.php?page=post&s=view&id=${encode(id)}").toString(Charsets.UTF_8)

    private fun fetchPosts(tags: String, page: Int, userId: String, apiKey: String): List<Post> {
        val parameters = linkedMapOf(
            "s" to "post", "q" to "index", "json" to "1", "tags" to tags,
            "pid" to page.coerceAtLeast(0).toString(), "limit" to "51"
        )
        if (userId.isNotBlank() && apiKey.isNotBlank()) {
            parameters["user_id"] = userId
            parameters["api_key"] = apiKey
        }
        val body = request(dapiUrl(parameters)).toString(Charsets.UTF_8)
        runCatching { json.decodeFromString<List<Post>>(body) }.getOrNull()?.let { return it.map(::cleanApiPost) }
        runCatching { json.decodeFromString<WrappedPosts>(body).items }.getOrNull()?.takeIf { it.isNotEmpty() }
            ?.let { return it.map(::cleanApiPost) }
        parseXmlPosts(body)?.takeIf { it.isNotEmpty() }?.let { return it.map(::cleanApiPost) }
        if (body.trim() in listOf("[]", "{}", "")) return emptyList()
        throw IOException("Could not parse API response: ${body.take(180)}")
    }

    /** API fields can be empty strings, and tags contain HTML entities. */
    private fun cleanApiPost(post: Post) = post.copy(
        file_url = post.file_url?.trim()?.takeIf(String::isNotEmpty),
        preview_url = post.preview_url?.trim()?.takeIf(String::isNotEmpty),
        sample_url = post.sample_url?.trim()?.takeIf(String::isNotEmpty),
        tags = decode(post.tags)
    )

    private fun fetchTotal(tags: String, userId: String, apiKey: String): Int {
        val url = dapiUrl(mapOf(
            "s" to "post", "q" to "index", "tags" to tags, "limit" to "1",
            "user_id" to userId, "api_key" to apiKey
        ))
        val xml = request(url).toString(Charsets.UTF_8)
        return Regex("count=['\"](\\d+)['\"]").find(xml)?.groupValues?.get(1)?.toIntOrNull() ?: 0
    }

    private fun fetchBooruPosts(tags: String, page: Int, hideAi: Boolean): List<Post> {
        val url = "$BASE/index.php?page=post&s=list&tags=${encode(tags)}&pid=${page.coerceAtLeast(0) * 42}"
        val html = request(url, "filter_ai=${if (hideAi) 1 else 0}").toString(Charsets.UTF_8)
        if (html.isBlank()) return emptyList()

        val posts = parseBooruPosts(html)
        if (posts.isNotEmpty()) return posts
        val lower = html.lowercase()
        if (lower.contains("no results") || lower.contains("no posts") || lower.contains("nothing found")) return emptyList()
        throw IOException("Could not parse rule34.xxx page: ${html.take(180)}")
    }

    /** One place for headers, cookies, retries, age-verification and CAPTCHA detection. */
    private fun request(url: String, extraCookie: String? = null): ByteArray {
        val host = URL(url).host
        var lastError: Exception? = null
        for (attempt in 0..1) {
            val connection = URL(url).openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 20_000
                connection.readTimeout = 25_000
                connection.setRequestProperty("Referer", "$BASE/")
                connection.setRequestProperty("User-Agent", session.getString(KEY_UA, null)?.takeIf(String::isNotBlank) ?: DEFAULT_UA)
                val saved = if (host == "rule34.xxx" || host.endsWith(".rule34.xxx")) session.getString(KEY_COOKIES, null) else null
                val cookie = listOfNotNull(saved, extraCookie).filter(String::isNotBlank).joinToString("; ")
                if (cookie.isNotEmpty()) connection.setRequestProperty("Cookie", cookie)

                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.use { it.readBytes() } ?: byteArrayOf()

                if (host == "rule34.xxx") {
                    val text = body.toString(Charsets.UTF_8)
                    if (isAgeVerificationPage(text)) throw AgeVerificationException()
                    if (isCaptchaPage(text)) {
                        if (attempt == 0 && !session.getString(KEY_COOKIES, null).isNullOrBlank()) {
                            session.edit().remove(KEY_COOKIES).apply()
                            Thread.sleep(250)
                            continue
                        }
                        throw CaptchaRequiredException(text)
                    }
                }
                if (code in 200..299) return body

                val temporary = code == 403 || code == 408 || code == 425 || code == 429 || code >= 500
                if (attempt == 0 && temporary) {
                    Thread.sleep(450)
                    continue
                }
                throw IOException("Server returned HTTP $code")
            } catch (e: IOException) {
                lastError = e
                if (e is java.net.SocketTimeoutException || e is java.net.UnknownHostException || e is java.net.ConnectException || e.message?.contains("reset", true) == true) {
                    if (attempt == 0) { Thread.sleep(450); continue }
                }
                throw e
            } finally {
                connection.disconnect()
            }
        }
        throw lastError ?: IOException("Server returned an unexpected response")
    }

    private fun isAgeVerificationPage(html: String): Boolean {
        val lower = html.lowercase()
        return lower.contains("age verification") || lower.contains("age-verification") ||
            lower.contains("verify your age") || lower.contains("age check required")
    }

    private fun isCaptchaPage(html: String): Boolean {
        val lower = html.lowercase()
        val title = Regex("<title[^>]*>([\\s\\S]*?)</title>").find(lower)?.groupValues?.get(1)?.trim().orEmpty()
        return isCaptchaContent(html) || title.contains("captcha") || lower.contains("class=\"captcha-box\"") || lower.contains("class='captcha-box'") ||
            lower.contains("id=\"challenge-form\"") || lower.contains("id='challenge-form'") || lower.contains("cf-chl-")
    }

    private fun isCaptchaContent(html: String): Boolean {
        val text = Jsoup.parse(html).text().lowercase()
        return text.contains("captcha") || text.contains("verify you are human") ||
            text.contains("checking your browser") || text.contains("complete the security check")
    }

    // ───────────────────────── Booru HTML parsing ─────────────────────────

    private fun parseBooruPosts(html: String): List<Post> {
        val document = Jsoup.parse(html, BASE)
        val seen = linkedMapOf<String, Post>()
        for (link in document.select("a[href*='page=post'][href*='s=view'][href*='id=']")) {
            val id = Regex("[?&]id=(\\d+)").find(link.attr("href"))?.groupValues?.get(1) ?: continue
            val image = link.selectFirst("img") ?: continue
            val src = image.attr("src").ifBlank { image.attr("data-src") }
            val preview = absolute(src) ?: continue
            val block = link.closest(".thumb") ?: link.parent()
            val marker = block?.outerHtml().orEmpty()
            // Placeholder names keep video/GIF classification until the post page is opened.
            val placeholder = when {
                Regex("video|\\.mp4|\\.webm", RegexOption.IGNORE_CASE).containsMatchIn(marker) -> "video.mp4"
                Regex("gif|animated", RegexOption.IGNORE_CASE).containsMatchIn(marker) -> "animated.gif"
                else -> null
            }
            seen.putIfAbsent(id, Post(id, file_url = placeholder, preview_url = preview, sample_url = preview, source_mode = "booru"))
        }
        return seen.values.toList()
    }

    private fun parseBooruPostDetail(html: String, id: String): Post? {
        val doc = Jsoup.parse(html, BASE)

        // The displayed #image is usually a sample: the "Original image" link is the real file.
        val links = doc.select("a[href]")
        val original = (links.firstOrNull { Regex("(?i)^original\\s+(image|video)$").matches(it.text().trim()) }
            ?: links.firstOrNull { it.text().trim().equals("download", true) })
            ?.absUrl("href")?.takeIf(String::isNotBlank)

        val image = doc.selectFirst("#image")
        val video = doc.selectFirst("video")
        val videoSource = video?.selectFirst("source")
        val displayed = videoSource?.absUrl("src")?.takeIf(String::isNotBlank)
            ?: videoSource?.absUrl("srcset")?.substringBefore(' ')?.takeIf(String::isNotBlank)
            ?: video?.absUrl("src")?.takeIf(String::isNotBlank)
            ?: doc.selectFirst("meta[property=og:video], meta[property=og:video:url]")?.absUrl("content")?.takeIf(String::isNotBlank)
            ?: image?.absUrl("src")?.takeIf(String::isNotBlank)
        val preview = doc.selectFirst("meta[property=og:image]")?.attr("abs:content")?.takeIf(String::isNotBlank)
            ?: image?.absUrl("src")?.takeIf(String::isNotBlank)

        // Sidebar: <li class="tag-type-character tag"><a>?</a> <a href="...tags=NAME">NAME</a></li>
        val tagTypes = linkedMapOf<String, String>()
        val tags = linkedSetOf<String>()
        for (li in doc.select("li[class*=tag-type-]")) {
            val href = li.select("a[href*=tags=]").firstOrNull()?.attr("href") ?: continue
            val name = formDecode(href.substringAfter("tags=").substringBefore('&')).trim()
            if (name.isEmpty()) continue
            tags += name
            Regex("tag-type-([a-z_]+)").find(li.className())?.groupValues?.get(1)?.let { tagTypes[name] = it.lowercase() }
        }
        // The edit form textarea is an additional source of tags.
        doc.selectFirst("textarea#tags")?.wholeText()?.split(Regex("\\s+"))?.filter(String::isNotBlank)?.let { tags += it }
        if (tags.isEmpty()) {
            for (a in doc.select("a[href*='page=post'][href*='s=list'][href*='tags=']")) {
                val name = formDecode(a.attr("href").substringAfter("tags=").substringBefore('&')).trim()
                if (name.isNotEmpty()) tags += name
            }
        }

        val createdAt = Regex("Posted:\\s*(?:</[^>]+>\\s*)*([0-9]{4}-[0-9]{2}-[0-9]{2}\\s+[0-9:]{8})").find(html)?.groupValues?.get(1)
            ?: Regex("([0-9]{4}-[0-9]{2}-[0-9]{2}\\s+[0-9:]{8})").find(html)?.groupValues?.get(1)

        val text = doc.text()
        val score = doc.selectFirst("span[id^=psc]")?.text()?.trim()?.takeIf { Regex("[+-]?\\d+").matches(it) }
            ?: Regex("Score:\\s*([+-]?\\d+)", RegexOption.IGNORE_CASE).find(text)?.groupValues?.get(1)

        var width: String? = null
        var height: String? = null
        Regex("Size:\\s*(\\d+)\\s*x\\s*(\\d+)", RegexOption.IGNORE_CASE).find(text)?.let {
            width = it.groupValues[1]; height = it.groupValues[2]
        }
        if (width == null) Regex("(\\d{3,5})\\s*[x×]\\s*(\\d{3,5})").find(text)?.let {
            width = it.groupValues[1]; height = it.groupValues[2]
        }
        if (width == null) {
            val w = doc.selectFirst("meta[property=og:image:width]")?.attr("content")
            val h = doc.selectFirst("meta[property=og:image:height]")?.attr("content")
            if (!w.isNullOrBlank() && !h.isNullOrBlank()) { width = w; height = h }
        }

        // For video posts, keep the actual video URL first. Falling back to og:image here
        // makes the viewer try to play the preview image as a video.
        val isVideoPost = video != null || original?.substringBefore('?')?.lowercase()?.let { it.endsWith(".mp4") || it.endsWith(".webm") } == true
        val file = if (isVideoPost) original ?: displayed else original ?: displayed ?: preview
        if (file == null && preview == null && tags.isEmpty()) return null
        return Post(
            id = id, file_url = file, preview_url = preview, sample_url = displayed ?: preview,
            tags = tags.joinToString(" "), score = score, width = width, height = height,
            created_at = createdAt, tag_types = tagTypes, source_mode = "booru"
        )
    }

    private fun parseBooruComments(html: String, postId: String): List<PostComment> {
        val doc = Jsoup.parse(html, BASE)
        val results = mutableListOf<PostComment>()
        for (block in doc.select("div[id~=^c\\d+$]")) {
            val id = block.id().removePrefix("c")
            val creatorLink = block.selectFirst("a[href*=uname=]")
            val creator = creatorLink?.attr("href")?.substringAfter("uname=")?.substringBefore('&')?.let(::formDecode)
                ?: creatorLink?.text().orEmpty()
            val createdAt = block.selectFirst("span.date")?.text()?.trim()?.takeIf(String::isNotBlank)
                ?: Regex("Posted on ([0-9\\-: ]+)").find(block.text())?.groupValues?.get(1)?.trim()
            val body = block.selectFirst(".body, .col2, .content")?.text()?.trim().orEmpty()
            if (body.isNotBlank()) results += PostComment(id, postId, creator.trim(), created_at = createdAt, body = body)
        }
        return results
    }

    // ───────────────────────── XML fallbacks ─────────────────────────

    private fun parseXmlComments(xml: String): List<PostComment>? = parseXml(xml, "comment") { a ->
        PostComment(
            id = a.getValue("id") ?: "comment-${System.nanoTime()}", post_id = a.getValue("post_id"),
            creator = a.getValue("creator") ?: "", creator_id = a.getValue("creator_id"),
            created_at = a.getValue("created_at"), body = decode(a.getValue("body") ?: "")
        )
    }

    private fun parseXmlTag(xml: String): TagInfo? = parseXml(xml, "tag") { a ->
        val name = a.getValue("name") ?: a.getValue("tag") ?: ""
        TagInfo(id = a.getValue("id") ?: name, name = name, count = a.getValue("count"), type = a.getValue("type"))
    }?.firstOrNull()

    private fun parseXmlPosts(xml: String): List<Post>? = parseXml(xml, "post") { a ->
        Post(
            id = a.getValue("id") ?: "post-${System.nanoTime()}",
            file_url = a.getValue("file_url"), preview_url = a.getValue("preview_url"), sample_url = a.getValue("sample_url"),
            tags = a.getValue("tags") ?: "", score = a.getValue("score"),
            width = a.getValue("width"), height = a.getValue("height"), created_at = a.getValue("created_at")
        )
    }

    private fun <T> parseXml(xml: String, element: String, build: (Attributes) -> T): List<T>? = runCatching {
        val items = mutableListOf<T>()
        val handler = object : DefaultHandler() {
            override fun startElement(uri: String?, localName: String?, qName: String?, attributes: Attributes) {
                if (qName == element) items += build(attributes)
            }
        }
        SAXParserFactory.newInstance().newSAXParser().parse(xml.byteInputStream(), handler)
        items
    }.getOrNull()

    // ───────────────────────── Helpers ─────────────────────────

    private fun absolute(value: String): String? = value.takeIf(String::isNotBlank)?.let {
        if (it.startsWith("//")) "https:$it" else runCatching { java.net.URI(BASE).resolve(decode(it)).toString() }.getOrNull()
    }

    private fun decode(value: String): String = if ('&' in value) Parser.unescapeEntities(value, false) else value

    private fun formDecode(value: String): String =
        runCatching { URLDecoder.decode(value.replace("+", " "), "UTF-8") }.getOrDefault(value.replace("+", " "))

    private fun dapiUrl(parameters: Map<String, String>): String {
        val all = linkedMapOf("page" to "dapi").apply { putAll(parameters) }
        return "https://api.rule34.xxx/index.php?" + all.entries.joinToString("&") { "${encode(it.key)}=${encode(it.value)}" }
    }

    private fun blockedTags(blacklist: String) =
        blacklist.split(Regex("[\\s,]+")).map { it.trim('#', '-', ' ') }.filter(String::isNotBlank)

    private fun normalizeTags(value: String) =
        value.split(Regex("\\s+")).map { it.trim('#', ' ') }.filter(String::isNotBlank).joinToString(" ")

    /** Keeps Rule34 operators (wildcards, exclusions, fuzzy tags, OR groups); only `#` prefixes are removed. */
    private fun normalizeBooruTagQuery(value: String) =
        value.split(Regex("\\s+")).map { it.trim('#', ' ') }.filter(String::isNotBlank).joinToString(" ")

    private fun encode(value: String) = URLEncoder.encode(value, "UTF-8")

    @Serializable
    private data class WrappedPosts(
        @SerialName("posts") val postsPlural: List<Post> = emptyList(),
        @SerialName("post") val posts: List<Post> = emptyList()
    ) {
        val items: List<Post> get() = postsPlural.ifEmpty { posts }
    }

    @Serializable
    private data class WrappedTags(
        @SerialName("tags") val tagsPlural: List<TagInfo> = emptyList(),
        @SerialName("tag") val tags: List<TagInfo> = emptyList()
    ) {
        val items: List<TagInfo> get() = tagsPlural.ifEmpty { tags }
    }
}
