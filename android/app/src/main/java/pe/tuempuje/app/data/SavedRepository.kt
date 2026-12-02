package pe.tuempuje.app.data

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.room.withTransaction
import java.io.Closeable
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import pe.tuempuje.app.domain.model.Opportunity
import pe.tuempuje.app.widgets.SavedOpportunitiesWidget

data class SavedState(
    val account: String? = null,
    val items: List<SavedOpportunity> = emptyList(),
    val searches: List<SavedSearch> = emptyList(),
    val notes: Map<String, String> = emptyMap(),
    val hiddenIds: Set<String> = emptySet(),
    val loading: Boolean = true,
    val error: String? = null,
)

/** Account-scoped local data. Legacy payloads remain as a recovery copy. */
class SavedRepository(context: Context) : Closeable {
    private val appContext = context.applicationContext
    private val database = SavedDatabase.get(appContext)
    private val saved = database.saved()
    private val career = database.career()
    private val legacy = appContext.getSharedPreferences("apariencia", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var accountJob: Job? = null
    private val mutableState = MutableStateFlow(SavedState())
    val state: StateFlow<SavedState> = mutableState.asStateFlow()

    companion object {
        // Shared by UI and workers so a delayed migration cannot overwrite a new write.
        private val lock = Mutex()
    }

    private suspend fun migrate(account: String) {
        val marker = "migrado_datos_room_v4_$account"
        if (legacy.getBoolean(marker, false)) return
        val searches = readLegacySearches(legacy.getString("busquedas_guardadas_$account", "[]"))
        val notes = JSONObject(legacy.getString("notas_postulacion_$account", "{}") ?: "{}")
        val timestamp = System.currentTimeMillis()
        database.withTransaction {
            // Do not resurrect favorites removed after the previous migration.
            if (!legacy.getBoolean("migrado_room_$account", false)) {
                saved.migrate(legacy.getStringSet("guardados_$account", emptySet()).orEmpty()
                    .map { SavedOpportunity(account = account, id = it) })
            }
            career.migrateSearches(searches.mapIndexed { index, search ->
                SavedSearchRecord(account, search.id, search.encode(), timestamp - index)
            })
            career.migrateNotes(notes.keys().asSequence().mapNotNull { id ->
                notes.optString(id).trim().take(300).takeIf { it.isNotBlank() }
                    ?.let { ApplicationNoteRecord(account, id, it) }
            }.toList())
        }
        // Synchronous acknowledgement on IO prevents a process restart from replaying the import.
        withContext(Dispatchers.IO) {
            check(legacy.edit().putBoolean(marker, true).putBoolean("migrado_room_$account", true).commit())
        }
    }

    suspend fun readSearchesForAccount(account: String): List<SavedSearch> = lock.withLock {
        migrate(account)
        career.searches(account).mapNotNull { it.decode() }
    }

    suspend fun clearAccount(account: String) = lock.withLock {
        // Acknowledged before removal: old backups must never repopulate a deleted account.
        migrate(account)
        database.withTransaction {
            saved.clearAccount(account)
            career.clearSearches(account)
            career.clearNotes(account)
            career.clearHidden(account)
        }
        withContext(Dispatchers.IO) {
            check(legacy.edit().remove("guardados_$account").remove("busquedas_guardadas_$account")
                .remove("notas_postulacion_$account").commit())
        }
        SavedOpportunitiesWidget().updateAll(appContext)
    }

    fun selectAccount(uid: String?) {
        val account = uid ?: "invitado"
        if (state.value.account == account) return
        accountJob?.cancel()
        mutableState.value = SavedState(account = account)
        accountJob = scope.launch {
            try {
                lock.withLock { migrate(account) }
                combine(saved.observe(account), career.observeSearches(account), career.observeNotes(account), career.observeHidden(account)) { items, searches, notes, hidden ->
                    SavedState(account, items, searches.mapNotNull { it.decode() }, notes.associate { it.opportunityId to it.note }, hidden.mapTo(mutableSetOf()) { it.id }, loading = false)
                }.collect { next ->
                    if (state.value.account == account) mutableState.value = next
                }
            } catch (cancelled: CancellationException) { throw cancelled
            } catch (_: Exception) {
                if (state.value.account == account) mutableState.update { it.copy(loading = false, error = "No se pudieron cargar tus datos guardados") }
            }
        }
    }

    private fun write(widget: Boolean = false, operation: suspend (String) -> Unit) {
        val account = state.value.account ?: return
        scope.launch {
            try {
                lock.withLock { migrate(account); operation(account) }
                if (state.value.account == account) mutableState.update { it.copy(error = null) }
                if (widget) SavedOpportunitiesWidget().updateAll(appContext)
            } catch (cancelled: CancellationException) { throw cancelled
            } catch (_: Exception) {
                if (state.value.account == account) mutableState.update { it.copy(error = "No se pudieron guardar los cambios en este dispositivo") }
            }
        }
    }

    fun saveSearch(name: String, query: String, category: String, location: String, mode: String,
        onlyAvailable: Boolean, noExperience: Boolean, recentDays: Int, contractType: String = "", jornada: String = "", minimumEducation: String = "", maxExperienceMonths: Int? = null, inclusiveOnly: Boolean = false) = write { account ->
        val search = SavedSearch(UUID.randomUUID().toString(), name.trim().take(42).ifBlank { "Mi búsqueda" },
            query.trim().take(120), category, location.trim().take(100), mode, onlyAvailable, noExperience,
            recentDays.coerceIn(0, 30), lastViewedAtSeconds = System.currentTimeMillis() / 1000,
            contractType = contractType, jornada = jornada, minimumEducation = minimumEducation, maxExperienceMonths = maxExperienceMonths, inclusiveOnly = inclusiveOnly)
        database.withTransaction {
            career.saveSearch(SavedSearchRecord(account, search.id, search.encode(), System.currentTimeMillis()))
            career.trimSearches(account)
        }
    }

    fun hideOpportunity(id: String) = write { account -> career.hide(HiddenOpportunityRecord(account, id)) }
    fun restoreHidden() = write { career.clearHidden(it) }

    fun removeSavedSearch(id: String) = write { career.removeSearch(it, id) }
    private fun changeSearch(id: String, change: (SavedSearch) -> SavedSearch) = write { account ->
        val row = career.search(account, id) ?: return@write
        val search = row.decode() ?: return@write
        career.saveSearch(row.copy(payload = change(search).encode()))
    }
    fun updateSavedSearchAlert(id: String, enabled: Boolean) = changeSearch(id) { it.copy(alertEnabled = enabled) }
    fun markSavedSearchViewed(id: String, whenViewed: Long) = changeSearch(id) { it.copy(lastViewedAtSeconds = whenViewed) }

    fun saveApplicationNote(id: String, note: String) = write { account ->
        val clean = note.trim().take(300)
        if (clean.isBlank()) career.removeNote(account, id) else career.saveNote(ApplicationNoteRecord(account, id, clean))
    }
    fun toggleSaved(opportunity: Opportunity) = write(widget = true) { account ->
        if (saved.contains(account, opportunity.id)) saved.remove(account, opportunity.id)
        else saved.save(SavedOpportunity.from(account, opportunity))
    }
    fun removeSaved(id: String) = write(widget = true) { saved.remove(it, id) }
    fun refreshSaved(opportunities: List<Opportunity>) = write { account ->
        opportunities.forEach { if (saved.contains(account, it.id)) saved.save(SavedOpportunity.from(account, it)) }
    }
    override fun close() { scope.cancel() }
}
