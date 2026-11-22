package pe.tuempuje.app.data

import java.text.Normalizer
import java.util.Locale

private val combiningMarks = Regex("\\p{M}+")
private val searchWhitespace = Regex("\\s+")
internal fun normalizeSearch(value: String): String = Normalizer.normalize(value, Normalizer.Form.NFD)
    .replace(combiningMarks, "").lowercase(Locale.ROOT).trim()

internal data class OpportunityFilters(
    val query: String = "",
    val category: String = "Todas",
    val location: String = "",
    val mode: String = "",
    val availableOnly: Boolean = false,
    val noExperienceOnly: Boolean = false,
    val recentDays: Int = 0,
    val prioritizeInterests: Boolean = true,
)

internal fun searchOpportunities(
    items: List<Opportunity>, filters: OpportunityFilters, interests: Set<String>, nowSeconds: Long,
): List<Opportunity> {
    val terms = normalizeSearch(filters.query).split(searchWhitespace).filter { it.isNotEmpty() }
    val location = normalizeSearch(filters.location)
    val matches = items.filter { item ->
        val matchesMode = filters.mode.isBlank() || item.workMode == filters.mode ||
            (filters.mode == "Remoto" && item.workMode == null && item.location.contains("remoto", ignoreCase = true))
        val searchable = if (terms.isEmpty()) "" else normalizeSearch(listOf(item.title, item.organization, item.publicBusinessName, item.publicBusinessSector, item.category, item.location, item.description, item.requirements).joinToString(" "))
        item.status == "published" && (filters.category == "Todas" || item.category == filters.category) &&
            (location.isBlank() || normalizeSearch(item.location).contains(location)) && matchesMode &&
            (!filters.availableOnly || (item.selectedCount < item.vacancies && (item.applicationDeadlineSeconds == null || item.applicationDeadlineSeconds > nowSeconds))) &&
            (!filters.noExperienceOnly || item.noExperienceRequired == true) &&
            (filters.recentDays == 0 || (item.createdAtSeconds > 0 && item.createdAtSeconds >= nowSeconds - filters.recentDays * 86400L)) &&
            terms.all { it in searchable }
    }
    return if (filters.prioritizeInterests) matches.sortedWith(compareByDescending<Opportunity> { it.category in interests }.thenByDescending { it.createdAtSeconds })
    else matches.sortedByDescending { it.createdAtSeconds }
}
