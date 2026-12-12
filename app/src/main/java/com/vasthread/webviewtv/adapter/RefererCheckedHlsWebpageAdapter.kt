package com.vasthread.webviewtv.adapter

/** Sites whose players pick native HLS, but whose streams require a Referer header (see [disableNativeHls]). */
class RefererCheckedHlsWebpageAdapter : CommonWebpageAdapter() {

    private val hosts = listOf("tv.hoolo.tv", "news.hbtv.com.cn", "v.xiancity.cn")

    override fun isAdaptedUrl(url: String) = hosts.any { url.contains(it) }

    override fun disableNativeHls() = true
}
