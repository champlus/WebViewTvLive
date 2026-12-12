package com.vasthread.webviewtv.adapter

import android.view.KeyEvent
import com.vasthread.webviewtv.widget.WebpageAdapterWebView

class CctvWebpageAdapter : CommonWebpageAdapter() {

    override fun isAdaptedUrl(url: String) = url.contains("tv.cctv.com")

    override fun getQualityItemSelector() = "[id^=resolution_item_][id\$=_player]:not([id*=auto])"

    // Some channels only list 标清/流畅 while "自动" already streams 540p, so only force 720p when offered.
    override fun getHighestQualityItemSelector() = "#resolution_item_720_player"

    override suspend fun enterFullscreen(webView: WebpageAdapterWebView) {
        enterFullscreenByPressKey(webView, KeyEvent.KEYCODE_F)
    }
}