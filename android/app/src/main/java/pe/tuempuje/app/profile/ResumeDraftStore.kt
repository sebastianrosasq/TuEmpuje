package pe.tuempuje.app.profile

import android.content.Context
import org.json.JSONObject

data class ResumeDraft(
    val style: String = ResumeStyle.CENTRADO.name,
    val goal: String = "",
    val summary: String = "",
    val skills: String = "",
    val experience: String = "",
    val education: String = "",
    val instruction: String = "",
    val languages: String = "",
    val references: String = "",
    val photoUri: String = "",
    val answers: String = "",
    val portfolio: String = "",
)

/** A local index only. The CV text stays in the draft record and never in analytics. */
data class ResumeDraftSummary(
    val opportunityId: String?,
    val goal: String,
    val updatedAtSeconds: Long,
    val versionId: String? = null, val name: String = "",
)

internal fun resumeDraftKey(uid: String, opportunityId: String?): String =
    "$uid/${if (opportunityId == null) "general" else "oferta/$opportunityId"}"

class ResumeDraftStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("cv_borradores", Context.MODE_PRIVATE)

    private fun key(uid: String, opportunityId: String?, versionId: String?) =
        if (versionId == null) resumeDraftKey(uid, opportunityId) else "$uid/version/$versionId"

    fun load(uid: String, opportunityId: String?, versionId: String? = null): ResumeDraft? {
        val raw = preferences.getString(key(uid, opportunityId, versionId), null) ?: return null
        return runCatching {
            val json = JSONObject(raw)
            val style = json.optString("style").takeIf { value -> ResumeStyle.entries.any { it.name == value } } ?: ResumeStyle.PROFESSIONAL.name
            ResumeDraft(style, json.optString("goal"), json.optString("summary"), json.optString("skills"),
                json.optString("experience"), json.optString("education"), json.optString("instruction"),
                json.optString("languages"), json.optString("references"), json.optString("photoUri"), json.optString("answers"), json.optString("portfolio"))
        }.getOrNull()
    }

    private fun jsonFor(draft: ResumeDraft): String {
        val json = JSONObject().put("style", draft.style).put("goal", draft.goal).put("summary", draft.summary)
            .put("skills", draft.skills).put("experience", draft.experience).put("education", draft.education).put("instruction", draft.instruction)
            .put("languages", draft.languages).put("references", draft.references).put("photoUri", draft.photoUri)
            .put("answers", draft.answers).put("portfolio", draft.portfolio)
        return json.toString()
    }

    fun save(uid: String, opportunityId: String?, draft: ResumeDraft, versionId: String? = null): Boolean =
        preferences.edit()
            .putString(key(uid, opportunityId, versionId), jsonFor(draft))
            .putLong("meta/${key(uid, opportunityId, versionId)}", System.currentTimeMillis() / 1000)
            .commit()

    fun saveInBackground(uid: String, opportunityId: String?, draft: ResumeDraft, versionId: String? = null) {
        preferences.edit()
            .putString(key(uid, opportunityId, versionId), jsonFor(draft))
            .putLong("meta/${key(uid, opportunityId, versionId)}", System.currentTimeMillis() / 1000)
            .apply()
    }

    fun summaries(uid: String): List<ResumeDraftSummary> = preferences.all.keys
        .filter { candidate -> candidate == resumeDraftKey(uid, null) || candidate.startsWith("$uid/oferta/") || candidate.startsWith("$uid/version/") }
        .mapNotNull { candidate ->
            val opportunityId = candidate.substringAfter("$uid/oferta/", "").ifBlank { null }
            val versionId = candidate.substringAfter("$uid/version/", "").ifBlank { null }
            val draft = load(uid, opportunityId, versionId) ?: return@mapNotNull null
            ResumeDraftSummary(opportunityId, draft.goal, preferences.getLong("meta/$candidate", 0L), versionId,
                if (versionId == null) (if (opportunityId == null) "Mi CV base" else draft.goal.ifBlank { "CV para una oportunidad" }) else versionName(uid, versionId))
        }.sortedByDescending { it.updatedAtSeconds }

    fun versionName(uid: String, versionId: String): String = preferences.getString("name/$uid/version/$versionId", null).orEmpty().ifBlank { "Mi CV" }

    fun createVersion(uid: String, name: String, seed: ResumeDraft): String {
        require(name.trim().length in 2..60) { "Usa un nombre de 2 a 60 caracteres" }
        require(summaries(uid).count { it.versionId != null } < 20) { "Puedes mantener hasta 20 versiones; elimina una que ya no uses" }
        val id = java.util.UUID.randomUUID().toString()
        val record = key(uid, null, id)
        check(preferences.edit().putString(record, jsonFor(seed)).putString("name/$record", name.trim())
            .putLong("meta/$record", System.currentTimeMillis() / 1000).commit())
        return id
    }
    fun renameVersion(uid: String, id: String, name: String) {
        require(name.trim().length in 2..60 && load(uid, null, id) != null)
        check(preferences.edit().putString("name/${key(uid, null, id)}", name.trim()).commit())
    }
    fun deleteVersion(uid: String, id: String) {
        val record = key(uid, null, id)
        check(preferences.edit().remove(record).remove("name/$record").remove("meta/$record").remove("pdf/$record").commit())
    }

    fun clearAccount(uid: String) {
        val editor = preferences.edit()
        preferences.all.keys.filter { it.startsWith("$uid/") || it.startsWith("pdf/$uid/") || it.startsWith("meta/$uid/") || it.startsWith("name/$uid/") }.forEach(editor::remove)
        editor.apply()
    }

    fun savePdfUri(uid: String, opportunityId: String?, uri: String, versionId: String? = null): Boolean =
        preferences.edit().putString("pdf/${key(uid, opportunityId, versionId)}", uri).commit()

    fun loadPdfUri(uid: String, opportunityId: String?, versionId: String? = null): String? =
        preferences.getString("pdf/${key(uid, opportunityId, versionId)}", null)
}
