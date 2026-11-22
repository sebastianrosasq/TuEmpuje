package pe.tuempuje.app.ui.components

import android.animation.ValueAnimator
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import pe.tuempuje.app.ui.LocalAppPreferences

@Composable
fun FlowBackground() {
    val preferences = LocalAppPreferences.current
    if (preferences?.animatedBackground != true) return
    val moving = preferences.reduceMotion.not() && ValueAnimator.areAnimatorsEnabled()
    val phase = if (moving) rememberInfiniteTransition(label = "fondo").animateFloat(
        initialValue = -1f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200), RepeatMode.Reverse), label = "flujo",
    ) else rememberUpdatedState(0f)
    val accent = Color(0xFF20B3A0)
    val light = MaterialTheme.colorScheme.background.luminance() > .5f
    Box(Modifier.fillMaxSize().drawWithCache {
        val radius = size.width * .75f
        val first = Offset(size.width * .9f, size.height * .18f)
        val second = Offset(size.width * .05f, size.height * .73f)
        val glow1 = Brush.radialGradient(listOf(accent.copy(alpha = if (light) .08f else .30f), Color.Transparent), center = first, radius = radius)
        val glow2 = Brush.radialGradient(listOf(accent.copy(alpha = if (light) .05f else .22f), Color.Transparent), center = second, radius = radius)
        val wave = Path().apply {
            moveTo(-size.width * .25f, size.height * .72f)
            cubicTo(size.width * .2f, size.height * .48f, size.width * .65f, size.height * .86f, size.width * 1.25f, size.height * .52f)
        }
        val ribbon = Path().apply {
            moveTo(-size.width * .35f, size.height * .25f)
            cubicTo(size.width * .12f, size.height * .1f, size.width * .45f, size.height * .48f, size.width * 1.35f, size.height * .20f)
            lineTo(size.width * 1.35f, size.height * .28f)
            cubicTo(size.width * .48f, size.height * .58f, size.width * .08f, size.height * .20f, -size.width * .35f, size.height * .34f)
            close()
        }
        onDrawBehind {
            val x = phase.value
            drawContext.transform.translate(size.width * x * .24f, 0f)
            drawCircle(brush = glow1, radius = radius, center = first)
            drawContext.transform.translate(-size.width * x * .40f, 0f)
            drawCircle(brush = glow2, radius = radius, center = second)
            drawContext.transform.translate(size.width * x * .16f, 0f)
            drawContext.transform.translate(size.width * x * .12f, size.height * x * .09f)
            drawPath(ribbon, color = accent.copy(alpha = if (light) .055f else .15f))
            drawPath(wave, color = accent.copy(alpha = if (light) .13f else .36f), style = Stroke(width = 2.5.dp.toPx()))
            drawContext.transform.translate(-size.width * x * .12f, -size.height * x * .09f)
        }
    })
}
