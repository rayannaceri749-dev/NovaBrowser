package com.nova.browser

import android.app.Activity
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.URLUtil
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.ui.viewinterop.AndroidView
import dev.chrisbanes.haze.HazeFeatureFlags
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import dev.chrisbanes.haze.glass.GlassOptics
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass

private val LocalNovaHazeState = staticCompositionLocalOf<HazeState?> { null }

private class BrowserTab(val id: Long) {
    var title by mutableStateOf("Nueva pestaña")
    var url by mutableStateOf("")
    var progress by mutableIntStateOf(0)
    var loading by mutableStateOf(false)
    var themeColor by mutableStateOf(Color(0xFF7067E8))
    var errorMessage by mutableStateOf<String?>(null)
    var preview by mutableStateOf<Bitmap?>(null)
    var webView: WebView? = null
    var requestedUrl: String = ""
}

private object IncognitoWebViewProfile {
    private var suffixConfigured = false

    fun configureBeforeFirstWebView() {
        if (android.os.Build.VERSION.SDK_INT < 28 || suffixConfigured) return
        synchronized(this) {
            if (!suffixConfigured) {
                WebView.setDataDirectorySuffix("nova_browser_private")
                suffixConfigured = true
            }
        }
    }
}

open class BrowserActivity(private val privateMode: Boolean) : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Enable the native same-window backdrop path where Android supports it.
        HazeFeatureFlags.isPlatformBackdropEnabled = true
        if (privateMode && android.os.Build.VERSION.SDK_INT >= 28) {
            IncognitoWebViewProfile.configureBeforeFirstWebView()
        }
        super.onCreate(savedInstanceState)
        window.statusBarColor = AndroidColor.rgb(17, 18, 30)
        window.navigationBarColor = AndroidColor.rgb(17, 18, 30)
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent {
            MaterialTheme {
                NovaBrowserApp(
                    privateMode = privateMode,
                    onOpenPrivate = {
                        if (!privateMode) {
                            if (android.os.Build.VERSION.SDK_INT >= 28) {
                                startActivity(Intent(this, IncognitoActivity::class.java))
                            } else {
                                Toast.makeText(this, "El modo incógnito aislado requiere Android 9 o superior", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    onClosePrivate = { finish() }
                )
            }
        }
    }

    override fun onDestroy() {
        if (privateMode && isFinishing) {
            runCatching {
                WebView(this).apply {
                    clearCache(true)
                    clearHistory()
                    clearFormData()
                    destroy()
                }
            }
            runCatching { CookieManager.getInstance().removeAllCookies(null) }
            runCatching { CookieManager.getInstance().flush() }
            runCatching { WebStorage.getInstance().deleteAllData() }
        }
        super.onDestroy()
    }
}

class MainActivity : BrowserActivity(privateMode = false)
class IncognitoActivity : BrowserActivity(privateMode = true)

@Composable
private fun NovaBrowserApp(
    privateMode: Boolean,
    onOpenPrivate: () -> Unit,
    onClosePrivate: () -> Unit
) {
    val context = LocalContext.current
    val preferences = remember(context) {
        context.getSharedPreferences("nova_browser_preferences", Context.MODE_PRIVATE)
    }
    val hazeState = rememberHazeState()
    var onboardingCompleted by remember(privateMode) {
        mutableStateOf(privateMode || preferences.getBoolean("first_run_complete", false))
    }
    var onboardingStep by remember { mutableIntStateOf(0) }
    var appearanceChoice by remember {
        mutableStateOf(preferences.getString("appearance_mode", "system") ?: "system")
    }
    var isFullScreen by remember { mutableStateOf(false) }
    val tabs = remember { mutableStateListOf(BrowserTab(1L)) }
    var nextTabId by remember { mutableLongStateOf(2L) }
    var selectedTabId by remember { mutableLongStateOf(1L) }
    val selectedTab = tabs.firstOrNull { it.id == selectedTabId } ?: tabs.first()

    var searchExpanded by remember { mutableStateOf(false) }
    var tabGridVisible by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }
    var bookmarksVisible by remember { mutableStateOf(false) }
    var historyVisible by remember { mutableStateOf(false) }
    var settingsVisible by remember { mutableStateOf(false) }
    var bookmarksRefresh by remember { mutableIntStateOf(0) }
    var historyRefresh by remember { mutableIntStateOf(0) }
    val bookmarkEntries = remember(bookmarksRefresh, privateMode) {
        if (privateMode) emptyList() else BrowserStorage.bookmarks(context)
    }
    val historyEntries = remember(historyRefresh, privateMode) {
        if (privateMode) emptyList() else BrowserStorage.history(context)
    }

    DisposableEffect(Unit) {
        onDispose {
            tabs.forEach { tab ->
                runCatching {
                    tab.webView?.let { view ->
                        (view.parent as? ViewGroup)?.removeView(view)
                        view.stopLoading()
                        view.destroy()
                    }
                }
                tab.webView = null
            }
        }
    }

    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val dark = privateMode || when (appearanceChoice) {
        "light" -> false
        "dark" -> true
        else -> systemDark
    }
    val fallbackAccent = if (privateMode) Color(0xFF72758C) else Color(0xFF7167E8)
    val accent = selectedTab.themeColor.takeIf { selectedTab.url.isNotBlank() } ?: fallbackAccent
    val pageBackground = if (dark) Color(0xFF10111B) else Color(0xFFF4F5FA)
    val foreground = if (dark) Color(0xFFF5F5FA) else Color(0xFF171827)

    LaunchedEffect(isFullScreen) {
        val activity = context as? Activity ?: return@LaunchedEffect
        val controller = WindowInsetsControllerCompat(activity.window, activity.window.decorView)
        if (isFullScreen) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    DisposableEffect(context) {
        onDispose {
            (context as? Activity)?.let { activity ->
                WindowInsetsControllerCompat(activity.window, activity.window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    fun finishOnboarding() {
        preferences.edit()
            .putBoolean("first_run_complete", true)
            .putString("appearance_mode", appearanceChoice)
            .apply()
        onboardingCompleted = true
        onboardingStep = 0
    }

    fun newTab() {
        val tab = BrowserTab(nextTabId++)
        tabs.add(tab)
        selectedTabId = tab.id
        tabGridVisible = false
    }

    fun closeTab(tab: BrowserTab) {
        runCatching {
            tab.webView?.let { view ->
                (view.parent as? ViewGroup)?.removeView(view)
                view.stopLoading()
                view.destroy()
            }
        }
        tab.webView = null
        tabs.remove(tab)
        if (tabs.isEmpty()) {
            val replacement = BrowserTab(nextTabId++)
            tabs.add(replacement)
            selectedTabId = replacement.id
        } else if (selectedTabId == tab.id) {
            selectedTabId = tabs.last().id
        }
    }

    fun navigate(rawInput: String) {
        val target = UrlResolver.resolve(rawInput)
        selectedTab.url = target
        selectedTab.title = target.removePrefix("https://").removePrefix("http://")
        selectedTab.errorMessage = null
        selectedTab.requestedUrl = ""
        searchExpanded = false
        tabGridVisible = false
    }

    BackHandler(enabled = isFullScreen || searchExpanded || tabGridVisible || bookmarksVisible || historyVisible || settingsVisible || menuExpanded || (!onboardingCompleted && !privateMode)) {
        when {
            !onboardingCompleted && !privateMode -> {
                if (onboardingStep > 0) onboardingStep-- else finishOnboarding()
            }
            isFullScreen -> isFullScreen = false
            searchExpanded -> searchExpanded = false
            tabGridVisible -> tabGridVisible = false
            bookmarksVisible -> bookmarksVisible = false
            historyVisible -> historyVisible = false
            settingsVisible -> settingsVisible = false
            menuExpanded -> menuExpanded = false
        }
    }
    BackHandler(
        enabled = !isFullScreen && onboardingCompleted && !searchExpanded && !tabGridVisible &&
            !bookmarksVisible && !historyVisible && !settingsVisible && !menuExpanded &&
            selectedTab.url.isNotBlank() && selectedTab.webView?.canGoBack() == true
    ) {
        selectedTab.webView?.goBack()
    }

    CompositionLocalProvider(LocalNovaHazeState provides hazeState) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        pageBackground,
                        if (dark) Color(0xFF151626) else Color(0xFFE9ECF7),
                        pageBackground
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = if (isFullScreen) 0.dp else WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
                    bottom = if (isFullScreen) 0.dp else WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                )
                .hazeSource(hazeState)
        ) {
            if (!isFullScreen) TabStrip(
                tabs = tabs,
                selectedTabId = selectedTabId,
                accent = accent,
                dark = dark,
                onSelect = { selectedTabId = it; tabGridVisible = false },
                onClose = ::closeTab,
                onAdd = ::newTab,
                onShowGrid = { tabGridVisible = true }
            )

            // The page occupies the full content area; glass controls float above it.
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (!tabGridVisible) {
                    when {
                        selectedTab.url.isBlank() -> StartPage(
                            accent = accent,
                            dark = dark,
                            onSearch = { searchExpanded = true }
                        )
                        else -> key(selectedTab.id) {
                            BrowserWebView(
                                tab = selectedTab,
                                privateMode = privateMode,
                                onPageVisited = { title, url ->
                                    if (!privateMode) BrowserStorage.addHistory(context, title, url)
                                }
                            )
                        }
                    }
                }

                FloatingControlsVisibility(
                    visible = tabGridVisible,
                    modifier = Modifier.fillMaxSize().zIndex(12f),
                    enter = fadeIn(tween(190)) + scaleIn(initialScale = 0.965f, animationSpec = tween(260)) +
                        slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it / 26 },
                    exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.975f, animationSpec = tween(180)) +
                        slideOutVertically(tween(210)) { it / 30 }
                ) {
                    TabsGrid(
                        tabs = tabs,
                        selectedId = selectedTabId,
                        accent = accent,
                        dark = dark,
                        onSelect = { selectedTabId = it; tabGridVisible = false },
                        onClose = ::closeTab,
                        onAdd = ::newTab
                    )
                }

                selectedTab.errorMessage?.let { message ->
                    GlassPanel(
                        modifier = Modifier.align(Alignment.Center).padding(24.dp).fillMaxWidth(),
                        tint = accent,
                        dark = dark,
                        liquidGlass = true
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(22.dp)) {
                            Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.height(10.dp))
                            Text("No se pudo cargar la página", color = foreground, fontWeight = FontWeight.SemiBold)
                            Text(message, color = foreground.copy(alpha = 0.68f), fontSize = 12.sp)
                            Spacer(Modifier.height(12.dp))
                            TextButton(onClick = { selectedTab.webView?.reload(); selectedTab.errorMessage = null }) {
                                Text("Reintentar", color = accent)
                            }
                        }
                    }
                }

            }
        }

        FloatingControlsVisibility(
            visible = !isFullScreen && onboardingCompleted && !searchExpanded && !tabGridVisible && !bookmarksVisible && !historyVisible && !settingsVisible,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()),
            enter = fadeIn(tween(240)) + slideInVertically(tween(360, easing = FastOutSlowInEasing)) { it / 2 },
            exit = fadeOut(tween(160)) + slideOutVertically(tween(220)) { it / 2 }
        ) {
            Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                AddressCapsule(
                    text = selectedTab.url.ifBlank { if (privateMode) "Buscar en modo incógnito" else "Buscar o escribir una dirección" },
                    accent = accent,
                    dark = dark,
                    privateMode = privateMode,
                    onClick = { searchExpanded = true }
                )
                Spacer(Modifier.height(9.dp))
                BottomToolbar(
                    accent = accent,
                    dark = dark,
                    canGoBack = selectedTab.url.isNotBlank() && selectedTab.webView?.canGoBack() == true,
                    canGoForward = selectedTab.webView?.canGoForward() == true,
                    isBookmarked = !privateMode && bookmarkEntries.any { it.url == selectedTab.url },
                    canGoFullscreen = selectedTab.url.isNotBlank(),
                    isFullScreen = isFullScreen,
                    onBack = { selectedTab.webView?.goBack() },
                    onForward = { selectedTab.webView?.goForward() },
                    onNewTab = ::newTab,
                    onBookmark = {
                        if (privateMode) {
                            Toast.makeText(context, "Los marcadores no se guardan en modo incógnito", Toast.LENGTH_SHORT).show()
                        } else if (selectedTab.url.isNotBlank()) {
                            BrowserStorage.addBookmark(context, selectedTab.title, selectedTab.url)
                            bookmarksRefresh++
                            Toast.makeText(context, "Marcador guardado", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onFullscreen = { isFullScreen = !isFullScreen },
                    onMenu = { menuExpanded = true }
                )
            }
        }

        if (isFullScreen) {
            GlassPanel(
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 16.dp, end = 16.dp).size(48.dp)
                    .clickable { isFullScreen = false },
                tint = accent,
                dark = dark,
                stronger = true,
                liquidGlass = true,
                cornerRadius = 16.dp
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.FullscreenExit, contentDescription = "Salir de pantalla completa", tint = foreground)
                }
            }
        }

        OnboardingWizard(
                visible = !onboardingCompleted && !privateMode,
                step = onboardingStep,
                appearanceChoice = appearanceChoice,
                dark = dark,
                accent = accent,
                onAppearanceChange = { appearanceChoice = it },
                onNext = { onboardingStep = (onboardingStep + 1).coerceAtMost(2) },
                onBack = { onboardingStep = (onboardingStep - 1).coerceAtLeast(0) },
                onSkip = ::finishOnboarding,
                onFinish = ::finishOnboarding
            )

        AnimatedVisibility(
            visible = menuExpanded && !searchExpanded,
            modifier = Modifier.fillMaxSize().zIndex(20f),
            enter = fadeIn(tween(160)) + scaleIn(initialScale = 0.93f, animationSpec = tween(220)) +
                slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it / 22 },
            exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.95f, animationSpec = tween(150)) +
                slideOutVertically(tween(160)) { it / 24 }
        ) {
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.10f)).clickable { menuExpanded = false })
                GlassPanel(
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 166.dp).width(258.dp),
                    tint = if (privateMode) Color(0xFF777A91) else accent,
                    dark = dark,
                    stronger = true,
                    liquidGlass = true
                ) {
                    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        BrowserMenuRow(Icons.Filled.Tab, "Pestañas abiertas", dark) {
                            menuExpanded = false; tabGridVisible = true
                        }
                        BrowserMenuRow(Icons.Filled.BookmarkBorder, "Marcadores", dark) {
                            menuExpanded = false; bookmarksVisible = true; bookmarksRefresh++
                        }
                        if (!privateMode) {
                            BrowserMenuRow(Icons.Filled.History, "Historial", dark) {
                                menuExpanded = false; historyVisible = true; historyRefresh++
                            }
                            BrowserMenuRow(Icons.Filled.Lock, "Nueva pestaña de incógnito", dark) {
                                menuExpanded = false; onOpenPrivate()
                            }
                        } else {
                            BrowserMenuRow(Icons.Filled.Close, "Cerrar modo incógnito", dark) {
                                menuExpanded = false
                                tabs.forEach { tab ->
                                    runCatching {
                                        tab.webView?.let { view ->
                                            (view.parent as? ViewGroup)?.removeView(view)
                                            view.stopLoading()
                                            view.clearHistory()
                                            view.clearCache(true)
                                            view.loadUrl("about:blank")
                                            view.destroy()
                                        }
                                    }
                                    tab.webView = null
                                }
                                onClosePrivate()
                            }
                        }
                        BrowserMenuRow(Icons.Filled.Refresh, "Recargar página", dark) {
                            menuExpanded = false; selectedTab.webView?.reload()
                        }
                        BrowserMenuRow(Icons.Filled.Home, "Inicio", dark) {
                            menuExpanded = false
                            selectedTab.url = ""
                            selectedTab.title = "Nueva pestaña"
                            selectedTab.requestedUrl = ""
                            selectedTab.errorMessage = null
                            selectedTab.progress = 0
                            selectedTab.loading = false
                        }
                        BrowserMenuRow(Icons.Filled.Settings, "Ajustes", dark) {
                            menuExpanded = false; settingsVisible = true
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = searchExpanded,
            modifier = Modifier.fillMaxSize(),
            enter = fadeIn(tween(160)) + slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 7 },
            exit = fadeOut(tween(120)) + slideOutVertically(tween(180)) { it / 8 }
        ) {
            val suggestions = if (privateMode) emptyList() else BrowserStorage.history(context).take(30)
            SearchOverlay(
                currentText = selectedTab.url,
                suggestions = suggestions,
                accent = accent,
                dark = dark,
                privateMode = privateMode,
                onClose = { searchExpanded = false },
                onSubmit = ::navigate
            )
        }

        EntryDialog(
            visible = bookmarksVisible,
            title = "Marcadores",
            entries = bookmarkEntries,
            emptyText = if (privateMode) "No se guardan marcadores en modo incógnito" else "Todavía no tienes marcadores",
            accent = accent,
            dark = dark,
            onDismiss = { bookmarksVisible = false },
            onOpen = { entry -> bookmarksVisible = false; navigate(entry.url) },
            onDelete = { entry -> BrowserStorage.removeBookmark(context, entry.url); bookmarksRefresh++ }
        )
        EntryDialog(
            visible = historyVisible,
            title = "Historial",
            entries = historyEntries,
            emptyText = "No hay páginas recientes",
            accent = accent,
            dark = dark,
            onDismiss = { historyVisible = false },
            onOpen = { entry -> historyVisible = false; navigate(entry.url) },
            onDelete = null,
            onClear = { BrowserStorage.clearHistory(context); historyRefresh++ }
        )
        GlassDialogOverlay(
            visible = settingsVisible,
            title = "Nova Browser",
            accent = accent,
            dark = dark,
            onDismiss = { settingsVisible = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("Versión 1.0.0 · Primera compilación", color = foreground)
                Text("Buscador predeterminado: Google", color = foreground.copy(alpha = 0.72f))
                Text("Apariencia: " + when (appearanceChoice) {
                    "light" -> "Clara"
                    "dark" -> "Oscura"
                    else -> "Seguir el sistema"
                }, color = foreground.copy(alpha = 0.72f))
                Text("Las páginas se muestran mediante Android System WebView. El color de Nova Browser se adapta al tema de cada página.", color = foreground.copy(alpha = 0.72f), fontSize = 12.sp)
                TextButton(onClick = { settingsVisible = false }) { Text("Listo", color = accent) }
            }
        }
    }
    }
}


 
@Composable
private fun OnboardingWizard(
    visible: Boolean,
    step: Int,
    appearanceChoice: String,
    dark: Boolean,
    accent: Color,
    onAppearanceChange: (String) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit
) {
    val foreground = if (dark) Color.White else Color(0xFF202033)
    AnimatedVisibility(
        visible = visible,
        modifier = Modifier.fillMaxSize().zIndex(60f),
        enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.94f, animationSpec = tween(280)) +
            slideInVertically(tween(320, easing = FastOutSlowInEasing)) { it / 24 },
        exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.97f, animationSpec = tween(190)) +
            slideOutVertically(tween(220)) { it / 28 }
    ) {
    Box(
        Modifier.fillMaxSize()
            .background(Color.Black.copy(alpha = if (dark) 0.38f else 0.26f))
            .clickable(onClick = {}),
        contentAlignment = Alignment.Center
    ) {
        GlassPanel(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp),
            tint = accent,
            dark = dark,
            stronger = true,
            liquidGlass = true,
            cornerRadius = 32.dp
        ) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("NOVA BROWSER", color = foreground.copy(alpha = 0.72f), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onSkip) { Text("Omitir", color = accent) }
                }
                Crossfade(targetState = step, animationSpec = tween(220), label = "welcome-setup-step") { page ->
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        when (page) {
                            0 -> {
                                Box(
                                    Modifier.size(76.dp).clip(RoundedCornerShape(25.dp))
                                        .background(Brush.linearGradient(listOf(accent, Color(0xFFB36BFA), Color(0xFF4E9DFF)))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("N", color = Color.White, fontSize = 46.sp, fontWeight = FontWeight.Black)
                                }
                                Spacer(Modifier.height(20.dp))
                                Text("¡Bienvenido!", color = foreground, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(9.dp))
                                Text(
                                    "Este es Nova Browser. Un navegador sencillo, rápido y con una interfaz de cristal que se adapta a las páginas.",
                                    color = foreground.copy(alpha = 0.70f),
                                    fontSize = 14.sp,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                            1 -> {
                                Icon(Icons.Filled.Palette, contentDescription = null, tint = accent, modifier = Modifier.size(46.dp))
                                Spacer(Modifier.height(17.dp))
                                Text("Elige tu apariencia", color = foreground, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(8.dp))
                                Text("Puedes usar el tema del sistema o elegir uno para Nova Browser.", color = foreground.copy(alpha = 0.70f), fontSize = 13.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                Spacer(Modifier.height(18.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SetupAppearanceOption("Sistema", "system", appearanceChoice, accent, dark, Modifier.weight(1f), onAppearanceChange)
                                    SetupAppearanceOption("Claro", "light", appearanceChoice, accent, dark, Modifier.weight(1f), onAppearanceChange)
                                    SetupAppearanceOption("Oscuro", "dark", appearanceChoice, accent, dark, Modifier.weight(1f), onAppearanceChange)
                                }
                            }
                            else -> {
                                Icon(Icons.Filled.Shield, contentDescription = null, tint = accent, modifier = Modifier.size(48.dp))
                                Spacer(Modifier.height(17.dp))
                                Text("Tu navegación, bajo control", color = foreground, fontSize = 23.sp, fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                Spacer(Modifier.height(9.dp))
                                Text(
                                    "Tus marcadores y el historial se guardan en el dispositivo. Para una sesión que no se añada al historial de Nova Browser, usa una pestaña de incógnito.",
                                    color = foreground.copy(alpha = 0.70f),
                                    fontSize = 13.sp,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Spacer(Modifier.height(13.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Configuración lista", color = foreground, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (step > 0) TextButton(onClick = onBack) { Text("Atrás", color = foreground.copy(alpha = 0.78f)) }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = if (step >= 2) onFinish else onNext) {
                        Text(if (step >= 2) "Empezar" else "Siguiente", color = accent, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun SetupAppearanceOption(
    label: String,
    value: String,
    selected: String,
    accent: Color,
    dark: Boolean,
    modifier: Modifier,
    onSelect: (String) -> Unit
) {
    GlassPanel(
        modifier = modifier.height(62.dp).clickable { onSelect(value) },
        tint = accent,
        dark = dark,
        stronger = selected == value,
        cornerRadius = 16.dp,
        liquidGlass = true
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                label,
                color = if (dark) Color.White else Color(0xFF202033),
                fontSize = 12.sp,
                fontWeight = if (selected == value) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}


@Composable
private fun FloatingControlsVisibility(
    visible: Boolean,
    modifier: Modifier = Modifier,
    enter: androidx.compose.animation.EnterTransition = fadeIn(tween(220)) + slideInVertically(tween(320, easing = FastOutSlowInEasing)) { it / 2 },
    exit: androidx.compose.animation.ExitTransition = fadeOut(tween(140)) + slideOutVertically(tween(200)) { it / 2 },
    content: @Composable () -> Unit
) {
    // Keep this top-level call outside ColumnScope/RowScope receivers so
    // Kotlin cannot select the wrong AnimatedVisibility DSL overload.
    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = enter,
        exit = exit
    ) {
        content()
    }
}

@Composable
private fun TabStrip(
    tabs: List<BrowserTab>,
    selectedTabId: Long,
    accent: Color,
    dark: Boolean,
    onSelect: (Long) -> Unit,
    onClose: (BrowserTab) -> Unit,
    onAdd: () -> Unit,
    onShowGrid: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LazyRow(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            items(tabs, key = { it.id }) { tab ->
                val selected = tab.id == selectedTabId
                GlassPanel(
                    modifier = Modifier.height(38.dp).width(if (selected) 150.dp else 130.dp).animateContentSize(tween(240, easing = FastOutSlowInEasing)).clickable { onSelect(tab.id) },
                    tint = if (selected) accent else Color.Gray,
                    dark = dark,
                    stronger = selected,
                    liquidGlass = true
                ) {
                    Row(Modifier.fillMaxSize().padding(start = 11.dp, end = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            tab.title.ifBlank { "Nueva pestaña" }.take(16),
                            color = if (dark) Color.White else Color(0xFF1D1D2A),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onClose(tab) }, modifier = Modifier.size(27.dp)) {
                            Icon(Icons.Filled.Close, contentDescription = "Cerrar pestaña", tint = if (dark) Color.White.copy(alpha = .8f) else Color.DarkGray, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.width(6.dp))
        GlassPanel(
            modifier = Modifier.size(37.dp).clickable(onClick = onShowGrid),
            tint = accent,
            dark = dark,
            cornerRadius = 10.dp,
            liquidGlass = true
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(tabs.size.toString(), color = if (dark) Color.White else Color.DarkGray, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
        IconButton(onClick = onAdd, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Filled.Add, contentDescription = "Nueva pestaña", tint = if (dark) Color.White else Color.DarkGray)
        }
    }
}

@Composable
private fun StartPage(accent: Color, dark: Boolean, onSearch: () -> Unit) {
    val textColor = if (dark) Color.White else Color(0xFF171827)
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(76.dp).clip(RoundedCornerShape(25.dp)).background(
                Brush.linearGradient(listOf(accent, Color(0xFFB36BFA), Color(0xFF4E9DFF)))
            ),
            contentAlignment = Alignment.Center
        ) {
            Text("N", color = Color.White, fontSize = 45.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.height(15.dp))
        Text("NOVA BROWSER", color = textColor, fontSize = 23.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Spacer(Modifier.height(8.dp))
        Text("Todo empieza con una búsqueda", color = textColor.copy(alpha = .62f), fontSize = 13.sp)
        Spacer(Modifier.height(27.dp))
        GlassPanel(
            modifier = Modifier.fillMaxWidth().height(58.dp).clickable(onClick = onSearch),
            tint = accent,
            dark = dark,
            stronger = true,
            liquidGlass = true
        ) {
            Row(Modifier.fillMaxSize().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Search, contentDescription = null, tint = accent)
                Spacer(Modifier.width(12.dp))
                Text("Buscar con Google", color = textColor.copy(alpha = .72f), fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun BrowserWebView(tab: BrowserTab, privateMode: Boolean, onPageVisited: (String, String) -> Unit) {
    val context = LocalContext.current
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            val webView = tab.webView ?: WebView(ctx).apply {
                setBackgroundColor(AndroidColor.TRANSPARENT)
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    databaseEnabled = true
                    mediaPlaybackRequiresUserGesture = false
                    useWideViewPort = true
                    loadWithOverviewMode = true
                    cacheMode = WebSettings.LOAD_DEFAULT
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    allowFileAccess = false
                    allowContentAccess = true
                    setSupportMultipleWindows(false)
                    javaScriptCanOpenWindowsAutomatically = false
                    if (android.os.Build.VERSION.SDK_INT >= 26) safeBrowsingEnabled = true
                    // Present a regular mobile Chrome-compatible user agent to sites that reject embedded WebViews.
                    userAgentString = userAgentString.replace("; wv", "")
                }
                CookieManager.getInstance().setAcceptCookie(true)
                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                        val scheme = request.url.scheme?.lowercase()
                        return when (scheme) {
                            "http", "https" -> false
                            "about", "javascript", "data" -> false
                            else -> true
                        }
                    }

                    override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                        tab.loading = true
                        tab.progress = 8
                        tab.url = url
                        tab.requestedUrl = url
                        tab.errorMessage = null
                        favicon?.let { tab.preview = it }
                    }

                    override fun onPageCommitVisible(view: WebView, url: String) {
                        tab.errorMessage = null
                    }

                    override fun onPageFinished(view: WebView, url: String) {
                        tab.loading = false
                        tab.progress = 100
                        tab.url = view.url ?: url
                        tab.requestedUrl = tab.url
                        tab.title = view.title?.takeIf { it.isNotBlank() } ?: tab.url
                        onPageVisited(tab.title, tab.url)
                        view.evaluateJavascript(DOM_ACCENT_SCRIPT) { result ->
                            parseJsColor(result)?.let { tab.themeColor = Color(it) }
                        }
                        runCatching {
                            view.post {
                                val w = 240
                                val h = 330
                                if (view.width > 0 && view.height > 0) {
                                    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565)
                                    val canvas = Canvas(bitmap)
                                    canvas.scale(w.toFloat() / view.width, h.toFloat() / view.height)
                                    view.draw(canvas)
                                    tab.preview = bitmap
                                }
                            }
                        }
                    }

                    override fun onReceivedError(view: WebView, request: WebResourceRequest, error: android.webkit.WebResourceError) {
                        if (request.isForMainFrame) {
                            tab.loading = false
                            tab.errorMessage = error.description?.toString()?.take(120) ?: "Comprueba tu conexión e inténtalo de nuevo."
                        }
                    }
                }
                webChromeClient = object : WebChromeClient() {
                    override fun onProgressChanged(view: WebView, newProgress: Int) {
                        tab.progress = newProgress
                        tab.loading = newProgress in 1..99
                    }

                    override fun onReceivedTitle(view: WebView, title: String?) {
                        if (!title.isNullOrBlank()) tab.title = title
                    }
                }
                setDownloadListener(DownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                    if (privateMode) {
                        Toast.makeText(context, "Las descargas están desactivadas en modo incógnito", Toast.LENGTH_SHORT).show()
                    } else {
                        runCatching {
                            val request = DownloadManager.Request(Uri.parse(url)).apply {
                                setTitle(URLUtil.guessFileName(url, contentDisposition, mimeType))
                                setDescription("Descargando desde Nova Browser")
                                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                setDestinationInExternalPublicDir(
                                    Environment.DIRECTORY_DOWNLOADS,
                                    URLUtil.guessFileName(url, contentDisposition, mimeType)
                                )
                                if (mimeType.isNotBlank()) setMimeType(mimeType)
                                addRequestHeader("User-Agent", userAgent)
                                CookieManager.getInstance().getCookie(url)?.let { addRequestHeader("Cookie", it) }
                            }
                            val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                            manager.enqueue(request)
                            Toast.makeText(context, "Descarga iniciada", Toast.LENGTH_SHORT).show()
                        }.onFailure {
                            Toast.makeText(context, "No se pudo iniciar la descarga", Toast.LENGTH_SHORT).show()
                        }
                    }
                })
            }.also { tab.webView = it }
            (webView.parent as? ViewGroup)?.removeView(webView)
            webView
        },
        update = { webView ->
            if (tab.url.isNotBlank() && webView.url != tab.url && tab.requestedUrl != tab.url) {
                tab.requestedUrl = tab.url
                webView.loadUrl(tab.url)
            } else if (tab.url.isNotBlank() && webView.url.isNullOrBlank() && tab.requestedUrl != tab.url) {
                tab.requestedUrl = tab.url
                webView.loadUrl(tab.url)
            }
        }
    )
}

@Composable
private fun AddressCapsule(text: String, accent: Color, dark: Boolean, privateMode: Boolean, onClick: () -> Unit) {
    GlassPanel(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(53.dp).clickable(onClick = onClick),
        tint = if (privateMode) Color(0xFF64677E) else accent,
        dark = dark,
        stronger = true,
        liquidGlass = true
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (privateMode) Icons.Filled.Lock else Icons.Filled.Search, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(11.dp))
            Text(
                text = text,
                color = if (dark) Color.White.copy(alpha = .82f) else Color(0xFF303043).copy(alpha = .78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 13.sp,
                modifier = Modifier.weight(1f)
            )
            Icon(Icons.Filled.OpenInNew, contentDescription = "Abrir búsqueda", tint = if (dark) Color.White.copy(alpha = .55f) else Color.DarkGray.copy(alpha = .6f), modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun BottomToolbar(
    accent: Color,
    dark: Boolean,
    canGoBack: Boolean,
    canGoForward: Boolean,
    isBookmarked: Boolean,
    canGoFullscreen: Boolean,
    isFullScreen: Boolean,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onNewTab: () -> Unit,
    onBookmark: () -> Unit,
    onFullscreen: () -> Unit,
    onMenu: () -> Unit
) {
    GlassPanel(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(59.dp),
        tint = accent,
        dark = dark,
        stronger = true,
        liquidGlass = true
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
            ToolbarButton(Icons.Filled.ArrowBack, "Atrás", dark, enabled = canGoBack, onClick = onBack)
            ToolbarButton(Icons.Filled.ArrowForward, "Adelante", dark, enabled = canGoForward, onClick = onForward)
            ToolbarButton(Icons.Filled.Add, "Nueva pestaña", dark, onClick = onNewTab, emphasized = true, accent = accent)
            ToolbarButton(if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder, "Marcador", dark, onClick = onBookmark)
            ToolbarButton(
                if (isFullScreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                "Pantalla completa",
                dark,
                enabled = canGoFullscreen,
                onClick = onFullscreen
            )
            ToolbarButton(Icons.Filled.MoreVert, "Menú", dark, onClick = onMenu)
        }
    }
}

@Composable
private fun ToolbarButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    dark: Boolean,
    enabled: Boolean = true,
    emphasized: Boolean = false,
    accent: Color = Color(0xFF7167E8),
    onClick: () -> Unit
) {
    val tint = when {
        emphasized -> Color.White
        !enabled -> (if (dark) Color.White else Color.DarkGray).copy(alpha = .28f)
        else -> if (dark) Color.White.copy(alpha = .92f) else Color(0xFF242638)
    }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = 680f),
        label = "toolbar-button-scale"
    )
    Box(
        modifier = Modifier.size(if (emphasized) 43.dp else 42.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(if (emphasized) Brush.linearGradient(listOf(accent, Color(0xFF9A69F2))) else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)))
            .clickable(interactionSource = interactionSource, indication = null, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(21.dp))
    }
}

@Composable
private fun BrowserMenuRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    dark: Boolean,
    onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 15.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = if (dark) Color.White.copy(alpha = .88f) else Color(0xFF292A3B), modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(13.dp))
        Text(label, color = if (dark) Color.White else Color(0xFF292A3B), fontSize = 13.sp)
    }
}

@Composable
private fun TabsGrid(
    tabs: List<BrowserTab>,
    selectedId: Long,
    accent: Color,
    dark: Boolean,
    onSelect: (Long) -> Unit,
    onClose: (BrowserTab) -> Unit,
    onAdd: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 15.dp, vertical = 10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Pestañas", color = if (dark) Color.White else Color(0xFF202033), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text("${tabs.size} abiertas", color = if (dark) Color.White.copy(alpha = .6f) else Color.DarkGray, fontSize = 12.sp)
        }
        Spacer(Modifier.height(12.dp))
        LazyVerticalGrid(columns = GridCells.Fixed(2), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(tabs, key = { it.id }) { tab ->
                GlassPanel(
                    modifier = Modifier.fillMaxWidth().height(190.dp).clickable { onSelect(tab.id) },
                    tint = tab.themeColor,
                    dark = dark,
                    stronger = tab.id == selectedId,
                    liquidGlass = true
                ) {
                    Column(Modifier.fillMaxSize().padding(9.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(tab.title.ifBlank { "Nueva pestaña" }.take(18), color = if (dark) Color.White else Color(0xFF202033), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onClose(tab) }, modifier = Modifier.size(25.dp)) {
                                Icon(Icons.Filled.Close, contentDescription = "Cerrar pestaña", tint = if (dark) Color.White else Color.DarkGray, modifier = Modifier.size(15.dp))
                            }
                        }
                        Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = if (dark) .07f else .38f))) {
                            tab.preview?.let { bitmap ->
                                Image(bitmap.asImageBitmap(), contentDescription = "Vista previa de ${tab.title}", modifier = Modifier.fillMaxSize())
                            } ?: Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(tab.themeColor.copy(alpha = .65f), accent.copy(alpha = .35f)))), contentAlignment = Alignment.Center) {
                                Text(if (tab.url.isBlank()) "NOVA" else tab.url.take(32), color = Color.White, fontSize = 11.sp, maxLines = 2)
                            }
                        }
                        Text(tab.url.ifBlank { "Página nueva" }.take(32), color = if (dark) Color.White.copy(alpha = .58f) else Color.DarkGray.copy(alpha = .7f), fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp))
                    }
                }
            }
            item {
                GlassPanel(
                    modifier = Modifier.fillMaxWidth().height(190.dp).clickable(onClick = onAdd),
                    tint = accent,
                    dark = dark,
                    liquidGlass = true
                ) {
                    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = accent, modifier = Modifier.size(34.dp))
                        Text("Nueva pestaña", color = if (dark) Color.White else Color.DarkGray, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchOverlay(
    currentText: String,
    suggestions: List<BrowserEntry>,
    accent: Color,
    dark: Boolean,
    privateMode: Boolean,
    onClose: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var query by remember(currentText) { mutableStateOf(currentText) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val textColor = if (dark) Color.White else Color(0xFF18192A)

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboard?.show()
    }

    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                listOf(
                    if (dark) Color(0xC910111B) else Color(0xC9F1F2FA),
                    if (privateMode) Color(0xFF171824) else accent.copy(alpha = if (dark) .17f else .10f),
                    if (dark) Color(0xFF10111B) else Color(0xFFF4F5FA)
                )
            )
        ).imePadding()
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 13.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { keyboard?.hide(); focusManager.clearFocus(); onClose() }) {
                    Icon(Icons.Filled.Close, contentDescription = "Cerrar búsqueda", tint = textColor)
                }
                Text(if (privateMode) "Búsqueda privada" else "Buscar o escribir", color = textColor, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                if (privateMode) Icon(Icons.Filled.Lock, contentDescription = "Modo incógnito", tint = Color(0xFF9C9FB7))
            }
            Spacer(Modifier.height(13.dp))
            GlassPanel(Modifier.fillMaxWidth().height(62.dp), accent, dark, stronger = true, liquidGlass = true) {
                Row(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = accent)
                    Spacer(Modifier.width(10.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(color = textColor, fontSize = 15.sp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = { keyboard?.hide(); focusManager.clearFocus(); onSubmit(query) }),
                        modifier = Modifier.weight(1f).focusRequester(focusRequester),
                        decorationBox = { inner ->
                            Box {
                                if (query.isBlank()) Text("Buscar en Google o introducir URL", color = textColor.copy(alpha = .45f), fontSize = 14.sp)
                                inner()
                            }
                        }
                    )
                    if (query.isNotBlank()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Borrar texto", tint = textColor.copy(alpha = .7f), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(if (privateMode) "Modo incógnito" else if (query.isBlank()) "Recientes" else "Sugerencias", color = textColor.copy(alpha = .65f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            if (!privateMode) {
                val matches = suggestions.filter {
                    query.isBlank() || it.title.contains(query, true) || it.url.contains(query, true)
                }.take(8)
                LazyColumn {
                    items(matches, key = { it.url }) { entry ->
                        Row(
                            Modifier.fillMaxWidth().clickable { keyboard?.hide(); focusManager.clearFocus(); onSubmit(entry.url) }.padding(vertical = 11.dp, horizontal = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.History, contentDescription = null, tint = textColor.copy(alpha = .55f), modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(entry.title, color = textColor, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(entry.url, color = textColor.copy(alpha = .52f), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = textColor.copy(alpha = .42f), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            } else {
                Text("Las páginas visitadas en esta ventana no se añaden al historial de Nova Browser.", color = textColor.copy(alpha = .64f), fontSize = 13.sp)
            }
            Spacer(Modifier.weight(1f))
            Text("Nova Browser · Google", color = textColor.copy(alpha = .35f), fontSize = 11.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 10.dp))
        }
    }
}

@Composable
private fun EntryDialog(
    visible: Boolean,
    title: String,
    entries: List<BrowserEntry>,
    emptyText: String,
    accent: Color,
    dark: Boolean,
    onDismiss: () -> Unit,
    onOpen: (BrowserEntry) -> Unit,
    onDelete: ((BrowserEntry) -> Unit)?,
    onClear: (() -> Unit)? = null
) {
    GlassDialogOverlay(
        visible = visible,
        title = title,
        accent = accent,
        dark = dark,
        onDismiss = onDismiss
    ) {
        if (entries.isEmpty()) {
            Text(emptyText, color = if (dark) Color.White.copy(alpha = 0.78f) else Color(0xFF26283A))
        } else {
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                items(entries, key = { it.url }) { entry ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onOpen(entry) }.padding(vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                entry.title,
                                color = if (dark) Color.White else Color(0xFF202033),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                entry.url,
                                color = if (dark) Color.White.copy(alpha = 0.58f) else Color.DarkGray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontSize = 10.sp
                            )
                        }
                        if (onDelete != null) {
                            IconButton(onClick = { onDelete(entry) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Eliminar", tint = if (dark) Color.White.copy(alpha = 0.70f) else Color.DarkGray, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
        if (onClear != null && entries.isNotEmpty()) {
            TextButton(onClick = onClear) { Text("Borrar historial", color = accent) }
        }
    }
}

@Composable
private fun GlassDialogOverlay(
    visible: Boolean,
    title: String,
    accent: Color,
    dark: Boolean,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        modifier = Modifier.fillMaxSize().zIndex(40f),
        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.92f, animationSpec = tween(240)) +
            slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 18 },
        exit = fadeOut(tween(130)) + scaleOut(targetScale = 0.96f, animationSpec = tween(170)) +
            slideOutVertically(tween(180)) { it / 20 }
    ) {
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier.fillMaxSize()
                    .background(Color.Black.copy(alpha = if (dark) 0.36f else 0.20f))
                    .clickable(onClick = onDismiss)
            )
            GlassPanel(
                modifier = Modifier.align(Alignment.Center).padding(22.dp).fillMaxWidth()
                    .heightIn(max = 650.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                tint = accent,
                dark = dark,
                stronger = true,
                liquidGlass = true,
                cornerRadius = 28.dp
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 21.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            title,
                            color = if (dark) Color.White else Color(0xFF202033),
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, contentDescription = "Cerrar", tint = if (dark) Color.White else Color.DarkGray)
                        }
                    }
                    content()
                }
            }
        }
    }
}


@Composable
private fun GlassPanel(
    modifier: Modifier = Modifier,
    tint: Color,
    dark: Boolean,
    stronger: Boolean = false,
    cornerRadius: Dp = 24.dp,
    liquidGlass: Boolean = false,
    content: @Composable () -> Unit
) {
    val panelShape = RoundedCornerShape(cornerRadius)
    val hazeState = LocalNovaHazeState.current
    val useOpticalGlass = liquidGlass && hazeState != null
    val materialTint = tint
    val glassStyle = remember(materialTint, dark, stronger, cornerRadius) {
        GlassStyle.regular.then {
            shape(panelShape)
            this.tint(materialTint.copy(alpha = if (dark) 0.13f else 0.11f))
            optics(
                GlassOptics.regular.copy(
                    refractionStrength = if (stronger) 0.86f else 0.74f
                )
            )
            specularIntensity(if (stronger) 0.82f else 0.68f)
            ambientResponse(if (stronger) 0.48f else 0.34f)
            edgeShadow(Color.Black.copy(alpha = if (dark) 0.28f else 0.18f))
            // Remove the hard grey/black outline that looked like a flat border.
            edgeOutline(Color.Transparent, 0.dp)
            rimHighlight(0f, 0.dp, 0f)
            chromaticAberrationStrength(if (stronger) 0.13f else 0.08f)
            edgeSoftness(10.dp)
        }
    }
    val surfaceModifier = modifier
        .shadow(if (stronger) 22.dp else 14.dp, panelShape, clip = false)
        .then(
            if (useOpticalGlass) {
                Modifier.hazeGlass(
                    input = HazeInput.Backdrop(hazeState!!),
                    style = glassStyle
                )
            } else {
                Modifier.clip(panelShape).background(
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = if (dark) 0.23f else 0.62f),
                            materialTint.copy(alpha = if (dark) 0.17f else 0.20f),
                            (if (dark) Color(0xFF25283C) else Color.White).copy(alpha = if (dark) 0.34f else 0.80f)
                        )
                    )
                )
            }
        )
        .clip(panelShape)
    Box(modifier = surfaceModifier) {
        // Refracted colour bloom, upper specular reflection, and a soft lower inner shade.
        Box(
            Modifier.size(112.dp).align(Alignment.TopEnd)
                .background(
                    Brush.radialGradient(
                        listOf(tint.copy(alpha = if (dark) .24f else .16f), Color.Transparent)
                    ),
                    CircleShape
                )
                .blur(30.dp)
        )
        Box(
            Modifier.fillMaxWidth().height(22.dp).align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = if (dark) .16f else .34f), Color.Transparent)
                    )
                )
        )
        Box(
            Modifier.fillMaxWidth().height(2.dp).align(Alignment.TopCenter)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = if (dark) .88f else .96f),
                            tint.copy(alpha = .50f),
                            Color.Transparent
                        )
                    )
                )
        )
        Box(
            Modifier.fillMaxWidth().height(13.dp).align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = if (dark) .18f else .08f))
                    )
                )
        )
        content()
    }
}

