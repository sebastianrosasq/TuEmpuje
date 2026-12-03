package pe.tuempuje.app.ui.auth

import android.content.Context
import androidx.lifecycle.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import pe.tuempuje.app.data.ResumeLibraryRepository
import pe.tuempuje.app.profile.*

data class ResumeLibraryState(val rows: List<ResumeDraftSummary> = emptyList(), val busy: Boolean = false,
    val error: String? = null, val openVersion: String? = null)

class ResumeLibraryViewModel(private val uid: String, private val repository: ResumeLibraryRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(ResumeLibraryState())
    val state = mutableState.asStateFlow()
    fun reload() = operation { val rows = repository.list(uid); mutableState.update { it.copy(rows = rows) } }
    fun create(name: String, copyBase: Boolean, profileSeed: ResumeDraft) = operation {
        val seed = if (copyBase) repository.base(uid) ?: profileSeed else ResumeDraft()
        val id = repository.create(uid, name, seed)
        val rows = repository.list(uid)
        mutableState.update { it.copy(rows = rows, openVersion = id) }
    }
    fun rename(id: String, name: String) = operation { repository.rename(uid, id, name); val rows = repository.list(uid); mutableState.update { it.copy(rows = rows) } }
    fun delete(id: String) = operation { repository.delete(uid, id); val rows = repository.list(uid); mutableState.update { it.copy(rows = rows) } }
    fun consumeOpen() { mutableState.update { it.copy(openVersion = null) } }
    private fun operation(action: suspend () -> Unit) {
        if (state.value.busy) return
        mutableState.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try { action()
            } catch (cancelled: CancellationException) { throw cancelled
            } catch (failure: Exception) { mutableState.update { it.copy(error = (failure as? IllegalArgumentException)?.message ?: "No se pudo guardar el cambio en este dispositivo") }
            } finally { mutableState.update { it.copy(busy = false) } }
        }
    }
}

internal class ResumeLibraryFactory(private val context: Context, private val uid: String) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(ResumeLibraryViewModel::class.java))
        return ResumeLibraryViewModel(uid, ResumeLibraryRepository(context)) as T
    }
}
