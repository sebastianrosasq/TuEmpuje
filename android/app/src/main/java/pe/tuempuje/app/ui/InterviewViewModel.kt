package pe.tuempuje.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import pe.tuempuje.app.data.InterviewsRepository
import pe.tuempuje.app.domain.model.Interview

internal data class InterviewUiState(val interviews: List<Interview> = emptyList(), val loading: Boolean = true, val busy: Boolean = false,
    val error: String? = null, val editing: Boolean = false, val responding: Interview? = null)
internal class InterviewViewModel(private val repository: InterviewsRepository) : ViewModel() {
    private val mutable = MutableStateFlow(InterviewUiState())
    val state = mutable.asStateFlow()
    init { viewModelScope.launch { repository.interviews.catch { mutable.update { it.copy(loading = false, error = "No se pudo cargar la agenda. Reabre la conversación para reintentar") } }
        .collect { items -> mutable.update { it.copy(interviews = items, loading = false) } } } }
    fun edit(value: Boolean) { if (!mutable.value.busy) mutable.update { it.copy(editing = value, error = null) } }
    fun reschedule(value: Interview?) { if (!mutable.value.busy) mutable.update { it.copy(responding = value, error = null) } }
    fun propose(value: Interview) = operation { repository.propose(value); mutable.update { it.copy(editing = false) } }
    fun respond(value: Interview, accept: Boolean, note: String = "") = operation { repository.respond(value.id, accept, note); mutable.update { it.copy(responding = null) } }
    private fun operation(block: suspend () -> Unit) {
        if (mutable.value.busy) return
        viewModelScope.launch {
            mutable.update { it.copy(busy = true, error = null) }
            try { kotlinx.coroutines.withTimeout(30_000) { block() } }
            catch (e: kotlinx.coroutines.TimeoutCancellationException) { mutable.update { it.copy(error = "No se confirmó el cambio a tiempo. Revisa la agenda antes de reintentar") } }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { mutable.update { it.copy(error = if (e is IllegalArgumentException || e is IllegalStateException) e.message else "No se confirmó el cambio. Revisa la agenda antes de reintentar") } }
            finally { mutable.update { it.copy(busy = false) } }
        }
    }
}
