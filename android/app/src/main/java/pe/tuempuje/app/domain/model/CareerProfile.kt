package pe.tuempuje.app.domain.model

enum class CareerOrigin { DECLARED, CV, JOURNAL, CONFIRMED }
enum class EvidenceSource { DECLARED, CV_TEXT, JOURNAL, REFERENCE, CONFIRMATION }
enum class RequirementKind { MUST, NICE }
enum class RequirementCategory { SKILL, EXPERIENCE, EDUCATION, AVAILABILITY, LOCATION, DOCUMENT }

data class Experience(
    val id: String, val role: String, val organization: String = "", val start: String = "", val end: String = "",
    val current: Boolean = false, val tasks: List<String> = emptyList(), val achievements: List<String> = emptyList(),
    val skillIds: List<String> = emptyList(), val evidenceIds: List<String> = emptyList(),
    val origin: CareerOrigin = CareerOrigin.DECLARED, val sourceId: String = "",
)

data class Education(
    val id: String, val institution: String, val program: String, val status: String = "Sin indicar",
    val start: String = "", val end: String = "", val description: String = "", val evidenceIds: List<String> = emptyList(),
    val origin: CareerOrigin = CareerOrigin.DECLARED,
)

data class Skill(val id: String, val name: String, val level: String = "", val evidenceIds: List<String> = emptyList(),
    val origin: CareerOrigin = CareerOrigin.DECLARED)

data class Evidence(val id: String, val sourceType: EvidenceSource, val sourceId: String, val quote: String,
    val sourceHash: String = "")

data class Requirement(val id: String, val text: String, val kind: RequirementKind = RequirementKind.MUST,
    val category: RequirementCategory = RequirementCategory.SKILL, val evidenceExpected: String = "",
    val sourceQuote: String = "", val confirmedByPublisher: Boolean = false)

data class CareerProfile(val experiences: List<Experience> = emptyList(), val education: List<Education> = emptyList(),
    val skills: List<Skill> = emptyList(), val evidence: List<Evidence> = emptyList())

fun validCareerMonth(value: String): Boolean = value.isEmpty() || value.matches(Regex("[0-9]{4}-(0[1-9]|1[0-2])"))

internal fun validCareerId(value: String) = value.matches(Regex("[A-Za-z0-9_-]{1,160}"))
internal fun boundedCareerTexts(values: List<String>, max: Int) = values.size <= 8 && values.all { it.isNotBlank() && it.length <= max }

fun Experience.validationError(): String? = when {
    !validCareerId(id) || role.trim().length !in 2..120 || organization.length > 100 -> "Revisa el cargo y la organización"
    !validCareerMonth(start) || !validCareerMonth(end) || (start.isNotEmpty() && end.isNotEmpty() && start > end) || (current && end.isNotEmpty()) -> "Revisa el periodo de la experiencia"
    !boundedCareerTexts(tasks, 500) || !boundedCareerTexts(achievements, 500) -> "Usa hasta ocho tareas y ocho resultados de 500 caracteres"
    skillIds.size > 8 || evidenceIds.size > 8 || !(skillIds + evidenceIds).all(::validCareerId) || sourceId.length > 160 -> "Revisa las evidencias de la experiencia"
    else -> null
}
