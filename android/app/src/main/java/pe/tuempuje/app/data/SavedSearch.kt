package pe.tuempuje.app.data

import pe.tuempuje.app.domain.model.Opportunity

/** A private query stored on-device. It contains filters, never private CV or message content. */
data class SavedSearch(
    val id: String,
    val name: String,
    val query: String = "",
    val category: String = "Todas",
    val location: String = "",
    val mode: String = "",
    val onlyAvailable: Boolean = false,
    val noExperience: Boolean = false,
    val recentDays: Int = 0,
    /** A person can keep the filters without receiving periodic notifications for them. */
    val alertEnabled: Boolean = true,
    /** Local acknowledgement only; it never includes CV or message content. */
    val lastViewedAtSeconds: Long = 0,
    val contractType: String = "", val jornada: String = "", val minimumEducation: String = "", val maxExperienceMonths: Int? = null, val inclusiveOnly: Boolean = false,
)

internal fun SavedSearch.matches(opportunity: Opportunity, nowSeconds: Long): Boolean {
    if (opportunity.status != "published" || opportunity.applicationDeadlineSeconds?.let { it <= nowSeconds } == true) return false
    if (inclusiveOnly && !opportunity.inclusive) return false
    if (contractType.isNotBlank() && contractType != opportunity.contractType) return false
    if (jornada.isNotBlank() && jornada != opportunity.jornada) return false
    if (minimumEducation.isNotBlank() && minimumEducation != opportunity.minimumEducation) return false
    if (maxExperienceMonths != null && (opportunity.experienceMonths == null || opportunity.experienceMonths > maxExperienceMonths)) return false
    if (category != "Todas" && category != opportunity.category) return false
    if (mode.isNotBlank() && mode != opportunity.workMode) return false
    if (location.isNotBlank() && !normalizeSearch(opportunity.location).contains(normalizeSearch(location))) return false
    if (onlyAvailable && (opportunity.selectedCount >= opportunity.vacancies || opportunity.applicationDeadlineSeconds?.let { it <= nowSeconds } == true)) return false
    if (noExperience && opportunity.noExperienceRequired != true) return false
    if (recentDays > 0 && (opportunity.createdAtSeconds <= 0 || opportunity.createdAtSeconds < nowSeconds - recentDays * 86400L)) return false
    val terms = normalizeSearch(query).split(Regex("\\s+")).filter { it.isNotBlank() }
    if (terms.isEmpty()) return true
    val searchable = normalizeSearch(listOf(opportunity.title, opportunity.organization, opportunity.publicBusinessName, opportunity.publicBusinessSector, opportunity.category, opportunity.location, opportunity.description, opportunity.requirements).joinToString(" "))
    return terms.all { it in searchable }
}
