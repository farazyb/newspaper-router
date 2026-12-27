package nl.newspaperrouter.driver.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

private const val QUARTER_TURN_MILLIS = 250L

/** The spinner rule of `specs/brand.md`: one turn per second, still when reduced motion is on. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SpinnerTest(private val motion: String, private val motionScale: Float, private val turns: Boolean) {
    private val motionDurationScale = object : MotionDurationScale {
        override val scaleFactor = motionScale
    }

    @get:Rule
    val composeRule = createComposeRule(motionDurationScale)

    @Test
    fun `draws a ring that turns unless motion is reduced`() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent { DriverTheme { Box(Modifier.testTag("spinner")) { Spinner() } } }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeByFrame()
        val before = pixels()

        composeRule.mainClock.advanceTimeBy(QUARTER_TURN_MILLIS)
        val after = pixels()

        assertNotEquals("nothing drawn", 1, before.distinct().size)
        if (turns) assertNotEquals(motion, before, after) else assertEquals(motion, before, after)
    }

    private fun pixels(): List<Int> {
        val map = composeRule.onNodeWithTag("spinner").captureToImage().toPixelMap()
        return map.buffer.toList()
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun motions(): List<Array<Any>> = listOf(
            arrayOf("motion on", 1f, true),
            arrayOf("reduced motion", 0f, false),
        )
    }
}
