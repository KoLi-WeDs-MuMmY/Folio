package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.feature.library.data.LibraryWebCacheManager
import com.example.feature.library.model.LibraryViewMode
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.FileInputStream

private const val VELLUM_VIRTUAL_HOST = "vellum.local"
private const val VELLUM_ENTRY_URL = "https://vellum.local/assets/index.html"

/**
 * Offline-capable Android WebView hosting the Vellum Folders & Files browser pane over
 * https://vellum.local/ with direct-access caching, exact handoff motion spec, 4-rule
 * 200ms/700ms touch gestures, ratio-scaled coordinate projection for reliable last-file
 * drag-and-drop, and anchor bounds for side-positioned floating options windows.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun VellumLibraryWebViewPane(
    isAmoledDark: Boolean,
    cacheManager: LibraryWebCacheManager,
    snapshotResult: LibraryWebCacheManager.SnapshotBuildResult?,
    onOpenFolder: (String?) -> Unit,
    onFolderLongPress: (String, Rect?) -> Unit,
    onOpenDocument: (String) -> Unit,
    onDocumentLongPress: (String, Rect?) -> Unit,
    onSetFilesViewMode: (LibraryViewMode) -> Unit,
    onCycleSortOrder: () -> Unit,
    onClearTag: () -> Unit,
    onEmptyTrash: () -> Unit = {},
    onDropItemOnFolder: (itemType: String, itemId: String, targetFolderId: String) -> Unit = { _, _, _ -> },
    onExternalDragMove: (itemType: String, itemId: String, rootPos: Offset) -> Unit = { _, _, _ -> },
    onExternalDragEnd: (itemType: String, itemId: String, rootPos: Offset) -> Unit = { _, _, _ -> },
    onExternalDragCancel: () -> Unit = {},
    onWebReady: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val currentOnOpenFolder by rememberUpdatedState(onOpenFolder)
    val currentOnFolderLongPress by rememberUpdatedState(onFolderLongPress)
    val currentOnOpenDocument by rememberUpdatedState(onOpenDocument)
    val currentOnDocumentLongPress by rememberUpdatedState(onDocumentLongPress)
    val currentOnSetFilesViewMode by rememberUpdatedState(onSetFilesViewMode)
    val currentOnCycleSortOrder by rememberUpdatedState(onCycleSortOrder)
    val currentOnClearTag by rememberUpdatedState(onClearTag)
    val currentOnEmptyTrash by rememberUpdatedState(onEmptyTrash)
    val currentOnDropItemOnFolder by rememberUpdatedState(onDropItemOnFolder)
    val currentOnExternalDragMove by rememberUpdatedState(onExternalDragMove)
    val currentOnExternalDragEnd by rememberUpdatedState(onExternalDragEnd)
    val currentOnExternalDragCancel by rememberUpdatedState(onExternalDragCancel)
    val currentOnWebReady by rememberUpdatedState(onWebReady)

    var isPageLoaded by remember { mutableStateOf(false) }
    var lastPushedSnapshotHash by remember { mutableStateOf<String?>(null) }
    var webViewRootOrigin by remember { mutableStateOf(Offset.Zero) }
    var webViewSizePx by remember { mutableStateOf(IntSize.Zero) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    fun cssPointToRoot(cssX: Float, cssY: Float, vw: Float, vh: Float): Offset {
        val scaleX = if (vw > 0f && webViewSizePx.width > 0) webViewSizePx.width / vw else 1f
        val scaleY = if (vh > 0f && webViewSizePx.height > 0) webViewSizePx.height / vh else 1f
        return Offset(
            x = webViewRootOrigin.x + cssX * scaleX,
            y = webViewRootOrigin.y + cssY * scaleY
        )
    }

    fun cssRectToRoot(left: Float, top: Float, right: Float, bottom: Float, vw: Float, vh: Float): Rect {
        val tl = cssPointToRoot(left, top, vw, vh)
        val br = cssPointToRoot(right, bottom, vw, vh)
        return Rect(tl.x, tl.y, br.x, br.y)
    }

    val webBridge: VellumWebBridge = remember<VellumWebBridge> {
        VellumWebBridge(
            onOpenFolderAction = { id -> currentOnOpenFolder(id.takeIf { it.isNotBlank() }) },
            onFolderLongPressAction = { id -> currentOnFolderLongPress(id, null) },
            onFolderLongPressRectAction = { id, l, t, r, b, vw, vh ->
                currentOnFolderLongPress(id, cssRectToRoot(l, t, r, b, vw, vh))
            },
            onOpenDocumentAction = { id -> currentOnOpenDocument(id) },
            onDocumentLongPressAction = { id -> currentOnDocumentLongPress(id, null) },
            onDocumentLongPressRectAction = { id, l, t, r, b, vw, vh ->
                currentOnDocumentLongPress(id, cssRectToRoot(l, t, r, b, vw, vh))
            },
            onSetViewModeAction = { mode ->
                val mapped = if (mode.equals("list", ignoreCase = true)) {
                    LibraryViewMode.LIST
                } else {
                    LibraryViewMode.GRID
                }
                currentOnSetFilesViewMode(mapped)
            },
            onCycleSortAction = { currentOnCycleSortOrder() },
            onClearTagAction = { currentOnClearTag() },
            onEmptyTrashAction = { currentOnEmptyTrash() },
            onDropOnFolderAction = { itemType, itemId, targetId ->
                currentOnDropItemOnFolder(itemType, itemId, targetId)
            },
            onDragMoveAction = { itemType, itemId, cssX, cssY, vw, vh ->
                currentOnExternalDragMove(itemType, itemId, cssPointToRoot(cssX, cssY, vw, vh))
            },
            onDragEndAction = { itemType, itemId, cssX, cssY, vw, vh ->
                currentOnExternalDragEnd(itemType, itemId, cssPointToRoot(cssX, cssY, vw, vh))
            },
            onDragCancelAction = { currentOnExternalDragCancel() },
            onHapticAction = { kind ->
                val view = webViewRef ?: return@VellumWebBridge
                val feedback = if (kind == "medium") {
                    HapticFeedbackConstants.LONG_PRESS
                } else {
                    HapticFeedbackConstants.CLOCK_TICK
                }
                view.performHapticFeedback(feedback)
            },
            onWebReadyAction = { currentOnWebReady() }
        )
    }

    val palette = com.example.ui.theme.VellumTheme.palette
    val isLiquid = palette.isLiquidGlass
    val initialThemeParam = remember {
        when {
            isLiquid -> "liquid"
            isAmoledDark -> "amoled"
            else -> "light"
        }
    }

    val webView = remember(context) {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            overScrollMode = View.OVER_SCROLL_NEVER
            isHorizontalScrollBarEnabled = false
            isVerticalScrollBarEnabled = true
            isLongClickable = true
            setLayerType(View.LAYER_TYPE_HARDWARE, null)
            setBackgroundColor(
                when {
                    isLiquid -> AndroidColor.TRANSPARENT
                    isAmoledDark -> AndroidColor.BLACK
                    else -> 0xFFEEF1F5.toInt()
                }
            )

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                allowFileAccess = false
                allowContentAccess = false
                builtInZoomControls = false
                displayZoomControls = false
                setSupportZoom(false)
                useWideViewPort = true
                loadWithOverviewMode = true
                cacheMode = WebSettings.LOAD_DEFAULT
            }

            registerVellumBridge(webBridge)

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val host = request?.url?.host
                    return host != VELLUM_VIRTUAL_HOST
                }

                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?
                ): WebResourceResponse? {
                    val uri = request?.url ?: return null
                    if (uri.host != VELLUM_VIRTUAL_HOST) {
                        return emptyForbiddenResponse()
                    }
                    return serveVirtualResource(context, cacheManager, uri)
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    isPageLoaded = true
                }
            }

            loadUrl("$VELLUM_ENTRY_URL?theme=$initialThemeParam")
        }
    }

    DisposableEffect(webView) {
        webViewRef = webView
        onDispose {
            webViewRef = null
            webView.stopLoading()
            webView.removeJavascriptInterface("VellumBridge")
            webView.destroy()
        }
    }

    LaunchedEffect(isPageLoaded, isAmoledDark, isLiquid) {
        val bg = when {
            isLiquid -> AndroidColor.TRANSPARENT
            isAmoledDark -> AndroidColor.BLACK
            else -> 0xFFEEF1F5.toInt()
        }
        webView.setBackgroundColor(bg)
        if (isPageLoaded) {
            val mode = when {
                isLiquid -> "liquid"
                isAmoledDark -> "amoled"
                else -> "light"
            }
            webView.evaluateJavascript(
                "if (window.setTheme) window.setTheme('$mode'); document.documentElement.classList.toggle('vellum-liquid', ${isLiquid}); document.body.classList.toggle('vellum-liquid', ${isLiquid});",
                null
            )
        }
    }

    LaunchedEffect(isPageLoaded, snapshotResult) {
        val result = snapshotResult ?: return@LaunchedEffect
        if (!isPageLoaded) return@LaunchedEffect
        if (lastPushedSnapshotHash == result.snapshotHash) return@LaunchedEffect
        lastPushedSnapshotHash = result.snapshotHash
        val quoted = JSONObject.quote(result.jsonString)
        webView.evaluateJavascript(
            "if (window.renderVellumSnapshot) window.renderVellumSnapshot($quoted);",
            null
        )
    }

    AndroidView(
        factory = { webView },
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                webViewRootOrigin = coords.positionInRoot()
                webViewSizePx = coords.size
            }
            .testTag("vellum_library_webview")
    )
}

private fun WebView.registerVellumBridge(bridge: VellumWebBridge) {
    addJavascriptInterface(bridge, "VellumBridge")
}

private class VellumWebBridge(
    private val onOpenFolderAction: (String) -> Unit,
    private val onFolderLongPressAction: (String) -> Unit,
    private val onFolderLongPressRectAction: (String, Float, Float, Float, Float, Float, Float) -> Unit,
    private val onOpenDocumentAction: (String) -> Unit,
    private val onDocumentLongPressAction: (String) -> Unit,
    private val onDocumentLongPressRectAction: (String, Float, Float, Float, Float, Float, Float) -> Unit,
    private val onSetViewModeAction: (String) -> Unit,
    private val onCycleSortAction: () -> Unit,
    private val onClearTagAction: () -> Unit,
    private val onEmptyTrashAction: () -> Unit,
    private val onDropOnFolderAction: (String, String, String) -> Unit,
    private val onDragMoveAction: (String, String, Float, Float, Float, Float) -> Unit,
    private val onDragEndAction: (String, String, Float, Float, Float, Float) -> Unit,
    private val onDragCancelAction: () -> Unit,
    private val onHapticAction: (String) -> Unit,
    private val onWebReadyAction: () -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onOpenFolder(folderId: String) {
        mainHandler.post { onOpenFolderAction(folderId) }
    }

    @JavascriptInterface
    fun onFolderLongPress(folderId: String) {
        mainHandler.post { onFolderLongPressAction(folderId) }
    }

    @JavascriptInterface
    fun onFolderLongPressRect(
        folderId: String,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        vw: Float,
        vh: Float
    ) {
        mainHandler.post { onFolderLongPressRectAction(folderId, left, top, right, bottom, vw, vh) }
    }

    @JavascriptInterface
    fun onOpenDocument(docId: String) {
        mainHandler.post { onOpenDocumentAction(docId) }
    }

    @JavascriptInterface
    fun onDocumentLongPress(docId: String) {
        mainHandler.post { onDocumentLongPressAction(docId) }
    }

    @JavascriptInterface
    fun onDocumentLongPressRect(
        docId: String,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        vw: Float,
        vh: Float
    ) {
        mainHandler.post { onDocumentLongPressRectAction(docId, left, top, right, bottom, vw, vh) }
    }

    @JavascriptInterface
    fun onSetViewMode(mode: String) {
        mainHandler.post { onSetViewModeAction(mode) }
    }

    @JavascriptInterface
    fun onCycleSortOrder() {
        mainHandler.post { onCycleSortAction() }
    }

    @JavascriptInterface
    fun onClearTag() {
        mainHandler.post { onClearTagAction() }
    }

    @JavascriptInterface
    fun onEmptyTrash() {
        mainHandler.post { onEmptyTrashAction() }
    }

    @JavascriptInterface
    fun onDropItemOnFolder(itemType: String, itemId: String, targetFolderId: String) {
        mainHandler.post { onDropOnFolderAction(itemType, itemId, targetFolderId) }
    }

    @JavascriptInterface
    fun onDragMove(itemType: String, itemId: String, cssX: Float, cssY: Float, vw: Float, vh: Float) {
        mainHandler.post { onDragMoveAction(itemType, itemId, cssX, cssY, vw, vh) }
    }

    @JavascriptInterface
    fun onDragEnd(itemType: String, itemId: String, cssX: Float, cssY: Float, vw: Float, vh: Float) {
        mainHandler.post { onDragEndAction(itemType, itemId, cssX, cssY, vw, vh) }
    }

    @JavascriptInterface
    fun onDragCancel() {
        mainHandler.post { onDragCancelAction() }
    }

    @JavascriptInterface
    fun onHapticTick(kind: String) {
        mainHandler.post { onHapticAction(kind) }
    }

    @JavascriptInterface
    fun onWebReady() {
        mainHandler.post { onWebReadyAction() }
    }
}

private fun serveVirtualResource(
    context: android.content.Context,
    cacheManager: LibraryWebCacheManager,
    uri: Uri
): WebResourceResponse {
    val path = uri.encodedPath ?: return emptyNotFoundResponse()
    return when {
        path.startsWith("/assets/") -> {
            val assetRel = path.removePrefix("/assets/").trimStart('/')
            if (assetRel.contains("..")) return emptyForbiddenResponse()
            val mime = when {
                assetRel.endsWith(".html") -> "text/html"
                assetRel.endsWith(".css") -> "text/css"
                assetRel.endsWith(".js") -> "application/javascript"
                assetRel.endsWith(".svg") -> "image/svg+xml"
                else -> "application/octet-stream"
            }
            runCatching {
                val stream = context.assets.open("vellum_browser/$assetRel")
                WebResourceResponse(mime, "UTF-8", 200, "OK", emptyMap(), stream)
            }.getOrElse { emptyNotFoundResponse() }
        }

        path.startsWith("/fonts/") -> {
            val fontResId = when (path) {
                "/fonts/commissioner.ttf" -> R.font.commissioner
                "/fonts/crimson_pro.ttf" -> R.font.crimson_pro
                "/fonts/spline_sans_mono.ttf" -> R.font.spline_sans_mono
                else -> 0
            }
            if (fontResId == 0) return emptyNotFoundResponse()
            val headers = mapOf("Cache-Control" to "public, max-age=31536000, immutable")
            runCatching {
                val stream = context.resources.openRawResource(fontResId)
                WebResourceResponse("font/ttf", null, 200, "OK", headers, stream)
            }.getOrElse { emptyNotFoundResponse() }
        }

        path.startsWith("/cache/") -> {
            val cacheRel = path.removePrefix("/cache/").trimStart('/')
            val file = cacheManager.resolveCacheFile(cacheRel) ?: return emptyNotFoundResponse()
            val isCoverPng = cacheRel.startsWith("covers/") && cacheRel.endsWith(".png")
            val mime = if (isCoverPng) "image/png" else "application/json"
            val encoding = if (isCoverPng) null else "UTF-8"
            val cacheHeader = if (isCoverPng) {
                "public, max-age=31536000, immutable"
            } else {
                "no-store"
            }
            val headers = mapOf("Cache-Control" to cacheHeader)
            runCatching {
                val stream = FileInputStream(file)
                WebResourceResponse(mime, encoding, 200, "OK", headers, stream)
            }.getOrElse { emptyNotFoundResponse() }
        }

        else -> emptyNotFoundResponse()
    }
}

private fun emptyNotFoundResponse(): WebResourceResponse =
    WebResourceResponse(
        "text/plain",
        "UTF-8",
        404,
        "Not Found",
        emptyMap(),
        ByteArrayInputStream(ByteArray(0))
    )

private fun emptyForbiddenResponse(): WebResourceResponse =
    WebResourceResponse(
        "text/plain",
        "UTF-8",
        403,
        "Forbidden",
        emptyMap(),
        ByteArrayInputStream(ByteArray(0))
    )
