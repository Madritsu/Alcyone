package com.rule34swift.android

import android.os.Bundle
import android.content.res.Configuration
import android.os.LocaleList
import java.util.Locale
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.SubcomposeAsyncImage
import coil.Coil
import coil.ImageLoader
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import com.rule34swift.android.data.Post
import com.rule34swift.android.data.PostMediaType
import com.rule34swift.android.data.TagCategory
import com.rule34swift.android.ui.AppSectionCard
import com.rule34swift.android.ui.Rule34SwiftTheme
import com.rule34swift.android.ui.cardBorderColor
import com.rule34swift.android.ui.cardSurfaceColor
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Gif
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.annotation.StringRes
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.rule34swift.android.data.sessionUserAgent
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val LocalQuality = staticCompositionLocalOf { "medium" }

class MainActivity : ComponentActivity() {
    private val viewModel: GalleryViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        applyLanguage(viewModel.state.value.settings.language)
        setContent {
            val state by viewModel.state.collectAsState()
            LaunchedEffect(state.settings.language) { applyLanguage(state.settings.language) }
            Rule34SwiftTheme(themeMode = state.settings.theme) {
                Rule34SwiftApp(
                    state = state,
                    clearCache = { clearImageCache(this@MainActivity) },
                    onSearch = viewModel::search,
                    onQueryChange = viewModel::updateQuery,
                    onApplySuggestion = viewModel::applySuggestion,
                    onPrevPage = viewModel::prevPage,
                    onNextPage = viewModel::nextPage,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onLoadPostInfo = viewModel::loadPostInfo,
                    onExportFavorites = viewModel::exportFavorites,
                    onImportFavorites = viewModel::importFavorites,
                    onTheme = viewModel::saveTheme,
                    onBlacklist = viewModel::saveBlacklist,
                    onHideAi = viewModel::saveHideAi,
                    onCredentials = viewModel::saveCredentials,
                    onGalleryQuality = viewModel::saveGalleryQuality,
                    onFullViewQuality = viewModel::saveFullViewQuality,
                    onSearchMode = viewModel::saveSearchMode,
                    onLanguage = viewModel::saveLanguage,
                    onResolvePost = viewModel::resolvePostForViewing,
                    onCaptchaSolved = viewModel::onCaptchaSolved
                )
            }
        }
    }

    @Suppress("DEPRECATION")
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        applyLanguage(viewModel.state.value.settings.language)
    }

    private fun applyLanguage(language: String) {
        val locale = when (language) {
            "ru" -> Locale.forLanguageTag("ru")
            "en" -> Locale.ENGLISH
            else -> Locale.getDefault()
        }
        Locale.setDefault(locale)
        val configuration = Configuration(resources.configuration)
        configuration.setLocale(locale)
        configuration.setLocales(LocaleList(locale))
        resources.updateConfiguration(configuration, resources.displayMetrics)
    }
}

/** Material 3 window width classes (compact < 600dp, medium < 840dp, expanded >= 840dp). */
private enum class WindowWidth { Compact, Medium, Expanded }

@Composable
private fun rememberWindowWidth(): WindowWidth {
    val widthDp = LocalConfiguration.current.screenWidthDp
    return when {
        widthDp < 600 -> WindowWidth.Compact
        widthDp < 840 -> WindowWidth.Medium
        else -> WindowWidth.Expanded
    }
}

