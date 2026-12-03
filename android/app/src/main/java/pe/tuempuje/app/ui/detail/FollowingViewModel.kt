package pe.tuempuje.app.ui.detail

import androidx.compose.runtime.*
import androidx.lifecycle.*
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import pe.tuempuje.app.data.FirebaseServices

internal class FollowingRepository(private val services: FirebaseServices, private val uid: String) {
    private val collection get() = services.firestore.collection("users").document(uid).collection("following")
    fun observe() = callbackFlow {
        val listener = collection.limit(100).addSnapshotListener { snap, error ->
            if (error != null) close(error) else trySend(snap?.documents.orEmpty().associate { it.id to it.getString("name").orEmpty() })
        }; awaitClose { listener.remove() }
    }
    suspend fun toggle(id: String, name: String, followed: Boolean) {
        check(services.auth.currentUser?.uid == uid)
        if (followed) collection.document(id).delete().await()
        else collection.document(id).set(mapOf("companyId" to id, "name" to name.take(100), "createdAt" to FieldValue.serverTimestamp())).await()
    }
}
internal data class FollowingState(val companies: Map<String,String> = emptyMap(), val busy: Boolean = false, val error: String? = null)
internal class FollowingViewModel(private val repo: FollowingRepository) : ViewModel() {
    private val mutable = MutableStateFlow(FollowingState()); val state = mutable.asStateFlow()
    private var subscription: kotlinx.coroutines.Job? = null
    init { retry() }
    fun retry() { subscription?.cancel(); subscription = viewModelScope.launch {
        try { repo.observe().collect { mutable.value = mutable.value.copy(companies = it, error = null) } }
        catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (_: Exception) { mutable.value = mutable.value.copy(error = "No se pudo consultar a quién sigues") }
    } }
    fun toggle(id: String, name: String) { if (state.value.busy) return
        val followed = id in state.value.companies
        if (!followed && state.value.companies.size >= 100) { mutable.value = state.value.copy(error = "Puedes seguir hasta 100 empresas. Deja de seguir alguna para añadir otra"); return }
        mutable.value = state.value.copy(busy = true, error = null)
        viewModelScope.launch { try { repo.toggle(id, name, followed); mutable.value = mutable.value.copy(busy = false) }
            catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (_: Exception) { mutable.value = mutable.value.copy(busy = false, error = "No se confirmó el cambio. Actualiza antes de reintentar") }
        }
    }
}
@Composable
internal fun followingModel(services: FirebaseServices?, uid: String?): FollowingViewModel? {
    if (services == null || uid.isNullOrBlank() || services.auth.currentUser?.isAnonymous != false) return null
    val factory = remember(services, uid) { object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST") override fun <T: ViewModel> create(modelClass: Class<T>): T = FollowingViewModel(FollowingRepository(services, uid)) as T
    } }
    return viewModel(key = "following/$uid", factory = factory)
}
