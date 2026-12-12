package com.vasthread.webviewtv.activity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MainActivityChannelCodecTest {

    @Test
    fun encodeAndDecode_handlesCommaInChannelName() {
        val encoded = MainActivity.encodeLastChannel("国际", "News, Live HD")
        assertEquals(Pair("国际", "News, Live HD"), MainActivity.decodeLastChannel(encoded))
    }

    @Test
    fun decode_supportsLegacyCommaFormat() {
        assertEquals(Pair("央视", "CCTV-1"), MainActivity.decodeLastChannel("央视, CCTV-1"))
    }

    @Test
    fun decode_handlesNullOrMalformed() {
        assertNull(MainActivity.decodeLastChannel(null))
        assertNull(MainActivity.decodeLastChannel(""))
        assertNull(MainActivity.decodeLastChannel("no-delimiter"))
    }
}
