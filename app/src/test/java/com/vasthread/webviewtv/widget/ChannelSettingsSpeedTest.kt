package com.vasthread.webviewtv.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChannelSettingsSpeedTest {

    @Test
    fun formatNetworkSpeed_handlesZeroOrNegativeDuration() {
        assertNull(ChannelSettingsView.formatNetworkSpeed(1024L, 0L))
        assertNull(ChannelSettingsView.formatNetworkSpeed(1024L, -100L))
    }

    @Test
    fun formatNetworkSpeed_formatsKbAndMb() {
        assertEquals("512 KB/s", ChannelSettingsView.formatNetworkSpeed(512L * 1024L, 1000L))
        assertEquals("2 MB/s", ChannelSettingsView.formatNetworkSpeed(2L * 1024L * 1024L, 1000L))
        assertEquals("1.5 MB/s", ChannelSettingsView.formatNetworkSpeed(1536L * 1024L, 1000L))
        assertEquals("0 KB/s", ChannelSettingsView.formatNetworkSpeed(-500L, 1000L))
    }
}
