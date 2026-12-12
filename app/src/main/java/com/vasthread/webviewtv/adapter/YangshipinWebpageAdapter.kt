package com.vasthread.webviewtv.adapter

import android.net.Uri

class YangshipinWebpageAdapter : CommonWebpageAdapter() {

    override fun isAdaptedUrl(url: String) = url.contains("yangshipin.cn")

    override fun isPlayingCheckEnabled() = false

    override fun getQualityItemSelector() = ".bei-list-inner .item"

    // The page is a Vue app with every 央视/卫视 channel in its side list; its changeTV(item)
    // swaps the stream in the same player, which skips reloading the whole page.
    override fun inPageSwitchScript(currentUrl: String, newUrl: String): String? {
        if (!isAdaptedUrl(currentUrl) || !isAdaptedUrl(newUrl)) return null
        val pid = Uri.parse(newUrl).getQueryParameter("pid")
        if (pid.isNullOrEmpty() || !pid.all { it.isDigit() }) return null
        return """
            (function (pid) {
                try {
                    var it = document.querySelector('.tv-main-con-r-list-left-imga');
                    var v = null;
                    for (var x = it; x; x = x.parentElement) { if (x.__vue__) { v = x.__vue__; break; } }
                    if (!v || !v.tvTabs || typeof v.changeTV !== 'function') return 'no-vue';
                    for (var i = 0; i < v.tvTabs.length; i++) {
                        var tab = v.tvTabs[i];
                        if (!Array.isArray(tab)) continue;
                        for (var j = 0; j < tab.length; j++) {
                            if (String(tab[j].pid) === pid) { v.selectIndex = i; v.changeTV(tab[j]); return 'ok'; }
                        }
                    }
                    return 'not-found';
                } catch (e) { return 'error: ' + e.message; }
            })('$pid')
        """.trimIndent()
    }
}