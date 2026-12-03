package pe.tuempuje.app.data

import pe.tuempuje.app.profile.ResumeDraft

internal data class CvSectionChange(val field: String, val before: String, val after: String)
internal interface CandidacyAssistantGateway {
    suspend fun adaptCvSections(draft: ResumeDraft, requirements: String): List<CvSectionChange>
    suspend fun draftPresentation(draft: ResumeDraft, requirements: String): String
}

/** Reuses validated literal extraction; the person decides each change. No new facts are generated. */
internal class CandidacyAssistant(private val assistant: EmpuAssistant) : CandidacyAssistantGateway {
    override suspend fun adaptCvSections(draft: ResumeDraft, requirements: String): List<CvSectionChange> {
        require(requirements.isNotBlank())
        val sections = listOf("experience" to draft.experience, "skills" to draft.skills, "education" to draft.education)
        return sections.mapNotNull { (field, before) ->
            if (before.trim().length < 8 || before.length > 2500) return@mapNotNull null
            val fragments = assistant.organizeResumeSection(before, requirements)
            val after = fragments.joinToString("\n") { "• $it" }
            val limit = if (field == "experience") 1500 else 500
            CvSectionChange(field, before, after).takeIf { after.isNotBlank() && after != before && after.length <= limit }
        }
    }
    override suspend fun draftPresentation(draft: ResumeDraft, requirements: String): String {
        val source = listOf(draft.summary, draft.skills, draft.experience, draft.education).filter { it.isNotBlank() }.joinToString("\n")
        require(source.length in 8..2500) { "Completa tus textos profesionales antes de pedir una presentación" }
        val fragments = assistant.organizeResumeSection(source, requirements).take(3)
        require(fragments.isNotEmpty()) { "No hay evidencia suficiente para preparar una presentación. Puedes escribirla manualmente" }
        return ("Me interesa colaborar en esta oportunidad.\n" + fragments.joinToString("\n") { "• $it" }).takeIf { it.length <= 1200 }
            ?: error("La propuesta es demasiado larga. Puedes escribirla manualmente")
    }
}
