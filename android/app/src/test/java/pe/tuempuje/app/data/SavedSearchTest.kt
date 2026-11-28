package pe.tuempuje.app.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.tuempuje.app.domain.model.Opportunity

class SavedSearchTest {
    private val opportunity = Opportunity(
        id = "1", ownerId = "company", title = "Asistente de edición de video", organization = "Luz Norte",
        category = "Creativo", location = "Cayma, Arequipa", pay = "S/ 80 · Por tarea", duration = "Sábado",
        description = "Edición para redes", requirements = "Organización", vacancies = 2, selectedCount = 0,
        own = false, status = "published", createdAtSeconds = 1_000_000, noExperienceRequired = true, workMode = "Híbrido",
    )

    @Test fun `matches all active saved filters`() {
        val search = SavedSearch("id", "Edición", query = "video", category = "Creativo", location = "Cayma", mode = "Híbrido", onlyAvailable = true, noExperience = true)
        assertTrue(search.matches(opportunity, 1_000_100))
    }

    @Test fun `does not notify for expired or unrelated opportunities`() {
        assertFalse(SavedSearch("id", "Remoto", mode = "Remoto").matches(opportunity, 1_000_100))
        assertFalse(SavedSearch("id", "Ventas", query = "ventas").matches(opportunity, 1_000_100))
    }

    @Test fun `saved search keeps alert preference and last viewed point locally`() {
        val search = SavedSearch("id", "Edición", alertEnabled = false, lastViewedAtSeconds = 999_999)
        assertFalse(search.alertEnabled)
        assertTrue(opportunity.createdAtSeconds > search.lastViewedAtSeconds)
    }
}
