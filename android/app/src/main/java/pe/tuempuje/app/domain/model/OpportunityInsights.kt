package pe.tuempuje.app.domain.model

import java.text.Normalizer
import java.util.Locale

/**
 * Reglas explicables de producto. No representan una probabilidad de contratación
 * ni sustituyen la revisión de una persona: simplemente explican qué información
 * de un perfil y una oportunidad coincide.
 */
data class OpportunityMatch(
    val matchedTerms: List<String>,
    val reasons: List<String>,
)

data class CvFitReview(
    val matchedKeywords: List<String>,
    val missingKeywords: List<String>,
    val suggestions: List<String>,
)

enum class ApplicationStage(val label: String) {
    SENT("Postulación enviada"),
    VIEWED("Vista por quien publica"),
    INTERVIEW("Entrevista"),
    SHORTLISTED("Preseleccionada"),
    REVIEW("En revisión"),
    SELECTED("Seleccionada"),
    COMPLETED("Trabajo finalizado"),
    NOT_SELECTED("No seleccionada"),
    WITHDRAWN("Postulación retirada"),
    CANCELLED("Selección cancelada"),
    UNKNOWN("Estado por confirmar"),
}

fun applicationStage(status: String, viewed: Boolean = false): ApplicationStage = when (status.lowercase(Locale.ROOT)) {
    "pending" -> if (viewed) ApplicationStage.VIEWED else ApplicationStage.SENT
    "shortlisted" -> ApplicationStage.SHORTLISTED
    "interview" -> ApplicationStage.INTERVIEW
    "reviewing" -> ApplicationStage.REVIEW
    "selected" -> ApplicationStage.SELECTED
    "completed" -> ApplicationStage.COMPLETED
    "rejected" -> ApplicationStage.NOT_SELECTED
    "withdrawn" -> ApplicationStage.WITHDRAWN
    "cancelled" -> ApplicationStage.CANCELLED
    else -> ApplicationStage.UNKNOWN
}

private val stopTerms = setOf(
    "para", "como", "con", "desde", "hasta", "entre", "sobre", "esta", "este", "estos", "estas",
    "debe", "deben", "tener", "trabajo", "trabajar", "persona", "apoyo", "ayuda", "tarea", "tareas",
    "experiencia", "requerida", "requisitos", "oportunidad", "horario", "lugar", "modalidad", "puede",
    "que", "por", "del", "las", "los", "una", "uno", "unos", "unas", "sin", "mas", "para",
)

private fun normalizedTerms(value: String): List<String> =
    Normalizer.normalize(value, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .lowercase(Locale.ROOT)
        .split(Regex("[^a-z0-9áéíóúñ]+"))
        .filter { it.length >= 4 && it !in stopTerms }
        .distinct()

fun explainOpportunityMatch(
    opportunity: Opportunity,
    interests: Set<String>,
    profile: ApplicationProfile,
): OpportunityMatch {
    val profileTerms = normalizedTerms(listOf(profile.skills, profile.experience, profile.education).joinToString(" "))
    val roleTerms = normalizedTerms(listOf(opportunity.title, opportunity.category, opportunity.requirements, opportunity.description).joinToString(" "))
    val matching = roleTerms.filter { it in profileTerms }.take(4)
    val reasons = mutableListOf<String>()
    if (opportunity.category in interests) reasons += "Coincide con uno de tus intereses"
    if (matching.isNotEmpty()) reasons += "Menciona: ${matching.joinToString(", ")}" 
    if (profile.district.isNotBlank() && normalizedTerms(opportunity.location).any { it in normalizedTerms(profile.district) }) reasons += "La ubicación se parece a la de tu perfil"
    if (opportunity.noExperienceRequired == true) reasons += "No exige experiencia previa"
    return OpportunityMatch(matching, reasons.take(3))
}

fun reviewCvFit(
    targetTitle: String,
    requirements: String,
    skills: String,
    experience: String,
    education: String,
): CvFitReview {
    val requested = normalizedTerms("$targetTitle $requirements").take(12)
    val evidence = normalizedTerms("$skills $experience $education")
    val matched = requested.filter { it in evidence }.take(6)
    val missing = requested.filterNot { it in evidence }.take(6)
    val suggestions = buildList {
        if (skills.isBlank()) add("Añade habilidades que realmente dominas y puedas explicar")
        if (experience.isBlank()) add("Incluye un proyecto, voluntariado o experiencia donde aplicaste esas habilidades")
        if (missing.isNotEmpty()) add("Si corresponde a tu experiencia, da evidencia concreta de: ${missing.joinToString(", ")}")
        if (targetTitle.isBlank()) add("Indica el puesto o tipo de oportunidad para adaptar mejor el CV")
    }.take(3)
    return CvFitReview(matched, missing, suggestions)
}
