package com.flux.clock

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.flux.clock.data.Repo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w392dp-h860dp-xhdpi")
class NavigationTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun settle() {
        ui.mainClock.advanceTimeBy(1000)
        ui.waitForIdle()
    }

    @Test fun navigateAndRestoreStopwatch() {
        ui.runOnIdle { Repo.walked = true }
        settle()
        ui.onNodeWithText("flux clock").assertIsDisplayed()
        ui.onNodeWithText("flux clock").performTouchInput { swipeLeft() }
        settle()
        ui.onNodeWithText("flux alarms").assertIsDisplayed()
        ui.onNodeWithText("Upcoming").performClick()
        settle()
        ui.onNodeWithTag("nav-Timer").performClick()
        settle()
        ui.onNodeWithText("Stopwatch").performClick()
        settle()
        ui.onNodeWithText("Ready").assertIsDisplayed()
        ui.onNodeWithText("Menu").performClick()
        settle()
        ui.onNodeWithText("flux menu").assertIsDisplayed()
        ui.onNodeWithTag("nav-Timer").performClick()
        settle()
        ui.onNodeWithText("Ready").assertIsDisplayed()
    }
}
