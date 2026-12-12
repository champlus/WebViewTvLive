package com.vasthread.webviewtv.widget

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Point
import android.os.SystemClock
import android.util.AttributeSet
import android.util.Log
import android.view.Gravity
import android.view.View
import android.webkit.JavascriptInterface
import android.widget.FrameLayout
import com.tencent.smtt.export.external.extension.interfaces.IX5WebSettingsExtension
import com.tencent.smtt.export.external.extension.proxy.ProxyWebChromeClientExtension
import com.tencent.smtt.export.external.interfaces.ConsoleMessage
import com.tencent.smtt.export.external.interfaces.IX5WebChromeClient
import com.tencent.smtt.export.external.interfaces.JsResult
import com.tencent.smtt.export.external.interfaces.MediaAccessPermissionsCallback
import com.tencent.smtt.export.external.interfaces.SslError
import com.tencent.smtt.export.external.interfaces.SslErrorHandler
import com.tencent.smtt.export.external.interfaces.WebResourceRequest
import com.tencent.smtt.export.external.interfaces.WebResourceResponse
import com.tencent.smtt.sdk.WebChromeClient
import com.tencent.smtt.sdk.WebSettings
import com.tencent.smtt.sdk.WebView
import com.tencent.smtt.sdk.WebViewClient
import com.vasthread.webviewtv.adapter.WebpageAdapterManager
import com.vasthread.webviewtv.misc.AspectRatio
import com.vasthread.webviewtv.misc.RequestBlocker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayInputStream
import kotlin.system.measureTimeMillis

private typealias LP = FrameLayout.LayoutParams

@Suppress("DEPRECATION")
@SuppressLint("SetJavaScriptEnabled")
class WebpageAdapterWebView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : WebView(context, attrs, defStyleAttr) {

    companion object {
        private const val TAG = "WebpageAdapterWebView"
        const val URL_BLANK = "about:blank"
        private const val SHOW_WAITING_VIEW_DELAY = 3000L
        private const val MAX_ZOOM_OUT_LEVEL = 3
        private const val CHECK_PAGE_LOADING_INTERVAL = 50L
        private const val BLANK_PAGE_WAIT = 200L
        private const val RESET_PAGE_TIMEOUT = 1500L
        private const val EARLY_INJECT_PROGRESS = 60
        private const val DISABLE_NATIVE_HLS_JS = """
            (function () {
                if (window.wvt_nativeHlsDisabled) return;
                window.wvt_nativeHlsDisabled = true;
                var orig = HTMLMediaElement.prototype.canPlayType;
                HTMLMediaElement.prototype.canPlayType = function (type) {
                    if (/mpegurl/i.test(String(type))) return '';
                    return orig.apply(this, arguments);
                };
            })();
        """
        val RATIO_16_9 = AspectRatio.RATIO_16_9
        val RATIO_4_3 = AspectRatio.RATIO_4_3
    }

    private var webViewScope: CoroutineScope = newWebViewScope()

    @Volatile
    private var requestedUrl = ""
    private val videoSizeLock = Any()
    private val videoSize = Point()
    private var isInFullscreen = false
    private val loadingInfo = PageLoadingInfo("", false)
    private val showWaitingViewAction = Runnable { onWaitingStateChanged?.invoke(true) }
    private val dismissWaitingViewAction = Runnable { onWaitingStateChanged?.invoke(false) }

    lateinit var fullscreenContainer: FrameLayout
    var onWaitingStateChanged: ((Boolean) -> Unit)? = null
    var onPageFinished: ((String) -> Unit)? = null
    var onProgressChanged: ((Int) -> Unit)? = null
    var onFullscreenStateChanged: ((Boolean) -> Unit)? = null
    var onVideoRatioChanged: ((AspectRatio) -> Unit)? = null

    private fun newWebViewScope() = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private fun activeScope(): CoroutineScope {
        if (!webViewScope.isActive) {
            webViewScope = newWebViewScope()
        }
        return webViewScope
    }

