package pe.tuempuje.app.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConsentTest {
    @Test fun `sin registro o con version anterior se pide aceptar`() {
        assertTrue(needsConsent(null))
        assertTrue(needsConsent(ConsentRecord("2026-01-01", 1L)))
        assertFalse(needsConsent(ConsentRecord(TERMS_VERSION, 1L)))
    }
}
