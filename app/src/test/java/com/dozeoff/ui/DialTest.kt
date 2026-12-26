package com.dozeoff.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class DialTest {
    @Test
    fun readsTheClockFace() {
        assertEquals(30, dialMinutes(1f, 0f, 30))
        assertEquals(60, dialMinutes(0f, 1f, 45))
        assertEquals(90, dialMinutes(-1f, 0f, 75))
    }

    @Test
    fun stopsAtBothEndsInsteadOfWrapping() {
        assertEquals(120, dialMinutes(0.3f, -1f, 110))
        assertEquals(5, dialMinutes(-0.3f, -1f, 10))
    }
}
