package pe.tuempuje.app.domain.model

import java.text.Normalizer

/** A district match uses the declared zone, never device GPS or an invented distance. */
fun opportunityDistrict(location: String): String? {
    val normalized = Normalizer.normalize(location, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase()
    return listOf("José Luis Bustamante y Rivero", "Cerro Colorado", "Alto Selva Alegre", "Mariano Melgar", "Jacobo Hunter", "Miraflores", "Paucarpata", "Socabaya", "Sachaca", "Yanahuara", "Cayma", "Cercado", "Characato", "Tiabaya").firstOrNull {
        normalized.contains(Normalizer.normalize(it, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase())
    }
}
fun similarOpportunities(source: Opportunity, items: List<Opportunity>, now: Long): List<Opportunity> {
    val district = opportunityDistrict(source.location)
    return items.filter { it.id != source.id && it.category == source.category && it.status == "published" && it.selectedCount < it.vacancies && (it.applicationDeadlineSeconds == null || it.applicationDeadlineSeconds > now) }
        .sortedWith(compareByDescending<Opportunity> { district != null && district == opportunityDistrict(it.location) }.thenByDescending { it.createdAtSeconds }).take(3)
}
