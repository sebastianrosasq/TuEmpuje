package pe.tuempuje.app.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "saved_searches", primaryKeys = ["account", "id"])
data class SavedSearchRecord(val account: String, val id: String, val payload: String, val savedAt: Long)

@Entity(tableName = "application_notes", primaryKeys = ["account", "opportunityId"])
data class ApplicationNoteRecord(val account: String, val opportunityId: String, val note: String)

@Entity(tableName = "hidden_opportunities", primaryKeys = ["account", "id"])
data class HiddenOpportunityRecord(val account: String, val id: String)

@Dao
interface SavedCareerDao {
    @Query("SELECT * FROM hidden_opportunities WHERE account = :account") fun observeHidden(account: String): Flow<List<HiddenOpportunityRecord>>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun hide(row: HiddenOpportunityRecord)
    @Query("DELETE FROM hidden_opportunities WHERE account = :account") suspend fun clearHidden(account: String)

    @Query("DELETE FROM saved_searches WHERE account = :account")
    suspend fun clearSearches(account: String)
    @Query("DELETE FROM application_notes WHERE account = :account")
    suspend fun clearNotes(account: String)
    @Query("SELECT * FROM saved_searches WHERE account = :account ORDER BY savedAt DESC, id DESC LIMIT 8")
    suspend fun searches(account: String): List<SavedSearchRecord>
    @Query("SELECT * FROM saved_searches WHERE account = :account ORDER BY savedAt DESC, id DESC LIMIT 8")
    fun observeSearches(account: String): Flow<List<SavedSearchRecord>>
    @Query("SELECT * FROM application_notes WHERE account = :account")
    fun observeNotes(account: String): Flow<List<ApplicationNoteRecord>>
    @Query("SELECT * FROM saved_searches WHERE account = :account AND id = :id LIMIT 1")
    suspend fun search(account: String, id: String): SavedSearchRecord?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun saveSearch(row: SavedSearchRecord)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun migrateSearches(rows: List<SavedSearchRecord>)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun migrateNotes(rows: List<ApplicationNoteRecord>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun saveNote(row: ApplicationNoteRecord)
    @Query("DELETE FROM saved_searches WHERE account = :account AND id = :id") suspend fun removeSearch(account: String, id: String)
    @Query("DELETE FROM application_notes WHERE account = :account AND opportunityId = :id") suspend fun removeNote(account: String, id: String)
    @Query("DELETE FROM saved_searches WHERE account = :account AND id NOT IN (SELECT id FROM saved_searches WHERE account = :account ORDER BY savedAt DESC, id DESC LIMIT 8)")
    suspend fun trimSearches(account: String)
}

internal fun SavedSearch.encode(): String = JSONObject().put("id", id).put("name", name).put("query", query).put("category", category)
    .put("location", location).put("mode", mode).put("onlyAvailable", onlyAvailable).put("noExperience", noExperience)
    .put("inclusiveOnly", inclusiveOnly).put("contractType", contractType).put("jornada", jornada).put("minimumEducation", minimumEducation).put("maxExperienceMonths", maxExperienceMonths)
    .put("recentDays", recentDays).put("alertEnabled", alertEnabled).put("lastViewedAtSeconds", lastViewedAtSeconds).toString()

internal fun decodeSavedSearch(value: JSONObject): SavedSearch? {
    val id = value.optString("id").takeIf { it.isNotBlank() } ?: return null
    val name = value.optString("name").trim().take(42).takeIf { it.isNotBlank() } ?: return null
    return SavedSearch(id, name, value.optString("query").take(120), value.optString("category", "Todas"), value.optString("location").take(100),
        value.optString("mode"), value.optBoolean("onlyAvailable"), value.optBoolean("noExperience"), value.optInt("recentDays").coerceIn(0, 30),
        value.optBoolean("alertEnabled", true), value.optLong("lastViewedAtSeconds", 0L), value.optString("contractType"), value.optString("jornada"), value.optString("minimumEducation"),
        if (value.has("maxExperienceMonths") && !value.isNull("maxExperienceMonths")) value.optInt("maxExperienceMonths").coerceIn(0, 600) else null, value.optBoolean("inclusiveOnly"))
}

internal fun SavedSearchRecord.decode(): SavedSearch? = runCatching { decodeSavedSearch(JSONObject(payload))?.copy(id = id) }.getOrNull()

internal fun readLegacySearches(raw: String?): List<SavedSearch> = runCatching {
    val array = JSONArray(raw ?: "[]")
    (0 until array.length()).mapNotNull { index -> array.optJSONObject(index)?.let(::decodeSavedSearch) }.take(8)
}.getOrDefault(emptyList())
