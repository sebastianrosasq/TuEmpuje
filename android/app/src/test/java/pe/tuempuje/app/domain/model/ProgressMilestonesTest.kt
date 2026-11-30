package pe.tuempuje.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressMilestonesTest {
    private fun reached(list: List<MilestoneProgress>) = list.filter { it.reached }.map { it.milestone }.toSet()

    @Test fun `cuenta nueva sin progreso sugiere registrar una experiencia`() {
        val progress = progressMilestones(0, emptyList(), 0, false)
        assertTrue(reached(progress).isEmpty())
        assertEquals(Milestone.FIRST_ENTRY.nextStep, progress.nextStep())
    }

    @Test fun `postular y ser seleccionado marcan hitos distintos`() {
        assertEquals(setOf(Milestone.FIRST_APPLICATION), reached(progressMilestones(0, listOf("pending"), 0, false)) - Milestone.FIRST_ENTRY)
        assertTrue(Milestone.FIRST_COORDINATION in reached(progressMilestones(0, listOf("rejected", "selected"), 0, false)))
        assertTrue(Milestone.FIRST_COORDINATION in reached(progressMilestones(0, listOf("completed"), 0, false)))
    }

    @Test fun `una experiencia confirmada cuenta como registro`() {
        val progress = reached(progressMilestones(0, listOf("completed"), 1, false))
        assertTrue(Milestone.FIRST_ENTRY in progress && Milestone.FIRST_CONFIRMED in progress)
    }

    @Test fun `con todo logrado no hay siguiente paso`() {
        assertNull(progressMilestones(2, listOf("completed"), 1, true).nextStep())
    }
}
