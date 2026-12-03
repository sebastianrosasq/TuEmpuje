package pe.tuempuje.app.data

import java.text.Normalizer
import java.util.Locale
import java.security.MessageDigest
import org.json.JSONArray
import org.json.JSONObject
import pe.tuempuje.app.domain.model.*

internal fun normalizedCitation(value: String): String = Normalizer.normalize(value, Normalizer.Form.NFD)
    .replace(Regex("\\p{M}+"), "").lowercase(Locale.ROOT).replace(Regex("\\s+"), " ").trim()

internal fun validSourceCitation(source: String, quote: String): Boolean =
    quote.isNotBlank() && quote.length <= 1000 && normalizedCitation(quote).length >= 2 && normalizedCitation(quote) in normalizedCitation(source)

/** Fields are extractive: a valid quote alone cannot justify a fabricated role/company. */
internal fun decodeProfileProposal(json: JSONObject, source: String, sourceHash: String): ProfileProposal {
    fun stableId(value: String) = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    val items = mutableListOf<ProfileProposalItem>()
    var discarded = 0
    fun list(name: String) = json.optJSONArray(name) ?: JSONArray()
    fun literal(value: String, quote: String, limit: Int) = value.trim().takeIf {
        it.length <= limit && "[dato personal oculto]" !in it && (it.isBlank() || normalizedCitation(it) in normalizedCitation(quote))
    }
    fun date(value: String, quote: String): String {
        if (value.isBlank() || !validCareerMonth(value)) return ""
        val year = value.take(4)
        val month = value.takeLast(2)
        val monthName = listOf("enero", "febrero", "marzo", "abril", "mayo", "junio", "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre")[month.toInt() - 1]
        val text = normalizedCitation(quote)
        return value.takeIf { value in text || "$month/$year" in text || "$monthName $year" in text || "$monthName de $year" in text }.orEmpty()
    }
    fun evidence(value: JSONObject): Evidence? {
        val quote = value.optString("quote").trim()
        if (!validSourceCitation(source, quote)) return null
        return Evidence("source-" + stableId(sourceHash + normalizedCitation(quote)), EvidenceSource.CV_TEXT, "cv-$sourceHash", quote, sourceHash)
    }
    fun texts(values: JSONArray?, quote: String): List<String> = (0 until (values?.length() ?: 0)).mapNotNull { index ->
        literal(values!!.optString(index), quote, 500)?.takeIf { it.isNotBlank() }
    }.distinct().take(8)
    for (kind in listOf("experiences", "education", "skills")) {
        val values = list(kind)
        for (index in 0 until values.length()) {
            val value = values.optJSONObject(index)
            val evidence = value?.let(::evidence)
            if (value == null || evidence == null || index >= if (kind == "skills") 20 else 8) { discarded++; continue }
            val identity = when (kind) {
                "experiences" -> listOf(value.optString("role"), value.optString("organization"), value.optString("start"), value.optString("end"))
                "education" -> listOf(value.optString("institution"), value.optString("program"), value.optString("start"), value.optString("end"))
                else -> listOf(value.optString("name"))
            }.joinToString("|") { normalizedCitation(it) }
            val id = "cv-" + stableId("$sourceHash/$kind/$identity")
            val quote = evidence.quote
            val proposed = when (kind) {
                "experiences" -> {
                    val role = literal(value.optString("role"), quote, 120)?.takeIf { it.length >= 2 }
                    val organization = literal(value.optString("organization"), quote, 100)
                    if (role == null || organization == null) null else {
                        val start = date(value.optString("start"), quote)
                        val end = date(value.optString("end"), quote)
                        val current = value.optBoolean("current") && Regex("\\b(actualidad|actualmente|presente)\\b").containsMatchIn(normalizedCitation(quote))
                        val experience = Experience(id, role, organization, start, if (current) "" else end, current,
                            texts(value.optJSONArray("tasks"), quote), texts(value.optJSONArray("achievements"), quote),
                            evidenceIds = listOf(evidence.id), origin = CareerOrigin.CV, sourceId = evidence.sourceId)
                        if (experience.validationError() != null) null else ProfileProposalItem.Work(experience, evidence)
                    }
                }
                "education" -> {
                    val institution = literal(value.optString("institution"), quote, 160)?.takeIf { it.length >= 2 }
                    val program = literal(value.optString("program"), quote, 160)?.takeIf { it.length >= 2 }
                    if (institution == null || program == null) null else {
                        val status = value.optString("status").takeIf { it in setOf("Sin indicar", "En curso", "Completado", "Incompleto") && normalizedCitation(it) in normalizedCitation(quote) } ?: "Sin indicar"
                        // Missing status stays unknown, never an inferred qualification.
                        ProfileProposalItem.Study(Education(id, institution, program, status, date(value.optString("start"), quote), date(value.optString("end"), quote),
                            evidenceIds = listOf(evidence.id), origin = CareerOrigin.CV), evidence)
                    }
                }
                else -> literal(value.optString("name"), quote, 80)?.takeIf { it.length >= 2 }?.let { name ->
                    ProfileProposalItem.Ability(Skill(id, name, evidenceIds = listOf(evidence.id), origin = CareerOrigin.CV), evidence)
                }
            }
            if (proposed == null) discarded++ else items += proposed
        }
    }
    return ProfileProposal(items.distinctBy { item -> when (item) {
        is ProfileProposalItem.Work -> "work/${normalizedCitation(item.value.role)}/${normalizedCitation(item.value.organization)}/${item.value.start}"
        is ProfileProposalItem.Study -> "study/${normalizedCitation(item.value.institution)}/${normalizedCitation(item.value.program)}"
        is ProfileProposalItem.Ability -> "skill/${normalizedCitation(item.value.name)}"
    } }, discarded)
}
