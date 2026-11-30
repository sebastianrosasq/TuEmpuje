package pe.tuempuje.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember

/**
 * Fase cíclica 0→1 que avanza solo mientras [running] es verdadero. Al detenerse se congela en su
 * valor actual y al reanudarse continúa desde ahí, de modo que pausar no produce saltos.
 *
 * Sustituye a `rememberInfiniteTransition` en movimientos ambientales: una transición infinita
 * obliga a dibujar cada frame aunque nadie esté mirando (medido: ~122 frames/s con la app quieta).
 */
@Composable
fun rememberLoopPhase(running: Boolean, periodMillis: Int): State<Float> {
    val phase = remember { Animatable(0f) }
    LaunchedEffect(running, periodMillis) {
        if (!running) return@LaunchedEffect
        while (true) {
            val remaining = ((1f - phase.value) * periodMillis).toInt().coerceAtLeast(1)
            phase.animateTo(1f, tween(remaining, easing = LinearEasing))
            phase.snapTo(0f)
        }
    }
    return phase.asState()
}

/** Verdadero mientras hubo interacción reciente; sin director (vistas previas) siempre activo. */
@Composable
fun motionAwake(): Boolean = LocalEmpuDirector.current?.awake ?: true
