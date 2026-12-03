package pe.tuempuje.app.domain.model

import java.math.BigDecimal

data class CompensationReference(val count: Int, val publishers: Int, val median: BigDecimal, val minimum: BigDecimal, val maximum: BigDecimal, val unit: String)

/** Only unequivocal amount/unit declarations are comparable. Never converts hours into monthly salaries. */
fun compensationReference(category: String, unit: String, opportunities: List<Opportunity>, now: Long): CompensationReference? {
    val pattern = Regex("""^S/\s*([0-9]+(?:[.,][0-9]{1,2})?)\s*·\s*(Por hora|Por día|Por tarea|Por mes)$""")
    val sample = opportunities.distinctBy { it.sourceId.ifBlank { it.id } }.mapNotNull { offer ->
        if (offer.category != category || offer.status != "published" || offer.selectedCount >= offer.vacancies || offer.applicationDeadlineSeconds?.let { it <= now } == true) return@mapNotNull null
        val match = pattern.matchEntire(offer.pay.trim()) ?: return@mapNotNull null
        val amount = match.groupValues[1].replace(',', '.').toBigDecimalOrNull() ?: return@mapNotNull null
        if (match.groupValues[2] != unit || amount < BigDecimal.ONE || amount >= BigDecimal("1000000")) null else offer.ownerId to amount
    }
    if (sample.size < 5) return null
    val amounts = sample.map { it.second }.sorted()
    val middle = amounts.size / 2
    val median = if (amounts.size % 2 == 1) amounts[middle] else (amounts[middle - 1] + amounts[middle]).divide(BigDecimal(2))
    return CompensationReference(sample.size, sample.map { it.first }.distinct().size, median, amounts.first(), amounts.last(), unit)
}
