package pe.tuempuje.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CompensationTest {
    @Test fun formats_declared_compensation() {
        assertEquals("S/ 1.00 · Por tarea", compensationText("1", "Por tarea"))
        assertEquals("S/ 12.50 · Por hora", compensationText("12,50", "Por hora"))
    }

    @Test fun rejects_invalid_declared_compensation() {
        listOf("", "0", "0.99", "-1", "1.234", "1000000").forEach { assertNull(compensationText(it, "Por día")) }
        assertNull(compensationText("10", "Otro"))
    }

    @Test fun preserves_legacy_unstructured_value_only_without_changes() {
        assertEquals("S/ 60 por jornada", compensationForEdit("S/ 60 por jornada", "", "Por tarea", false, "Por tarea"))
        assertEquals("S/ 80.00 · Por hora", compensationForEdit("S/ 60 por jornada", "80", "Por hora", false, "Por tarea"))
        assertNull(compensationForEdit("S/ 60 por jornada", "", "Por hora", false, "Por tarea"))
        assertNull(compensationForEdit("S/ 60 por jornada", "0", "Por tarea", false, "Por tarea"))
        assertNull(compensationForEdit("S/ 60.00 · Por tarea", "", "Por tarea", true, "Por tarea"))
    }
}
