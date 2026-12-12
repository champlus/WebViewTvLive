package com.vasthread.webviewtv.widget

import android.content.Context
import android.graphics.Color
import android.graphics.Rect
import android.os.Build
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.Toast
import com.vasthread.webviewtv.R
import com.vasthread.webviewtv.misc.adjustValue
import com.vasthread.webviewtv.misc.application
import com.vasthread.webviewtv.playlist.Channel
import com.vasthread.webviewtv.settings.SettingsManager

class ChannelPlayerView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    companion object {
        private const val COVER_MAX_TIME = 15000L
    }

    private val webView: WebpageAdapterWebView
    private val waitingView: WaitingView
    private val channelBarView: ChannelBarView
    private val coverView: View
    private val hideCoverAction = Runnable { hideCover() }

    var channel: Channel? = null
        set(value) {
            if (field == value) return
            field = value
            if (value == null) {
                hideCover()
                webView.loadUrl(WebpageAdapterWebView.URL_BLANK)
                channelBarView.dismiss()
            } else {
                channelBarView.setCurrentChannelAndShow(value)
                webView.switchUrl(value.url) { showCover() }
            }
        }
    var clickCallback: ((Float, Float) -> Unit)? = null
    var dismissAllViewCallback: (() -> Unit)? = null
    var onChannelReload: ((Channel) -> Unit)? = null
    var onVideoRatioChanged: ((Boolean) -> Unit)? = null

    private val gestureDetector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent) = true

        override fun onSingleTapUp(e: MotionEvent): Boolean {
            clickCallback?.invoke(e.x, e.y)
            return true
        }
    })

    init {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            defaultFocusHighlightEnabled = false
        }
        LayoutInflater.from(context).inflate(R.layout.widget_channel_player, this)
        setBackgroundColor(Color.BLACK)
        webView = findViewById(R.id.webView)
        channelBarView = findViewById(R.id.channelBarView)
        waitingView = findViewById(R.id.waitingView)
        coverView = findViewById(R.id.coverView)
        waitingView.onTimeout = { handleLoadingTimeout() }
        webView.apply {
            fullscreenContainer = this@ChannelPlayerView.findViewById(R.id.fullscreenContainer)
            onPageFinished = {}
            onProgressChanged = { channelBarView.setProgress(it) }
            onFullscreenStateChanged = { if (it) hideCover() }
            onWaitingStateChanged = { waitingView.visibility = if (it) VISIBLE else GONE }
            onVideoRatioChanged = { this@ChannelPlayerView.onVideoRatioChanged?.invoke(it == WebpageAdapterWebView.RATIO_16_9) }
        }
    }

    private fun handleLoadingTimeout() {
        val current = channel ?: return
        Toast.makeText(application, R.string.toast_reload_channel, Toast.LENGTH_SHORT).show()
        if (current.urls.isNotEmpty()) {
            val nextIndex = adjustValue(
                SettingsManager.getChannelLastSourceIndex(current.name),
                current.urls.size,
                true
            )
            SettingsManager.setChannelLastSourceIndex(current.name, nextIndex)
        }
        refreshChannel()
    }

    override fun requestFocus(direction: Int, previouslyFocusedRect: Rect?): Boolean {
        return webView.requestFocus(direction, previouslyFocusedRect)
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        return if (SettingsManager.isWebViewTouchable()) {
            dismissAllViewCallback?.invoke()
            super.dispatchTouchEvent(event)
        } else {
            gestureDetector.onTouchEvent(event)
        }
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        return false
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        return false
    }

    fun refreshChannel() {
        val current = channel ?: return
        showCover()
        webView.loadUrl(current.url)
        onChannelReload?.invoke(current)
    }

    private fun showCover() {
        removeCallbacks(hideCoverAction)
        if (SettingsManager.isWebViewTouchable()) {
            coverView.visibility = GONE
            return
        }
        coverView.visibility = VISIBLE
        // Reveal the page if the video never goes fullscreen, so errors on it stay visible.
        postDelayed(hideCoverAction, COVER_MAX_TIME)
    }

    private fun hideCover() {
        removeCallbacks(hideCoverAction)
        coverView.visibility = GONE
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(hideCoverAction)
        super.onDetachedFromWindow()
    }

    fun setVideoRatio(is16To9: Boolean) {
        webView.setVideoRatio(if (is16To9) WebpageAdapterWebView.RATIO_16_9 else WebpageAdapterWebView.RATIO_4_3)
    }

    fun getVideoSize() = webView.getVideoSize()
}