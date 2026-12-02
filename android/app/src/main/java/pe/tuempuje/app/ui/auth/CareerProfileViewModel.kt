package pe.tuempuje.app.ui.auth

import androidx.lifecycle.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import pe.tuempuje.app.data.FirebaseCareerRepository
import pe.tuempuje.app.data.FirebaseServices
import pe.tuempuje.app.domain.model.CareerProfile
import pe.tuempuje.app.domain.repository.CareerRepository

data class CareerProfileState(val profile: CareerProfile = CareerProfile(), val loading: Boolean = true, val error: String? = null)

class CareerProfileViewModel(private val repository: CareerRepository, private val uid: String) : ViewModel() {
    private val mutableState = MutableStateFlow(CareerProfileState())
    val state = mutableState.asStateFlow()
    private var observation: Job? = null
    init { reload() }
    fun reload() {
        observation?.cancel()
        mutableState.update { it.copy(loading = true, error = null) }
        observation = viewModelScope.launch {
            try {
                repository.migrateLegacyProfile(uid)
                repository.observe(uid).collect { mutableState.value = CareerProfileState(profile = it, loading = false) }
            } catch (cancelled: CancellationException) { throw cancelled
            } catch (_: Exception) {
                mutableState.update { it.copy(loading = false, error = "No se pudo cargar la experiencia estructurada. Tu perfil anterior se conserva") }
            }
        }
    }
}

internal class CareerProfileFactory(private val services: FirebaseServices, private val uid: String) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(CareerProfileViewModel::class.java))
        return CareerProfileViewModel(FirebaseCareerRepository(services.auth, services.firestore), uid) as T
    }
}
