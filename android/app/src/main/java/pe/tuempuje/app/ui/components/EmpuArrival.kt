package pe.tuempuje.app.ui.components

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import pe.tuempuje.app.ui.LocalAppPreferences
import pe.tuempuje.app.ui.theme.EmpuTeal

@Composable
private fun idleTilt(allowMotion: Boolean): State<Float> {
    val owner = LocalLifecycleOwner.current
    var visible by remember(owner) { mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, _ -> visible = owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    if (!allowMotion || !visible) return remember { mutableFloatStateOf(0f) }
    return rememberInfiniteTransition(label = "empu-reposo").animateFloat(
        initialValue = -1.4f, targetValue = 1.4f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "balanceo",
    )
}

@Composable
fun EmpuArrival(mood: EmpuMood, modifier: Modifier = Modifier, accessory: EmpuAccessory = EmpuAccessory.NONE) {
    val allowMotion = LocalAppPreferences.current?.reduceMotion != true && ValueAnimator.areAnimatorsEnabled()
    val transitioning = LocalEmpuInTransition.current
    var played by remember { mutableStateOf(false) }
    val drop = remember { Animatable(if (allowMotion) -90f else 0f) }
    val swing = remember { Animatable(if (allowMotion) -14f else 0f) }
    val thread = remember { Animatable(if (allowMotion) 1f else 0f) }
    LaunchedEffect(allowMotion, transitioning) {
        if (!allowMotion || transitioning) { drop.snapTo(0f); swing.snapTo(0f); thread.snapTo(0f); played = true; return@LaunchedEffect }
        if (played) return@LaunchedEffect
        played = true
        coroutineScope {
            launch { drop.animateTo(0f, spring(stiffness = 430f, dampingRatio = .68f)) }
            launch { swing.animateTo(0f, spring(stiffness = 390f, dampingRatio = .64f)) }
            launch { kotlinx.coroutines.delay(150); thread.animateTo(0f, tween(180, easing = FastOutSlowInEasing)) }
        }
    }
    Box(modifier) {
        if (allowMotion && !transitioning && thread.value > 0f) Canvas(Modifier.matchParentSize()) {
            drawLine(EmpuTeal.copy(alpha = thread.value), Offset(size.width * .5f, 0f),
                Offset(size.width * .5f + swing.value * density, size.height * .38f), 2f * density, cap = StrokeCap.Round)
        }
        Empu(mood, Modifier.fillMaxSize().graphicsLayer { translationY = drop.value * density; translationX = swing.value * density; rotationZ = swing.value }, accessory)
    }
}

@Composable
fun EmpuGreeting(modifier: Modifier = Modifier, accessory: EmpuAccessory = EmpuAccessory.NONE) {
    val allowMotion = LocalAppPreferences.current?.reduceMotion != true && ValueAnimator.areAnimatorsEnabled()
    val transitioning = LocalEmpuInTransition.current
    var played by remember { mutableStateOf(false) }
    val idle = idleTilt(allowMotion)
    val drop = remember { Animatable(if (allowMotion) -100f else 0f) }
    val tilt = remember { Animatable(if (allowMotion) -65f else 0f) }
    val wave = remember { Animatable(-1f) }
    LaunchedEffect(allowMotion, transitioning) {
        if (!allowMotion || transitioning) { drop.snapTo(0f); tilt.snapTo(0f); wave.snapTo(-1f); played = true; return@LaunchedEffect }
        if (played) return@LaunchedEffect
        played = true
        coroutineScope {
            launch { drop.animateTo(0f, spring(stiffness = 230f, dampingRatio = .58f)) }
            launch { tilt.animateTo(0f, spring(stiffness = 260f, dampingRatio = .62f)) }
        }
        wave.snapTo(0f)
        wave.animateTo(2f, tween(560, easing = LinearEasing))
        wave.snapTo(-1f)
    }
    Empu(EmpuMood.HAPPY, modifier.graphicsLayer { translationY = drop.value * density; rotationZ = tilt.value + idle.value }, accessory, wave = { wave.value })
}

@Composable
fun EmpuWalkIn(mood: EmpuMood, modifier: Modifier = Modifier, accessory: EmpuAccessory = EmpuAccessory.NONE) {
    val allowMotion = LocalAppPreferences.current?.reduceMotion != true && ValueAnimator.areAnimatorsEnabled()
    val transitioning = LocalEmpuInTransition.current
    var played by remember { mutableStateOf(false) }
    val idle = idleTilt(allowMotion)
    val distance = remember { Animatable(if (allowMotion) 46f else 0f) }
    val stride = remember { Animatable(0f) }
    LaunchedEffect(allowMotion, transitioning) {
        if (!allowMotion || transitioning) { distance.snapTo(0f); stride.snapTo(0f); played = true; return@LaunchedEffect }
        if (played) return@LaunchedEffect
        played = true
        coroutineScope {
            launch { distance.animateTo(0f, tween(520, easing = FastOutSlowInEasing)) }
            launch { stride.animateTo(12.566371f, tween(520, easing = LinearEasing)); stride.snapTo(0f) }
        }
    }
    Empu(mood, modifier.graphicsLayer { translationX = distance.value * density; rotationZ = idle.value }, accessory, walkPhase = { stride.value })
}
