package pe.tuempuje.app.ui.components

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import pe.tuempuje.app.ui.LocalAppPreferences

private val EmpuEaseOut = CubicBezierEasing(.23f, 1f, .32f, 1f)
private val EmpuEaseMove = CubicBezierEasing(.77f, 0f, .175f, 1f)

/** Burbuja compacta: aparece una vez, no bloquea contenido y desaparece sola. */
@Composable
fun EmpuThoughtBubble(
    text: String,
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(tween(180, easing = EmpuEaseOut)) + scaleIn(tween(180, easing = EmpuEaseOut), initialScale = .94f, transformOrigin = TransformOrigin(.82f, 1f)),
        exit = fadeOut(tween(140, easing = EmpuEaseOut)) + scaleOut(tween(140, easing = EmpuEaseOut), targetScale = .97f, transformOrigin = TransformOrigin(.82f, 1f)),
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = .38f)),
            shadowElevation = 5.dp,
        ) {
            Text(
                text,
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp).widthIn(max = 156.dp),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 3,
            )
        }
    }
}

/**
 * Momento contextual medido para cabeceras. Mantiene el espacio estable y muestra como máximo
 * una sugerencia durante la visita de la pantalla.
 */
@Composable
fun EmpuContextMoment(
    message: String,
    modifier: Modifier = Modifier,
    mood: EmpuMood = EmpuMood.HAPPY,
    accessory: EmpuAccessory = EmpuAccessory.WORK,
    delayMillis: Long = 3_500,
) {
    val bubble = rememberEmpuSuggestion(message, delayMillis)
    Box(modifier, contentAlignment = Alignment.BottomCenter) {
        EmpuThoughtBubble(message, bubble, Modifier.align(Alignment.TopCenter))
        Empu(mood, Modifier.align(Alignment.BottomCenter).size(102.dp), accessory)
    }
}

/**
 * La sugerencia aparece tras [delayMillis] sin interacción, solo si el director la concede
 * (una por pantalla, sin navegación ni resultado en curso) y se oculta al tocar o escribir.
 */
@Composable
private fun rememberEmpuSuggestion(message: String, delayMillis: Long): Boolean {
    val preferences = LocalAppPreferences.current
    val director = LocalEmpuDirector.current
    val motion = preferences?.reduceMotion != true && ValueAnimator.areAnimatorsEnabled()
    var bubble by remember(message) { mutableStateOf(false) }
    LaunchedEffect(message, preferences?.empuSuggestions, motion, director?.interruptions, director?.screenVisits, director?.foreground) {
        bubble = false
        if (preferences?.empuSuggestions != true || !motion || director?.foreground == false) return@LaunchedEffect
        delay(delayMillis.coerceIn(3_000, 4_000))
        val cue = director?.claimSuggestion("sugerencia", 4_000)
        if (director != null && cue == null) return@LaunchedEffect
        bubble = true
        try { delay(4_000) } finally { bubble = false; director?.release(cue) }
    }
    return bubble
}

/** Cabecera con transición compartida y una sugerencia que no altera el alto del contenido. */
@Composable
fun EmpuHeroMoment(
    message: String,
    modifier: Modifier = Modifier,
    accessory: EmpuAccessory = EmpuAccessory.WORK,
) {
    val bubble = rememberEmpuSuggestion(message, 3_500)
    Box(modifier, contentAlignment = Alignment.BottomCenter) {
        EmpuThoughtBubble(message, bubble, Modifier.align(Alignment.TopCenter))
        SharedEmpu(100.dp) { EmpuGreeting(it.align(Alignment.BottomCenter), accessory) }
    }
}

/**
 * Exploración ambiental para estados realmente vacíos. Empu entra caminando, observa, piensa y
 * sale por el lado opuesto. No intercepta gestos y respeta reducción de movimiento.
 */
@Composable
fun EmpuEmptyScout(
    message: String,
    modifier: Modifier = Modifier,
    accessory: EmpuAccessory = EmpuAccessory.WORK,
) {
    val preferences = LocalAppPreferences.current
    val motion = preferences?.reduceMotion != true && ValueAnimator.areAnimatorsEnabled()
    val enabled = preferences?.showMascot != false && preferences?.empuAmbientActions != false
    if (!enabled) return
    BoxWithConstraints(modifier) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val characterPx = with(density) { 78.dp.toPx() }
        val x = remember(widthPx) { Animatable(if (motion) widthPx + characterPx else (widthPx - characterPx) / 2f) }
        val alpha = remember { Animatable(if (motion) 0f else 1f) }
        var mood by remember { mutableStateOf(if (motion) EmpuMood.WALKING else EmpuMood.HAPPY) }
        var bubble by remember { mutableStateOf(false) }
        val director = LocalEmpuDirector.current
        // Reinicia al interactuar: si Empu estaba visible se desvanece en su sitio, sin saltos.
        LaunchedEffect(widthPx, motion, enabled, director?.interruptions, director?.screenVisits, director?.foreground) {
            if (!motion) {
                bubble = false; x.snapTo((widthPx - characterPx) / 2f); alpha.snapTo(1f)
                return@LaunchedEffect
            }
            if (widthPx <= 0f) return@LaunchedEffect
            if (alpha.value > 0f) { bubble = false; alpha.animateTo(0f, tween(140, easing = EmpuEaseOut)) }
            if (director?.foreground == false) return@LaunchedEffect
            delay(3_000)
                val cue = director?.claimCameo()
                if (director != null && cue == null) return@LaunchedEffect
                try {
                    bubble = false; mood = EmpuMood.LOOKING
                    x.snapTo(widthPx + characterPx); alpha.snapTo(0f)
                    alpha.animateTo(1f, tween(120, easing = EmpuEaseOut))
                    x.animateTo(widthPx - characterPx * .48f, tween(230, easing = EmpuEaseOut))
                    delay(220)
                    mood = EmpuMood.WALKING
                    x.animateTo(widthPx * .54f, tween(580, easing = EmpuEaseMove))
                    mood = EmpuMood.SEARCHING; delay(350)
                    mood = EmpuMood.THINKING
                    bubble = preferences?.empuSuggestions != false && (director?.claimSuggestion("exploracion", 1_200) != null || director == null)
                    delay(1_000); bubble = false
                    mood = EmpuMood.HAPPY; delay(130)
                    mood = EmpuMood.WALKING
                    x.animateTo(-characterPx * 1.2f, tween(660, easing = EmpuEaseMove))
                    alpha.animateTo(0f, tween(120, easing = EmpuEaseOut))
                } finally { bubble = false; director?.release(cue) }
        }
        Box(Modifier.fillMaxSize()) {
            Column(
                Modifier.offset { androidx.compose.ui.unit.IntOffset(x.value.toInt(), 0) }.alpha(alpha.value).align(Alignment.BottomStart),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                EmpuThoughtBubble(message, bubble)
                Empu(mood, Modifier.size(78.dp), accessory)
            }
        }
    }
}
