package pe.tuempuje.app.ui.auth

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import pe.tuempuje.app.data.*
import pe.tuempuje.app.profile.ResumeDraftStore

data class JournalEditor(val entry: JournalEntry, val existing: Boolean, val original: JournalEntry)
data class JournalUiState(
    val entries: List<JournalEntry> = emptyList(), val loading: Boolean = true, val error: String? = null,
    val editor: JournalEditor? = null, val saving: Boolean = false, val deleteEntry: JournalEntry? = null,
    val confirmDiscard: Boolean = false, val exitRequested: Boolean = false, val hasCv: Boolean = false,
    val savedRevision: Int = 0,
)
enum class JournalField { TITLE, DESCRIPTION, SKILLS, KIND, CONTEXT, LEARNING, PERIOD }
sealed interface JournalEvent {
    data object Start : JournalEvent
    data object Stop : JournalEvent
    data object Refresh : JournalEvent
    data class Edit(val entry: JournalEntry?) : JournalEvent
    data class Change(val field: JournalField, val value: String) : JournalEvent
    data class ToggleSkill(val value: String) : JournalEvent
    data object Leave : JournalEvent
    data object ExitHandled : JournalEvent
    data object KeepEditing : JournalEvent
    data object Discard : JournalEvent
    data class RequestDelete(val entry: JournalEntry?) : JournalEvent
    data object Delete : JournalEvent
    data object Save : JournalEvent
}

class JournalViewModel(private val repository: JournalGateway, private val saved: SavedStateHandle, private val hasCv: () -> Boolean = { false }) : ViewModel() {
    private val _uiState = MutableStateFlow(JournalUiState(editor = restoreEditor()))
    val uiState = _uiState.asStateFlow()
    private var listener: JournalSubscription? = null
    private var active = false
    private var generation = 0

    fun onEvent(event: JournalEvent) {
        when (event) {
            JournalEvent.Start -> if (!active) observe()
            JournalEvent.Stop -> stop()
            JournalEvent.Refresh -> { stop(); observe() }
            is JournalEvent.Edit -> edit(event.entry)
            is JournalEvent.Change -> change(event.field, event.value)
            is JournalEvent.ToggleSkill -> toggleSkill(event.value)
            JournalEvent.Leave -> if (!_uiState.value.saving) {
                val editor = _uiState.value.editor
                if (editor == null) _uiState.update { it.copy(exitRequested = true) }
                else if (editor.entry != editor.original) _uiState.update { it.copy(confirmDiscard = true) }
                else setEditor(null)
            }
            JournalEvent.ExitHandled -> _uiState.update { it.copy(exitRequested = false) }
            JournalEvent.KeepEditing -> _uiState.update { it.copy(confirmDiscard = false) }
            JournalEvent.Discard -> if (!_uiState.value.saving) { setEditor(null); _uiState.update { it.copy(confirmDiscard = false) } }
            is JournalEvent.RequestDelete -> if (!_uiState.value.saving) _uiState.update { it.copy(deleteEntry = event.entry) }
            JournalEvent.Delete -> delete()
            JournalEvent.Save -> save()
        }
    }

    private fun observe() {
        active = true
        val epoch = ++generation
        _uiState.update { it.copy(loading = true, error = null, hasCv = hasCv()) }
        listener = repository.observe { result ->
            if (epoch == generation) result.fold(
                { rows -> _uiState.update { it.copy(entries = rows, loading = false, error = null) } },
                { _uiState.update { it.copy(loading = false, error = "No se pudo cargar tu bitácora. Revisa tu conexión") } },
            )
        }
    }

    private fun stop() { active = false; generation++; listener?.remove(); listener = null }

    private fun edit(entry: JournalEntry?) {
        val state = _uiState.value
        if (state.saving || (entry == null && (state.loading || state.error != null || state.entries.size >= 50))) return
        val value = entry ?: JournalEntry(repository.newId(), "", "", "", "Proyecto", "", "", "")
        setEditor(JournalEditor(value, entry != null, value))
        _uiState.update { it.copy(error = null) }
    }

    private fun setEditor(editor: JournalEditor?) {
        _uiState.update { it.copy(editor = editor) }
        saved["editing"] = editor != null
        if (editor != null) {
            saved["existing"] = editor.existing
            saved["entry"] = encode(editor.entry)
            saved["original"] = encode(editor.original)
        }
    }