private enum class AppTab(@StringRes val labelRes: Int, val icon: ImageVector, val selectedIcon: ImageVector) {
    Search(R.string.tab_search, Icons.Outlined.Search, Icons.Rounded.Search),
    Favorites(R.string.tab_favorites, Icons.Outlined.Favorite, Icons.Rounded.Favorite),
    Settings(R.string.tab_settings, Icons.Outlined.Settings, Icons.Rounded.Settings)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Rule34SwiftApp(
    state: GalleryState,
    clearCache: () -> Unit,
    onSearch: (String) -> Unit,
    onQueryChange: (String) -> Unit,
    onApplySuggestion: (com.rule34swift.android.data.TagSuggestion) -> Unit,
    onPrevPage: () -> Unit,
    onNextPage: () -> Unit,
    onToggleFavorite: (Post) -> Unit,
    onLoadPostInfo: (Post) -> Unit,
    onExportFavorites: () -> ByteArray,
    onImportFavorites: (ByteArray, (Result<Int>) -> Unit) -> Unit,
    onTheme: (String) -> Unit,
    onBlacklist: (String) -> Unit,
    onHideAi: (Boolean) -> Unit,
    onCredentials: (String, String) -> Unit,
    onGalleryQuality: (String) -> Unit,
    onFullViewQuality: (String) -> Unit,
    onSearchMode: (String) -> Unit,
    onLanguage: (String) -> Unit,
    onResolvePost: suspend (Post) -> Post,
    onCaptchaSolved: (String?, String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tabs = AppTab.values()
    var selectedTab by rememberSaveable { mutableStateOf(0) }
    var settingsVisit by remember { mutableIntStateOf(0) }
    // One viewer for every tab: it is drawn above the whole Scaffold (full screen, no bars).
    var viewerPost by remember { mutableStateOf<Post?>(null) }
    var showInfo by remember { mutableStateOf(false) }
    var showCaptchaDialog by remember { mutableStateOf(false) }
    LaunchedEffect(state.captchaHtml) { if (state.captchaHtml != null) showCaptchaDialog = true }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val colors = MaterialTheme.colorScheme

    BackHandler(enabled = viewerPost != null) { if (showInfo) showInfo = false else viewerPost = null }

    val useRail = rememberWindowWidth() != WindowWidth.Compact
    // Keeps the last post so the viewer can finish its exit animation after viewerPost became null.
    var lastViewerPost by remember { mutableStateOf<Post?>(null) }
    LaunchedEffect(viewerPost) { if (viewerPost != null) lastViewerPost = viewerPost }
    val selectTab: (Int) -> Unit = { index ->
        if (index == AppTab.Settings.ordinal && selectedTab != index) settingsVisit++
        selectedTab = index
    }
    val tabIcon: @Composable (AppTab, Boolean, String) -> Unit = { tab, selected, label ->
        val icon = if (selected) tab.selectedIcon else tab.icon
        if (tab == AppTab.Favorites && state.favorites.isNotEmpty()) {
            BadgedBox(badge = { Badge { Text(state.favorites.size.coerceAtMost(99).toString()) } }) { Icon(icon, label) }
        } else Icon(icon, label)
    }

    // Update dialog (GitHub Releases) and the quiet check at launch.
    UpdatePrompt()

    Box(Modifier.fillMaxSize()) {
      Row(Modifier.fillMaxSize().background(colors.background)) {
        if (useRail) {
            // Tablets / foldables / landscape: navigation rail on the start edge (Material 3 guidance).
            NavigationRail(containerColor = colors.surface) {
                Spacer(Modifier.weight(1f))
                tabs.forEachIndexed { index, tab ->
                    val selected = selectedTab == index
                    val label = stringResource(tab.labelRes)
                    NavigationRailItem(
                        selected = selected,
                        onClick = { selectTab(index) },
                        icon = { tabIcon(tab, selected, label) },
                        label = { Text(label) },
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
            }
        }
        Scaffold(
            modifier = Modifier.weight(1f)
                .consumeWindowInsets(if (useRail) WindowInsets.systemBars.only(WindowInsetsSides.Start) else WindowInsets(0))
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor = colors.background,
            topBar = {
                LargeTopAppBar(
                    title = {
                        AnimatedContent(
                            targetState = selectedTab, label = "title",
                            transitionSpec = { fadeIn(tween(200, delayMillis = 60)) togetherWith fadeOut(tween(80)) }
                        ) { Text(stringResource(tabs[it].labelRes)) }
                    },
                    scrollBehavior = scrollBehavior,
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = colors.background,
                        scrolledContainerColor = colors.surfaceContainer
                    )
                )
            },
            bottomBar = {
                if (!useRail) NavigationBar(containerColor = colors.surfaceContainer) {
                    tabs.forEachIndexed { index, tab ->
                        val selected = selectedTab == index
                        val label = stringResource(tab.labelRes)
                        NavigationBarItem(
                            selected = selected,
                            onClick = { selectTab(index) },
                            icon = { tabIcon(tab, selected, label) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        ) { padding ->
            CompositionLocalProvider(LocalQuality provides state.settings.galleryQuality) {
                // Material "fade through": the old screen fades out first, the new one fades and scales in.
                AnimatedContent(
                    targetState = selectedTab, label = "tabs", modifier = Modifier.padding(padding),
                    transitionSpec = {
                        (fadeIn(tween(220, delayMillis = 90)) + scaleIn(tween(220, delayMillis = 90), initialScale = 0.94f)) togetherWith fadeOut(tween(90))
                    }
                ) { index ->
                    when (tabs[index]) {
                        AppTab.Search -> GalleryScreen(
                            state, onSearch, onQueryChange, onApplySuggestion, onPrevPage, onNextPage,
                            onToggleFavorite, onOpenPost = { viewerPost = it }, onShowCaptcha = { showCaptchaDialog = true }
                        )
                        AppTab.Favorites -> FavoritesScreen(state, onToggleFavorite, onOpenPost = { viewerPost = it })
                        AppTab.Settings -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                            SettingsScreen(
                                state, settingsVisit, context.applicationContext, scope, clearCache, onTheme, onBlacklist, onHideAi, onCredentials,
                                onGalleryQuality, onFullViewQuality, onSearchMode, onLanguage, onExportFavorites, onImportFavorites
                            )
                        }
                    }
                }
            }
        }

      }

        androidx.compose.animation.AnimatedVisibility(
            visible = viewerPost != null,
            enter = fadeIn(tween(220)) + scaleIn(tween(300, easing = FastOutSlowInEasing), initialScale = 0.92f),
            exit = fadeOut(tween(180)) + scaleOut(tween(220, easing = FastOutSlowInEasing), targetScale = 0.92f),
            modifier = Modifier.fillMaxSize()
        ) {
            val post = viewerPost ?: lastViewerPost ?: return@AnimatedVisibility
            Box(Modifier.fillMaxSize()) {
                PostViewer(
                    post = post,
                    favorite = state.favorites.any { it.id == post.id },
                    quality = state.settings.fullViewQuality,
                    onResolve = onResolvePost,
                    onResolved = { viewerPost = it },
                    onClose = { viewerPost = null },
                    onFavorite = onToggleFavorite,
                    onInfo = { onLoadPostInfo(it); showInfo = true }
                )
            if (showInfo) PostInfoDialog(
                state, post,
                onClose = { showInfo = false },
                onSearchTag = { tag ->
                    showInfo = false; viewerPost = null; selectedTab = 0
                    onQueryChange(tag); onSearch(tag)
                }
            )
            }
        }

        if (showCaptchaDialog) {
            state.captchaHtml?.let { captchaHtml ->
                CaptchaDialog(
                    html = captchaHtml,
                    onDismiss = { showCaptchaDialog = false },
                    onVerified = { cookieHeader, userAgent ->
                        showCaptchaDialog = false
                        onCaptchaSolved(cookieHeader, userAgent)
                    }
                )
            }
        }
    }
}

@Composable
private fun GalleryScreen(
    state: GalleryState,
    onSearch: (String) -> Unit,
    onQueryChange: (String) -> Unit,
    onApplySuggestion: (com.rule34swift.android.data.TagSuggestion) -> Unit,
    onPrevPage: () -> Unit,
    onNextPage: () -> Unit,
    onToggleFavorite: (Post) -> Unit,
    onOpenPost: (Post) -> Unit,
    onShowCaptcha: () -> Unit
) {
    val canGoBack = state.page > 0 && !state.loading
    val canGoForward = !state.loading && state.posts.size >= if (state.settings.searchMode == "booru") 40 else 51

    Column(Modifier.fillMaxSize()) {
        SearchField(
            state.query, state.suggestions, onQueryChange, onApplySuggestion, onSearch,
            Modifier.align(Alignment.CenterHorizontally).widthIn(max = 720.dp).padding(horizontal = 16.dp, vertical = 8.dp)
        )
        AnimatedVisibility(visible = state.loading && state.posts.isNotEmpty()) {
            LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 4.dp).clip(CircleShape))
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                state.captchaHtml != null ->
                    EmptyState(Icons.Rounded.Shield, stringResource(R.string.captcha_required), stringResource(R.string.captcha_explanation), stringResource(R.string.complete_verification)) { onShowCaptcha() }
                state.error != null && state.posts.isEmpty() ->
                    EmptyState(Icons.Rounded.ErrorOutline, stringResource(R.string.load_failed), state.error, stringResource(R.string.retry)) { onSearch(state.query) }
                state.loading && state.posts.isEmpty() ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                state.posts.isEmpty() -> if (state.query.isBlank())
                    EmptyState(Icons.Rounded.Search, stringResource(R.string.start_search), stringResource(R.string.search_example))
                else EmptyState(Icons.Rounded.SearchOff, stringResource(R.string.nothing_found), stringResource(R.string.no_results_hint))
                else -> Column(Modifier.fillMaxSize().pageSwipe(canGoBack, canGoForward, onPrevPage, onNextPage)) {
                    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            if (state.settings.searchMode == "booru") stringResource(R.string.page_number, state.page + 1) else stringResource(R.string.page_results, state.page + 1, state.total),
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row {
                            IconButton(onClick = onPrevPage, enabled = canGoBack) { Icon(Icons.Rounded.ChevronLeft, stringResource(R.string.previous_page)) }
                            IconButton(onClick = onNextPage, enabled = canGoForward) { Icon(Icons.Rounded.ChevronRight, stringResource(R.string.next_page)) }
                        }
                    }
                    if (state.error != null) ErrorBanner(state.error, { onSearch(state.query) }, Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                    PostGrid(state.posts, state, scrollKey = state.page to state.posts.firstOrNull()?.id, onOpenPost = onOpenPost)
                }
            }
        }
    }

}

/** A horizontal swipe of at least 70 dp flips the page, like on iOS. */
@Composable
private fun Modifier.pageSwipe(canGoBack: Boolean, canGoForward: Boolean, onPrev: () -> Unit, onNext: () -> Unit): Modifier {
    val threshold = with(LocalDensity.current) { 70.dp.toPx() }
    return pointerInput(canGoBack, canGoForward) {
        var total = 0f
        detectHorizontalDragGestures(
            onDragStart = { total = 0f },
            onDragEnd = {
                if (abs(total) >= threshold) {
                    if (total < 0 && canGoForward) onNext() else if (total > 0 && canGoBack) onPrev()
                }
            },
            onDragCancel = { total = 0f },
            onHorizontalDrag = { _, dx -> total += dx }
        )
    }
}

/** CAPTCHA / verification page of rule34.xxx. When it is passed, cookies and User-Agent are saved. */
@Composable
private fun CaptchaDialog(html: String, onDismiss: () -> Unit, onVerified: (String?, String?) -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.statusBarsPadding().navigationBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.complete_rule34_check), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, stringResource(R.string.close)) }
                }
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { context ->
                        android.webkit.WebView(context).also { web ->
                            web.settings.javaScriptEnabled = true
                            web.settings.domStorageEnabled = true
                            val cookies = android.webkit.CookieManager.getInstance()
                            cookies.setAcceptCookie(true)
                            cookies.setAcceptThirdPartyCookies(web, true)
                            val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
                            var done = false
                            var lastCheckedUrl: String? = null
                            web.webViewClient = object : android.webkit.WebViewClient() {
                                override fun onPageFinished(view: android.webkit.WebView, url: String?) {
                                    val finishedUrl = url ?: return
                                    if (!finishedUrl.startsWith("https://rule34.xxx/")) return
                                    view.evaluateJavascript("(function(){return JSON.stringify({text:document.body?document.body.innerText:'',ua:navigator.userAgent});})()") { raw ->
                                        runCatching {
                                            val data = org.json.JSONObject(org.json.JSONTokener(raw).nextValue() as String)
                                            val text = data.optString("text").lowercase()
                                            val blocked = listOf("captcha", "verify you are human", "checking your browser", "complete the security check").any(text::contains)
                                            if (!done && finishedUrl != lastCheckedUrl && !blocked && view.progress >= 100) {
                                                lastCheckedUrl = finishedUrl
                                                cookies.flush()
                                                val cookieHeader = cookies.getCookie(finishedUrl)
                                                val names = cookieHeader.orEmpty().split(';').mapNotNull { it.trim().substringBefore('=').takeIf(String::isNotBlank) }
                                                val hasClearance = names.any { name ->
                                                    val key = name.lowercase()
                                                    key.contains("clearance") || key.contains("captcha") || key.contains("session") || key.startsWith("cf_")
                                                }
                                                val userAgent = data.optString("ua").takeIf(String::isNotBlank)
                                                if (!cookieHeader.isNullOrBlank() && hasClearance) {
                                                    done = true
                                                    onVerified(cookieHeader, userAgent)
                                                } else {
                                                    mainHandler.postDelayed({
                                                        if (done || view.url?.toString() != finishedUrl) return@postDelayed
                                                        cookies.flush()
                                                        val delayedCookie = cookies.getCookie(finishedUrl)
                                                        val delayedNames = delayedCookie.orEmpty().split(';').mapNotNull { it.trim().substringBefore('=').takeIf(String::isNotBlank) }
                                                        val verified = delayedNames.any { name ->
                                                            val key = name.lowercase()
                                                            key.contains("clearance") || key.contains("captcha") || key.contains("session") || key.startsWith("cf_")
                                                        }
                                                        if (!done && !delayedCookie.isNullOrBlank() && verified) {
                                                            done = true
                                                            onVerified(delayedCookie, userAgent)
                                                        }
                                                    }, 700)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            web.loadDataWithBaseURL("https://rule34.xxx/", html, "text/html", "utf-8", null)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun SearchField(
    value: String,
    suggestions: List<com.rule34swift.android.data.TagSuggestion>,
    onValueChange: (String) -> Unit,
    onSuggestion: (com.rule34swift.android.data.TagSuggestion) -> Unit,
    onSubmit: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier) {
        TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSubmit(value) }),
            shape = CircleShape,
            placeholder = { Text(stringResource(R.string.search_tags)) },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            trailingIcon = {
                Row {
                    if (value.isNotEmpty()) IconButton(onClick = { onValueChange("") }) { Icon(Icons.Rounded.Close, stringResource(R.string.clear)) }
                    IconButton(onClick = { onSubmit(value) }) { Icon(Icons.Rounded.Search, stringResource(R.string.search)) }
                }
            },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = colors.surfaceContainerHigh,
                unfocusedContainerColor = colors.surfaceContainerHigh,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                errorIndicatorColor = Color.Transparent
            )
        )
        AnimatedVisibility(visible = suggestions.isNotEmpty(), enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
            androidx.compose.foundation.lazy.LazyRow(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(suggestions.take(10), key = { it.value }) { item ->
                    androidx.compose.material3.AssistChip(
                        onClick = { onSuggestion(item) },
                        label = { Text(item.value) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoritesScreen(
    state: GalleryState,
    onToggleFavorite: (Post) -> Unit,
    onOpenPost: (Post) -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        if (state.favorites.isEmpty()) {
            EmptyState(Icons.Rounded.FavoriteBorder, stringResource(R.string.favorites_empty), stringResource(R.string.favorites_hint))
        } else {
            Text(stringResource(R.string.favorites_saved_count, state.favorites.size), Modifier.padding(horizontal = 20.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            PostGrid(state.favorites, state, onOpenPost = onOpenPost)
        }
    }
}

@Composable
private fun PostGrid(
    posts: List<Post>,
    state: GalleryState,
    modifier: Modifier = Modifier,
    scrollKey: Any? = null,
    onOpenPost: (Post) -> Unit = {}
) {
    val width = rememberWindowWidth()
    // Phones keep 3 columns; the grid grows with the window (about 7-8 columns on a 10" tablet).
    val minTile = when (width) { WindowWidth.Compact -> 100.dp; WindowWidth.Medium -> 124.dp; WindowWidth.Expanded -> 140.dp }
    val edge = if (width == WindowWidth.Compact) 16.dp else 24.dp
    val gridState = rememberLazyGridState()
    LaunchedEffect(scrollKey) { if (scrollKey != null) gridState.scrollToItem(0) }
    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Adaptive(minTile),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = edge, end = edge, top = 8.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        itemsIndexed(posts, key = { _, post -> post.id }) { index, post ->
            PostCard(post, index, Modifier.animateItem(), onOpen = { onOpenPost(post) })
        }
    }
}

/** A clean square tile: only the picture and a video/GIF badge. All details live in the "i" sheet. */
@Composable
private fun PostCard(post: Post, index: Int, modifier: Modifier = Modifier, onOpen: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.large
    val animated = post.mediaType != PostMediaType.Image
    val url = post.urlForQuality(if (post.isTallComic) "high" else LocalQuality.current)

    // Press feedback: the tile shrinks slightly and springs back.
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "press"
    )
    // Entrance: the first tiles fade and scale in one after another.
    val appear = remember { Animatable(if (index < 24) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (appear.value < 1f) appear.animateTo(1f, tween(280, delayMillis = (index % 12) * 24, easing = FastOutSlowInEasing))
    }

    Surface(
        shape = shape,
        color = colors.surfaceContainerHighest,
        border = if (animated) androidx.compose.foundation.BorderStroke(2.dp, colors.primary) else null,
        modifier = modifier.aspectRatio(1f)
            .graphicsLayer {
                val scale = (0.88f + 0.12f * appear.value) * pressScale
                scaleX = scale; scaleY = scale; alpha = appear.value
            }
            .clip(shape)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, onClick = onOpen)
    ) {
        Box(Modifier.fillMaxSize()) {
            PostImage(post, url, Modifier.fillMaxSize(), ContentScale.Crop)
            if (animated) {
                Surface(Modifier.align(Alignment.BottomStart).padding(8.dp), shape = CircleShape, color = colors.primaryContainer) {
                    Icon(
                        if (post.mediaType == PostMediaType.Video) Icons.Rounded.PlayArrow else Icons.Rounded.Gif,
                        if (post.mediaType == PostMediaType.Video) stringResource(R.string.video) else "GIF",
                        Modifier.padding(4.dp).size(20.dp), tint = colors.onPrimaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(state: GalleryState, visit: Int, cacheContext: android.content.Context, scope: kotlinx.coroutines.CoroutineScope, clearCache: () -> Unit, onTheme: (String) -> Unit, onBlacklist: (String) -> Unit, onHideAi: (Boolean) -> Unit, onCredentials: (String, String) -> Unit, onGalleryQuality: (String) -> Unit, onFullViewQuality: (String) -> Unit, onSearchMode: (String) -> Unit, onLanguage: (String) -> Unit, onExport: () -> ByteArray, onImport: (ByteArray, (Result<Int>) -> Unit) -> Unit) {
    val cacheSize = rememberImageCacheSize(visit.toString(), cacheContext)
    val context = LocalContext.current
    var fileMessage by remember { mutableStateOf<String?>(null) }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error(context.getString(R.string.file_unavailable)) }
            .onSuccess { data -> onImport(data) { result -> fileMessage = result.fold({ if (it == 0) context.getString(R.string.favorites_already_imported) else context.getString(R.string.favorites_added, it) }, { it.localizedMessage ?: context.getString(R.string.import_failed) }) } }
            .onFailure { fileMessage = it.localizedMessage ?: context.getString(R.string.file_read_failed) }
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) runCatching { context.contentResolver.openOutputStream(uri)?.use { it.write(onExport()) } ?: error(context.getString(R.string.file_write_failed)) }
            .onSuccess { fileMessage = context.getString(R.string.favorites_exported) }.onFailure { fileMessage = it.localizedMessage ?: context.getString(R.string.export_failed) }
    }
    Column(
        Modifier.widthIn(max = 720.dp).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        AppSectionCard {
            SectionHeader(Icons.Rounded.Search, stringResource(R.string.search_source), stringResource(R.string.search_source_hint))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("booru" to "Booru", "api" to "DAPI").forEachIndexed { index, (mode, title) ->
                    SegmentedButton(selected = state.settings.searchMode == mode, onClick = { onSearchMode(mode) }, shape = SegmentedButtonDefaults.itemShape(index, 2), label = { Text(title) })
                }
            }
        }

        AnimatedVisibility(state.settings.searchMode == "api", enter = fadeIn() + slideInVertically { -it / 4 }, exit = fadeOut() + slideOutVertically { -it / 4 }) {
            AppSectionCard {
                SectionHeader(Icons.Rounded.Search, stringResource(R.string.dapi_title), stringResource(R.string.dapi_credentials_hint))
                var userId by remember(state.settings.userId) { mutableStateOf(state.settings.userId) }
                var apiKey by remember(state.settings.apiKey) { mutableStateOf(state.settings.apiKey) }
                OutlinedTextField(userId, { userId = it; onCredentials(userId, apiKey) }, modifier = Modifier.fillMaxWidth(), label = { Text("User ID") }, singleLine = true)
                OutlinedTextField(apiKey, { apiKey = it; onCredentials(userId, apiKey) }, modifier = Modifier.fillMaxWidth(), label = { Text("API key") }, singleLine = true)
                Text(stringResource(R.string.dapi_credentials_explanation), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        AppSectionCard {
            SectionHeader(Icons.Rounded.FilterAlt, stringResource(R.string.filters), stringResource(R.string.filters_hint))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(stringResource(R.string.hide_ai), style = MaterialTheme.typography.bodyLarge)
                    Text(stringResource(R.string.hide_ai_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = state.settings.hideAi, onCheckedChange = onHideAi)
            }
            OutlinedTextField(value = state.settings.blacklist, onValueChange = onBlacklist, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), leadingIcon = { Icon(Icons.Rounded.Block, null) }, label = { Text(stringResource(R.string.blacklist_tags)) }, supportingText = { Text(stringResource(R.string.blacklist_hint)) })
        }

        AppSectionCard {
            SectionHeader(Icons.Rounded.BrokenImage, stringResource(R.string.media_quality), stringResource(R.string.media_quality_hint))
            QualityPicker(stringResource(R.string.gallery_quality), state.settings.galleryQuality, onGalleryQuality)
            QualityPicker(stringResource(R.string.viewer_quality), state.settings.fullViewQuality, onFullViewQuality)
            Text(stringResource(R.string.quality_explanation), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        AppSectionCard {
            SectionHeader(Icons.Rounded.Storage, stringResource(R.string.image_cache), cacheSize.value)
            androidx.compose.material3.OutlinedButton(onClick = {
                clearCache()
                scope.launch { kotlinx.coroutines.delay(100); cacheSize.refresh(cacheContext) }
            }) { Icon(Icons.Rounded.Delete, null); Spacer(Modifier.size(8.dp)); Text(stringResource(R.string.clear_cache)) }
        }

        AppSectionCard {
            SectionHeader(Icons.Rounded.Palette, stringResource(R.string.appearance), stringResource(R.string.appearance_hint))
            val options = listOf(Triple("system", stringResource(R.string.theme_system), Icons.Rounded.BrightnessAuto), Triple("dark", stringResource(R.string.theme_dark), Icons.Rounded.DarkMode), Triple("light", stringResource(R.string.theme_light), Icons.Rounded.LightMode))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                options.forEachIndexed { index, (value, label, icon) ->
                    val selected = state.settings.theme == value
                    SegmentedButton(selected = selected, onClick = { onTheme(value) }, shape = SegmentedButtonDefaults.itemShape(index, options.size), icon = { SegmentedButtonDefaults.Icon(active = selected, activeContent = { Icon(icon, null, Modifier.size(SegmentedButtonDefaults.IconSize)) }, inactiveContent = { Icon(icon, null, Modifier.size(SegmentedButtonDefaults.IconSize)) }) }, label = { Text(label, maxLines = 1) })
                }
            }
        }

        AppSectionCard {
            SectionHeader(Icons.Rounded.Info, stringResource(R.string.language_title), stringResource(R.string.language_subtitle))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("system" to stringResource(R.string.language_system), "ru" to stringResource(R.string.language_russian), "en" to stringResource(R.string.language_english)).forEachIndexed { index, (value, label) ->
                    SegmentedButton(selected = state.settings.language == value, onClick = { onLanguage(value) }, shape = SegmentedButtonDefaults.itemShape(index, 3), label = { Text(label, maxLines = 1) })
                }
            }
        }
        AppSectionCard {
            SectionHeader(Icons.Rounded.Favorite, stringResource(R.string.favorites_backup_title), stringResource(R.string.favorites_backup_subtitle))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                androidx.compose.material3.OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json", "application/octet-stream", "*/*")) }) { Icon(Icons.Rounded.FileUpload, null); Spacer(Modifier.size(8.dp)); Text(stringResource(R.string.import_favorites)) }
                androidx.compose.material3.OutlinedButton(onClick = { exportLauncher.launch("Rule34Swift_favorites.json") }) { Icon(Icons.Rounded.FileDownload, null); Spacer(Modifier.size(8.dp)); Text(stringResource(R.string.export_favorites)) }
            }
            fileMessage?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }

        UpdateSettingsCard()

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
internal fun SectionHeader(icon: ImageVector, title: String, subtitle: String) {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = CircleShape, color = colors.primaryContainer, modifier = Modifier.size(44.dp)) {
            Box(contentAlignment = Alignment.Center) { Icon(icon, null, tint = colors.onPrimaryContainer) }
        }
        Column(Modifier.padding(start = 14.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun ErrorBanner(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(20.dp), color = colors.errorContainer, modifier = modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.ErrorOutline, null, tint = colors.onErrorContainer)
            Text(message, Modifier.weight(1f).padding(horizontal = 12.dp), color = colors.onErrorContainer, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            TextButton(onClick = onRetry) { Text(stringResource(R.string.retry), color = colors.onErrorContainer) }
        }
    }
}

@Composable
private fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    actionLabel: String? = null,
    modifier: Modifier = Modifier,
    onAction: () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    Box(modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
      AnimatedVisibility(
        visible = shown,
        enter = fadeIn(tween(320)) + scaleIn(tween(320, easing = FastOutSlowInEasing), initialScale = 0.9f) + slideInVertically(tween(320)) { it / 12 }
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = RoundedCornerShape(32.dp), color = colors.secondaryContainer, modifier = Modifier.size(96.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(icon, null, Modifier.size(44.dp), tint = colors.onSecondaryContainer) }
            }
            Spacer(Modifier.height(4.dp))
            Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Text(message, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
            if (actionLabel != null) {
                androidx.compose.material3.FilledTonalButton(onClick = onAction) {
                    Icon(Icons.Rounded.Refresh, null, Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(actionLabel)
                }
            }
        }
      }
    }
}

@Composable
private fun PostViewer(
    post: Post,
    favorite: Boolean,
    quality: String,
    onResolve: suspend (Post) -> Post,
    onResolved: (Post) -> Unit,
    onClose: () -> Unit,
    onFavorite: (Post) -> Unit,
    onInfo: (Post) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Booru list cards have no real file URL: open the post page first, then show the media.
    var resolvedPost by remember(post.id) { mutableStateOf(post) }
    var loading by remember(post.id) { mutableStateOf(post.isBooru) }
    LaunchedEffect(post.id) {
        val full = onResolve(post)
        if (full != post) { resolvedPost = full; onResolved(full) }
        loading = false
    }

    val mediaUrl = if (resolvedPost.isVideo) resolvedPost.file_url ?: resolvedPost.sample_url
    else resolvedPost.urlForQuality(if (resolvedPost.isTallComic) "high" else quality)

    Box(
        Modifier.fillMaxSize().background(Color.Black)
            .pointerInput(Unit) { detectTapGestures { } },   // do not let taps reach the grid below
        contentAlignment = Alignment.Center
    ) {
        when {
            loading -> CircularProgressIndicator()
            mediaUrl == null -> Text(stringResource(R.string.media_load_failed), color = Color.White)
            resolvedPost.isVideo -> VideoPlayer(mediaUrl, Modifier.fillMaxSize())
            else -> ZoomableImage(mediaUrl, post.id, if (resolvedPost.isTallComic) 1.12f else 1f)
        }

        Row(
            Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ViewerAction(Icons.Rounded.OpenInBrowser, stringResource(R.string.open_on_site)) {
                val uri = android.net.Uri.parse("https://rule34.xxx/index.php?page=post&s=view&id=${post.id}")
                runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, uri)) }
            }
            ViewerAction(Icons.Rounded.Info, stringResource(R.string.information)) { onInfo(post) }
            ViewerAction(Icons.Rounded.Download, stringResource(R.string.save_to_gallery)) {
                post.urlForQuality("high")?.takeIf { !loading }?.let { url -> scope.launch { saveMediaToGallery(context, url, post.id) } }
            }
            ViewerAction(
                if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                if (favorite) stringResource(R.string.remove_favorite) else stringResource(R.string.add_favorite), active = favorite
            ) { onFavorite(post) }
            Spacer(Modifier.weight(1f))
            ViewerAction(Icons.Rounded.Close, stringResource(R.string.close), onClick = onClose)
        }
    }
}

/** Pinch to zoom (1–5x), drag when zoomed, double tap toggles 1x / 2x. */
@Composable
private fun ZoomableImage(url: String, key: String, initialScale: Float) {
    val context = LocalContext.current
    var scale by remember(url) { mutableFloatStateOf(initialScale) }
    var offset by remember(url) { mutableStateOf(Offset.Zero) }
    var box by remember { mutableStateOf(IntSize.Zero) }

    Box(
        Modifier.fillMaxSize().clipToBounds().onSizeChanged { box = it }
            .pointerInput(url) {
                detectTapGestures(onDoubleTap = {
                    if (scale > 1.01f) { scale = 1f; offset = Offset.Zero } else scale = 2f
                })
            }
            .pointerInput(url) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    val oldScale = scale
                    val newScale = (oldScale * zoom).coerceIn(1f, 5f)
                    val scaleFactor = newScale / oldScale

                    // Keep the content under the pinch midpoint stationary as it scales.
                    val focalOffset = centroid - Offset(box.width / 2f, box.height / 2f)
                    val newOffset = focalOffset + (offset - focalOffset) * scaleFactor + pan

                    scale = newScale
                    val maxX = box.width * (scale - 1f) / 2f
                    val maxY = box.height * (scale - 1f) / 2f
                    offset = Offset(newOffset.x.coerceIn(-maxX, maxX), newOffset.y.coerceIn(-maxY, maxY))
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.fillMaxSize().graphicsLayer { scaleX = scale; scaleY = scale; translationX = offset.x; translationY = offset.y },
            contentAlignment = Alignment.Center
        ) {
            SubcomposeAsyncImage(
                model = imageModel(context, url),
                contentDescription = stringResource(R.string.post_number, key),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
                loading = { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() } },
                error = { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(stringResource(R.string.media_load_failed), color = Color.White) } }
            )
        }
    }
}

private suspend fun saveMediaToGallery(context: android.content.Context, url: String, postId: String) {
    val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        runCatching {
            val connection = java.net.URL(url).openConnection() as java.net.HttpURLConnection
            connection.setRequestProperty("Referer", "https://rule34.xxx/")
            connection.setRequestProperty("User-Agent", sessionUserAgent(context))
            connection.connectTimeout = 20_000
            connection.readTimeout = 30_000
            val path = url.substringBefore('?').lowercase()
            val mime = connection.contentType?.substringBefore(';')?.takeIf { it.startsWith("image/") || it.startsWith("video/") }
                ?: when {
                    path.endsWith(".webm") -> "video/webm"
                    path.endsWith(".mp4") -> "video/mp4"
                    path.endsWith(".gif") -> "image/gif"
                    path.endsWith(".png") -> "image/png"
                    path.endsWith(".webp") -> "image/webp"
                    else -> "image/jpeg"
                }
            val extension = android.webkit.MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: path.substringAfterLast('.', "jpg")
            val isVideo = mime.startsWith("video/")
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, "Rule34Swift-$postId.$extension")
                put(android.provider.MediaStore.MediaColumns.MIME_TYPE, mime)
                if (android.os.Build.VERSION.SDK_INT >= 29) {
                    put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, if (isVideo) "Movies/Rule34Swift" else "Pictures/Rule34Swift")
                    put(android.provider.MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }
            val collection = if (isVideo) android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI else android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            val uri = context.contentResolver.insert(collection, values) ?: error(context.getString(R.string.gallery_create_failed))
            context.contentResolver.openOutputStream(uri)?.use { output -> connection.inputStream.use { it.copyTo(output) } } ?: error(context.getString(R.string.gallery_open_failed))
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                values.clear(); values.put(android.provider.MediaStore.MediaColumns.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
            }
        }
    }
    result.fold(
        onSuccess = { android.widget.Toast.makeText(context, context.getString(R.string.saved_to_gallery), android.widget.Toast.LENGTH_SHORT).show() },
        onFailure = { error -> android.widget.Toast.makeText(context, context.getString(R.string.save_failed, error.localizedMessage.orEmpty()), android.widget.Toast.LENGTH_LONG).show() }
    )
}

@Composable
private fun PostImage(post: Post, url: String?, modifier: Modifier, contentScale: ContentScale) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    SubcomposeAsyncImage(
        model = if (url == null) null else imageModel(context, url),
        contentDescription = stringResource(R.string.post_number, post.id),
        modifier = modifier,
        contentScale = contentScale,
        loading = {
            val pulse by rememberInfiniteTransition(label = "skeleton").animateFloat(
                initialValue = 0.35f, targetValue = 0.9f,
                animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse), label = "alpha"
            )
            Box(Modifier.fillMaxSize().background(colors.surfaceContainerHigh.copy(alpha = pulse)))
        },
        error = {
            Box(Modifier.fillMaxSize().background(colors.surfaceContainerHighest), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.BrokenImage, null, tint = colors.onSurfaceVariant)
            }
        }
    )
}

private fun imageModel(context: android.content.Context, url: String): coil.request.ImageRequest {
    val gif = url.substringBefore('?').lowercase().endsWith(".gif")
    // Media hosts of rule34.xxx expect the same Referer / User-Agent as the site itself.
    val builder = coil.request.ImageRequest.Builder(context).data(url).crossfade(!gif)
        .addHeader("Referer", "https://rule34.xxx/")
        .addHeader("User-Agent", sessionUserAgent(context))
    if (gif) builder.decoderFactory(if (android.os.Build.VERSION.SDK_INT >= 28) ImageDecoderDecoder.Factory() else GifDecoder.Factory())
    return builder.build()
}

@Composable
private fun VideoPlayer(url: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("viewer", android.content.Context.MODE_PRIVATE) }
    var muted by remember { mutableStateOf(prefs.getBoolean("videoPlayerMuted", false)) }
    var failed by remember(url) { mutableStateOf(false) }
    val player = remember(url) {
        val dataSource = DefaultHttpDataSource.Factory()
            .setUserAgent(sessionUserAgent(context))
            .setDefaultRequestProperties(mapOf("Referer" to "https://rule34.xxx/"))
        ExoPlayer.Builder(context).setMediaSourceFactory(DefaultMediaSourceFactory(dataSource)).build().apply {
            setMediaItem(MediaItem.fromUri(url))
            prepare()
            playWhenReady = true
        }
    }
    var isPlaying by remember(player) { mutableStateOf(true) }
    var buffering by remember(player) { mutableStateOf(true) }
    var duration by remember(player) { mutableLongStateOf(0L) }
    var position by remember(player) { mutableLongStateOf(0L) }
    var dragging by remember(player) { mutableStateOf(false) }
    player.volume = if (muted) 0f else 1f

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
            override fun onPlaybackStateChanged(state: Int) {
                buffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY) duration = player.duration.coerceAtLeast(0L)
                if (state == Player.STATE_ENDED) { player.pause(); player.seekTo(0) }
            }
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) { failed = true; buffering = false }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener); player.release() }
    }
    // Pause when the app goes to the background.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, player) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_PAUSE) player.pause() }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(player) {
        while (true) {
            if (!dragging) position = player.currentPosition.coerceAtLeast(0L)
            if (player.duration > 0) duration = player.duration
            delay(300)
        }
    }

    Column(modifier, verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            AndroidView(
                factory = { viewContext ->
                    PlayerView(viewContext).apply {
                        this.player = player
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        setShutterBackgroundColor(android.graphics.Color.BLACK)
                        setBackgroundColor(android.graphics.Color.BLACK)
                    }
                },
                update = { it.player = player },
                modifier = Modifier.fillMaxSize()
            )
            if (buffering && !failed) CircularProgressIndicator()
            if (failed) Text(stringResource(R.string.video_load_failed), color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.padding(24.dp))
        }
        Row(
            Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.78f)).navigationBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = { if (player.isPlaying) player.pause() else player.play() }) {
                Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (isPlaying) stringResource(R.string.pause) else stringResource(R.string.play), tint = Color.White)
            }
            Text(formatMediaTime(position), color = Color.White, style = MaterialTheme.typography.labelSmall)
            androidx.compose.material3.Slider(
                value = if (duration > 0) position.toFloat().div(duration).coerceIn(0f, 1f) else 0f,
                onValueChange = { fraction -> dragging = true; position = (duration * fraction).toLong() },
                onValueChangeFinished = { player.seekTo(position); dragging = false },
                enabled = duration > 0,
                modifier = Modifier.weight(1f)
            )
            Text(formatMediaTime(duration), color = Color.White, style = MaterialTheme.typography.labelSmall)
            IconButton(onClick = { muted = !muted; prefs.edit().putBoolean("videoPlayerMuted", muted).apply() }) {
                Icon(if (muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp, if (muted) stringResource(R.string.unmute) else stringResource(R.string.mute), tint = Color.White)
            }
        }
    }
}

