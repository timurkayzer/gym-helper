package com.gymhelper.app.util

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeFormatTest {

    @Test
    fun `formats as minutes and zero padded seconds`() {
        assertEquals("0:00", formatSecondsAsMmSs(0))
        assertEquals("0:05", formatSecondsAsMmSs(5))
        assertEquals("1:00", formatSecondsAsMmSs(60))
        assertEquals("2:30", formatSecondsAsMmSs(150))
        assertEquals("61:01", formatSecondsAsMmSs(3661))
    }

    @Test
    fun `negative values clamp to zero`() {
        assertEquals("0:00", formatSecondsAsMmSs(-10))
    }
}
