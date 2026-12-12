package com.vasthread.webviewtv.misc

import org.junit.Assert.assertEquals
import org.junit.Test

class UtilsTest {

    @Test
    fun adjustValue_next_incrementsAndWrapsAround() {
        assertEquals(1, adjustValue(0, 3, true))
        assertEquals(2, adjustValue(1, 3, true))
        assertEquals(0, adjustValue(2, 3, true))
    }

    @Test
    fun adjustValue_previous_decrementsAndWrapsAround() {
        assertEquals(2, adjustValue(0, 3, false))
        assertEquals(0, adjustValue(1, 3, false))
        assertEquals(1, adjustValue(2, 3, false))
    }

    @Test
    fun adjustValue_singleElement_staysZero() {
        assertEquals(0, adjustValue(0, 1, true))
        assertEquals(0, adjustValue(0, 1, false))
    }
}
