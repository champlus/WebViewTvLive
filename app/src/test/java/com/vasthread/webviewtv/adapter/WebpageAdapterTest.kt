package com.vasthread.webviewtv.adapter

import com.vasthread.webviewtv.widget.WebpageAdapterWebView
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WebpageAdapterTest {

    @Test
    fun manager_routesKnownUrlsToExpectedBehavior() {
        val cctv = WebpageAdapterManager.get("https://tv.cctv.com/live/cctv1/")
        assertTrue(cctv is CommonWebpageAdapter)
        assertEquals("[id^=resolution_item_][id\$=_player]:not([id*=auto])", (cctv as CommonWebpageAdapter).getQualityItemSelector())
        assertEquals("#resolution_item_720_player", cctv.getHighestQualityItemSelector())

        val ysp = WebpageAdapterManager.get("https://www.yangshipin.cn/tv/home?pid=600001859")
        assertFalse(ysp.isPlayingCheckEnabled())
        assertTrue(ysp is CommonWebpageAdapter)
        assertEquals(".bei-list-inner .item", (ysp as CommonWebpageAdapter).getQualityItemSelector())

        val hoolo = WebpageAdapterManager.get("https://tv.hoolo.tv/hzzh/")
        assertTrue(hoolo.disableNativeHls())

        val hbtv = WebpageAdapterManager.get("https://news.hbtv.com.cn/live")
        assertTrue(hbtv.disableNativeHls())

        val youtube = WebpageAdapterManager.get("https://m.youtube.com/watch?v=abc")
        assertNull(youtube.userAgent())

        val tdm = WebpageAdapterManager.get("https://www.tdm.com.mo/zh-hant/live")
        assertEquals("button.mejs__button", (tdm as CommonWebpageAdapter).getEnterFullscreenButtonElementId())

        val fgtv = WebpageAdapterManager.get("https://www.4gtv.tv/channel/4gtv-4gtv009")
        assertEquals("#videoPlay_html5_api", (fgtv as CommonWebpageAdapter).getFullscreenElementId())

        val jln = WebpageAdapterManager.get("https://www.jlntv.cn/live")
        assertFalse(jln.isPlayingCheckEnabled())
        assertFalse(jln.supportsEarlyInjection())
        assertEquals("#live-player", (jln as CommonWebpageAdapter).getFullscreenElementId())

        val dw = WebpageAdapterManager.get("https://www.dw.com/en/live-tv/channel-english")
        assertNull(dw.userAgent())
        assertFalse(dw.supportsEarlyInjection())

        val ebc = WebpageAdapterManager.get("https://news.ebc.net.tw/live")
        assertFalse(ebc.supportsEarlyInjection())
        assertTrue(ebc.javascript().contains("live-play-yt"))

        val about = WebpageAdapterManager.get("about:blank")
        assertEquals("", about.javascript())

        val tbs = WebpageAdapterManager.get("https://debugtbs.qq.com")
        assertEquals("", tbs.javascript())

        val fallback = WebpageAdapterManager.get("https://unknown.example.com/live")
        assertEquals(CommonWebpageAdapter.PC_USER_AGENT, fallback.userAgent())
        assertTrue(fallback.isPlayingCheckEnabled())
        assertFalse(fallback.disableNativeHls())
    }

    @Test
    fun fullscreenLock_releasesWhenExceptionThrown() = runTest {
        var attempts = 0
        val adapter = object : WebpageAdapter() {
            override fun isAdaptedUrl(url: String) = true
            override fun javascript() = ""
            override suspend fun enterFullscreen(webView: WebpageAdapterWebView) = Unit
        }

        runCatching {
            adapter.runWithFullscreenLock {
                attempts++
                throw IllegalStateException("simulated failure")
            }
        }
        adapter.runWithFullscreenLock {
            attempts++
        }

        assertEquals(2, attempts)
    }
}
