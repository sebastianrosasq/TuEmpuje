package pe.tuempuje.app.domain.model

data class ResumeSource(val text: String, val pages: Int, val removedPersonalData: Int, val sourceHash: String) {
    val needsScanConsent: Boolean get() = text.count(Char::isLetterOrDigit) < 30
}

/** Minimization, not an identity detector: the person must review the resulting text. */
object ResumePrivacy {
    private val email = Regex("[\\w.+-]+@[\\w-]+(?:\\.[\\w-]+)+", RegexOption.IGNORE_CASE)
    private val phone = Regex("(?<![0-9])(?:\\+?51[ .-]*)?9[0-9]{2}[ .-]*[0-9]{3}[ .-]*[0-9]{3}(?![0-9])")
    private val document = Regex("(?<![0-9])[0-9]{8}(?![0-9])")
    private val address = Regex("(?im)^.*(?:\\bdirecci[oó]n\\b|\\bdomicilio\\b|\\bavenida\\b|\\bcalle\\b|\\bjir[oó]n\\b|\\burbanizaci[oó]n\\b|\\b(?:av|jr|urb|mz)\\.).*$")
    private val personalLine = Regex("(?im)^\\s*(?:dni|c[eé]dula|pasaporte|documento|fecha de nacimiento|estado civil)\\s*[:·-].*$")
    fun minimize(text: String, knownIdentity: List<String> = emptyList()): Pair<String, Int> {
        var removed = 0
        var clean = text
        (listOf(email, phone, document, address, personalLine) + knownIdentity.filter { it.trim().length >= 3 }
            .map { Regex(Regex.escape(it.trim()), RegexOption.IGNORE_CASE) }).forEach { pattern ->
            clean = pattern.replace(clean) { removed++; "[dato personal oculto]" }
        }
        return clean.trim() to removed
    }
}
