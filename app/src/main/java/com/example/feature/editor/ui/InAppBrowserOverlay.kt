package com.example.feature.editor.ui

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AddLink
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloseFullscreen
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.VerticalSplit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.VellumMonoFamily
import com.example.ui.theme.VellumTheme
import java.net.URLEncoder
import kotlin.math.roundToInt

enum class BrowserPresentationMode {
    HIDDEN,
    FLOATING,
    SPLIT,
    SPLIT_NOTE
}

private fun normalizeUrlOrSearch(input: String): String {
    val trimmed = input.trim()
    if (trimmed.isEmpty()) return "https://en.wikipedia.org"
    if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) return trimmed
    if (trimmed.contains('.') && !trimmed.contains(' ')) return "https://$trimmed"
    return "https://www.google.com/search?q=" + URLEncoder.encode(trimmed, "UTF-8")
}

/**
 * Sleek Freenotes-inspired real-internet Android WebView browser pane usable both inside
 * a true hovering floating window AND inside a variable split pane with swap support.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun VellumBrowserPane(
    initialUrl: String,
    isFloating: Boolean,
    onToggleMode: () -> Unit,
    onInsertWebClip: (title: String, url: String) -> Unit,
    onClose: () -> Unit,
    isFullscreen: Boolean = false,
    onToggleFullscreen: (() -> Unit)? = null,
    onSwapSplit: (() -> Unit)? = null,
    isDraggingOrResizing: Boolean = false,
    dragHeaderModifier: Modifier = Modifier,
    modifier: Modifier = Modifier
) {
    val palette = VellumTheme.palette
    val context = LocalContext.current
    val homeUrl = remember(initialUrl) { normalizeUrlOrSearch(initialUrl) }
    var currentUrl by remember { mutableStateOf(homeUrl) }
    var addressText by remember { mutableStateOf(homeUrl) }
    var pageTitle by remember { mutableStateOf("Browser") }
    var progress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var showBookmarks by remember { mutableStateOf(false) }
    var isDesktopMode by remember { mutableStateOf(false) }
    var textZoomPercent by remember { mutableIntStateOf(100) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val isGeminiActive = currentUrl.contains("gemini.google.com", ignoreCase = true)

    val quickBookmarks = remember {
        listOf(
            "✦ Gemini" to "https://gemini.google.com/app",
            "Wikipedia" to "https://en.wikipedia.org",
            "Scholar" to "https://scholar.google.com",
            "Khan Academy" to "https://www.khanacademy.org",
            "Google" to "https://www.google.com"
        )
    }

    val geminiPrompts = remember {
        listOf(
            "Summarize" to "Summarize the key points clearly in bullet form: ",
            "Explain simply" to "Explain this concept step-by-step in simple terms: ",
            "Quiz me" to "Create 5 practice questions with answers about: ",
            "Formulas" to "List the important formulas and when to use them for: ",
            "Examples" to "Give 3 worked examples with solutions for: "
        )
    }

    val mobileUserAgent = remember {
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
    }
    val desktopUserAgent = remember {
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                destroy()
            }
        }
    }

    val shape = when {
        isFloating && !isFullscreen -> RoundedCornerShape(22.dp)
        isFloating && isFullscreen -> RoundedCornerShape(14.dp)
        else -> RoundedCornerShape(0.dp)
    }
    val chromeBg = if (palette.isDark) {
        Brush.verticalGradient(
            listOf(Color(0xFF1E2634).copy(alpha = 0.96f), Color(0xFF141A24).copy(alpha = 0.96f))
        )
    } else {
        Brush.verticalGradient(
            listOf(Color(0xFFF8FAFC).copy(alpha = 0.97f), Color(0xFFEEF2F7).copy(alpha = 0.97f))
        )
    }
    val outerBorder = if (palette.isDark) {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.24f), Color(0xFF60A5FA).copy(alpha = 0.26f), Color.White.copy(alpha = 0.10f))
        )
    } else {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.92f), Color(0xFF94A3B8).copy(alpha = 0.35f))
        )
    }

    Column(
        modifier = modifier
            .then(
                if (isFloating) {
                    Modifier
                        .shadow(
                            elevation = 30.dp,
                            shape = shape,
                            ambientColor = if (palette.isDark) Color(0xFF3B82F6).copy(alpha = 0.38f) else Color(0xFF0F172A).copy(alpha = 0.26f),
                            spotColor = if (palette.isDark) Color.Black.copy(alpha = 0.85f) else Color(0xFF0F172A).copy(alpha = 0.28f)
                        )
                        .shadow(
                            elevation = 10.dp,
                            shape = shape,
                            ambientColor = Color.Black.copy(alpha = if (palette.isDark) 0.7f else 0.14f)
                        )
                } else Modifier
            )
            .clip(shape)
            .background(if (palette.isDark) Color(0xFF0D1117) else Color.White)
            .then(
                if (isFloating) Modifier.border(width = 1.2.dp, brush = outerBorder, shape = shape)
                else Modifier
            )
    ) {
        // True floating pill header + single sleek compact navigation bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(chromeBg)
                .then(dragHeaderModifier)
                .padding(top = if (isFloating) 6.dp else 4.dp, bottom = 5.dp, start = 6.dp, end = 6.dp)
        ) {
            if (isFloating) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(38.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (palette.isDark) Color.White.copy(alpha = 0.28f)
                                else Color(0xFF64748B).copy(alpha = 0.36f)
                            )
                    )
                }
            }

            // Single sleek Freenotes-style compact nav row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                CompactBrowserIconButton(
                    onClick = {
                        currentUrl = homeUrl
                        addressText = homeUrl
                        webViewRef?.loadUrl(homeUrl)
                    },
                    description = "Home",
                    testTag = "browser_home_button"
                ) {
                    Icon(Icons.Outlined.Home, "Home", tint = palette.primaryInk, modifier = Modifier.size(17.dp))
                }
                CompactBrowserIconButton(
                    onClick = { webViewRef?.goBack() },
                    enabled = canGoBack,
                    description = "Back",
                    testTag = "browser_back_button"
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowBack,
                        "Back",
                        tint = if (canGoBack) palette.primaryInk else palette.secondaryInk.copy(alpha = 0.32f),
                        modifier = Modifier.size(17.dp)
                    )
                }
                CompactBrowserIconButton(
                    onClick = { webViewRef?.goForward() },
                    enabled = canGoForward,
                    description = "Forward",
                    testTag = "browser_forward_button"
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowForward,
                        "Forward",
                        tint = if (canGoForward) palette.primaryInk else palette.secondaryInk.copy(alpha = 0.32f),
                        modifier = Modifier.size(17.dp)
                    )
                }

                // Rounded URL pill with inline lock + reload icon right inside
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (palette.isDark) Color(0xFF0A0D13).copy(alpha = 0.92f)
                            else Color.White.copy(alpha = 0.95f)
                        )
                        .border(
                            width = 1.dp,
                            color = if (palette.isDark) Color.White.copy(alpha = 0.12f) else palette.cardBorder,
                            shape = RoundedCornerShape(999.dp)
                        )
                        .padding(start = 10.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = if (currentUrl.startsWith("https://")) Color(0xFF34D399) else palette.secondaryInk,
                        modifier = Modifier.size(12.dp)
                    )
                    BasicTextField(
                        value = addressText,
                        onValueChange = { addressText = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = VellumMonoFamily,
                            fontSize = 11.sp,
                            color = palette.primaryInk
                        ),
                        cursorBrush = SolidColor(Color(0xFF60A5FA)),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = {
                            val target = normalizeUrlOrSearch(addressText)
                            currentUrl = target
                            webViewRef?.loadUrl(target)
                        }),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("browser_url_input")
                    )
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable { webViewRef?.reload() }
                            .testTag("browser_reload_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.Refresh,
                            contentDescription = "Reload",
                            tint = palette.secondaryInk,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                CompactBrowserIconButton(
                    onClick = { showBookmarks = !showBookmarks },
                    description = "Bookmarks",
                    testTag = "browser_bookmarks_button"
                ) {
                    Icon(
                        Icons.Outlined.BookmarkBorder,
                        "Bookmarks",
                        tint = if (showBookmarks) Color(0xFF60A5FA) else palette.secondaryInk,
                        modifier = Modifier.size(16.dp)
                    )
                }
                CompactBrowserIconButton(
                    onClick = {
                        val next = !isDesktopMode
                        isDesktopMode = next
                        webViewRef?.apply {
                            settings.userAgentString = if (next) desktopUserAgent else mobileUserAgent
                            settings.useWideViewPort = true
                            settings.loadWithOverviewMode = true
                            reload()
                        }
                    },
                    description = if (isDesktopMode) "Mobile view" else "Desktop view",
                    testTag = "browser_desktop_toggle_button"
                ) {
                    Text(
                        text = if (isDesktopMode) "PC" else "MB",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontFamily = VellumMonoFamily
                        ),
                        color = if (isDesktopMode) Color(0xFF60A5FA) else palette.secondaryInk
                    )
                }
                CompactBrowserIconButton(
                    onClick = {
                        val next = (textZoomPercent - 10).coerceIn(70, 160)
                        textZoomPercent = next
                        webViewRef?.settings?.textZoom = next
                    },
                    description = "Zoom out text",
                    testTag = "browser_zoom_out_button"
                ) {
                    Text("A-", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = palette.secondaryInk)
                }
                CompactBrowserIconButton(
                    onClick = {
                        val next = (textZoomPercent + 10).coerceIn(70, 160)
                        textZoomPercent = next
                        webViewRef?.settings?.textZoom = next
                    },
                    description = "Zoom in text",
                    testTag = "browser_zoom_in_button"
                ) {
                    Text("A+", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = palette.secondaryInk)
                }
                CompactBrowserIconButton(
                    onClick = {
                        val wv = webViewRef
                        if (wv != null) {
                            wv.evaluateJavascript("(function(){ return (window.getSelection ? window.getSelection().toString() : '').trim(); })();") { raw ->
                                val cleaned = raw
                                    ?.trim('"')
                                    ?.replace("\\n", "\n")
                                    ?.replace("\\\"", "\"")
                                    ?.trim()
                                    .orEmpty()
                                if (cleaned.isNotBlank() && cleaned != "null") {
                                    onInsertWebClip(cleaned, currentUrl)
                                } else {
                                    onInsertWebClip(pageTitle.ifBlank { currentUrl }, currentUrl)
                                }
                            }
                        } else {
                            onInsertWebClip(pageTitle.ifBlank { currentUrl }, currentUrl)
                        }
                    },
                    description = "Insert selected text or link into note",
                    testTag = "browser_insert_clip_button"
                ) {
                    Icon(Icons.Outlined.AddLink, "Insert into note", tint = palette.sageActive, modifier = Modifier.size(16.dp))
                }
                if (onSwapSplit != null) {
                    CompactBrowserIconButton(
                        onClick = onSwapSplit,
                        description = "Swap split panes",
                        testTag = "browser_swap_split_button"
                    ) {
                        Icon(Icons.Outlined.SwapHoriz, "Swap panes", tint = palette.primaryInk, modifier = Modifier.size(17.dp))
                    }
                }
                CompactBrowserIconButton(
                    onClick = onToggleMode,
                    description = if (isFloating) "Switch to Split View" else "Switch to Floating Window",
                    testTag = "browser_toggle_mode_button"
                ) {
                    Icon(
                        imageVector = if (isFloating) Icons.Outlined.VerticalSplit else Icons.Outlined.OpenInFull,
                        contentDescription = if (isFloating) "Split View" else "Floating Window",
                        tint = Color(0xFF60A5FA),
                        modifier = Modifier.size(16.dp)
                    )
                }
                if (isFloating && onToggleFullscreen != null) {
                    CompactBrowserIconButton(
                        onClick = onToggleFullscreen,
                        description = if (isFullscreen) "Restore floating size" else "Expand browser",
                        testTag = "browser_fullscreen_button"
                    ) {
                        Icon(
                            imageVector = if (isFullscreen) Icons.Outlined.CloseFullscreen else Icons.Outlined.OpenInFull,
                            contentDescription = if (isFullscreen) "Restore" else "Expand",
                            tint = palette.primaryInk,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                CompactBrowserIconButton(
                    onClick = onClose,
                    description = "Close browser",
                    testTag = "browser_close_button"
                ) {
                    Icon(Icons.Outlined.Close, "Close", tint = palette.secondaryInk, modifier = Modifier.size(17.dp))
                }
            }
        }

        if (isLoading) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = Color(0xFF60A5FA),
                trackColor = Color.Transparent
            )
        }

        if (isGeminiActive) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFF1D2B53).copy(alpha = if (palette.isDark) 0.92f else 0.14f),
                                Color(0xFF2B1D53).copy(alpha = if (palette.isDark) 0.92f else 0.14f)
                            )
                        )
                    )
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "✦ Gemini",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = Color(0xFF93C5FD),
                    modifier = Modifier.padding(end = 2.dp)
                )
                geminiPrompts.forEach { (label, promptText) ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (palette.isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.92f),
                        modifier = Modifier
                            .border(0.75.dp, Color(0xFF60A5FA).copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                            .clickable {
                                val escaped = promptText.replace("\\", "\\\\").replace("'", "\\'")
                                val js = """
                                    (function() {
                                      var el = document.querySelector('rich-textarea .ql-editor, textarea, [contenteditable="true"]');
                                      if (!el) return;
                                      el.focus();
                                      if (el.tagName === 'TEXTAREA') {
                                        el.value = '$escaped';
                                        el.dispatchEvent(new Event('input', { bubbles: true }));
                                      } else {
                                        el.innerText = '$escaped';
                                        el.dispatchEvent(new Event('input', { bubbles: true }));
                                      }
                                    })();
                                """.trimIndent()
                                webViewRef?.evaluateJavascript(js, null)
                            }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = palette.primaryInk,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        if (showBookmarks) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .background(if (palette.isDark) Color(0xFF131923) else Color(0xFFEEF3FA))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickBookmarks.forEach { (label, url) ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (palette.isDark) Color.White.copy(alpha = 0.08f) else Color.White,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .border(
                                0.75.dp,
                                if (palette.isDark) Color.White.copy(alpha = 0.14f) else palette.cardBorder,
                                RoundedCornerShape(999.dp)
                            )
                            .clickable {
                                currentUrl = url
                                addressText = url
                                webViewRef?.loadUrl(url)
                                showBookmarks = false
                            }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.primaryInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Live real-internet Android WebView (+ transparent drag/resize shield!)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            AndroidView(
                factory = {
                    WebView(context).apply {
                        webViewRef = this
                        // Enable persistent cookies & sessions so your Google / Gemini account stays connected automatically.
                        val cookieManager = CookieManager.getInstance()
                        cookieManager.setAcceptCookie(true)
                        cookieManager.setAcceptThirdPartyCookies(this, true)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = true
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false
                        settings.textZoom = textZoomPercent
                        settings.userAgentString = if (isDesktopMode) desktopUserAgent else mobileUserAgent
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        settings.javaScriptCanOpenWindowsAutomatically = true
                        settings.setSupportMultipleWindows(false)
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                val u = request?.url?.toString() ?: return false
                                return !(u.startsWith("http://") || u.startsWith("https://"))
                            }

                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                isLoading = true
                                if (url != null) {
                                    currentUrl = url
                                    addressText = url
                                }
                                canGoBack = view?.canGoBack() ?: false
                                canGoForward = view?.canGoForward() ?: false
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                isLoading = false
                                if (url != null) {
                                    currentUrl = url
                                    addressText = url
                                }
                                canGoBack = view?.canGoBack() ?: false
                                canGoForward = view?.canGoForward() ?: false
                            }
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress
                            }

                            override fun onReceivedTitle(view: WebView?, title: String?) {
                                if (!title.isNullOrBlank()) pageTitle = title
                            }
                        }
                        loadUrl(currentUrl)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            if (isDraggingOrResizing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Transparent)
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    ev.changes.forEach { it.consume() }
                                }
                            }
                        }
                )
            }
        }
    }
}

@Composable
private fun CompactBrowserIconButton(
    onClick: () -> Unit,
    description: String,
    testTag: String,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .width(34.dp)
            .height(34.dp)
            .testTag(testTag)
    ) {
        content()
    }
}

/**
 * Floating draggable + ALL 4 corners AND ALL 4 edges (8-handle) resizable browser window
 * with expand/restore fullscreen toggle, deep floating elevation, and transparent WebView drag shield.
 */
