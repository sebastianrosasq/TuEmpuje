package pe.tuempuje.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import pe.tuempuje.app.data.*
import pe.tuempuje.app.ui.components.AppNotice
import java.text.SimpleDateFormat
import java.util.*

internal data class NotificationHistoryState(val items: List<NotificationEntry> = emptyList(), val loading: Boolean = true, val error: String? = null)
internal class NotificationHistoryViewModel(private val repository: NotificationHistoryRepository) : ViewModel() {
    private val mutable = MutableStateFlow(NotificationHistoryState())
    val state = mutable.asStateFlow()
    private var subscription: Job? = null
    init { retry() }
    fun retry() { subscription?.cancel(); subscription = viewModelScope.launch {
        mutable.value = mutable.value.copy(loading = true, error = null)
        try { repository.observe().collect { mutable.value = NotificationHistoryState(it, false) } }
        catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (_: Exception) { mutable.value = mutable.value.copy(loading = false, error = "No se pudo cargar el historial. Comprueba tu conexión") }
    } }
    fun read(id: String) { viewModelScope.launch {
        try { repository.read(id) }
        catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (_: Exception) { mutable.value = mutable.value.copy(error = "No se confirmó la lectura. Puedes volver a intentarlo") }
    } }
}
@Composable
internal fun NotificationHistoryScreen(services: FirebaseServices, uid: String, back: () -> Unit, open: (NotificationEntry) -> Unit) {
    val factory = remember(services, uid) { object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST") override fun <T : ViewModel> create(modelClass: Class<T>): T = NotificationHistoryViewModel(NotificationHistoryRepository(services.firestore, uid)) as T
    } }
    val model: NotificationHistoryViewModel = viewModel(key = "notifications/$uid", factory = factory)
    val state by model.state.collectAsStateWithLifecycle()
    val formatter = remember { SimpleDateFormat("d MMM · HH:mm", Locale.forLanguageTag("es-PE")) }
    LazyColumn(contentPadding = PaddingValues(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { TextButton(onClick = back) { Text("Volver") }; Text("Tus notificaciones", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold); Text("Los últimos 100 avisos de mensajes y postulaciones. Los recordatorios locales no se guardan aquí", style = MaterialTheme.typography.bodyMedium) }
        state.error?.let { item { AppNotice(it, isError = true); TextButton(onClick = model::retry) { Text("Reintentar") } } }
        if (state.loading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        if (!state.loading && state.items.isEmpty() && state.error == null) item { Text("Aún no tienes avisos. Tus próximas novedades aparecerán aquí") }
        items(state.items, key = { it.id }) { entry ->
            Surface(shape = MaterialTheme.shapes.large, color = if (entry.read) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth().clickable { model.read(entry.id); open(entry) }) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(entry.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(entry.body)
                    Text((if (!entry.read) "Sin leer · " else "") + formatter.format(Date(entry.createdAt)), style = MaterialTheme.typography.labelMedium)
                    if (!entry.read) TextButton(onClick = { model.read(entry.id) }) { Text("Marcar como leído") }
                }
            }
        }
    }
}
