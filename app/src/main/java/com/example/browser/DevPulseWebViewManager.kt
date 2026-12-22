package com.example.browser

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.BrowserSettingsSnapshot
import com.example.viewmodel.BrowserViewModel
import com.example.viewmodel.WebViewActionSink
import java.io.ByteArrayInputStream

object UserAgentPresets {
    const val DESKTOP_CHROME =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    const val IOS_SAFARI =
        "Mozilla/5.0 (iPhone; CPU iPhone OS 18_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Mobile/15E148 Safari/604.1"
    const val ANDROID_FIREFOX =
        "Mozilla/5.0 (Android 15; Mobile; rv:132.0) Gecko/132.0 Firefox/132.0"
}

class DevPulseJsBridge(
    private val viewModel: BrowserViewModel,
    private val mainHandler: Handler = Handler(Looper.getMainLooper()),
) {
    @JavascriptInterface
    fun onCredentialSubmitted(host: String, user: String, pass: String) {
        mainHandler.post { viewModel.onCredentialSubmitted(host, user, pass) }
    }

    @JavascriptInterface
    fun onApiCapture(url: String, method: String, status: Int, bodySnippet: String) {
        mainHandler.post { viewModel.onApiCapture(url, method, status, bodySnippet) }
    }

    @JavascriptInterface
    fun onElementInspected(payloadJson: String) {
        mainHandler.post { viewModel.onElementInspected(payloadJson) }
    }

    @JavascriptInterface
    fun onRequestEditorResult(result: String) {
        mainHandler.post { viewModel.onRequestEditorResult(result) }
    }

    @JavascriptInterface
    fun onHeadersDumped(json: String) {
        mainHandler.post { viewModel.onHeadersDumped(json) }
    }

    @JavascriptInterface
    fun onAuditResult(title: String, json: String) {
        mainHandler.post { viewModel.onAuditResult(title, json) }
    }

    @JavascriptInterface
    fun onMacroEvent(action: String, selector: String, value: String) {
        mainHandler.post { viewModel.onMacroEvent(action, selector, value) }
    }
}