    private fun encode(e: JournalEntry) = arrayListOf(e.id, e.title, e.description, e.skills, e.kind, e.context, e.learning, e.period)
    private fun restoreEditor(): JournalEditor? {
        if (saved.get<Boolean>("editing") != true) return null
        fun decode(key: String): JournalEntry? {
            val parts = saved.get<ArrayList<String>>(key) ?: return null
            return if (parts.size == 8) JournalEntry(parts[0], parts[1], parts[2], parts[3], parts[4], parts[5], parts[6], parts[7]) else null
        }
        val entry = decode("entry") ?: return null
        val original = decode("original") ?: return null
        return JournalEditor(entry, saved["existing"] ?: false, original)
    }

    private fun change(field: JournalField, value: String) {
        if (_uiState.value.saving) return
        val editor = _uiState.value.editor ?: return
        val entry = editor.entry
        val changed = when (field) {
            JournalField.TITLE -> entry.copy(title = value.take(100))
            JournalField.DESCRIPTION -> entry.copy(description = value.take(1500))
            JournalField.SKILLS -> entry.copy(skills = value.take(300))
            JournalField.KIND -> if (value in setOf("Proyecto", "Experiencia personal", "Voluntariado", "Trabajo")) entry.copy(kind = value) else return
            JournalField.CONTEXT -> entry.copy(context = value.take(200))
            JournalField.LEARNING -> entry.copy(learning = value.take(500))
            JournalField.PERIOD -> entry.copy(period = value.take(80))
        }
        setEditor(editor.copy(entry = changed))
    }

    private fun toggleSkill(value: String) {
        val entry = _uiState.value.editor?.entry ?: return
        val values = entry.skills.split(',').map { it.trim() }.filter { it.isNotBlank() }.toMutableList()
        if (values.any { it.equals(value, true) }) values.removeAll { it.equals(value, true) } else values += value
        val changed = values.joinToString(", ")
        if (changed.length <= 300) change(JournalField.SKILLS, changed)
    }

    private fun save() {
        val state = _uiState.value
        val editor = state.editor ?: return
        if (state.saving || editor.entry.title.trim().length < 2 || editor.entry.description.trim().length < 10) return
        val entry = editor.entry.let { it.copy(title = it.title.trim(), description = it.description.trim(), skills = it.skills.trim(), context = it.context.trim(), learning = it.learning.trim(), period = it.period.trim()) }
        _uiState.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            try {
                withTimeout(15_000) { repository.save(entry, !editor.existing) }
                setEditor(null)
                _uiState.update { it.copy(savedRevision = it.savedRevision + 1) }
            } catch (_: TimeoutCancellationException) { _uiState.update { it.copy(error = "No se confirmó el guardado. Revisa tu bitácora antes de reintentar") } }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { _uiState.update { it.copy(error = "No se pudo confirmar el guardado. Revisa tu conexión") } }
            finally { _uiState.update { it.copy(saving = false) } }
        }
    }

    private fun delete() {
        val state = _uiState.value
        val entry = state.deleteEntry ?: return
        if (state.saving) return
        _uiState.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            try {
                withTimeout(15_000) { repository.delete(entry.id) }
                _uiState.update { it.copy(deleteEntry = null) }
            } catch (_: TimeoutCancellationException) { _uiState.update { it.copy(error = "No se confirmó la eliminación. Revisa tu bitácora antes de reintentar") } }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { _uiState.update { it.copy(error = "No se pudo confirmar la eliminación. Revisa tu conexión") } }
            finally { _uiState.update { it.copy(saving = false) } }
        }
    }
    override fun onCleared() { stop(); super.onCleared() }
}

class JournalViewModelFactory(private val firestore: FirebaseFirestore, private val uid: String, context: Context) : ViewModelProvider.Factory {
    private val appContext = context.applicationContext
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        require(modelClass.isAssignableFrom(JournalViewModel::class.java))
        return JournalViewModel(JournalRepository(firestore, uid), extras.createSavedStateHandle()) { ResumeDraftStore(appContext).load(uid, null) != null } as T
    }
}
