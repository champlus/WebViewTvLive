package com.vasthread.webviewtv.adapter

import android.util.Log

object WebpageAdapterManager {

    private const val TAG = "WebpageAdapterManager"

    private val VIDEO_JS_PLAY_BUTTON_JS = """
        (function () {
            var btn = document.getElementsByClassName("vjs-big-play-button")[0];
            if (btn) { btn.click(); }
        })();
    """.trimIndent()

    private val supportedWebpageAdapters: List<WebpageAdapter> = listOf(
        TbsDebugWebpageAdapter(),
        ChromeUrlWebpageAdapter(),
        EbcWebpageAdapter(),
        YangshipinWebpageAdapter(),
        ConfigurableWebpageAdapter(
            name = "CCTV",
            urlPatterns = listOf("tv.cctv.com"),
            qualityItemSelector = "[id^=resolution_item_][id\$=_player]:not([id*=auto])",
            // Some channels only list 标清/流畅 while "自动" already streams 540p, so only force 720p when offered.
            highestQualityItemSelector = "#resolution_item_720_player",
        ),
        ConfigurableWebpageAdapter(
            name = "DW",
            urlPatterns = listOf("dw.com"),
            customUserAgent = null,
            earlyInjection = false,
            preInjectJs = VIDEO_JS_PLAY_BUTTON_JS,
        ),
        ConfigurableWebpageAdapter(
            name = "YouTube",
            urlPatterns = listOf("youtube.com"),
            customUserAgent = null,
        ),
        ConfigurableWebpageAdapter(
            name = "4GTV",
            urlPatterns = listOf("4gtv"),
            fullscreenElementId = "#videoPlay_html5_api",
        ),
        ConfigurableWebpageAdapter(
            name = "TDM",
            urlPatterns = listOf("tdm.com.mo"),
            enterFullscreenButtonId = "button.mejs__button",
        ),
        ConfigurableWebpageAdapter(
            name = "JLN",
            urlPatterns = listOf("jlntv.cn"),
            fullscreenElementId = "#live-player",
            playingCheckEnabled = false,
            earlyInjection = false,
            preInjectJs = VIDEO_JS_PLAY_BUTTON_JS,
        ),
        ConfigurableWebpageAdapter(
            name = "RefererCheckedHLS",
            urlPatterns = listOf("tv.hoolo.tv", "news.hbtv.com.cn", "v.xiancity.cn"),
            disableNativeHlsFlag = true,
        ),
        CommonWebpageAdapter(),
    )

    fun get(url: String): WebpageAdapter {
        val adapter = supportedWebpageAdapters.firstOrNull { it.isAdaptedUrl(url) }
            ?: supportedWebpageAdapters.last()
        Log.i(TAG, "Use $adapter for $url")
        return adapter
    }
}