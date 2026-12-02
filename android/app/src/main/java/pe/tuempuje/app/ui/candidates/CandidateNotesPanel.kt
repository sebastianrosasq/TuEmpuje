package pe.tuempuje.app.ui.candidates

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import pe.tuempuje.app.data.*

internal data class CandidateNoteState(val text: String = "", val loading: Boolean = true, val dirty: Boolean = false, val saving: Boolean = false, val conflict: Boolean = false, val error: String? = null)
internal class CandidateNoteViewModel(private val repository: CandidateNotesRepository) : ViewModel() {
    private val mutable = MutableStateFlow(CandidateNoteState())
    val state = mutable.asStateFlow()
    private var latest = CandidateNote()
    private var expected = ""
    init {
        viewModelScope.launch {
            mutable.subscriptionCount.map { it > 0 }.distinctUntilChanged().collectLatest { observed ->
                if (!observed) return@collectLatest
                repository.note.catch { mutable.update { it.copy(loading = false, error = "No se pudo cargar la nota. Reabre la candidatura para reintentar") } }
                .collect { note ->
                    if (note.revision >= latest.revision) {
                        latest = note
                        if (!mutable.value.dirty) { expected = note.revision; mutable.update { it.copy(text = note.text, loading = false, error = null) } }
                        else mutable.update { it.copy(loading = false, conflict = note.revision != expected) }
                    }
                }
            }
        }
    }
    fun edit(text: String) { mutable.update { it.copy(text = text.take(2000), dirty = true, error = null) } }
    fun reload() { expected = latest.revision; mutable.value = CandidateNoteState(text = latest.text, loading = false) }
    fun save() {
        val current = mutable.value
        if (current.loading || current.saving || !current.dirty) return
        viewModelScope.launch {
            mutable.update { it.copy(saving = true, error = null) }
            try {
                val note = withTimeout(20_000) { repository.save(current.text, expected) }
                latest = note; expected = note.revision
                mutable.value = CandidateNoteState(note.text, loading = false)
            } catch (e: kotlinx.coroutines.TimeoutCancellationException) { mutable.update { it.copy(saving = false, error = "No se confirmó el guardado. Revisa la versión de la nota antes de reintentar") } }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { mutable.update { it.copy(saving = false, error = if (e is IllegalArgumentException) e.message else "No se pudo guardar la nota") } }
        }
    }
}

@Composable
internal fun CandidateNotesPanel(services: FirebaseServices, jobId: String, applicantId: String) {
    val uid = services.auth.currentUser?.uid ?: return
    val model: CandidateNoteViewModel = viewModel(key = "candidate-note/$uid/$jobId/$applicantId", factory = remember(services, jobId, applicantId) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = CandidateNoteViewModel(CandidateNotesRepository(services, jobId, applicantId)) as T
        }
    })
    val state by model.state.collectAsStateWithLifecycle()
    var reload by remember { mutableStateOf(false) }
    Text("Nota interna · privada para tu cuenta", style = MaterialTheme.typography.titleSmall)
    OutlinedTextField(state.text, model::edit, label = { Text("Observaciones sobre la candidatura") }, enabled = !state.loading && !state.saving,
        supportingText = { Text("No se envía al postulante ni a Empu") }, modifier = Modifier.fillMaxWidth(), minLines = 2, maxLines = 6)
    if (!state.loading && state.dirty) Text("Tienes cambios sin guardar", style = MaterialTheme.typography.labelSmall)
    if (state.conflict) Text("Hay una versión más reciente en otro dispositivo", style = MaterialTheme.typography.bodySmall)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = model::save, enabled = state.dirty && !state.saving && !state.loading && !state.conflict) { Text(if (state.saving) "Guardando…" else "Guardar nota") }
        if (state.conflict) TextButton(onClick = { reload = true }) { Text("Recargar versión") }
    }
    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
    if (reload) AlertDialog(onDismissRequest = { reload = false }, title = { Text("Cargar la última versión") }, text = { Text("Se reemplazarán los cambios que aún no guardaste en esta nota.") },
        confirmButton = { TextButton(onClick = { reload = false; model.reload() }) { Text("Recargar") } }, dismissButton = { TextButton(onClick = { reload = false }) { Text("Conservar mis cambios") } })
}
