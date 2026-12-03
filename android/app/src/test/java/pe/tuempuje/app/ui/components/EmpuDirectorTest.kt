package pe.tuempuje.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EmpuDirectorTest {
    private var now = 1_000L
    private val director = EmpuDirector { now }

    @Test fun `una prioridad mayor reemplaza y una menor espera`() {
        val context = director.request(EmpuPriority.CONTEXT, "sugerencia", 4_000)
        val touch = director.request(EmpuPriority.TOUCH, "toque", 500)
        assertNotNull(touch)
        assertFalse(director.isCurrent(context))
        assertNull(director.request(EmpuPriority.CONTEXT, "sugerencia", 4_000))
        val outcome = director.request(EmpuPriority.OUTCOME, "exito", 900)
        assertNull(director.request(EmpuPriority.NAVIGATION, "navegacion", 270))
        assertTrue(director.isCurrent(outcome))
    }

    @Test fun `una actuacion vencida deja de bloquear`() {
        director.request(EmpuPriority.OUTCOME, "exito", 900)
        now += 901
        assertNotNull(director.request(EmpuPriority.CONTEXT, "sugerencia", 4_000))
    }

    @Test fun `interactuar cancela lo ambiental pero no un resultado`() {
        val context = director.request(EmpuPriority.CONTEXT, "exploracion", 7_000)
        val before = director.interruptions
        director.interrupt()
        assertFalse(director.isCurrent(context))
        assertEquals(before + 1, director.interruptions)
        val outcome = director.request(EmpuPriority.OUTCOME, "error", 900)
        director.interrupt()
        assertTrue(director.isCurrent(outcome))
    }

    @Test fun `una sola sugerencia por visita de pantalla`() {
        director.enterScreen("explorar")
        val first = director.claimSuggestion("hero", 4_000)
        assertNotNull(first)
        director.release(first)
        assertNull(director.claimSuggestion("vacio", 2_800))
        now += 60_001
        director.enterScreen("actividad")
        assertNotNull(director.claimSuggestion("vacio", 2_800))
    }

    @Test fun `cambiar de pantalla descarta lo ambiental`() {
        director.enterScreen("explorar")
        val context = director.request(EmpuPriority.CONTEXT, "exploracion", 7_000)
        director.enterScreen("mensajes")
        assertFalse(director.isCurrent(context))
    }

    @Test fun `movimiento reducido solo acepta toques y resultados`() {
        director.reduceMotion = true
        assertNull(director.request(EmpuPriority.CONTEXT, "sugerencia", 4_000))
        assertNull(director.request(EmpuPriority.NAVIGATION, "navegacion", 270))
        assertNull(director.request(EmpuPriority.IDLE, "reposo", 1_000))
        assertNotNull(director.request(EmpuPriority.TOUCH, "toque", 500))
        assertNotNull(director.request(EmpuPriority.OUTCOME, "exito", 900))
    }
}
