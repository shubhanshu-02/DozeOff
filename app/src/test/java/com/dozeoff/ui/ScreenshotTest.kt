package com.dozeoff.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.dozeoff.Action
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import org.robolectric.annotation.GraphicsMode

/** Draws each screen at a typical phone size into build/screenshots. */
@RunWith(RobolectricTestRunner::class)
@ConscryptMode(ConscryptMode.Mode.OFF)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h780dp-xxhdpi")
class ScreenshotTest {
    @get:Rule
    val rule = createComposeRule()

    /** [millis] lets animations get to the moment worth looking at. */
    private fun shoot(name: String, millis: Long = 3_000, content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.setContent { DozeTheme { Backdrop(content) } }
        rule.mainClock.advanceTimeBy(millis)
        rule.onRoot().captureRoboImage("build/screenshots/$name.png")
    }

    @Test
    fun home() = shoot("home") {
        HomeScreen(HomeState(30, "1:31 AM", Action.PAUSE_ALL, null, Need.NOTHING), HomeEvents())
    }

    @Test
    fun homeWithApp() = shoot("home-app") {
        HomeScreen(
            HomeState(20, "1:21 AM", Action.PAUSE_APP, null, Need.NOTIFICATION_ACCESS, true),
            HomeEvents(),
        )
    }

    @Test
    fun menu() = shoot("menu") {
        HomeScreen(HomeState(30, "1:31 AM", Action.PAUSE_ALL, null, Need.NOTHING), HomeEvents())
        ActionMenu(Rect(84f, 1650f, 996f, 1820f), Action.PAUSE_ALL, {}, {})
    }

    @Test
    fun running() = shoot("running", 5_000) {
        RunningScreen(RunningState("18:42", 0.62f, "1:31 AM", Action.PAUSE_ALL, null), {}, {})
    }

    @Test
    fun consent() = shoot("consent") { ConsentScreen(true, {}, {}, {}) }
}
