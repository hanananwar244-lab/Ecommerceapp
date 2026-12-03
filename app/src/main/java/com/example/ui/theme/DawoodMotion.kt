package com.example.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput

object DawoodMotion {
    const val STANDARD_DURATION_MS = 280
    const val EXPAND_DURATION_MS = 320
    const val SPLASH_DURATION_MS = 340

    val NaturalEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

    fun <T> standardTween(durationMs: Int = STANDARD_DURATION_MS): FiniteAnimationSpec<T> =
        tween(durationMillis = durationMs, easing = NaturalEaseOut)

    fun <T> expandTween(durationMs: Int = EXPAND_DURATION_MS): FiniteAnimationSpec<T> =
        tween(durationMillis = durationMs, easing = FastOutSlowInEasing)

    fun <T> subtleBounce(): FiniteAnimationSpec<T> =
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
}

fun Modifier.pressScaleEffect(pressedScale: Float = 0.96f): Modifier = composed {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = DawoodMotion.standardTween(160),
        label = "press_scale",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(Unit) {
            detectTapGestures(
                onPress = {
                    pressed = true
                    tryAwaitRelease()
                    pressed = false
                }
            )
        }
}