private fun formatMediaTime(milliseconds: Long): String {
    val totalSeconds = (milliseconds / 1000).coerceAtLeast(0)
    return "${totalSeconds / 60}:${(totalSeconds % 60).toString().padStart(2, '0')}"
}

@Composable
private fun ViewerAction(icon: ImageVector, description: String, active: Boolean = false, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (active) colors.primaryContainer else colors.surfaceContainerHigh.copy(alpha = 0.88f),
        contentColor = if (active) colors.onPrimaryContainer else colors.onSurface,
        modifier = Modifier.size(44.dp)
    ) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, description, Modifier.size(22.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun PostInfoDialog(state: GalleryState, post: Post, onClose: () -> Unit, onSearchTag: (String) -> Unit) {
    // Standard Material 3 modal bottom sheet (width-limited by the system on tablets).
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.92f).padding(horizontal = 20.dp)) {
            Text(stringResource(R.string.post_information, post.id), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(4.dp))
                Text("${post.sizeLabel.takeIf(String::isNotBlank)?.let { "$it · " }.orEmpty()}${if (post.isVideo) stringResource(R.string.video) else stringResource(R.string.image)}${post.score?.let { " · ★ $it" }.orEmpty()}", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(12.dp))
                when {
                    state.infoLoading -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    state.infoError != null -> Text(state.infoError, color = MaterialTheme.colorScheme.error)
                    else -> androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)) {
                        val grouped = state.infoTags.groupBy { it.category }
                        items(TagCategory.values().filter { grouped[it].orEmpty().isNotEmpty() }) { category ->
                            val tags = grouped[category].orEmpty()
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(stringResource(category.titleRes), style = MaterialTheme.typography.titleSmall)
                                androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    tags.forEach { tag ->
                                        androidx.compose.material3.AssistChip(onClick = { onSearchTag(tag.name) }, label = { Text(tag.name) })
                                    }
                                }
                            }
                        }
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(R.string.comments), style = MaterialTheme.typography.titleSmall)
                                if (state.comments.isEmpty()) Text(stringResource(R.string.no_comments), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                state.comments.forEach { comment ->
                                    AppSectionCard {
                                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                            TextButton(onClick = { if (comment.creator.isNotBlank()) onSearchTag(comment.creator) }) { Text(comment.creator.ifBlank { stringResource(R.string.anonymous) }) }
                                            Spacer(Modifier.weight(1f))
                                            Text(comment.created_at.orEmpty(), style = MaterialTheme.typography.labelSmall)
                                        }
                                        Text(android.text.Html.fromHtml(comment.body, android.text.Html.FROM_HTML_MODE_LEGACY).toString(), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.fillMaxWidth())
                                    }
                                }
                            }
                        }
                    }
                }
        }
    }
}

