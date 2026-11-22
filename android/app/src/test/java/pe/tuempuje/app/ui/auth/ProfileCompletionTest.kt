package pe.tuempuje.app.ui.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.tuempuje.app.auth.AccountUiState

class ProfileCompletionTest {
    @Test fun youngPersonCanCompleteProfileWithoutExperienceOrCv() {
        val state = AccountUiState(
            displayName = "Ana", email = "ana@example.invalid", skills = "Edición",
            availability = "Tardes", district = "Cercado", dni = "12345678", phone = "987654321",
        )
        val items = profileCompletion(state, isCompany = false)
        assertEquals(100, completionPercent(items))
        assertTrue(items.all { it.complete })
        assertFalse(items.any { it.label.contains("experiencia", ignoreCase = true) })
    }

    @Test fun missingFieldsPointToTheRightSection() {
        val state = AccountUiState(displayName = "Ana", email = "ana@example.invalid", dni = "12345678", phone = "987654321")
        val items = profileCompletion(state, isCompany = false)
        assertEquals(25, completionPercent(items))
        assertEquals(ProfileSection.WORK, items.first { !it.complete }.section)
    }

    @Test fun companyUsesSeparateCriteria() {
        val state = AccountUiState(
            displayName = "Eva", email = "eva@example.invalid", organization = "Negocio",
            district = "Cayma", businessSector = "Comercio", businessDescription = "Tienda local", dni = "12345678", phone = "987654321",
        )
        assertEquals(100, completionPercent(profileCompletion(state, isCompany = true)))
        assertEquals(0, completionPercent(emptyList()))
    }
}
