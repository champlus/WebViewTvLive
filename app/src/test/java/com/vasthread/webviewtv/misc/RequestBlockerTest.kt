package com.vasthread.webviewtv.misc

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RequestBlockerTest {

    @Test
    fun shouldBlock_matchesExactHostAndSubdomain() {
        assertTrue(RequestBlocker.shouldBlock("hm.baidu.com", "https://hm.baidu.com/hm.js"))
        assertTrue(RequestBlocker.shouldBlock("sub.google-analytics.com", "https://sub.google-analytics.com/collect"))
        assertFalse(RequestBlocker.shouldBlock("fake-hm.baidu.com", "https://fake-hm.baidu.com/hm.js"))
    }

    @Test
    fun shouldBlock_matchesBlockedUrlPrefixes() {
        assertTrue(RequestBlocker.shouldBlock("o.alicdn.com", "https://o.alicdn.com/QTSDK/sdk.js"))
        assertFalse(RequestBlocker.shouldBlock("o.alicdn.com", "https://o.alicdn.com/other/player.js"))
    }

    @Test
    fun shouldBlock_allowsNormalStreamsAndHandlesNull() {
        assertFalse(RequestBlocker.shouldBlock("tv.cctv.com", "https://tv.cctv.com/live/cctv1/"))
        assertFalse(RequestBlocker.shouldBlock(null, ""))
        assertFalse(RequestBlocker.shouldBlock(null))
    }
}