@Composable
private fun QualityPicker(label: String, value: String, onChange: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf("low" to stringResource(R.string.quality_low), "medium" to stringResource(R.string.quality_medium), "high" to stringResource(R.string.quality_high)).forEachIndexed { index, (key, title) ->
                SegmentedButton(
                    selected = value == key,
                    onClick = { onChange(key) },
                    shape = SegmentedButtonDefaults.itemShape(index, 3),
                    label = { Text(title, maxLines = 1) }
                )
            }
        }
    }
}

private class CacheSizeState(initialValue: String) {
    var value by mutableStateOf(initialValue)
        private set

    suspend fun refresh(context: android.content.Context) {
        value = context.getString(R.string.calculating)
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { calculateCacheSize(context) }
    }
}

@Composable
private fun rememberImageCacheSize(refreshKey: String, context: android.content.Context): CacheSizeState {
    val state = remember { CacheSizeState(context.getString(R.string.calculating)) }
    androidx.compose.runtime.LaunchedEffect(refreshKey) { state.refresh(context) }
    return state
}

private fun calculateCacheSize(context: android.content.Context): String {
    val root = context.cacheDir
    val bytes = root.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    val kb = bytes / 1024.0
    return if (kb < 1024) context.getString(R.string.cache_kilobytes, kb.toInt()) else context.getString(R.string.cache_megabytes, String.format("%.1f", kb / 1024))
}

private fun clearImageCache(context: android.content.Context) {
    runCatching { context.cacheDir.deleteRecursively() }
    runCatching { context.externalCacheDir?.deleteRecursively() }
    Coil.imageLoader(context).memoryCache?.clear()
}

