package com.rule34swift.android

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rule34swift.android.data.AppPreferences
import com.rule34swift.android.data.Post
import com.rule34swift.android.data.Rule34Repository
import com.rule34swift.android.data.TagSuggestion
import com.rule34swift.android.data.TagInfo
import com.rule34swift.android.data.PostComment
import com.rule34swift.android.data.FavoritesStore
import com.rule34swift.android.data.CaptchaRequiredException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class GalleryViewModel(application: Application) : AndroidViewModel(application) {
    private val preferences = AppPreferences(application)
    private val repository = Rule34Repository(application)
    private val favoritesStore = FavoritesStore()
    private val _state = MutableStateFlow(GalleryState())
    val state: StateFlow<GalleryState> = _state.asStateFlow()
    private var suggestionJob: Job? = null
    private var searchJob: Job? = null
    private var infoJob: Job? = null
    private var postInfoWaitingForCaptcha: Post? = null

    init {
        // First launch: load the newest posts right away. If rule34.xxx answers with a CAPTCHA,
        // the screen shows the verification WebView first and repeats this search once it is passed.
        _state.value = _state.value.copy(loading = true)
        viewModelScope.launch {
            preferences.migrateCredentials()
            val saved = preferences.settings.first()
            _state.value = _state.value.copy(settings = saved)
            search("")
        }
        viewModelScope.launch {
            launch {
                preferences.favorites.collect { raw ->
                    val saved = runCatching { Json.decodeFromString<List<Post>>(raw) }.getOrDefault(emptyList())
                    _state.value = _state.value.copy(favorites = saved)
                }
            }
            preferences.settings.collect { prefs -> _state.value = _state.value.copy(settings = prefs) }
        }
    }

    fun updateQuery(query: String) {
        _state.value = _state.value.copy(query = query)
        suggestionJob?.cancel()
        val token = query.trimEnd().substringAfterLast(' ')
        val clean = token.trimStart('#', '-', '*', '(').trimEnd('*', '~', ')', ',')
        if (query.endsWith(' ') || clean.length < 2) {
            _state.value = _state.value.copy(suggestions = emptyList())
            return
        }
        suggestionJob = viewModelScope.launch {
            delay(250)
            val suggestions = runCatching { repository.autocomplete(clean) }.getOrDefault(emptyList())
            if (_state.value.query == query) _state.value = _state.value.copy(suggestions = suggestions)
        }
    }

    fun applySuggestion(suggestion: TagSuggestion) {
        val query = _state.value.query
        val tokenStart = query.indexOfLast { it.isWhitespace() } + 1
        val token = query.substring(tokenStart)
        val prefix = token.takeWhile { it == '-' || it == '(' || it == '*' }
        val suffix = token.reversed().takeWhile { it == '*' || it == '~' || it == ')' || it == ',' }.reversed()
        updateQuery(query.substring(0, tokenStart) + prefix + suggestion.value + suffix + " ")
        _state.value = _state.value.copy(suggestions = emptyList())
    }

    fun search(query: String = _state.value.query) {
        searchJob?.cancel()
        _state.value = _state.value.copy(query = query, page = 0, loading = true, error = null, suggestions = emptyList())
        searchJob = viewModelScope.launch { loadPage(0) }
    }

    fun nextPage() {
        val next = _state.value.page + 1
        searchJob?.cancel()
        searchJob = viewModelScope.launch { loadPage(next) }
    }

    fun prevPage() {
        val previous = (_state.value.page - 1).coerceAtLeast(0)
        if (previous == _state.value.page) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch { loadPage(previous) }
    }

    /** The CAPTCHA WebView passed: keep its cookies/User-Agent and repeat the search. */
    fun onCaptchaSolved(cookieHeader: String?, userAgent: String?) {
        repository.saveSession(cookieHeader, userAgent)
        _state.value = _state.value.copy(captchaHtml = null)
        val retryInfo = postInfoWaitingForCaptcha
        postInfoWaitingForCaptcha = null
        retryInfo?.let(::loadPostInfo)
        search()
    }

    private suspend fun loadPage(page: Int) {
        _state.value = _state.value.copy(loading = true, error = null, captchaHtml = null)
        runCatching {
            val current = _state.value
            repository.search(
                current.query, page, current.settings.blacklist, current.settings.hideAi,
                current.settings.userId, current.settings.apiKey, current.settings.searchMode
            )
        }.onSuccess { result ->
            _state.value = _state.value.copy(posts = result.posts, total = result.total, page = page, loading = false)
        }.onFailure { error ->
            if (error is kotlinx.coroutines.CancellationException) throw error
            _state.value = _state.value.copy(
                loading = false, posts = emptyList(), total = 0,
                error = error.localizedMessage ?: getApplication<Application>().getString(R.string.load_posts_failed),
                captchaHtml = (error as? CaptchaRequiredException)?.html
            )
        }
    }

    fun loadPostInfo(post: Post) {
        infoJob?.cancel()
        postInfoWaitingForCaptcha = null
        _state.value = _state.value.copy(infoLoading = true, infoError = null, infoTags = emptyList(), comments = emptyList())
        infoJob = viewModelScope.launch {
            runCatching {
                val resolvedPost = if (post.isBooru) repository.fetchBooruPost(post.id) ?: post else post
                val uniqueNames = resolvedPost.tagList
                val knownTags = uniqueNames.mapNotNull { name ->
                    resolvedPost.tag_types[name]?.let { TagInfo(name, name, type = it) }
                }
                val unknownNames = uniqueNames.filterNot { resolvedPost.tag_types.containsKey(it) }.take(12)
                val resolved = unknownNames.mapNotNull { name -> runCatching { repository.fetchTagInfo(name) }.getOrNull() }
                    .map { it.copy(name = it.effectiveName) }
                val allTags = (knownTags + resolved).associateBy { it.name }.toMutableMap()
                uniqueNames.forEach { name -> allTags.putIfAbsent(name, TagInfo(name, name)) }
                val comments = if (post.isBooru) repository.fetchBooruComments(post.id)
                    else repository.fetchComments(post.id, _state.value.settings.userId, _state.value.settings.apiKey)
                uniqueNames.mapNotNull(allTags::get) to comments
            }.onSuccess { (tags, comments) ->
                _state.value = _state.value.copy(infoLoading = false, infoTags = tags, comments = comments)
            }.onFailure { error ->
                if (error is kotlinx.coroutines.CancellationException) throw error
                _state.value = _state.value.copy(
                    infoLoading = false,
                    infoError = error.localizedMessage ?: getApplication<Application>().getString(R.string.load_info_failed),
                    captchaHtml = (error as? CaptchaRequiredException)?.html
                )
                postInfoWaitingForCaptcha = if (error is CaptchaRequiredException) post else null
            }
        }
    }

    // Match iOS: Booru search results and saved favorites can retain a sample URL in file_url.
    // Refresh from the post page before opening so the viewer receives the original media URL.
    suspend fun resolvePostForViewing(post: Post): Post = if (post.isBooru) {
        runCatching { repository.fetchBooruPost(post.id) }.getOrNull() ?: post
    } else post

    fun exportFavorites(): ByteArray = favoritesStore.export(_state.value.favorites)

    fun importFavorites(data: ByteArray, onResult: (Result<Int>) -> Unit) {
        viewModelScope.launch {
            runCatching { favoritesStore.import(data, _state.value.favorites) }.onSuccess { result ->
                _state.value = _state.value.copy(favorites = result.items)
                preferences.saveFavorites(Json.encodeToString(result.items))
                onResult(Result.success(result.addedCount))
            }.onFailure { error -> onResult(Result.failure(error)) }
        }
    }

    fun toggleFavorite(post: Post) {
        viewModelScope.launch {
            val current = _state.value.favorites.toMutableList()
            val found = current.indexOfFirst { it.id == post.id }
            if (found >= 0) current.removeAt(found)
            else current.add(0, post.copy(source_mode = post.source_mode ?: _state.value.settings.searchMode))
            _state.value = _state.value.copy(favorites = current)
            preferences.saveFavorites(Json.encodeToString(current))
        }
    }

    fun saveGalleryQuality(value: String) = viewModelScope.launch { preferences.saveGalleryQuality(value) }
    fun saveFullViewQuality(value: String) = viewModelScope.launch { preferences.saveFullViewQuality(value) }
    fun saveSearchMode(value: String) = viewModelScope.launch { preferences.saveSearchMode(value) }
    fun saveLanguage(value: String) = viewModelScope.launch { preferences.saveLanguage(value) }
    fun saveTheme(mode: String) = viewModelScope.launch { preferences.saveTheme(mode) }
    fun saveBlacklist(value: String) = viewModelScope.launch { preferences.saveBlacklist(value) }
    fun saveHideAi(value: Boolean) = viewModelScope.launch { preferences.saveHideAi(value) }
    fun saveCredentials(userId: String, apiKey: String) = viewModelScope.launch { preferences.saveCredentials(userId, apiKey) }
}

data class GalleryState(
    val query: String = "",
    val posts: List<Post> = emptyList(),
    val favorites: List<Post> = emptyList(),
    val suggestions: List<TagSuggestion> = emptyList(),
    val page: Int = 0,
    val total: Int = 0,
    val loading: Boolean = false,
    val error: String? = null,
    val settings: AppPreferences.Settings = AppPreferences.Settings("dark", "", true, "", "", "medium", "high", "booru", "system"),
    val infoLoading: Boolean = false,
    val infoError: String? = null,
    val infoTags: List<TagInfo> = emptyList(),
    val comments: List<PostComment> = emptyList(),
    /** Not null while rule34.xxx asks for a CAPTCHA: the challenge page to show in a WebView. */
    val captchaHtml: String? = null
)
