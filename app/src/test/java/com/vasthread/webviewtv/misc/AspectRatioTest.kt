package com.vasthread.webviewtv.misc

import org.junit.Assert.assertEquals
import org.junit.Test

class AspectRatioTest {

    @Test
    fun fitWithin_exactMatch_returnsContainerSize() {
        assertEquals(1920 to 1080, AspectRatio.RATIO_16_9.fitWithin(1920, 1080))
        assertEquals(1200 to 900, AspectRatio.RATIO_4_3.fitWithin(1200, 900))
    }

    @Test
    fun fitWithin_widerContainer_pillarboxes() {
        // 4:3 video inside 1920x1080 -> 1440x1080
        assertEquals(1440 to 1080, AspectRatio.RATIO_4_3.fitWithin(1920, 1080))
    }

    @Test
    fun fitWithin_tallerContainer_letterboxes() {
        // 16:9 video inside 1600x1200 -> 1600x900
        assertEquals(1600 to 900, AspectRatio.RATIO_16_9.fitWithin(1600, 1200))
    }

    @Test
    fun fitWithin_zeroDimensions_doesNotThrow() {
        assertEquals(0 to 0, AspectRatio.RATIO_16_9.fitWithin(0, 0))
        assertEquals(1920 to 0, AspectRatio.RATIO_16_9.fitWithin(1920, 0))
    }
}
