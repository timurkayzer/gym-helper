package com.gymhelper.app.ui.components

import com.gymhelper.app.ui.theme.SessionContinueGreen
import com.gymhelper.app.ui.theme.SessionPauseYellow
import com.gymhelper.app.ui.theme.SessionStopRed
import org.junit.Assert.assertEquals
import org.junit.Test

class TimerColorTest {

    @Test
    fun `green from full time down to half`() {
        assertEquals(SessionContinueGreen, timerColor(1f))
        assertEquals(SessionContinueGreen, timerColor(0.51f))
    }

    @Test
    fun `yellow from half down to ten percent`() {
        assertEquals(SessionPauseYellow, timerColor(0.5f))
        assertEquals(SessionPauseYellow, timerColor(0.11f))
    }

    @Test
    fun `red for the last ten percent`() {
        assertEquals(SessionStopRed, timerColor(0.1f))
        assertEquals(SessionStopRed, timerColor(0f))
    }
}
