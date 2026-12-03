package pe.tuempuje.app.ui.auth

import androidx.lifecycle.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import pe.tuempuje.app.data.*
import pe.tuempuje.app.domain.model.*
import java.util.UUID

data class CareerDetailsState(val details: CareerDetails = CareerDetails(), val loading: Boolean = true, val saving: Boolean = false, val error: String? = null, val message: String? = null)
internal interface LocalProfilePhotoStore {
    fun rememberPhoto(uid: String, uri: String)
    fun rememberPending(uid: String, path: String)
}

internal class AndroidProfilePhotoStore(context: android.content.Context) : LocalProfilePhotoStore {
    private val visual = context.applicationContext.getSharedPreferences("perfil_visual", android.content.Context.MODE_PRIVATE)
    private val pending = context.applicationContext.getSharedPreferences("pending_profile_photos", android.content.Context.MODE_PRIVATE)
    override fun rememberPhoto(uid: String, uri: String) { visual.edit().putString("photo/$uid", uri).apply() }
    override fun rememberPending(uid: String, path: String) {
        pending.edit().putStringSet(uid, pending.getStringSet(uid, emptySet()).orEmpty().toSet() + path).apply()
    }
}

internal class CareerDetailsViewModel(private val uid: String, private val repository: CareerDetailsRepository, private val photos: SupabaseProfilePhotos, private val localPhotos: LocalProfilePhotoStore) : ViewModel() {
    private val mutableState = MutableStateFlow(CareerDetailsState())
    val state = mutableState.asStateFlow()
    private var observation: kotlinx.coroutines.Job? = null
    init { reload() }
    fun reload() {
        observation?.cancel()
        observation = viewModelScope.launch {
            try { repository.observe(uid).collect { value -> mutableState.update { it.copy(details = value, loading = false, error = null) } }
            } catch (cancelled: CancellationException) { throw cancelled
            } catch (_: Exception) { mutableState.update { it.copy(loading = false, error = "No se pudieron cargar idiomas, certificados y enlaces") } }
        }
    }
    fun uploadPhoto(uri: android.net.Uri) {
        if (state.value.saving) return
        mutableState.update { it.copy(saving = true, error = null) }
        val previous = state.value.details.photoPath
        viewModelScope.launch {
            var uploaded: String? = null
            try {
                val path = photos.upload(uid, uri)
                uploaded = path
                withTimeout(15_000) { repository.change(uid) { it.copy(photoPath = path) } }
                photos.markCommitted(uid, path)
                localPhotos.rememberPhoto(uid, uri.toString())
                if (previous.isNotBlank() && previous != path) {
                    photos.markPending(uid, previous)
                    try { photos.delete(uid, previous); photos.markCommitted(uid, previous)
                    } catch (cancelled: CancellationException) { throw cancelled
                    } catch (_: Exception) { /* Pending cleanup retains this obsolete path. */ }
                }
                mutableState.update { it.copy(message = "Foto privada sincronizada") }
            } catch (failure: kotlinx.coroutines.CancellationException) {
                if (failure !is TimeoutCancellationException) throw failure
                uploaded?.let { rememberUnconfirmedPhoto(it) }
                mutableState.update { it.copy(error = "No se confirmó el guardado de la foto. Revisa tu perfil antes de reintentar") }
            } catch (failure: Exception) {
                uploaded?.let { rememberUnconfirmedPhoto(it) }
                mutableState.update { it.copy(error = (failure as? IllegalArgumentException)?.message ?: "No se pudo guardar la foto. La imagen local se conserva") }
            } finally { mutableState.update { it.copy(saving = false) } }
        }
    }
    private fun rememberUnconfirmedPhoto(path: String) {
        localPhotos.rememberPending(uid, path)
    }
    fun useCloudPhoto() {
        val path = state.value.details.photoPath.takeIf { it.isNotBlank() } ?: return
        if (state.value.saving) return
        mutableState.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            try {
                val local = photos.download(uid, path)
                localPhotos.rememberPhoto(uid, local)
                mutableState.update { it.copy(message = "Foto disponible en este dispositivo") }
            } catch (cancelled: CancellationException) { throw cancelled
            } catch (_: Exception) { mutableState.update { it.copy(error = "No se pudo descargar la foto privada") }
            } finally { mutableState.update { it.copy(saving = false) } }
        }
    }
    fun save(kind: String, id: String?, name: String, extra: String, year: String, url: String) {
        val key = id ?: UUID.randomUUID().toString()
        change { current -> when (kind) {
            "language" -> current.copy(languages = current.languages.filterNot { it.id == key } + CareerLanguage(key, name.trim(), extra))
            "certification" -> current.copy(certifications = current.certifications.filterNot { it.id == key } + CareerCertification(key, name.trim(), extra.trim(), year.trim(), url.trim()))
            "link" -> current.copy(links = current.links.filterNot { it.id == key } + CareerLink(key, name.trim(), url.trim()))
            else -> error("Tipo de dato no válido")
        } }
    }
    fun remove(kind: String, id: String) = change { current -> when (kind) {
        "language" -> current.copy(languages = current.languages.filterNot { it.id == id })
        "certification" -> current.copy(certifications = current.certifications.filterNot { it.id == id })
        "link" -> current.copy(links = current.links.filterNot { it.id == id })
        else -> current
    } }
    private fun change(transform: (CareerDetails) -> CareerDetails) {
        if (state.value.saving || state.value.loading) return
        mutableState.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            try { withTimeout(15_000) { repository.change(uid, transform) }
            } catch (_: TimeoutCancellationException) { mutableState.update { it.copy(error = "No se confirmó el cambio. Revisa los datos antes de reintentar") }
            } catch (cancelled: CancellationException) { throw cancelled
            } catch (failure: Exception) { mutableState.update { it.copy(error = (failure as? IllegalArgumentException)?.message ?: "No se pudo guardar el cambio") }
            } finally { mutableState.update { it.copy(saving = false) } }
        }
    }
}
internal class CareerDetailsFactory(private val services: FirebaseServices, private val uid: String, private val context: android.content.Context) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(CareerDetailsViewModel::class.java))
        return CareerDetailsViewModel(uid, CareerDetailsRepository(services), SupabaseProfilePhotos(services, context), AndroidProfilePhotoStore(context)) as T
    }
}
