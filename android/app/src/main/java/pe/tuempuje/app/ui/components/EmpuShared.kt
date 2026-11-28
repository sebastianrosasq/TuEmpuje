package pe.tuempuje.app.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pe.tuempuje.app.ui.LocalAppPreferences
import kotlin.math.PI
import kotlin.math.sin

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalEmpuSharedScope = staticCompositionLocalOf<SharedTransitionScope?> { null }
val LocalEmpuVisibilityScope = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }
internal val LocalEmpuInTransition = staticCompositionLocalOf { false }
internal val LocalEmpuSharedArtwork = staticCompositionLocalOf { false }

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun SharedEmpu(size: Dp, content: @Composable (Modifier) -> Unit) {
    val shared = LocalEmpuSharedScope.current
    val visibility = LocalEmpuVisibilityScope.current
    val reduceMotion = LocalAppPreferences.current?.reduceMotion == true || !android.animation.ValueAnimator.areAnimatorsEnabled()
    val lift = with(LocalDensity.current) { 14.dp.toPx() }
    if (shared == null || visibility == null || reduceMotion) {
        CompositionLocalProvider(LocalEmpuSharedArtwork provides true) { content(Modifier.size(size)) }
        return
    }
    with(shared) {
        val modifier = Modifier.sharedElement(
            sharedContentState = rememberSharedContentState(key = "empu-principal"),
            animatedVisibilityScope = visibility,
            boundsTransform = { initial, target ->
                keyframes {
                    durationMillis = 320
                    initial at 0 using LinearEasing
                    val ease = CubicBezierEasing(.23f, 1f, .32f, 1f)
                    for (step in 1 until 20) {
                        val progress = ease.transform(step / 20f)
                        val height = sin(PI.toFloat() * progress) * lift
                        fun lerp(start: Float, end: Float) = start + (end - start) * progress
                        Rect(lerp(initial.left, target.left), lerp(initial.top, target.top) - height,
                            lerp(initial.right, target.right), lerp(initial.bottom, target.bottom) - height) at (step * 16) using LinearEasing
                    }
                    target at 320
                }
            },
        ).size(size)
        CompositionLocalProvider(LocalEmpuInTransition provides isTransitionActive, LocalEmpuSharedArtwork provides true) { content(modifier) }
    }
}
