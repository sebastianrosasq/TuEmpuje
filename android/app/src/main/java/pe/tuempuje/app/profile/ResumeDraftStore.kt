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
)

/** A local index only. The CV text stays in the draft record and never in analytics. */
data class ResumeDraftSummary(
    val opportunityId: String?,
    val goal: String,
    val updatedAtSeconds: Long,
)

internal fun resumeDraftKey(uid: String, opportunityId: String?): String =
    "$uid/${if (opportunityId == null) "general" else "oferta/$opportunityId"}"

class ResumeDraftStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("cv_borradores", Context.MODE_PRIVATE)

    fun load(uid: String, opportunityId: String?): ResumeDraft? {
        val raw = preferences.getString(resumeDraftKey(uid, opportunityId), null) ?: return null
        return runCatching {
            val json = JSONObject(raw)
            val style = json.optString("style").takeIf { value -> ResumeStyle.entries.any { it.name == value } } ?: ResumeStyle.PROFESSIONAL.name
            ResumeDraft(style, json.optString("goal"), json.optString("summary"), json.optString("skills"),
                json.optString("experience"), json.optString("education"), json.optString("instruction"),
                json.optString("languages"), json.optString("references"), json.optString("photoUri"), json.optString("answers"))
        }.getOrNull()
    }

    private fun jsonFor(draft: ResumeDraft): String {
        val json = JSONObject().put("style", draft.style).put("goal", draft.goal).put("summary", draft.summary)
            .put("skills", draft.skills).put("experience", draft.experience).put("education", draft.education).put("instruction", draft.instruction)
            .put("languages", draft.languages).put("references", draft.references).put("photoUri", draft.photoUri)
            .put("answers", draft.answers)
        return json.toString()
    }

    fun save(uid: String, opportunityId: String?, draft: ResumeDraft): Boolean =
        preferences.edit()
            .putString(resumeDraftKey(uid, opportunityId), jsonFor(draft))
            .putLong("meta/${resumeDraftKey(uid, opportunityId)}", System.currentTimeMillis() / 1000)
            .commit()

    fun saveInBackground(uid: String, opportunityId: String?, draft: ResumeDraft) {
        preferences.edit()
            .putString(resumeDraftKey(uid, opportunityId), jsonFor(draft))
            .putLong("meta/${resumeDraftKey(uid, opportunityId)}", System.currentTimeMillis() / 1000)
            .apply()
    }

    fun summaries(uid: String): List<ResumeDraftSummary> = preferences.all.keys
        .filter { key -> key == resumeDraftKey(uid, null) || key.startsWith("$uid/oferta/") }
        .mapNotNull { key ->
            val opportunityId = key.substringAfter("$uid/oferta/", missingDelimiterValue = "").ifBlank { null }
            val draft = load(uid, opportunityId) ?: return@mapNotNull null
            ResumeDraftSummary(opportunityId, draft.goal, preferences.getLong("meta/$key", 0L))
        }
        .sortedByDescending { it.updatedAtSeconds }

    fun clearAccount(uid: String) {
        val editor = preferences.edit()
        preferences.all.keys.filter { it.startsWith("$uid/") || it.startsWith("pdf/$uid/") || it.startsWith("meta/$uid/") }.forEach(editor::remove)
        editor.apply()
    }

    fun savePdfUri(uid: String, opportunityId: String?, uri: String): Boolean =
        preferences.edit().putString("pdf/${resumeDraftKey(uid, opportunityId)}", uri).commit()

    fun loadPdfUri(uid: String, opportunityId: String?): String? =
        preferences.getString("pdf/${resumeDraftKey(uid, opportunityId)}", null)
}
