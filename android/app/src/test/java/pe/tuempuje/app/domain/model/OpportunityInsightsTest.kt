package pe.tuempuje.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.tuempuje.app.ui.publisherInitials

class OpportunityInsightsTest {
    private val opportunity = Opportunity(
        id = "op-1", ownerId = "owner", title = "Asistente de edición de video", organization = "Luz Norte",
        category = "Creativo", location = "Cayma, Arequipa", pay = "S/ 80 · Por tarea", duration = "Sábado · 4 horas",
        description = "Ordena clips y prepara entregables para redes sociales", requirements = "Edición de video, organización y comunicación",
        vacancies = 1, selectedCount = 0, own = false, noExperienceRequired = true,
    )

    @Test fun `match only explains terms present in profile`() {
        val result = explainOpportunityMatch(opportunity, setOf("Creativo"), ApplicationProfile(skills = "Edición de video", experience = "Organicé clips", district = "Cayma"))
        assertTrue(result.reasons.isNotEmpty())
        assertTrue(result.matchedTerms.contains("edicion") || result.matchedTerms.contains("video"))
        assertTrue(result.reasons.any { it.contains("intereses") })
    }

    @Test fun `cv review does not invent evidence`() {
        val review = reviewCvFit("Asistente de edición", "Edición de video y organización", "Edición", "", "")
        assertTrue(review.matchedKeywords.contains("edicion"))
        assertTrue(review.missingKeywords.contains("video") || review.missingKeywords.contains("organizacion"))
        assertTrue(review.suggestions.isNotEmpty())
    }

    @Test fun `application statuses have understandable stages`() {
        assertEquals(ApplicationStage.REVIEW, applicationStage("reviewing"))
        assertEquals(ApplicationStage.NOT_SELECTED, applicationStage("rejected"))
        assertEquals(ApplicationStage.UNKNOWN, applicationStage("unexpected"))
    }

    @Test fun `publisher initials remain usable with incomplete or decorative labels`() {
        assertEquals("LN", publisherInitials("Luz Norte"))
        assertEquals("TE", publisherInitials("  ✦  "))
    }
}
