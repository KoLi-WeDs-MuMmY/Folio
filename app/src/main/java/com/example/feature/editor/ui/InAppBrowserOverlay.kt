package com.example.feature.editor.ui

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.Refresh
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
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
    SPLIT
}

private fun normalizeUrlOrSearch(input: String): String {
    val trimmed = input.trim()
    if (trimmed.isEmpty()) return "https://en.wikipedia.org"
    if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) return trimmed
    if (trimmed.contains('.') && !trimmed.contains(' ')) return "https://$trimmed"
    return "https://www.google.com/search?q=" + URLEncoder.encode(trimmed, "UTF-8")
}

/**
 * Real-internet Android WebView browser pane usable both inside a floating draggable/resizable
 * window AND inside a split view with a variable draggable divider.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun VellumBrowserPane(
    initialUrl: String,
    isFloating: Boolean,
    onToggleMode: () -> Unit,
    onInsertWebClip: (title: String, url: String) -> Unit,
    onClose: () -> Unit,
    isDraggingOrResizing: Boolean = false,
    dragHeaderModifier: Modifier = Modifier,
    modifier: Modifier = Modifier
) {
    val palette = VellumTheme.palette
    val context = LocalContext.current
    var currentUrl by remember { mutableStateOf(normalizeUrlOrSearch(initialUrl)) }
    var addressText by remember { mutableStateOf(currentUrl) }
    var pageTitle by remember { mutableStateOf("Web Browser") }
    var progress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var showBookmarks by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val quickBookmarks = remember {
        listOf(
            "Wikipedia" to "https://en.wikipedia.org",
            "Google Scholar" to "https://scholar.google.com",
            "Khan Academy" to "https://www.khanacademy.org",
            "Google" to "https://www.google.com"
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                destroy()
            }
        }
    }

    val shape = if (isFloating) RoundedCornerShape(20.dp) else RoundedCornerShape(0.dp)
    val barBg = if (palette.isDark) {
        Brush.horizontalGradient(listOf(Color(0xFF1A212C), Color(0xFF11161E)))
    } else {
        Brush.horizontalGradient(listOf(Color(0xFFF4F7FB), Color(0xFFEAF0F7)))
    }

    Column(
        modifier = modifier
            .shadow(if (isFloating) 22.dp else 0.dp, shape, ambientColor = Color(0xFF60A5FA).copy(alpha = 0.25f))
            .clip(shape)
            .background(if (palette.isDark) Color(0xFF0E1218) else Color.White)
            .border(
                width = if (isFloating) 1.dp else 0.dp,
                color = if (palette.isDark) Color(0xFF60A5FA).copy(alpha = 0.35f) else palette.cardBorder,
                shape = shape
            )
    ) {
        // Header + Navigation Chrome (also drag handle when floating)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(barBg)
                .then(dragHeaderModifier)
                .padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isFloating) {
                    Box(
                        modifier = Modifier
                            .padding(start = 6.dp, end = 4.dp)
                            .width(28.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.secondaryInk.copy(alpha = 0.45f))
                    )
                }
                Text(
                    text = pageTitle.ifBlank { "Browser" },
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.primaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
                )
                IconButton(
                    onClick = { onInsertWebClip(pageTitle.ifBlank { currentUrl }, currentUrl) },
                    modifier = Modifier.testTag("browser_insert_clip_button")
                ) {
                    Icon(Icons.Outlined.AddLink, "Insert link into note", tint = palette.sageActive, modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = { showBookmarks = !showBookmarks },
                    modifier = Modifier.testTag("browser_bookmarks_button")
                ) {
                    Icon(Icons.Outlined.BookmarkBorder, "Bookmarks", tint = palette.secondaryInk, modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = onToggleMode,
                    modifier = Modifier.testTag("browser_toggle_mode_button")
                ) {
                    Icon(
                        imageVector = if (isFloating) Icons.Outlined.VerticalSplit else Icons.Outlined.OpenInFull,
                        contentDescription = if (isFloating) "Switch to Split View" else "Switch to Floating Window",
                        tint = Color(0xFF60A5FA),
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("browser_close_button")
                ) {
                    Icon(Icons.Outlined.Close, "Close browser", tint = palette.secondaryInk, modifier = Modifier.size(18.dp))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = { webViewRef?.goBack() },
                    enabled = canGoBack
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", tint = if (canGoBack) palette.primaryInk else palette.secondaryInk.copy(alpha = 0.35f), modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = { webViewRef?.goForward() },
                    enabled = canGoForward
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, "Forward", tint = if (canGoForward) palette.primaryInk else palette.secondaryInk.copy(alpha = 0.35f), modifier = Modifier.size(18.dp))
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (palette.isDark) Color(0xFF0A0D12) else Color.White)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = if (currentUrl.startsWith("https://")) palette.sageActive else palette.secondaryInk,
                        modifier = Modifier.size(13.dp)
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
                        cursorBrush = SolidColor(palette.sageActive),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = {
                            val target = normalizeUrlOrSearch(addressText)
                            currentUrl = target
                            webViewRef?.loadUrl(target)
                        }),
                        modifier = Modifier.weight(1f).testTag("browser_url_input")
                    )
                }
                IconButton(onClick = { webViewRef?.reload() }) {
                    Icon(Icons.Outlined.Refresh, "Reload", tint = palette.primaryInk, modifier = Modifier.size(18.dp))
                }
            }
        }

        if (isLoading) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier.fillMaxWidth().height(2.5.dp),
                color = Color(0xFF60A5FA),
                trackColor = Color.Transparent
            )
        }

        if (showBookmarks) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (palette.isDark) Color(0xFF141A24) else Color(0xFFEEF3FA))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickBookmarks.forEach { (label, url) ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.sageChipBg,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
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
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Live real-internet Android WebView (+ transparent drag/resize shield!)
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                factory = {
                    WebView(context).apply {
                        webViewRef = this
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = true
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false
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
            // Transparent drag shield stops WebView from stealing pointer events during drag/resize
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

/**
 * Floating draggable + ALL 4 corners AND ALL 4 edges (8-handle) resizable browser window
 * with transparent WebView touch shield while dragging or resizing (Requirement #13).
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
    val minW = 280f
    val minH = 260f
    var offsetX by remember { mutableFloatStateOf(24f) }
    var offsetY by remember { mutableFloatStateOf(24f) }
    var winW by remember { mutableFloatStateOf((maxWidthPx * 0.48f).coerceIn(320f, 640f)) }
    var winH by remember { mutableFloatStateOf((maxHeightPx * 0.72f).coerceIn(340f, 760f)) }
    var isDraggingOrResizing by remember { mutableStateOf(false) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val edgeThickDp = 14.dp
    val cornerDp = 24.dp

    fun resize(dxLeft: Float = 0f, dxRight: Float = 0f, dyTop: Float = 0f, dyBottom: Float = 0f) {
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

    Box(
        modifier = Modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .width(with(density) { winW.toDp() })
            .height(with(density) { winH.toDp() })
    ) {
        VellumBrowserPane(
            initialUrl = initialUrl,
            isFloating = true,
            onToggleMode = onSwitchToSplit,
            onInsertWebClip = onInsertWebClip,
            onClose = onClose,
            isDraggingOrResizing = isDraggingOrResizing,
            dragHeaderModifier = Modifier.pointerInput(maxWidthPx, maxHeightPx) {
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
            Spacer(
                modifier = Modifier
                    .padding(6.dp)
                    .size(10.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF60A5FA).copy(alpha = 0.85f))
            )
        }
    }
}