@Composable
fun FloatingBrowserWindow(
    initialUrl: String,
    maxWidthPx: Float,
    maxHeightPx: Float,
    onSwitchToSplit: () -> Unit,
    onInsertWebClip: (title: String, url: String) -> Unit,
    onClose: () -> Unit
) {
    val palette = VellumTheme.palette
    val minW = 300f
    val minH = 260f
    var offsetX by remember { mutableFloatStateOf((maxWidthPx * 0.44f).coerceAtLeast(18f)) }
    var offsetY by remember { mutableFloatStateOf(26f) }
    var winW by remember { mutableFloatStateOf((maxWidthPx * 0.50f).coerceIn(330f, 700f)) }
    var winH by remember { mutableFloatStateOf((maxHeightPx * 0.72f).coerceIn(360f, 780f)) }
    var isFullscreen by remember { mutableStateOf(false) }
    var isDraggingOrResizing by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val edgeThickDp = 14.dp
    val cornerDp = 26.dp

    fun resize(dxLeft: Float = 0f, dxRight: Float = 0f, dyTop: Float = 0f, dyBottom: Float = 0f) {
        if (isFullscreen) return
        var newX = offsetX
        var newY = offsetY
        var newW = winW
        var newH = winH
        if (dxLeft != 0f) {
            val nextW = (winW - dxLeft).coerceIn(minW, (offsetX + winW).coerceAtLeast(minW))
            val applied = winW - nextW
            newX = (offsetX + applied).coerceIn(0f, (maxWidthPx - minW).coerceAtLeast(0f))
            newW = nextW
        }
        if (dxRight != 0f) {
            newW = (winW + dxRight).coerceIn(minW, (maxWidthPx - offsetX).coerceAtLeast(minW))
        }
        if (dyTop != 0f) {
            val nextH = (winH - dyTop).coerceIn(minH, (offsetY + winH).coerceAtLeast(minH))
            val applied = winH - nextH
            newY = (offsetY + applied).coerceIn(0f, (maxHeightPx - minH).coerceAtLeast(0f))
            newH = nextH
        }
        if (dyBottom != 0f) {
            newH = (winH + dyBottom).coerceIn(minH, (maxHeightPx - offsetY).coerceAtLeast(minH))
        }
        offsetX = newX; offsetY = newY; winW = newW; winH = newH
    }

    val effX = if (isFullscreen) 12f else offsetX.coerceIn(0f, (maxWidthPx - winW).coerceAtLeast(0f))
    val effY = if (isFullscreen) 12f else offsetY.coerceIn(0f, (maxHeightPx - winH).coerceAtLeast(0f))
    val effW = if (isFullscreen) (maxWidthPx - 24f).coerceAtLeast(minW) else winW
    val effH = if (isFullscreen) (maxHeightPx - 24f).coerceAtLeast(minH) else winH

    Box(
        modifier = Modifier
            .offset { IntOffset(effX.roundToInt(), effY.roundToInt()) }
            .width(with(density) { effW.toDp() })
            .height(with(density) { effH.toDp() })
    ) {
        VellumBrowserPane(
            initialUrl = initialUrl,
            isFloating = true,
            isFullscreen = isFullscreen,
            onToggleFullscreen = { isFullscreen = !isFullscreen },
            onToggleMode = onSwitchToSplit,
            onInsertWebClip = onInsertWebClip,
            onClose = onClose,
            isDraggingOrResizing = isDraggingOrResizing,
            dragHeaderModifier = Modifier.pointerInput(maxWidthPx, maxHeightPx, isFullscreen) {
                if (isFullscreen) return@pointerInput
                detectDragGestures(
                    onDragStart = { isDraggingOrResizing = true },
                    onDragEnd = { isDraggingOrResizing = false },
                    onDragCancel = { isDraggingOrResizing = false },
                    onDrag = { change, drag ->
                        change.consume()
                        offsetX = (offsetX + drag.x).coerceIn(0f, (maxWidthPx - winW).coerceAtLeast(0f))
                        offsetY = (offsetY + drag.y).coerceIn(0f, (maxHeightPx - winH).coerceAtLeast(0f))
                    }
                )
            },
            modifier = Modifier.fillMaxSize()
        )

        if (!isFullscreen) {
            // Edge handles: Left, Right, Top, Bottom
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(edgeThickDp)
                    .height(with(density) { (winH - 48f).coerceAtLeast(60f).toDp() })
                    .pointerInput(maxWidthPx, maxHeightPx) {
                        detectDragGestures(
                            onDragStart = { isDraggingOrResizing = true },
                            onDragEnd = { isDraggingOrResizing = false },
                            onDragCancel = { isDraggingOrResizing = false }
                        ) { c, d -> c.consume(); resize(dxLeft = d.x) }
                    }
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(edgeThickDp)
                    .height(with(density) { (winH - 48f).coerceAtLeast(60f).toDp() })
                    .pointerInput(maxWidthPx, maxHeightPx) {
                        detectDragGestures(
                            onDragStart = { isDraggingOrResizing = true },
                            onDragEnd = { isDraggingOrResizing = false },
                            onDragCancel = { isDraggingOrResizing = false }
                        ) { c, d -> c.consume(); resize(dxRight = d.x) }
                    }
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .height(edgeThickDp)
                    .width(with(density) { (winW - 48f).coerceAtLeast(60f).toDp() })
                    .pointerInput(maxWidthPx, maxHeightPx) {
                        detectDragGestures(
                            onDragStart = { isDraggingOrResizing = true },
                            onDragEnd = { isDraggingOrResizing = false },
                            onDragCancel = { isDraggingOrResizing = false }
                        ) { c, d -> c.consume(); resize(dyTop = d.y) }
                    }
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .height(edgeThickDp)
                    .width(with(density) { (winW - 48f).coerceAtLeast(60f).toDp() })
                    .pointerInput(maxWidthPx, maxHeightPx) {
                        detectDragGestures(
                            onDragStart = { isDraggingOrResizing = true },
                            onDragEnd = { isDraggingOrResizing = false },
                            onDragCancel = { isDraggingOrResizing = false }
                        ) { c, d -> c.consume(); resize(dyBottom = d.y) }
                    }
            )

            // Corner handles: Top-Left, Top-Right, Bottom-Left, Bottom-Right
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .size(cornerDp)
                    .pointerInput(maxWidthPx, maxHeightPx) {
                        detectDragGestures(
                            onDragStart = { isDraggingOrResizing = true },
                            onDragEnd = { isDraggingOrResizing = false },
                            onDragCancel = { isDraggingOrResizing = false }
                        ) { c, d -> c.consume(); resize(dxLeft = d.x, dyTop = d.y) }
                    }
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(cornerDp)
                    .pointerInput(maxWidthPx, maxHeightPx) {
                        detectDragGestures(
                            onDragStart = { isDraggingOrResizing = true },
                            onDragEnd = { isDraggingOrResizing = false },
                            onDragCancel = { isDraggingOrResizing = false }
                        ) { c, d -> c.consume(); resize(dxRight = d.x, dyTop = d.y) }
                    }
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .size(cornerDp)
                    .pointerInput(maxWidthPx, maxHeightPx) {
                        detectDragGestures(
                            onDragStart = { isDraggingOrResizing = true },
                            onDragEnd = { isDraggingOrResizing = false },
                            onDragCancel = { isDraggingOrResizing = false }
                        ) { c, d -> c.consume(); resize(dxLeft = d.x, dyBottom = d.y) }
                    }
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(cornerDp)
                    .pointerInput(maxWidthPx, maxHeightPx) {
                        detectDragGestures(
                            onDragStart = { isDraggingOrResizing = true },
                            onDragEnd = { isDraggingOrResizing = false },
                            onDragCancel = { isDraggingOrResizing = false }
                        ) { c, d -> c.consume(); resize(dxRight = d.x, dyBottom = d.y) }
                    },
                contentAlignment = Alignment.BottomEnd
            ) {
                Canvas(
                    modifier = Modifier
                        .padding(6.dp)
                        .size(11.dp)
                ) {
                    val gripColor = if (palette.isDark) Color(0xFF93C5FD).copy(alpha = 0.85f) else Color(0xFF3B82F6).copy(alpha = 0.78f)
                    drawLine(gripColor, Offset(size.width * 0.25f, size.height), Offset(size.width, size.height * 0.25f), 2f, StrokeCap.Round)
                    drawLine(gripColor, Offset(size.width * 0.62f, size.height), Offset(size.width, size.height * 0.62f), 2f, StrokeCap.Round)
                }
            }
        }
    }
}
