package com.dozeoff.ui

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import android.content.ComponentName
import android.provider.Settings
import androidx.lifecycle.Lifecycle
import com.dozeoff.ButtonPresser
import com.dozeoff.MainActivity
import com.dozeoff.Timer
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

/** Drives the real activity through its main paths. */
@RunWith(RobolectricTestRunner::class)
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [35], qualifiers = "w360dp-h780dp-xxhdpi")
class AppFlowTest {
    @get:Rule
    val app = createAndroidComposeRule<MainActivity>()

    private fun tap(text: String) = app.onNodeWithText(text).performClick()
    private fun shows(text: String) = app.onNodeWithText(text).assertExists()

    private fun hold(millis: Long) {
        // Drive the clock by hand, or the test would run the fill to the end while "holding".
        app.mainClock.autoAdvance = false
        app.onNodeWithText("Hold to cancel").performTouchInput { down(center) }
        app.mainClock.advanceTimeBy(millis)
        // A completed hold removes the button, so there may be nothing left to release.
        if (app.onAllNodesWithText("Hold to cancel").fetchSemanticsNodes().isNotEmpty()) {
            app.onNodeWithText("Hold to cancel").performTouchInput { up() }
        }
        app.mainClock.autoAdvance = true
        app.waitForIdle()
    }

    @Test
    fun startsExtendsAndCancelsATimer() {
        tap("15")
        tap("Start")
        shows("+10 minutes")
        assertNotNull(Timer.endsAt(app.activity))

        tap("+10 minutes")
        // Letting go early must not cancel.
        hold(HOLD_MILLIS / 3L)
        assertNotNull(Timer.endsAt(app.activity))
        hold(HOLD_MILLIS + 300L)
        shows("Start")
        assertNull(Timer.endsAt(app.activity))
    }

    @Test
    fun startingWithoutAccessAsksForIt() {
        tap("Pause everything")
        tap("Turn off phone")
        tap("Start")
        shows("Allow Accessibility")
        assertNull(Timer.endsAt(app.activity))

        tap("Not now")
        shows("Start")
    }

    private fun allowAccess() {
        val me = ComponentName(app.activity, ButtonPresser::class.java).flattenToString()
        Settings.Secure.putString(app.activity.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, me)
    }

    /** Leaves for the settings screen and comes back, granting access there or not. */
    private fun visitSettings(grant: Boolean) {
        app.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        if (grant) allowAccess()
        app.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        app.waitForIdle()
    }

    @Test
    fun allowingAccessCarriesOnWithTheStart() {
        tap("Pause everything")
        tap("Close recent apps")
        tap("Start")
        tap("Agree and continue")
        visitSettings(grant = true)
        assertNotNull(Timer.endsAt(app.activity))
        shows("+10 minutes")
    }

    @Test
    fun comingBackWithoutAccessStartsNothing() {
        tap("Pause everything")
        tap("Turn off phone")
        tap("Start")
        tap("Agree and continue")
        visitSettings(grant = false)
        assertNull(Timer.endsAt(app.activity))
        shows("Start")
    }

    @Test
    fun pauseOneAppAsksForAccessAndAnApp() {
        tap("Pause everything")
        tap("Pause one app")
        // With no app picked yet, Start opens the picker.
        tap("Start")
        app.onNodeWithContentDescription("Search apps").performClick()
        app.onNodeWithContentDescription("Close search").assertExists()
    }
}
