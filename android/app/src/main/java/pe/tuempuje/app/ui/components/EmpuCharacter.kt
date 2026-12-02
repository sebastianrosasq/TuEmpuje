package pe.tuempuje.app.ui.components

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import pe.tuempuje.app.ui.LocalAppPreferences
import pe.tuempuje.app.ui.theme.EmpuTeal
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class EmpuAccessory { NONE, WORK, BUSINESS }

@Composable
fun Empu(
    mood: EmpuMood,
    modifier: Modifier = Modifier,
    accessory: EmpuAccessory = EmpuAccessory.NONE,
    walkPhase: () -> Float = { 0f },
    wave: () -> Float = { -1f },
) {
    val preferences = LocalAppPreferences.current
    if (preferences?.showMascot == false) {
        Spacer(modifier.aspectRatio(1f)); return
    }
    val enabled = preferences?.reduceMotion != true && ValueAnimator.areAnimatorsEnabled()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressedScale by animateFloatAsState(
        if (pressed && enabled) .955f else 1f,
        spring(stiffness = 600f, dampingRatio = .78f),
        label = "empu-presion",
    )
    val vertical = remember { Animatable(0f) }
    val rotation = remember { Animatable(0f) }
    val squash = remember { Animatable(0f) }
    val sparkle = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val directorRef = LocalEmpuDirector.current
    var tapJob by remember { mutableStateOf<Job?>(null) }
    var reacting by remember { mutableStateOf(false) }
    val inTransition = LocalEmpuInTransition.current
    LaunchedEffect(enabled, inTransition) {
        if (!enabled || inTransition) {
            tapJob?.cancel()
            reacting = false
            vertical.snapTo(0f); rotation.snapTo(0f); squash.snapTo(0f); sparkle.snapTo(0f)
        }
    }

    Box(
        modifier.aspectRatio(1f)
            .graphicsLayer {
                translationY = vertical.value * density
                rotationZ = rotation.value
                scaleX = pressedScale * (1f + squash.value * .08f)
                scaleY = pressedScale * (1f - squash.value * .10f)
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(.5f, .88f)
            }
            .semantics { contentDescription = "Empu, guía de TuEmpuje" }
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClickLabel = "Saludar a Empu",
            ) {
                // Un resultado o una navegación en curso tienen prioridad sobre el saludo.
                val director = directorRef
                val cue = director?.request(EmpuPriority.TOUCH, "toque", 700)
                if (director != null && cue == null) return@clickable
                tapJob?.cancel()
                tapJob = scope.launch {
                    reacting = true
                    try {
                    vertical.stop(); rotation.stop(); squash.stop(); sparkle.stop()
                    squash.animateTo(1f, tween(80))
                    coroutineScope {
                        launch {
                            vertical.animateTo(-22f, tween(220, easing = androidx.compose.animation.core.FastOutSlowInEasing))
                            vertical.animateTo(0f, tween(140, easing = androidx.compose.animation.core.FastOutSlowInEasing))
                        }
                        launch {
                            rotation.animateTo(8f, spring(stiffness = 500f, dampingRatio = .7f))
                            rotation.animateTo(-4f, spring(stiffness = 560f, dampingRatio = .68f))
                            rotation.animateTo(0f, spring(stiffness = 620f, dampingRatio = .78f))
                        }
                        launch {
                            squash.animateTo(-.55f, spring(stiffness = 520f, dampingRatio = .66f))
                            squash.animateTo(.38f, spring(stiffness = 600f, dampingRatio = .6f))
                            squash.animateTo(0f, spring(stiffness = 680f, dampingRatio = .78f))
                        }
                        launch {
                            sparkle.animateTo(1f, tween(170))
                            sparkle.animateTo(0f, tween(260))
                        }
                    }
                    } finally { reacting = false; director?.release(cue) }
                }
            },
    ) {
        EmpuRiveArtwork(mood, accessory, Modifier.matchParentSize(), reacting)
        // Read inside draw: particles never subscribe the composition to animation frames.
        Canvas(Modifier.matchParentSize()) {
            val progress = sparkle.value.coerceIn(0f, 1f)
            if (progress <= 0f) return@Canvas
            val center = Offset(size.width * .5f, size.height * .47f)
            drawCircle(
                EmpuTeal.copy(alpha = progress * .22f),
                radius = size.minDimension * (.25f + .12f * progress),
                center = center,
                style = Stroke(size.minDimension * .016f),
            )
            repeat(6) { index ->
                val angle = (index / 6f) * 2f * PI.toFloat() - PI.toFloat() / 2f
                val inner = size.minDimension * (.25f + .09f * progress)
                val outer = inner + size.minDimension * (.035f + .045f * progress)
                val start = Offset(center.x + cos(angle) * inner, center.y + sin(angle) * inner)
                val end = Offset(center.x + cos(angle) * outer, center.y + sin(angle) * outer)
                drawLine(
                    if (index % 3 == 0) androidx.compose.ui.graphics.Color(0xFFFFA38F).copy(alpha = progress) else EmpuTeal.copy(alpha = progress),
                    start,
                    end,
                    size.minDimension * if (index % 2 == 0) .018f else .012f,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}
