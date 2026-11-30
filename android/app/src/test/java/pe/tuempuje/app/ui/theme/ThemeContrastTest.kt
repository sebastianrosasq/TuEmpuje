package pe.tuempuje.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.tuempuje.app.ui.InterfaceStyle
import pe.tuempuje.app.ui.VisualStyle

/**
 * Matriz obligatoria de la Fase 1: 3 interfaces × 3 paletas × 2 modos = 18 combinaciones.
 * Texto normal exige WCAG AA 4.5:1; acentos, bordes de campos e íconos exigen 3:1.
 */
class ThemeContrastTest {
    private val palettes = listOf(VisualStyle.FLUJO, VisualStyle.PRISMA, VisualStyle.HORIZONTE)

    private fun contrast(a: Color, b: Color): Double {
        val (light, dark) = listOf(a.luminance().toDouble(), b.luminance().toDouble()).sortedDescending()
        return (light + 0.05) / (dark + 0.05)
    }

    private val textPairs: List<Triple<String, (ColorScheme) -> Color, (ColorScheme) -> Color>> = listOf(
        Triple("onBackground/background", { it.onBackground }, { it.background }),
        Triple("onSurface/surface", { it.onSurface }, { it.surface }),
        Triple("onSurface/surfaceContainerHighest", { it.onSurface }, { it.surfaceContainerHighest }),
        Triple("onSurfaceVariant/surface", { it.onSurfaceVariant }, { it.surface }),
        Triple("onSurfaceVariant/surfaceContainerHigh", { it.onSurfaceVariant }, { it.surfaceContainerHigh }),
        Triple("onPrimary/primary", { it.onPrimary }, { it.primary }),
        Triple("onPrimaryContainer/primaryContainer", { it.onPrimaryContainer }, { it.primaryContainer }),
        Triple("onSecondaryContainer/secondaryContainer", { it.onSecondaryContainer }, { it.secondaryContainer }),
        Triple("onTertiaryContainer/tertiaryContainer", { it.onTertiaryContainer }, { it.tertiaryContainer }),
        Triple("onError/error", { it.onError }, { it.error }),
        Triple("primary/surface (texto de botón)", { it.primary }, { it.surface }),
        // Portada de Explorar: Impulso escribe onPrimaryContainer y primary, Pasaporte usa tertiary, sobre el fondo.
        Triple("onPrimaryContainer/background (portada Impulso)", { it.onPrimaryContainer }, { it.background }),
        Triple("primary/background (titular Impulso)", { it.primary }, { it.background }),
        Triple("tertiary/background (sello Pasaporte)", { it.tertiary }, { it.background }),
    )

    private val uiPairs: List<Triple<String, (ColorScheme) -> Color, (ColorScheme) -> Color>> = listOf(
        Triple("primary/background", { it.primary }, { it.background }),
        Triple("outline/surface", { it.outline }, { it.surface }),
        Triple("error/surface", { it.error }, { it.surface }),
    )

    @Test fun `las 18 combinaciones cumplen contraste WCAG AA`() {
        val failures = mutableListOf<String>()
        InterfaceStyle.entries.forEach { ui ->
            palettes.forEach { palette ->
                listOf(false, true).forEach { dark ->
                    val scheme = appColorScheme(palette, ui, dark)
                    val label = "${ui.label} · ${palette.label} · ${if (dark) "oscuro" else "claro"}"
                    textPairs.forEach { (name, fg, bg) ->
                        val ratio = contrast(fg(scheme), bg(scheme))
                        if (ratio < 4.5) failures += "$label: $name = ${"%.2f".format(ratio)} (mín. 4.5)"
                    }
                    uiPairs.forEach { (name, fg, bg) ->
                        val ratio = contrast(fg(scheme), bg(scheme))
                        if (ratio < 3.0) failures += "$label: $name = ${"%.2f".format(ratio)} (mín. 3.0)"
                    }
                }
            }
        }
        assertTrue(failures.joinToString("\n", prefix = "\n"), failures.isEmpty())
    }

    @Test fun `cambiar interfaz no cambia el color de acento de la paleta`() {
        palettes.forEach { palette ->
            listOf(false, true).forEach { dark ->
                val accents = InterfaceStyle.entries.map { appColorScheme(palette, it, dark).primary }.toSet()
                assertTrue("${palette.label} cambia de acento según la interfaz", accents.size == 1)
            }
        }
    }
}
