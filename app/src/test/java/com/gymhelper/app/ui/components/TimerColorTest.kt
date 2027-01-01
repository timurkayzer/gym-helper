package com.gymhelper.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class TimerColorTest {

    @Test
    fun `green from full time down to half`() {
        assertEquals(TimerLevel.GO, timerLevel(1f))
        assertEquals(TimerLevel.GO, timerLevel(0.51f))
    }

    @Test
    fun `yellow from half down to ten percent`() {
        assertEquals(TimerLevel.CAUTION, timerLevel(0.5f))
        assertEquals(TimerLevel.CAUTION, timerLevel(0.11f))
    }

    @Test
    fun `red for the last ten percent`() {
        assertEquals(TimerLevel.STOP, timerLevel(0.1f))
        assertEquals(TimerLevel.STOP, timerLevel(0f))
    }
}