private const val DOM_ACCENT_SCRIPT = """
(function() {
  try {
    var meta = document.querySelector('meta[name="theme-color"]');
    if (meta && meta.content && meta.content.trim()) return meta.content.trim();
    var nodes = Array.from(document.querySelectorAll('body,header,main,nav,[role=banner],section,article'));
    var scores = Object.create(null);
    var vw = Math.max(1, window.innerWidth), vh = Math.max(1, window.innerHeight);
    nodes.slice(0, 180).forEach(function(el) {
      var s = getComputedStyle(el), c = s.backgroundColor;
      if (!c || c === 'transparent' || c === 'rgba(0, 0, 0, 0)') return;
      var r = el.getBoundingClientRect();
      var w = Math.max(0, Math.min(vw, r.right) - Math.max(0, r.left));
      var h = Math.max(0, Math.min(vh, r.bottom) - Math.max(0, r.top));
      var area = w * h;
      if (area < 1800) return;
      scores[c] = (scores[c] || 0) + Math.min(area, vw * vh);
    });
    var best = Object.keys(scores).sort(function(a,b){ return scores[b]-scores[a]; })[0];
    return best || '#7167E8';
  } catch (e) { return '#7167E8'; }
})();
"""

private fun parseJsColor(raw: String?): Int? {
    if (raw.isNullOrBlank() || raw == "null") return null
    val value = runCatching {
        (org.json.JSONTokener(raw).nextValue() as? String) ?: raw.trim('"')
    }.getOrDefault(raw.trim('"')).trim()
    val rgb = Regex("rgba?\\(\\s*(\\d{1,3})\\s*,\\s*(\\d{1,3})\\s*,\\s*(\\d{1,3})(?:\\s*,\\s*[\\d.]+)?\\s*\\)", RegexOption.IGNORE_CASE)
    val match = rgb.matchEntire(value)
    if (match != null) {
        val r = match.groupValues[1].toIntOrNull()?.coerceIn(0, 255) ?: return null
        val g = match.groupValues[2].toIntOrNull()?.coerceIn(0, 255) ?: return null
        val b = match.groupValues[3].toIntOrNull()?.coerceIn(0, 255) ?: return null
        return AndroidColor.rgb(r, g, b)
    }
    return runCatching { AndroidColor.parseColor(value) }.getOrNull()
}