@SuppressLint("SetJavaScriptEnabled")
fun createDevPulseWebView(
    context: Context,
    viewModel: BrowserViewModel,
): Pair<WebView, WebViewActionSink> {
    val mainHandler = Handler(Looper.getMainLooper())
    val webView = WebView(context)
    val defaultUa = webView.settings.userAgentString.orEmpty()

    CookieManager.getInstance().apply {
        setAcceptCookie(true)
        setAcceptThirdPartyCookies(webView, true)
    }

    webView.settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        databaseEnabled = true
        builtInZoomControls = true
        displayZoomControls = false
        useWideViewPort = true
        loadWithOverviewMode = true
        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        allowFileAccess = false
        allowContentAccess = true
    }

    webView.addJavascriptInterface(DevPulseJsBridge(viewModel, mainHandler), JsPayloads.BRIDGE_NAME)

    webView.setFindListener { activeOrdinal, numberOfMatches, _ ->
        mainHandler.post {
            viewModel.updateFindMatches(activeOrdinal, numberOfMatches)
        }
    }

    webView.setDownloadListener { url, _, contentDisposition, mimeType, _ ->
        val inferred = contentDisposition?.substringAfter("filename=", "")
            ?.trim('"', ' ')
            .orEmpty()
        mainHandler.post {
            viewModel.enqueueDownload(url, inferred, mimeType.orEmpty())
        }
    }

    webView.webViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
            val uri = request?.url ?: return false
            val url = uri.toString()
            if (uri.scheme != "http" && uri.scheme != "https") {
                return true
            }
            val t = viewModel.settings.value.toggles
            var target = url
            if (t["force_https"] == true && target.startsWith("http://")) {
                if (!target.startsWith("http://localhost") && !target.startsWith("http://127.0.0.1")) {
                    target = "https://" + target.removePrefix("http://")
                }
            }
            if (t["anti_tracker"] == true) {
                target = AdBlockFilter.stripTrackingParams(target)
            }
            if (AdBlockFilter.isDownloadableUrl(target)) {
                mainHandler.post { viewModel.enqueueDownload(target) }
                return true
            }
            if (target != url) {
                view?.loadUrl(target)
                return true
            }
            return false
        }

        override fun shouldInterceptRequest(
            view: WebView?,
            request: WebResourceRequest?,
        ): WebResourceResponse? {
            val req = request ?: return null
            val url = req.url?.toString().orEmpty()
            val t = viewModel.settings.value.toggles
            val isAd = t["adblock_pro"] != false && AdBlockFilter.isAd(url)
            val isTracker = t["anti_tracker"] != false && AdBlockFilter.isTracker(url)
            val resType = when {
                req.isForMainFrame -> "DOC"
                url.contains(".js") -> "JS"
                url.contains(".css") -> "CSS"
                AdBlockFilter.isMediaUrl(url) -> "MEDIA"
                url.contains("/api/") || url.contains(".json") -> "API"
                else -> "RES"
            }
            mainHandler.post {
                viewModel.recordNetworkRequest(url, req.method ?: "GET", resType, isAd || isTracker)
            }
            if (isAd || isTracker) {
                return WebResourceResponse("text/plain", "UTF-8", ByteArrayInputStream(ByteArray(0)))
            }
            return super.shouldInterceptRequest(view, request)
        }

        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
            if (url != null) {
                mainHandler.post { viewModel.onPageStarted(url) }
            }
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            if (url != null && view != null) {
                mainHandler.post {
                    viewModel.onPageFinished(
                        url = url,
                        title = view.title.orEmpty(),
                        canGoBack = view.canGoBack(),
                        canGoForward = view.canGoForward(),
                    )
                }
            }
        }
    }

    webView.webChromeClient = object : WebChromeClient() {
        override fun onProgressChanged(view: WebView?, newProgress: Int) {
            if (view != null) {
                mainHandler.post {
                    viewModel.onProgressChanged(newProgress, view.canGoBack(), view.canGoForward())
                }
            }
        }

        override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
            consoleMessage?.let { msg ->
                mainHandler.post {
                    viewModel.onConsoleMessage(
                        level = msg.messageLevel().name,
                        message = msg.message().orEmpty(),
                        source = msg.sourceId().orEmpty().substringAfterLast('/'),
                        line = msg.lineNumber(),
                    )
                }
            }
            return true
        }

        override fun onGeolocationPermissionsShowPrompt(
            origin: String?,
            callback: GeolocationPermissions.Callback?,
        ) {
            val block = viewModel.settings.value.toggles["block_loc_cam"] != false
            callback?.invoke(origin, !block, false)
        }

        override fun onPermissionRequest(request: PermissionRequest?) {
            val block = viewModel.settings.value.toggles["block_loc_cam"] != false
            if (block) {
                request?.deny()
            } else {
                request?.grant(request.resources)
            }
        }
    }

    val sink = object : WebViewActionSink {
        override fun loadUrl(url: String) {
            val headers = buildMap {
                if (viewModel.settings.value.toggles["dnt"] != false) put("DNT", "1")
                if (viewModel.settings.value.toggles["compat_mode"] == true) {
                    put("Accept-Language", "en-US,en;q=0.9")
                }
            }
            webView.loadUrl(url, headers)
        }

        override fun reload() = webView.reload()
        override fun stopLoading() = webView.stopLoading()
        override fun goBack() {
            if (webView.canGoBack()) webView.goBack() else viewModel.goHome()
        }
        override fun goForward() {
            if (webView.canGoForward()) webView.goForward()
        }
        override fun evalJs(script: String, onResult: ((String) -> Unit)?) {
            webView.evaluateJavascript(script) { raw ->
                onResult?.invoke(raw.orEmpty())
            }
        }
        override fun findInPage(query: String) = webView.findAllAsync(query)
        override fun findNext(forward: Boolean) = webView.findNext(forward)
        override fun clearFind() = webView.clearMatches()
        override fun clearAllCookies(onDone: () -> Unit) {
            CookieManager.getInstance().removeAllCookies {
                CookieManager.getInstance().flush()
                mainHandler.post(onDone)
            }
        }
        override fun getCookiesForUrl(url: String): String =
            CookieManager.getInstance().getCookie(url).orEmpty()

        override fun setCookie(url: String, cookiePair: String) {
            CookieManager.getInstance().setCookie(url, cookiePair)
            CookieManager.getInstance().flush()
        }
    }

    webView.tag = defaultUa
    return webView to sink
}

fun applyWebViewSettings(webView: WebView, snapshot: BrowserSettingsSnapshot) {
    val t = snapshot.toggles
    val defaultUa = (webView.tag as? String).orEmpty()
    webView.settings.apply {
        javaScriptEnabled = t["js_engine"] != false
        blockNetworkImage = t["data_saver"] == true
        cacheMode = if (t["turbo_mode"] == true) {
            WebSettings.LOAD_CACHE_ELSE_NETWORK
        } else {
            WebSettings.LOAD_DEFAULT
        }
        setSupportMultipleWindows(t["block_popups"] == false)
        textZoom = snapshot.textZoomPercent
        userAgentString = when {
            snapshot.customUserAgent.isNotBlank() -> snapshot.customUserAgent
            t["desktop_mode"] == true -> UserAgentPresets.DESKTOP_CHROME
            else -> defaultUa
        }
    }
}
