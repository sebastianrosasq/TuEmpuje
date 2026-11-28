package pe.tuempuje.app.ui

/** Formats the compensation declared in an opportunity; it is not a payment flow. */
internal fun compensationText(amount: String, unit: String): String? {
    val normalized = amount.trim().replace(',', '.')
    val value = normalized.toBigDecimalOrNull()?.takeIf { it >= java.math.BigDecimal.ONE && it.scale() <= 2 && it < java.math.BigDecimal("1000000") }
    val allowed = setOf("Por hora", "Por día", "Por tarea", "Por mes")
    return value?.takeIf { unit in allowed }?.let { "S/ ${it.setScale(2, java.math.RoundingMode.UNNECESSARY)} · $unit" }
}

internal fun compensationForEdit(previous: String, amount: String, unit: String, previousWasStructured: Boolean, originalUnit: String): String? =
    compensationText(amount, unit) ?: previous.takeIf { amount.isBlank() && !previousWasStructured && unit == originalUnit }
