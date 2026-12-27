package nl.newspaperrouter.driver.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner

private const val PRESSED = 0.985f
private const val EARLY_MILLIS = 32L
private const val SETTLED_MILLIS = 500L
private const val HALF_PIXEL = 0.5f

/** The motion of `specs/brand.md`: screens slide in, buttons sink when pressed, at once when motion is reduced. */
@RunWith(ParameterizedRobolectricTestRunner::class)
class MotionTest(private val motion: String, private val motionScale: Float, private val moves: Boolean) {
    private val motionDurationScale = object : MotionDurationScale {
        override val scaleFactor = motionScale
    }

    @get:Rule
    val composeRule = createComposeRule(motionDurationScale)

    @Test
    fun `slides a new screen in unless motion is reduced`() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            Box(Modifier.screenEnter("days")) { Box(Modifier.testTag("screen").size(100.dp)) }
        }

        composeRule.mainClock.advanceTimeBy(EARLY_MILLIS)
        val early = screenStart()
        composeRule.mainClock.advanceTimeBy(SETTLED_MILLIS)

        if (moves) assertTrue("$motion: $early", early > 0f) else assertEquals(motion, 0f, early, HALF_PIXEL)
        assertEquals(motion, 0f, screenStart(), HALF_PIXEL)
    }

    @Test
    fun `sinks a pressed button, over time unless motion is reduced`() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent { DriverTheme { BottomBar(actions = { BarButton("Join", onClick = {}) }) } }
        composeRule.mainClock.advanceTimeBy(SETTLED_MILLIS)
        val resting = buttonWidth()

        composeRule.onNodeWithText("Join").performTouchInput { down(center) }
        composeRule.mainClock.advanceTimeBy(EARLY_MILLIS)
        val early = buttonWidth()
        composeRule.mainClock.advanceTimeBy(SETTLED_MILLIS)

        if (moves) {
            assertTrue("$motion: $early of $resting", early > resting * PRESSED + HALF_PIXEL)
        } else {
            assertEquals(motion, resting * PRESSED, early, HALF_PIXEL)
        }
        assertEquals(motion, resting * PRESSED, buttonWidth(), HALF_PIXEL)
    }

    private fun screenStart() = composeRule.onNodeWithTag("screen").fetchSemanticsNode().boundsInRoot.left

    private fun buttonWidth() = composeRule.onNodeWithText("Join").fetchSemanticsNode().boundsInRoot.width

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun motions(): List<Array<Any>> = listOf(
            arrayOf("motion on", 1f, true),
            arrayOf("reduced motion", 0f, false),
        )
    }
}
