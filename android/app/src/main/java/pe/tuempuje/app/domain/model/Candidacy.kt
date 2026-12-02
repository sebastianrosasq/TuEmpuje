package pe.tuempuje.app.domain.model

data class Candidacy(val submissionId: String, val presentation: String = "", val availabilityConfirmed: Boolean = false,
    val reviewed: Boolean = false, val cvLabel: String = "", val reviewedConditions: Map<String, String> = emptyMap())

fun Candidacy.validationError(): String? = when {
    !submissionId.matches(Regex("[a-f0-9-]{36}")) -> "Vuelve a abrir la postulación"
    presentation.length > 1200 || cvLabel.length > 100 -> "Acorta la presentación o el nombre del CV"
    !availabilityConfirmed -> "Confirma que puedes cumplir el horario y las condiciones"
    !reviewed -> "Revisa los datos que verá quien publica"
    else -> null
}

fun Opportunity.candidacyConditions(): Map<String, String> = mapOf("title" to title, "location" to location, "pay" to pay, "duration" to duration,
    "requirements" to requirements, "workMode" to workMode.orEmpty(), "minimumEducation" to minimumEducation, "jornada" to jornada)
