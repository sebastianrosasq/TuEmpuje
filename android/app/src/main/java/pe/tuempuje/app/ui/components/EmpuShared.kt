package pe.tuempuje.app.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.FastOutSlowInEasing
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
                    durationMillis = 270
                    initial at 0 using FastOutSlowInEasing
                    Rect(
                        (initial.left + target.left) / 2f,
                        (initial.top + target.top) / 2f - lift,
                        (initial.right + target.right) / 2f,
                        (initial.bottom + target.bottom) / 2f - lift,
                    ) at 135 using FastOutSlowInEasing
                    target at 270 using FastOutSlowInEasing
                }
            },
        ).size(size)
        // La transición compartida reserva a Empu: ninguna sugerencia ambiental la interrumpe.
        val director = LocalEmpuDirector.current
        val active = isTransitionActive
        androidx.compose.runtime.LaunchedEffect(active) { if (active) director?.request(EmpuPriority.NAVIGATION, "navegacion", 270) }
        CompositionLocalProvider(LocalEmpuInTransition provides active, LocalEmpuSharedArtwork provides true) { content(modifier) }
    }
}
