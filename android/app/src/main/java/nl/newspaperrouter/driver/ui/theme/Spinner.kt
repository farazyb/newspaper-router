package nl.newspaperrouter.driver.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics

private const val TURN_MILLIS = 1000
private const val FULL_TURN = 360f
private const val QUARTER_TURN = 90f
private const val TRACK_ALPHA = 0.25f

/**
 * The brand's spinner: a ring that turns once a second while something loads or is sent, in the colour of the text
 * around it. It stands still when the phone's animations are removed.
 */
@Composable
fun Spinner(modifier: Modifier = Modifier) {
    val color = LocalContentColor.current
    val angle by rememberInfiniteTransition(label = "spinner").animateFloat(
        initialValue = 0f,
        targetValue = FULL_TURN,
        animationSpec = infiniteRepeatable(tween(TURN_MILLIS, easing = LinearEasing), RepeatMode.Restart),
        label = "spinner angle",
    )
    Canvas(modifier.size(Sizes.spinner).semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate }) {
        val width = Sizes.spinnerStroke.toPx()
        val stroke = Stroke(width, cap = StrokeCap.Round)
        val topLeft = Offset(width, width)
        val ring = Size(size.width - 2 * width, size.height - 2 * width)
        drawArc(color.copy(alpha = TRACK_ALPHA), 0f, FULL_TURN, false, topLeft, ring, style = stroke)
        drawArc(color, angle - QUARTER_TURN, QUARTER_TURN, false, topLeft, ring, style = stroke)
    }
}
