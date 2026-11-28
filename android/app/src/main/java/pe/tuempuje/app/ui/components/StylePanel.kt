package pe.tuempuje.app.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import pe.tuempuje.app.ui.VisualStyle
import pe.tuempuje.app.ui.InterfaceStyle
import pe.tuempuje.app.ui.LocalAppPreferences

/** Decorative surfaces are drawn once per size and never intercept input. */
@Composable
fun Modifier.stylePanel(style: VisualStyle, accent: Color): Modifier {
    val interfaceStyle = LocalAppPreferences.current?.interfaceStyle ?: InterfaceStyle.IMPULSO
    val light = MaterialTheme.colorScheme.background.luminance() > .5f
    val background = MaterialTheme.colorScheme.background
    return drawWithCache {
        val glow = Brush.linearGradient(
            listOf(accent.copy(alpha = if (light) .09f else .26f), Color.Transparent, accent.copy(alpha = if (light) .035f else .08f)),
            start = Offset(size.width, 0f), end = Offset(0f, size.height),
        )
        val line = accent.copy(alpha = if (light) .16f else .30f)
        val pattern = Path().apply {
            when (style) {
                VisualStyle.PRISMA -> {
                    moveTo(size.width * .68f, 0f); lineTo(size.width, size.height * .46f)
                    lineTo(size.width * .75f, size.height); lineTo(size.width * .9f, 0f)
                }
                VisualStyle.PULSO -> {
                    moveTo(size.width * .35f, size.height)
                    cubicTo(size.width * .58f, size.height * .35f, size.width * .78f, size.height * 1.2f, size.width, size.height * .35f)
                }
                VisualStyle.HORIZONTE -> {
                    moveTo(size.width * .42f, size.height)
                    quadraticTo(size.width * .8f, size.height * .22f, size.width * 1.08f, size.height * .67f)
                }
                VisualStyle.PETROLEO -> {
                    moveTo(size.width * .65f, size.height)
                    quadraticTo(size.width * .9f, size.height * .45f, size.width, size.height * .55f)
                }
                VisualStyle.TINTA -> {
                    moveTo(size.width * .65f, size.height); lineTo(size.width, size.height * .38f)
                    moveTo(size.width * .75f, size.height); lineTo(size.width, size.height * .55f)
                }
                VisualStyle.ORIGINAL -> Unit
                VisualStyle.FLUJO -> {
                    moveTo(size.width * .42f, size.height)
                    cubicTo(size.width * .6f, size.height * .35f, size.width * .85f, size.height * 1.1f, size.width, size.height * .2f)
                }
            }
        }
        val facet = Path().apply {
            moveTo(size.width * .74f, 0f)
            lineTo(size.width, size.height * .22f)
            lineTo(size.width, size.height * .9f)
            close()
        }
        val pulseLines = (0..3).map { index ->
            Path().apply {
                val offset = index * size.height * .075f
                moveTo(size.width * .42f, size.height + offset)
                cubicTo(size.width * .61f, size.height * .24f + offset, size.width * .78f, size.height * 1.05f + offset, size.width, size.height * .28f + offset)
            }
        }
        onDrawBehind {
            when (interfaceStyle) {
                InterfaceStyle.EDITORIAL -> {
                    drawRect(accent.copy(alpha = if (light) .95f else .88f), topLeft = Offset.Zero, size = Size(size.width * .024f, size.height))
                    drawRect(accent.copy(alpha = if (light) .10f else .14f), topLeft = Offset(size.width * .024f, 0f), size = Size(size.width * .34f, size.height))
                    drawLine(accent.copy(alpha = .72f), Offset(size.width * .70f, size.height * .10f), Offset(size.width * .98f, size.height * .10f), 3f)
                    drawLine(accent.copy(alpha = .35f), Offset(size.width * .84f, size.height * .16f), Offset(size.width * .98f, size.height * .16f), 1.5f)
                    drawLine(accent.copy(alpha = .28f), Offset(size.width * .04f, size.height * .91f), Offset(size.width * .30f, size.height * .91f), 1.5f)
                }
                InterfaceStyle.IMPULSO -> {
                    drawRect(glow)
                    drawCircle(accent.copy(alpha = if (light) .07f else .18f), size.minDimension * .32f, Offset(size.width * .88f, size.height * .12f))
                    drawCircle(accent.copy(alpha = if (light) .035f else .09f), size.minDimension * .42f, Offset(size.width * .12f, size.height * .96f))
                    when (style) {
                        VisualStyle.PRISMA -> drawPath(facet, accent.copy(alpha = if (light) .055f else .10f))
                        VisualStyle.PULSO -> pulseLines.forEach { drawPath(it, accent.copy(alpha = if (light) .09f else .14f), style = Stroke(1f)) }
                        VisualStyle.HORIZONTE -> drawCircle(accent.copy(alpha = if (light) .055f else .10f), radius = size.height * .4f, center = Offset(size.width * .92f, size.height * 1.05f))
                        else -> Unit
                    }
                    drawPath(pattern, line, style = Stroke(width = 1.2f))
                }
                InterfaceStyle.PASAPORTE -> {
                    drawRect(accent.copy(alpha = if (light) .028f else .065f))
                    val perforation = accent.copy(alpha = if (light) .22f else .30f)
                    var y = 10f
                    while (y < size.height) {
                        drawCircle(perforation, 1.5f, Offset(size.width - 9f, y))
                        y += 9f
                    }
                    drawLine(perforation, Offset(size.width - 18f, 0f), Offset(size.width - 18f, size.height), 1f)
                    drawCircle(background, 7f, Offset(size.width - 18f, 0f))
                    drawCircle(background, 7f, Offset(size.width - 18f, size.height))
                    drawLine(accent.copy(alpha = .24f), Offset(18f, size.height * .16f), Offset(18f, size.height * .84f), 2f)
                    listOf(.28f, .52f, .76f).forEach { marker ->
                        drawCircle(accent.copy(alpha = .85f), 3.5f, Offset(18f, size.height * marker))
                    }
                }
            }
            if (interfaceStyle == InterfaceStyle.IMPULSO && style == VisualStyle.HORIZONTE) drawArc(line, 205f, 115f, false, topLeft = Offset(size.width * .65f, size.height * .3f), size = Size(size.width * .55f, size.height), style = Stroke(1.1f))
        }
    }
}
