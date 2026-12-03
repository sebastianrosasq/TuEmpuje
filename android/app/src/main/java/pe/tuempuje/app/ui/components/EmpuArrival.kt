package pe.tuempuje.app.ui.components

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import pe.tuempuje.app.ui.LocalAppPreferences

@Composable
private fun idleTilt(allowMotion: Boolean): State<Float> {
    val owner = LocalLifecycleOwner.current
    var visible by remember(owner) { mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, _ -> visible = owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    val phase = rememberLoopPhase(allowMotion && visible && motionAwake(), 4800)
    return remember { derivedStateOf { kotlin.math.sin(phase.value * 2f * kotlin.math.PI.toFloat()) * 1.4f } }
}

@Composable
fun EmpuArrival(mood: EmpuMood, modifier: Modifier = Modifier, accessory: EmpuAccessory = EmpuAccessory.NONE) {
    val allowMotion = LocalAppPreferences.current?.reduceMotion != true && ValueAnimator.areAnimatorsEnabled()
    val transitioning = LocalEmpuInTransition.current
    val settle = remember { Animatable(if (allowMotion && !transitioning) 1f else 0f) }
    LaunchedEffect(allowMotion, transitioning) {
        if (!allowMotion || transitioning) settle.snapTo(0f)
        else if (settle.value > 0f) settle.animateTo(0f, androidx.compose.animation.core.keyframes {
            durationMillis = 290
            1f at 0 using FastOutSlowInEasing
            -.13f at 182 using FastOutSlowInEasing
            0f at 290
        })
    }
    Empu(mood, modifier.graphicsLayer {
        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(.5f,.87f)
        translationY = -size.height * .16f * settle.value
        rotationZ = -4f * settle.value
        scaleY = 1f + .035f * settle.value
        scaleX = 1f - .02f * settle.value
    }, accessory)
}

@Composable
fun EmpuGreeting(modifier: Modifier = Modifier, accessory: EmpuAccessory = EmpuAccessory.NONE) {
    val allowMotion = LocalAppPreferences.current?.reduceMotion != true && ValueAnimator.areAnimatorsEnabled()
    val transitioning = LocalEmpuInTransition.current
    val director = LocalEmpuDirector.current
    var waving by remember { mutableStateOf(false) }
    LaunchedEffect(allowMotion, transitioning, director) {
        if (allowMotion && !transitioning && director?.claimGreeting() != false) {
            waving = true
            try { kotlinx.coroutines.delay(900) } finally { waving = false }
        }
    }
    Empu(if (waving) EmpuMood.HAPPY else EmpuMood.IDLE, modifier, accessory, greeting = waving)
}

@Composable
fun EmpuWalkIn(mood: EmpuMood, modifier: Modifier = Modifier, accessory: EmpuAccessory = EmpuAccessory.NONE) {
    val allowMotion = LocalAppPreferences.current?.reduceMotion != true && ValueAnimator.areAnimatorsEnabled()
    val transitioning = LocalEmpuInTransition.current
    var played by remember { mutableStateOf(false) }
    val idle = idleTilt(allowMotion)
    val distance = remember { Animatable(if (allowMotion) 46f else 0f) }
    var stepping by remember { mutableStateOf(false) }
    LaunchedEffect(allowMotion, transitioning) {
        if (!allowMotion || transitioning) { distance.snapTo(0f); stepping = false; played = true; return@LaunchedEffect }
        if (played) return@LaunchedEffect
        played = true
        stepping = true
        try { distance.animateTo(0f, tween(520, easing = FastOutSlowInEasing)) }
        finally { stepping = false }
    }
    Empu(if (stepping) EmpuMood.WALKING else mood, modifier.graphicsLayer { translationX = distance.value * density; rotationZ = idle.value }, accessory)
}
