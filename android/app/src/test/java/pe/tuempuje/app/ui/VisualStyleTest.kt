package pe.tuempuje.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VisualStyleTest {
    @Test fun `stored styles resolve and retired values migrate to Flujo`() {
        listOf(VisualStyle.FLUJO, VisualStyle.PRISMA, VisualStyle.PULSO, VisualStyle.HORIZONTE).forEach { assertEquals(it, visualStyleFromStorage(it.name)) }
        listOf(null, "desconocido", "ORIGINAL", "PETROLEO", "TINTA").forEach { assertEquals(VisualStyle.FLUJO, visualStyleFromStorage(it)) }
    }

    @Test fun `all styles follow display choice`() {
        assertFalse(darkAppearance(VisualStyle.ORIGINAL, DisplayMode.SYSTEM, false))
        assertTrue(darkAppearance(VisualStyle.ORIGINAL, DisplayMode.SYSTEM, true))
        assertFalse(darkAppearance(VisualStyle.ORIGINAL, DisplayMode.LIGHT, true))
        assertTrue(darkAppearance(VisualStyle.ORIGINAL, DisplayMode.DARK, false))
        VisualStyle.entries.forEach { style ->
            assertFalse(darkAppearance(style, DisplayMode.LIGHT, true))
            assertTrue(darkAppearance(style, DisplayMode.DARK, false))
            assertFalse(darkAppearance(style, DisplayMode.SYSTEM, false))
            assertTrue(darkAppearance(style, DisplayMode.SYSTEM, true))
        }
    }
}
