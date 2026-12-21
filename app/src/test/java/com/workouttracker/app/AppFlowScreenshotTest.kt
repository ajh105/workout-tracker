package com.workouttracker.app

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Drives the real app (real database, seeded plan) through the main flows and saves screenshots
 * to app/build/screenshots/. Run with: ./gradlew testDebugUnitTest
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w412dp-h915dp-night-xxhdpi", sdk = [35])
class AppFlowScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun shot(name: String) {
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/screenshots/$name.png")
    }

    private fun waitForText(text: String) {
        try {
            rule.waitUntil(10_000) { rule.onAllNodesWithText(text, substring = true, ignoreCase = true).fetchSemanticsNodes().isNotEmpty() }
        } catch (e: Throwable) {
            rule.onRoot().captureRoboImage("build/screenshots/FAILED_waiting_for_${text.replace(' ', '_')}.png")
            throw e
        }
    }

    @Test
    fun mainFlows() {
        waitForText("A · Push + Pull")
        shot("01_home")

        rule.onAllNodesWithText("Start workout").onFirst().performClick()
        waitForText("sets")
        shot("02_workout_start")

        // Fill in the first two bench sets and check them off.
        rule.onAllNodes(hasSetTextAction())[0].performTextReplacement("135")
        rule.onAllNodes(hasSetTextAction())[1].performTextReplacement("8")
        rule.onAllNodesWithContentDescription("Mark done").onFirst().performClick()
        rule.onAllNodes(hasSetTextAction())[2].performTextReplacement("135")
        rule.onAllNodes(hasSetTextAction())[3].performTextReplacement("7")
        rule.onAllNodesWithContentDescription("Mark done").onFirst().performClick()
        shot("03_workout_sets_checked")

        rule.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasText("Mark run done"))
        shot("04_workout_run")
        rule.onAllNodesWithText("Start interval timer").onFirst().performClick()
        waitForText("Next:")
        shot("04b_run_timer_big")
        rule.onAllNodesWithContentDescription("Collapse timer").onFirst().performClick()
        waitForText("total left")
        shot("04c_run_timer_small")
        rule.onAllNodesWithContentDescription("Expand timer").onFirst().performClick()
        waitForText("Next:")
        com.workouttracker.app.timer.TimerBus.stop()
        rule.onAllNodesWithText("Mark run done").onFirst().performClick()

        rule.onAllNodesWithText("Finish").onFirst().performClick()
        waitForText("Finish workout?")
        rule.onAllNodesWithText("Finish").onLast().performClick()
        waitForText("B · Lower body")
        shot("05_home_after")

        rule.onAllNodesWithText("Calendar").onFirst().performClick()
        waitForText("December 2026")
        shot("06_calendar")

        rule.onAllNodesWithText("Routines").onFirst().performClick()
        waitForText("Drag to reorder")
        shot("07_routines")

        rule.onAllNodesWithText("C · Upper body").onFirst().performClick()
        waitForText("Edit routine")
        shot("08_routine_edit")
        rule.onAllNodesWithContentDescription("Back").onFirst().performClick()

        rule.onAllNodesWithText("Progress").onFirst().performClick()
        waitForText("days left")
        shot("09_progress")

        rule.onAllNodesWithText("Exercises").onFirst().performClick()
        waitForText("Back squat")
        shot("10_exercises")
        rule.onAllNodesWithText("Barbell bench press").onFirst().performClick()
        waitForText("Personal records")
        shot("11_exercise_detail")
        rule.onAllNodesWithContentDescription("Back").onFirst().performClick()

        rule.onAllNodesWithText("Today").onFirst().performClick()
        rule.onAllNodesWithContentDescription("Settings").onFirst().performClick()
        waitForText("Weekly goal")
        shot("12_settings")
    }
}
