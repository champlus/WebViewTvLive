package com.vasthread.webviewtv.misc

import android.net.Uri

/**
 * Analytics, ad and share SDK requests that the TV pages load but the player does not need.
 * Blocking them saves page CPU time on weak TV hardware. Keep this list to known trackers only:
 * blocking something a player depends on stops playback.
 */
object RequestBlocker {

    private val BLOCKED_HOSTS = listOf(
        "btrace.yangshipin.cn",      // yangshipin.cn statistics
        "mediadata.xuexi.cn",        // statistics script on yangshipin.cn
        "js.data.cctv.com",          // aplus analytics on tv.cctv.com
        "p.data.cctv.com",           // playback statistics on tv.cctv.com
        "galaxy.bjcathay.com",       // ad calls on tv.cctv.com
        "ydh5.yangshipin.cn",        // promotional iframe embedded in tv.cctv.com
        "res.wx.qq.com",             // WeChat share SDK
        "hm.baidu.com",
        "cnzz.com",
        "umeng.com",
        "google-analytics.com",
        "googletagmanager.com",
        "log.mgtv.com",
    )

    private val BLOCKED_URL_PREFIXES = listOf(
        "https://o.alicdn.com/QTSDK/",          // QuickTracking SDK
        "https://g.alicdn.com/dingding/",       // DingTalk share SDK
    )

    fun shouldBlock(url: Uri?): Boolean {
        val host = url?.host ?: return false
        return shouldBlock(host, url.toString())
    }

    internal fun shouldBlock(host: String?, fullUrl: String): Boolean {
        if (host.isNullOrEmpty()) return false
        if (BLOCKED_HOSTS.any { host == it || host.endsWith(".$it") }) return true
        return BLOCKED_URL_PREFIXES.any { fullUrl.startsWith(it) }
    }
}
