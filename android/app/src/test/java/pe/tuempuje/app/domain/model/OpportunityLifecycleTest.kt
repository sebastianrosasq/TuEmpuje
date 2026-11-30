package pe.tuempuje.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OpportunityLifecycleTest {
    private val now = 1_000_000L

    private fun job(status: String = "published", own: Boolean = false, vacancies: Int = 2, selected: Int = 0, deadline: Long? = null) =
        Opportunity(
            id = "o1", ownerId = if (own) "yo" else "otra", title = "Apoyo", organization = "", category = "Ventas",
            location = "Arequipa", pay = "S/ 50", duration = "1 día", description = "", requirements = "",
            vacancies = vacancies, selectedCount = selected, own = own, status = status, applicationDeadlineSeconds = deadline,
        )

    @Test fun `estado visible segun estado guardado vacantes y plazo`() {
        assertEquals(OpportunityState.PUBLISHED, job().lifecycle(now))
        assertEquals(OpportunityState.EXPIRED, job(deadline = now).lifecycle(now))
        assertEquals(OpportunityState.PUBLISHED, job(deadline = now + 1).lifecycle(now))
        assertEquals(OpportunityState.COVERED, job(selected = 2).lifecycle(now))
        assertEquals(OpportunityState.PAUSED, job(status = "closed", selected = 1).lifecycle(now))
        assertEquals(OpportunityState.COVERED, job(status = "closed", selected = 2).lifecycle(now))
        assertEquals(OpportunityState.REMOVED, job(status = "removed").lifecycle(now))
    }

    @Test fun `solo se puede postular a una oportunidad publicada vigente y con vacantes`() {
        assertTrue(OpportunityAction.APPLY in job().allowedActions(now))
        listOf(job(deadline = now - 5), job(selected = 2), job(status = "closed"), job(status = "removed")).forEach {
            assertFalse("${it.status} ${it.selectedCount} ${it.applicationDeadlineSeconds}", OpportunityAction.APPLY in it.allowedActions(now))
        }
        assertFalse(OpportunityAction.APPLY in job(own = true).allowedActions(now))
    }

    @Test fun `acciones de quien publica siguen las reglas`() {
        val fresh = job(own = true).allowedActions(now)
        assertTrue(fresh.containsAll(listOf(OpportunityAction.PAUSE, OpportunityAction.EDIT, OpportunityAction.REMOVE, OpportunityAction.VIEW_CANDIDATES)))
        val withSelected = job(own = true, selected = 1).allowedActions(now)
        assertFalse(OpportunityAction.EDIT in withSelected)
        assertFalse(OpportunityAction.REMOVE in withSelected)
        assertTrue(OpportunityAction.REOPEN in job(own = true, status = "closed", selected = 1).allowedActions(now))
        assertFalse(OpportunityAction.REOPEN in job(own = true, status = "closed", selected = 2).allowedActions(now))
        assertEquals(setOf(OpportunityAction.VIEW_CANDIDATES), job(own = true, status = "removed").allowedActions(now))
    }

    @Test fun `solo se reportan publicaciones activas de otras personas`() {
        assertTrue(OpportunityAction.REPORT in job().allowedActions(now))
        assertFalse(OpportunityAction.REPORT in job(status = "removed").allowedActions(now))
        assertFalse(OpportunityAction.REPORT in job(own = true).allowedActions(now))
    }
}
