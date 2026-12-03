package pe.tuempuje.app.domain.model

import java.text.Normalizer
import java.util.Locale

enum class RequirementStatus(val label: String) { MEETS("Cumple según lo declarado"), PARTIAL("Coincidencia parcial"), NOT_STATED("No indicado"), CONFLICT("Condición incompatible") }
data class AssessmentCitation(val evidenceId: String, val quote: String, val origin: String = "DECLARED")
data class RequirementAssessment(val requirementId: String, val status: RequirementStatus = RequirementStatus.NOT_STATED,
    val citations: List<AssessmentCitation> = emptyList(), val note: String = "No se encontró respaldo suficiente en la información revisada")
data class AssessmentSource(val id: String, val text: String, val origin: String)

/** Whole fields, not disconnected keywords; unknown information never counts against a person. */
fun careerAssessmentSources(profile: CareerProfile): List<AssessmentSource> = buildList {
    profile.skills.forEach { add(AssessmentSource("skill/${it.id}", it.name, it.origin.name)) }
    profile.experiences.forEach { item ->
        add(AssessmentSource("experience/${item.id}", listOf(item.role, item.organization, item.start, item.end).filter { it.isNotBlank() }.joinToString(" · "), item.origin.name))
        item.tasks.forEachIndexed { index, text -> add(AssessmentSource("task/${item.id}/$index", text, item.origin.name)) }
        item.achievements.forEachIndexed { index, text -> add(AssessmentSource("achievement/${item.id}/$index", text, item.origin.name)) }
    }
    profile.education.forEach { add(AssessmentSource("education/${it.id}", listOf(it.program, it.institution, it.status).filter { value -> value.isNotBlank() }.joinToString(" · "), it.origin.name)) }
    profile.evidence.forEach { add(AssessmentSource("evidence/${it.id}", it.quote, it.sourceType.name)) }
}.filter { it.text.isNotBlank() }.distinctBy { it.id }

private fun assessmentText(value: String) = Normalizer.normalize(value, Normalizer.Form.NFD)
    .replace(Regex("\\p{M}+"), "").lowercase(Locale.ROOT).replace(Regex("\\s+"), " ").trim()

fun assessRequirementsLocally(requirements: List<Requirement>, career: CareerProfile): List<RequirementAssessment> {
    val skills = careerAssessmentSources(career).filter { it.id.startsWith("skill/") }
    return requirements.filter { it.confirmedByPublisher }.map { requirement ->
        val exact = if (requirement.category == RequirementCategory.SKILL) skills.firstOrNull { assessmentText(it.text) == assessmentText(requirement.text) } else null
        if (exact == null) RequirementAssessment(requirement.id)
        else RequirementAssessment(requirement.id, RequirementStatus.MEETS, listOf(AssessmentCitation(exact.id, exact.text, exact.origin)), "La habilidad figura en tu perfil; su origen se conserva y no equivale a una certificación")
    }
}

/** Conditions remain explicit when the profile lacks comparable structured fields. */
fun structuredConditionNotes(opportunity: Opportunity, profile: ApplicationProfile): List<String> = buildList {
    if (opportunity.noExperienceRequired == true) add("Esta oferta no exige experiencia previa")
    opportunity.experienceMonths?.takeIf { it > 0 }?.let { add("Se solicitan $it meses. Tus periodos deben confirmarse; no se infiere experiencia a partir de palabras clave") }
    if (opportunity.minimumEducation !in listOf("", "Sin requisito", "Por coordinar")) add("Formación solicitada: ${opportunity.minimumEducation}. ${if (profile.education.isBlank()) "No indicada en tu perfil" else "Revisa que tus estudios correspondan; el texto no acredita un nivel automáticamente"}")
    if (opportunity.workMode != "Remoto") add("Lugar: ${opportunity.location}. ${if (profile.district.isBlank()) "Tu distrito no está indicado" else "Tu distrito: ${profile.district}. Vivir en otro distrito no significa que no puedas asistir"}")
    add(if (profile.availability.isBlank()) "Disponibilidad no indicada" else "Disponibilidad declarada: ${profile.availability}. Confirma que coincide con el horario de la oferta")
}
