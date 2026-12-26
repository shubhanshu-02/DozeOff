package com.dozeoff

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ButtonsTest {
    @Test
    fun matchesWholeLabelsRegardlessOfCaseAndSpacing() {
        assertTrue(Buttons.matches("Power  off", Buttons.powerOff))
        assertTrue(Buttons.matches("FORCE STOP", Buttons.forceStop))
        assertTrue(Buttons.matches("Close\nall", Buttons.closeAll))
    }

    @Test
    fun ignoresTextThatOnlyContainsALabel() {
        assertFalse(Buttons.matches("How to power off your router", Buttons.powerOff))
        assertFalse(Buttons.matches("Restart", Buttons.powerOff))
        assertFalse(Buttons.matches(null, Buttons.closeAll))
    }

    @Test
    fun neverSearchesOrdinaryAppsForThePowerButton() {
        assertTrue(Buttons.isPowerMenu("com.android.systemui"))
        assertTrue(Buttons.isPowerMenu("android"))
        assertFalse(Buttons.isPowerMenu("com.google.android.youtube"))
    }
}
