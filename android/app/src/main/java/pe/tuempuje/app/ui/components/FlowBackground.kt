package pe.tuempuje.app.ui.components

import android.animation.ValueAnimator
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import pe.tuempuje.app.ui.LocalAppPreferences
import pe.tuempuje.app.ui.InterfaceStyle

@Composable
fun FlowBackground() {
    val preferences = LocalAppPreferences.current
    if (preferences?.animatedBackground != true) return
    val moving = preferences.reduceMotion.not() && ValueAnimator.areAnimatorsEnabled()
    val phase = if (moving) rememberInfiniteTransition(label = "fondo").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing)), label = "flujo",
    ) else rememberUpdatedState(0f)
    val accent = MaterialTheme.colorScheme.primary
    val light = MaterialTheme.colorScheme.background.luminance() > .5f
    val interfaceStyle = preferences.interfaceStyle
    Box(Modifier.fillMaxSize().drawWithCache {
        val radius = size.width * .75f
        val first = Offset(size.width * .9f, size.height * .18f)
        val second = Offset(size.width * .05f, size.height * .73f)
        val glow1 = Brush.radialGradient(listOf(accent.copy(alpha = if (light) .08f else .30f), Color.Transparent), center = first, radius = radius)
        val glow2 = Brush.radialGradient(listOf(accent.copy(alpha = if (light) .05f else .22f), Color.Transparent), center = second, radius = radius)
        val period = size.height * 1.6f
        val beamOne = Path().apply {
            moveTo(-size.width * .24f, size.height * .30f)
            cubicTo(size.width * .18f, size.height * .42f, size.width * .52f, size.height * .12f, size.width * 1.18f, size.height * .03f)
        }
        val beamTwo = Path().apply {
            moveTo(-size.width * .15f, size.height * .91f)
            cubicTo(size.width * .20f, size.height * .60f, size.width * .58f, size.height * .98f, size.width * 1.18f, size.height * .64f)
        }
        val beamThree = Path().apply {
            moveTo(-size.width * .20f, size.height * 1.31f)
            cubicTo(size.width * .25f, size.height * 1.08f, size.width * .68f, size.height * 1.46f, size.width * 1.15f, size.height * 1.19f)
        }
        val ribbon = Path().apply {
            moveTo(-size.width * .28f, size.height * .29f)
            cubicTo(size.width * .18f, size.height * .41f, size.width * .52f, size.height * .10f, size.width * 1.18f, size.height * .03f)
            lineTo(size.width * 1.18f, size.height * .13f)
            cubicTo(size.width * .62f, size.height * .20f, size.width * .18f, size.height * .53f, -size.width * .28f, size.height * .40f)
            close()
        }
        val facet = Path().apply {
            moveTo(size.width * .48f, size.height * .78f)
            quadraticTo(size.width * .82f, size.height * .62f, size.width * 1.1f, size.height * .61f)
            lineTo(size.width * 1.1f, size.height * .77f)
            quadraticTo(size.width * .78f, size.height * .79f, size.width * .48f, size.height * .78f)
            close()
        }
        val ribbonTint = Brush.horizontalGradient(listOf(Color.Transparent, accent.copy(alpha = if (light) .04f else .15f), Color.Transparent), startX = 0f, endX = size.width)
        val lightTrail = Brush.horizontalGradient(listOf(Color.Transparent, accent.copy(alpha = if (light) .14f else .63f), Color.Transparent), startX = 0f, endX = size.width)
        val diffuse = Brush.horizontalGradient(listOf(Color.Transparent, accent.copy(alpha = if (light) .025f else .08f), Color.Transparent), startX = 0f, endX = size.width)
        val beams = listOf(beamOne, beamTwo, beamThree)
        val haloStroke = Stroke(width = 22.dp.toPx(), cap = StrokeCap.Round)
        val lineStroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        val routeStroke = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(9.dp.toPx(), 8.dp.toPx())))
        onDrawBehind {
            drawCircle(brush = glow1, radius = radius, center = first)
            drawCircle(brush = glow2, radius = radius, center = second)
            when (interfaceStyle) {
                InterfaceStyle.IMPULSO -> for (tile in -1..1) {
                    val offset = (tile + phase.value) * period
                    drawContext.transform.translate(0f, offset)
                    drawPath(ribbon, brush = ribbonTint)
                    drawPath(facet, brush = ribbonTint)
                    beams.forEach { beam ->
                        drawPath(beam, brush = diffuse, style = haloStroke)
                        drawPath(beam, brush = lightTrail, style = lineStroke)
                    }
                    drawContext.transform.translate(0f, -offset)
                }
                InterfaceStyle.EDITORIAL -> {
                    val shift = phase.value * size.height * .16f
                    drawRect(accent.copy(alpha = if (light) .045f else .075f), Offset(size.width * .78f, -shift), Size(size.width * .22f, size.height * 1.2f))
                    repeat(7) { index ->
                        val y = (index * size.height / 6f + shift) % (size.height + 80f) - 40f
                        drawLine(accent.copy(alpha = if (index % 2 == 0) .07f else .035f), Offset(0f, y), Offset(size.width, y - size.width * .22f), if (index % 2 == 0) 2.dp.toPx() else 1.dp.toPx())
                    }
                    drawLine(accent.copy(alpha = .18f), Offset(size.width * .06f, 0f), Offset(size.width * .06f, size.height), 3.dp.toPx())
                }
                InterfaceStyle.PASAPORTE -> {
                    val route = Path().apply {
                        moveTo(-size.width * .08f, size.height * (.22f + phase.value * .15f))
                        cubicTo(size.width * .22f, size.height * .08f, size.width * .55f, size.height * .42f, size.width * 1.08f, size.height * .18f)
                    }
                    drawPath(route, accent.copy(alpha = if (light) .13f else .20f), style = routeStroke)
                    drawCircle(accent.copy(alpha = if (light) .055f else .09f), size.width * .22f, Offset(size.width * .9f, size.height * .74f), style = Stroke(2.dp.toPx()))
                    drawCircle(accent.copy(alpha = if (light) .035f else .06f), size.width * .17f, Offset(size.width * .9f, size.height * .74f), style = Stroke(1.dp.toPx()))
                    repeat(11) { index ->
                        val y = index * size.height / 10f
                        drawLine(accent.copy(alpha = if (light) .025f else .04f), Offset(0f, y), Offset(size.width, y), 1f)
                    }
                }
            }
        }
    })
}
