package nl.newspaperrouter.driver.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val BrandEasing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)
private const val PRESS_MILLIS = 90
private const val PRESSED_SCALE = 0.985f
private const val ENTER_MILLIS = 200
private val EnterSlide = 28.dp

/** Slides and fades the content in each time [key] changes. */
fun Modifier.screenEnter(key: Any?): Modifier = composed {
    val progress = remember(key) { Animatable(0f) }
    LaunchedEffect(progress) { progress.animateTo(1f, tween(ENTER_MILLIS, easing = BrandEasing)) }
    val towardsEnd = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -EnterSlide else EnterSlide
    graphicsLayer {
        alpha = progress.value
        translationX = (1f - progress.value) * towardsEnd.toPx()
    }
}

/** Sinks the button slightly while [interactionSource] reports a press. */
fun Modifier.pressScale(interactionSource: InteractionSource): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (isPressed) PRESSED_SCALE else 1f,
        tween(PRESS_MILLIS, easing = BrandEasing),
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
