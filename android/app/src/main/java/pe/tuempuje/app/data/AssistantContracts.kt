package pe.tuempuje.app.data

import java.text.Normalizer

/**
 * Contrato de salida de Empu (Fase 4): la IA propone y la persona confirma.
 *
 * Cada respuesta del modelo pasa por [guardAssistantText] antes de mostrarse. Se retiran las
 * oraciones que introducen hechos verificables que no aparecen en lo que escribió la persona
 * (montos, horarios, fechas, porcentajes, años de experiencia) y cualquier dato de contacto.
 * Lo retirado se informa para que la persona decida si lo agrega manualmente.
 */
internal enum class InventedFact(val label: String) {
    MONEY("monto de pago"),
    SCHEDULE("horario"),
    DATE("fecha"),
    PERCENT("porcentaje"),
    YEARS("años de experiencia"),
    EMAIL("correo"),
    PHONE("teléfono"),
    URL("enlace"),
}

internal data class GuardedText(val text: String, val removed: List<InventedFact>)

/** Do not extract a positive-looking fragment from a sentence that negates it. */
internal fun wholeResumeFragment(source: String, quote: String): Boolean {
    fun normalized(value: String) = normalizedCitation(value.trim().trimStart('•', '-', '*').trim().trimEnd('.', '!', '?'))
    return source.lines().flatMap { it.split(Regex("(?<=[.!?])\\s+")) }
        .any { normalized(it) == normalized(quote) }
}

private val patterns: List<Pair<InventedFact, Regex>> = listOf(
    InventedFact.EMAIL to Regex("""[\w.+-]+@[\w-]+(\.[\w-]+)+"""),
    InventedFact.URL to Regex("""(https?://|www\.)\S+""", RegexOption.IGNORE_CASE),
    InventedFact.MONEY to Regex("""(s/\.?|us\$|\$|usd|pen)\s?\d[\d.,]*|\d[\d.,]*\s?(soles|dólares|dolares|usd|pen)\b""", RegexOption.IGNORE_CASE),
    InventedFact.SCHEDULE to Regex("""\b\d{1,2}(:\d{2})?\s?(a\.?\s?m\.?|p\.?\s?m\.?|hrs?\b|horas?\b)|\b\d{1,2}:\d{2}\b""", RegexOption.IGNORE_CASE),
    InventedFact.DATE to Regex("""\b\d{1,2}[/-]\d{1,2}([/-]\d{2,4})?\b|\b\d{1,2} de (enero|febrero|marzo|abril|mayo|junio|julio|agosto|septiembre|setiembre|octubre|noviembre|diciembre)\b""", RegexOption.IGNORE_CASE),
    InventedFact.PERCENT to Regex("""\b\d+([.,]\d+)?\s?%"""),
    InventedFact.YEARS to Regex("""\b\d+\+?\s?(años|meses)\s+de\s+experiencia""", RegexOption.IGNORE_CASE),
    InventedFact.PHONE to Regex("""(\+?51[\s-]?)?\b9\d{2}[\s-]?\d{3}[\s-]?\d{3}\b"""),
)

private val contactFacts = setOf(InventedFact.EMAIL, InventedFact.PHONE, InventedFact.URL)

private fun normalize(value: String): String =
    Normalizer.normalize(value.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").replace(Regex("\\s+"), " ")

/** Hechos verificables presentes en [output] que no figuran en [sources]. Los contactos siempre cuentan. */
internal fun inventedFacts(output: String, sources: String): List<InventedFact> {
    val source = normalize(sources)
    return patterns.flatMap { (fact, regex) ->
        regex.findAll(output).map { it.value }.filter { match ->
            fact in contactFacts || normalize(match).trim() !in source
        }.map { fact }.toList()
    }.distinct()
}

/** Retira oración por oración lo que introduce hechos no aportados por la persona. */
internal fun guardAssistantText(output: String, sources: String): GuardedText {
    if (output.isBlank()) return GuardedText("", emptyList())
    val removed = mutableListOf<InventedFact>()
    val kept = output.lines().joinToString("\n") { line ->
        line.split(Regex("""(?<=[.!?;])\s+""")).filter { sentence ->
            val found = inventedFacts(sentence, sources)
            removed += found
            found.isEmpty()
        }.joinToString(" ")
    }.lines().filterNot { it.isBlank() && false }.joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim()
    return GuardedText(kept, removed.distinct())
}

/** Aviso legible para la persona; vacío cuando no se retiró nada. */
internal fun removedFactsNotice(removed: List<InventedFact>): String =
    if (removed.isEmpty()) "" else "Empu quitó ${removed.joinToString(", ") { it.label }} porque no estaba en lo que escribiste. Agrégalo tú si corresponde."
