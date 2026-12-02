package pe.tuempuje.app.ui.auth

import androidx.lifecycle.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import pe.tuempuje.app.data.CompanyVerificationRepository
import pe.tuempuje.app.data.FirebaseServices

data class CompanyVerificationState(val status: String? = null, val organization: String? = null,
    val busy: Boolean = false, val error: String? = null)

class CompanyVerificationViewModel(private val repository: CompanyVerificationRepository, private val uid: String, private val own: Boolean) : ViewModel() {
    private val mutableState = MutableStateFlow(CompanyVerificationState())
    val state = mutableState.asStateFlow()
    private val listener = repository.observe(uid, own) { status, organization, failure ->
        mutableState.update { it.copy(status = status, organization = organization,
            error = if (failure == null) null else "No se pudo consultar la verificación") }
    }
    fun submit(kind: String, value: String) {
        if (!own || state.value.busy) return
        mutableState.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try { repository.request(uid, kind, value)
            } catch (cancelled: CancellationException) { throw cancelled
            } catch (failure: Exception) {
                mutableState.update { it.copy(error = (failure as? IllegalArgumentException)?.message ?: "No se pudo solicitar la revisión") }
            } finally { mutableState.update { it.copy(busy = false) } }
        }
    }
    override fun onCleared() { listener.remove() }
}

internal class CompanyVerificationFactory(private val services: FirebaseServices, private val uid: String, private val own: Boolean) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(CompanyVerificationViewModel::class.java))
        return CompanyVerificationViewModel(CompanyVerificationRepository(services.auth, services.firestore), uid, own) as T
    }
}