    /** Dedicated JS bridge to avoid exposing the entire WebView instance to page scripts. */
    private inner class JsBridge {

        @JavascriptInterface
        fun loadUrl(url: String) {
            this@WebpageAdapterWebView.loadUrl(url)
        }

        @JavascriptInterface
        fun schemeEnterFullscreen() {
            this@WebpageAdapterWebView.schemeEnterFullscreen()
        }

        @JavascriptInterface
        fun notifyVideoPlaying() {
            this@WebpageAdapterWebView.notifyVideoPlaying()
        }

        @JavascriptInterface
        fun enablePlayCheck() {
            this@WebpageAdapterWebView.enablePlayCheck()
        }

        @JavascriptInterface
        fun disablePlayCheck() {
            this@WebpageAdapterWebView.disablePlayCheck()
        }

        @JavascriptInterface
        fun setVideoSize(width: Int, height: Int) {
            this@WebpageAdapterWebView.setVideoSize(width, height)
        }
    }

    private val client = object : WebViewClient() {

        override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
            return true
        }

        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
            if (RequestBlocker.shouldBlock(request.url)) {
                return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
            }
            return super.shouldInterceptRequest(view, request)
        }

        @SuppressLint("WebViewClientOnReceivedSslError")
        override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
            // Live TV pages on older Android TV devices often lack updated root CAs.
            handler.proceed()
        }

        override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
            super.onPageStarted(view, url, favicon)
            Log.i(TAG, "onPageStarted, $url")
            loadingInfo.set(url, true)
            // Must run before the page's player script picks a playback mode.
            if (WebpageAdapterManager.get(url).disableNativeHls()) {
                evaluateJavascript(DISABLE_NATIVE_HLS_JS, null)
            }
            disablePlayCheck()
        }

        override fun onPageFinished(view: WebView, url: String) {
            super.onPageFinished(view, url)
            Log.i(TAG, "onPageFinished, $url")
            loadingInfo.set(url, false)
        }

        override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, response: WebResourceResponse) {
            super.onReceivedHttpError(view, request, response)
            Log.i(TAG, "Http error: ${response.statusCode} ${request.url}")
        }
    }

    private val chromeClient = object : WebChromeClient() {

        private var view: View? = null
        private var callback: IX5WebChromeClient.CustomViewCallback? = null
        private var lastUrl = ""
        private var lastProgress = 0
        var injectedUrl = ""
            private set
        var videoRatio = RATIO_16_9
            set(value) {
                if (field == value) return
                field = value
                onVideoRatioChanged?.invoke(value)
                if (isInFullscreen) {
                    view?.layoutParams = generateLayoutParams()
                }
            }

        /** The page changed channel itself; keep the injected script and treat [url] as loaded. */
        fun markSwitchedInPage(url: String) {
            lastUrl = url
            injectedUrl = url
        }

        fun markNewPage() {
            lastUrl = ""
            injectedUrl = ""
        }

        override fun onJsAlert(view: WebView, url: String, message: String?, result: JsResult): Boolean {
            result.cancel()
            return true
        }

        override fun onProgressChanged(view: WebView, progress: Int) {
            super.onProgressChanged(view, progress)
            val currentUrl = view.url ?: return
            Log.i(TAG, "$currentUrl, progress=$progress")
            if (currentUrl == URL_BLANK) {
                disablePlayCheck()
                return
            }
            if (currentUrl != lastUrl || progress > lastProgress) {
                onProgressChanged?.invoke(progress)
                disablePlayCheck()
                adjustWideViewPort()
                if (progress >= EARLY_INJECT_PROGRESS && injectedUrl != currentUrl) {
                    val adapter = WebpageAdapterManager.get(currentUrl)
                    if (progress == 100 || adapter.supportsEarlyInjection()) {
                        Log.i(TAG, "Inject javascript at progress $progress")
                        evaluateJavascript(adapter.javascript(), null)
                        injectedUrl = currentUrl
                    }
                }
                if (progress == 100) {
                    onPageFinished?.invoke(currentUrl)
                }
                lastUrl = currentUrl
                lastProgress = progress
            }
        }

        override fun onConsoleMessage(msg: ConsoleMessage): Boolean {
            when (msg.messageLevel()) {
                ConsoleMessage.MessageLevel.DEBUG, null -> Log.d(TAG, msg.message())
                ConsoleMessage.MessageLevel.LOG, ConsoleMessage.MessageLevel.TIP -> Log.i(TAG, msg.message())
                ConsoleMessage.MessageLevel.WARNING -> Log.w(TAG, msg.message())
                ConsoleMessage.MessageLevel.ERROR -> Log.e(TAG, msg.message())
            }
            return true
        }

        fun generateLayoutParams(): FrameLayout.LayoutParams {
            val (w, h) = videoRatio.fitWithin(fullscreenContainer.width, fullscreenContainer.height)
            return LP(w, h, Gravity.CENTER)
        }

        override fun onShowCustomView(view: View, callback: IX5WebChromeClient.CustomViewCallback) {
            Log.i(TAG, "onShowCustomView")
            this.view = view
            this.callback = callback
            fullscreenContainer.addView(view, generateLayoutParams())
            isInFullscreen = true
            onFullscreenStateChanged?.invoke(true)
        }

        override fun onHideCustomView() {
            Log.i(TAG, "onHideCustomView")
            fullscreenContainer.removeView(view)
            callback?.onCustomViewHidden()
            view = null
            callback = null
            isInFullscreen = false
            onFullscreenStateChanged?.invoke(false)
        }
    }

    private val chromeClientExtension = object : ProxyWebChromeClientExtension() {

        override fun jsRequestFullScreen() {
            Log.i(TAG, "jsRequestFullScreen")
        }

        override fun h5videoRequestFullScreen(s: String) {
            Log.i(TAG, "h5videoRequestFullScreen")
        }

        override fun onPermissionRequest(origin: String, resources: Long, callback: MediaAccessPermissionsCallback): Boolean {
            Log.i(TAG, "onPermissionRequest, origin=$origin, resources=$resources")
            callback.invoke(origin, 0, true)
            return true
        }
    }

    init {
        if (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            setWebContentsDebuggingEnabled(true)
        }
        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            useWideViewPort = true
            loadWithOverviewMode = true
            setAppCacheEnabled(true)
            cacheMode = WebSettings.LOAD_DEFAULT
        }
        webViewClient = client
        webChromeClient = chromeClient
        webChromeClientExtension = chromeClientExtension
        setBackgroundColor(Color.BLACK)
        addJavascriptInterface(JsBridge(), "main")
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(showWaitingViewAction)
        removeCallbacks(dismissWaitingViewAction)
        webViewScope.cancel()
        super.onDetachedFromWindow()
    }

    override fun loadUrl(url: String) {
        // Only tear down via about:blank (plus the settle delay) when a real page is showing.
        val needReset = url != URL_BLANK && requestedUrl.isNotEmpty() && requestedUrl != URL_BLANK
        requestedUrl = url
        activeScope().launch {
            if (needReset) resetPage(url)
            setVideoSize(0, 0)
            if (requestedUrl == url) {
                settings.apply {
                    loadsImagesAutomatically = false
                    blockNetworkImage = true
                    userAgentString = WebpageAdapterManager.get(url).userAgent()
                }
                chromeClient.videoRatio = RATIO_16_9
                settingsExtension?.setPicModel(IX5WebSettingsExtension.PicModel_NoPic)
                disablePlayCheck()
                chromeClient.markNewPage()
                Log.i(TAG, "Load url $url")
                super.loadUrl(url)
            } else {
                Log.i(TAG, "New url requested, ignore.")
            }
        }
    }

    /**
     * Switches to [url] inside the current page when the site supports it (see
     * [com.vasthread.webviewtv.adapter.WebpageAdapter.inPageSwitchScript]). Falls back to a full
     * [loadUrl] and calls [onFallback] if the page isn't ready or the switch fails.
     */
    fun switchUrl(url: String, onFallback: () -> Unit) {
        val current = this.url
        val script = if (current != null && !loadingInfo.isPageLoading && chromeClient.injectedUrl == current &&
            requestedUrl == current && WebpageAdapterManager.get(url) === WebpageAdapterManager.get(current)
        ) WebpageAdapterManager.get(current).inPageSwitchScript(current, url) else null
        if (script == null) {
            onFallback()
            loadUrl(url)
            return
        }
        requestedUrl = url
        setVideoSize(0, 0)
        Log.i(TAG, "Switch in page $current -> $url")
        evaluateJavascript(script) { result ->
            if (requestedUrl != url) return@evaluateJavascript
            if (result != null && result.contains("ok")) {
                Log.i(TAG, "Switched in page to $url")
                chromeClient.markSwitchedInPage(url)
                onProgressChanged?.invoke(100)
            } else {
                Log.w(TAG, "Switch in page failed ($result), load $url")
                onFallback()
                loadUrl(url)
            }
        }
    }

    private suspend fun resetPage(destUrl: String) {
        Log.i(TAG, "Resetting page...")
        val cost = measureTimeMillis {
            super.loadUrl(URL_BLANK)
            val deadline = SystemClock.uptimeMillis() + RESET_PAGE_TIMEOUT
            while ((loadingInfo.url != URL_BLANK || loadingInfo.isPageLoading) && SystemClock.uptimeMillis() < deadline) {
                if (destUrl != requestedUrl) {
                    Log.i(TAG, "Requested url changed, cancel.")
                    return@measureTimeMillis
                }
                delay(CHECK_PAGE_LOADING_INTERVAL)
            }
            if (destUrl == requestedUrl) {
                val endTime = SystemClock.uptimeMillis() + BLANK_PAGE_WAIT
                while (SystemClock.uptimeMillis() < endTime) {
                    if (destUrl != requestedUrl) {
                        Log.i(TAG, "Requested url changed, cancel.")
                        break
                    }
                    delay(CHECK_PAGE_LOADING_INTERVAL)
                }
            }
        }
        Log.i(TAG, "Done Resetting, cost ${cost}ms.")
    }

    override fun reload() {
        chromeClient.markNewPage()
        super.reload()
    }

    override fun stopLoading() {
        super.stopLoading()
        disablePlayCheck()
    }

    fun isInFullscreen() = isInFullscreen

    fun setVideoRatio(ratio: AspectRatio) {
        chromeClient.videoRatio = ratio
    }

    fun getVideoRatio(): AspectRatio = chromeClient.videoRatio

    fun schemeEnterFullscreen() {
        if (isInFullscreen()) return
        Log.i(TAG, "schemeEnterFullscreen")
        activeScope().launch {
            val currentUrl = url ?: return@launch
            WebpageAdapterManager.get(currentUrl).tryEnterFullscreen(this@WebpageAdapterWebView)
        }
    }

    fun notifyVideoPlaying() {
        disablePlayCheck()
        enablePlayCheck()
    }

    fun enablePlayCheck() {
        postDelayed(showWaitingViewAction, SHOW_WAITING_VIEW_DELAY)
    }

    fun disablePlayCheck() {
        removeCallbacks(showWaitingViewAction)
        post(dismissWaitingViewAction)
    }

    fun setVideoSize(width: Int, height: Int) {
        synchronized(videoSizeLock) {
            videoSize.set(width, height)
        }
    }

    fun getVideoSize(): Point = synchronized(videoSizeLock) {
        Point(videoSize.x, videoSize.y)
    }

    private fun adjustWideViewPort() {
        var level = 0
        while (canZoomOut() && level < MAX_ZOOM_OUT_LEVEL) {
            zoomOut()
            ++level
        }
    }

    private class PageLoadingInfo(var url: String, var isPageLoading: Boolean) {
        fun set(url: String, isPageLoading: Boolean) {
            this.url = url
            this.isPageLoading = isPageLoading
        }
    }
}