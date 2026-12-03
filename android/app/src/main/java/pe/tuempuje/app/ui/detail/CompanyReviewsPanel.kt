package pe.tuempuje.app.ui.detail

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.*
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import pe.tuempuje.app.data.*
import pe.tuempuje.app.domain.model.Opportunity
import java.util.Locale

internal data class ReviewState(val summary: CompanyReviewSummary? = null, val submitted: Boolean = false, val busy: Boolean = false, val message: String? = null)
internal class CompanyReviewViewModel(private val repository: CompanyReviewsRepository, private val jobId: String, private val uid: String?, private val eligible: Boolean) : ViewModel() {
    private val mutable = MutableStateFlow(ReviewState(busy = true)); val state = mutable.asStateFlow()
    init { refresh() }
    fun refresh() { viewModelScope.launch { try {
        val summary = repository.summary(); val exists = if (eligible && uid != null) repository.exists(jobId, uid) else false
        mutable.value = ReviewState(summary, exists)
    } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { mutable.value = mutable.value.copy(busy = false, message = "No se pudieron consultar las valoraciones") } } }
    fun submit(ratings: List<Int>) { if (!eligible || uid == null || state.value.busy || state.value.submitted) return
        mutable.value = state.value.copy(busy = true, message = null)
        viewModelScope.launch { try {
            repository.submit(jobId, uid, ratings)
            mutable.value = mutable.value.copy(submitted = true, busy = false, message = "Tu valoración fue registrada")
            refresh()
        } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { mutable.value = mutable.value.copy(busy = false, message = "No se confirmó la valoración. Actualiza antes de volver a enviarla") } }
    }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CompanyReviewsPanel(services: FirebaseServices, opportunity: Opportunity, uid: String?, eligible: Boolean) {
    val factory = remember(services, opportunity.id, uid, eligible) { object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST") override fun <T : ViewModel> create(modelClass: Class<T>): T = CompanyReviewViewModel(CompanyReviewsRepository(services.firestore, opportunity.ownerId), opportunity.id, uid, eligible) as T
    } }
    val vm: CompanyReviewViewModel = viewModel(key = "reviews/${opportunity.id}/$uid/$eligible", factory = factory)
    val state by vm.state.collectAsStateWithLifecycle()
    var form by remember(opportunity.id) { mutableStateOf(false) }
    var ratings by remember(opportunity.id) { mutableStateOf(listOf(0,0,0,0)) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val summary = state.summary
        Text(if (summary != null && summary.count > 0 && summary.average != null) "${String.format(Locale.forLanguageTag("es-PE"), "%.1f", summary.average)} / 5 · ${summary.count} valoraciones de trabajos confirmados" else "Todavía sin valoraciones de trabajos confirmados", style = MaterialTheme.typography.bodyMedium)
        if (eligible && !state.submitted) OutlinedButton(enabled = !state.busy, onClick = { form = !form }) { Text("Valorar mi experiencia con quien publicó") }
        if (state.submitted) Text("Ya valoraste este trabajo", style = MaterialTheme.typography.labelLarge)
        if (form && eligible && !state.submitted) {
            Text("Una valoración por trabajo. 1 = muy mala, 5 = excelente. Se publican las puntuaciones; no se incluyen tu nombre ni tu CV")
            listOf("Experiencia general", "Comunicación", "Condiciones acordadas", "Trato y respeto").forEachIndexed { index, label ->
                Text(label, style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..5).forEach { score -> FilterChip(selected = ratings[index] == score, enabled = !state.busy, onClick = { ratings = ratings.toMutableList().also { it[index] = score } }, label = { Text(score.toString()) }) }
                }
            }
            Button(enabled = ratings.all { it > 0 } && !state.busy, onClick = { vm.submit(ratings) }) { Text(if (state.busy) "Guardando…" else "Enviar valoración") }
        }
        state.message?.let { Text(it); TextButton(onClick = vm::refresh) { Text("Actualizar valoraciones") } }
    }
}
