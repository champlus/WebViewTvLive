package com.vasthread.webviewtv.adapter

import android.util.Log
import com.vasthread.webviewtv.widget.WebpageAdapterWebView

abstract class WebpageAdapter {

    companion object {
        internal const val TAG = "WebpageAdapter"
    }

    @Volatile
    private var tryingEnterFullscreen = false

    open fun userAgent(): String? = null

    abstract fun isAdaptedUrl(url: String): Boolean

    abstract fun javascript(): String

    suspend fun tryEnterFullscreen(webView: WebpageAdapterWebView) {
        runWithFullscreenLock { enterFullscreen(webView) }
    }

    internal suspend fun runWithFullscreenLock(action: suspend () -> Unit) {
        if (tryingEnterFullscreen) {
            Log.i(TAG, "Repeated calls.")
            return
        }
        tryingEnterFullscreen = true
        try {
            action()
        } finally {
            tryingEnterFullscreen = false
        }
    }

    abstract suspend fun enterFullscreen(webView: WebpageAdapterWebView)

    open fun isPlayingCheckEnabled() = true

    /**
     * Javascript that switches the already-loaded page at [currentUrl] to [newUrl] without reloading it,
     * or null if this site can't do that. The script must evaluate to the string "ok" on success.
     */
    open fun inPageSwitchScript(currentUrl: String, newUrl: String): String? = null

    /**
     * Hide the WebView's native HLS support from the page so its player falls back to hls.js (MSE).
     * Needed where the stream server checks the Referer: Android's native HLS stack doesn't send it,
     * so the stream gets 403 and the player loops on errors.
     */
    open fun disableNativeHls() = false

    /** Whether javascript() may be injected before the page finishes loading (it must be safe to run twice). */
    open fun supportsEarlyInjection() = false

}
