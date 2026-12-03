package pe.tuempuje.app.data

import android.content.Context
import org.json.JSONObject
import java.security.MessageDigest

/** Local preparation only. Never stores a CV, approval, or the final send token. */
internal class ApplicationDraftStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("application_drafts", Context.MODE_PRIVATE)
    private fun key(uid: String, opportunityId: String): String = MessageDigest.getInstance("SHA-256")
        .digest("$uid/$opportunityId".toByteArray()).joinToString("") { "%02x".format(it) }

    data class Draft(val presentation: String, val answers: Map<String, String>)

    fun load(uid: String, opportunityId: String): Draft? = runCatching {
        val raw = prefs.getString(key(uid, opportunityId), null) ?: return null
        val json = JSONObject(raw)
        if (json.optInt("version") != 1) return null
        val answers = json.optJSONObject("answers") ?: JSONObject()
        Draft(json.optString("presentation").take(1200), answers.keys().asSequence().take(20)
            .associateWith { answers.optString(it).take(500) })
    }.getOrNull()

    fun save(uid: String, opportunityId: String, draft: Draft) {
        val answers = JSONObject()
        draft.answers.entries.take(20).forEach { (id, value) -> answers.put(id, value.take(500)) }
        val json = JSONObject().put("version", 1).put("presentation", draft.presentation.take(1200)).put("answers", answers)
        prefs.edit().putString(key(uid, opportunityId), json.toString()).apply()
    }

    fun clear(uid: String, opportunityId: String) { prefs.edit().remove(key(uid, opportunityId)).apply() }
}
