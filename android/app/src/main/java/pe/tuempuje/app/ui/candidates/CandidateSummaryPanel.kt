package pe.tuempuje.app.ui.candidates

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import pe.tuempuje.app.data.EdgeServiceClient
import pe.tuempuje.app.data.FirebaseServices
import pe.tuempuje.app.domain.model.Candidate

internal data class SummaryCriterion(val id: String, val text: String)
internal data class SummaryCell(val requirementId: String, val status: String, val quotes: List<String>)
internal data class SummaryRow(val candidateId: String, val cells: List<SummaryCell>)
internal data class CandidateSummary(val criteria: List<SummaryCriterion>, val rows: List<SummaryRow>)
internal class CandidateSummaryRepository(private val edge: EdgeServiceClient) {
    suspend fun summarize(id: String, candidates: List<String>): CandidateSummary {
        val json = edge.post("summarize-candidates", JSONObject().put("opportunityId", id).put("candidateIds", JSONArray(candidates)).put("consent", true))
        val criteria = json.getJSONArray("criteria").let { rows -> (0 until rows.length()).map { index -> rows.getJSONObject(index).let { SummaryCriterion(it.getString("id"), it.getString("text")) } } }
        val values = json.getJSONArray("candidates")
        val rows = (0 until values.length()).map { index ->
            val row = values.getJSONObject(index); val cells = row.getJSONArray("cells")
            SummaryRow(row.getString("candidateId"), (0 until cells.length()).map { cellIndex ->
                val cell = cells.getJSONObject(cellIndex); val citations = cell.getJSONArray("citations")
                SummaryCell(cell.getString("requirementId"), cell.getString("status"), (0 until citations.length()).map { citations.getJSONObject(it).getString("quote") })
            })
        }
        require(criteria.size in 1..8 && rows.map { it.candidateId }.toSet() == candidates.toSet() && rows.size == candidates.size &&
            rows.all { row -> row.cells.size == criteria.size && row.cells.map { it.requirementId }.toSet() == criteria.map { it.id }.toSet() }) { "El resumen no corresponde a las candidaturas seleccionadas" }
        return CandidateSummary(criteria, rows)
    }
}
internal data class CandidateSummaryState(val selection: Set<String> = emptySet(), val busy: Boolean = false, val result: CandidateSummary? = null, val error: String? = null)
internal class CandidateSummaryViewModel(private val repository: CandidateSummaryRepository, private val jobId: String) : ViewModel() {
    private val mutable = MutableStateFlow(CandidateSummaryState())
    val state = mutable.asStateFlow()
    fun select(id: String, selected: Boolean) { if (!mutable.value.busy) mutable.update { current ->
        if (selected && current.selection.size >= 10) current.copy(error = "Selecciona hasta diez candidaturas")
        else current.copy(selection = if (selected) current.selection + id else current.selection - id, result = null, error = null)
    } }
    fun invalidate(available: Set<String>) { mutable.update { it.copy(selection = it.selection.intersect(available), result = null) } }
    fun summarize() {
        val ids = mutable.value.selection.toList()
        if (mutable.value.busy || ids.isEmpty()) return
        viewModelScope.launch {
            mutable.update { it.copy(busy = true, error = null, result = null) }
            try { val result = withTimeout(75_000) { repository.summarize(jobId, ids) }; mutable.update { it.copy(busy = false, result = result) } }
            catch (e: kotlinx.coroutines.TimeoutCancellationException) { mutable.update { it.copy(busy = false, error = "El resumen tardó demasiado. Revisa las candidaturas manualmente") } }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { mutable.update { it.copy(busy = false, error = if (e is IllegalStateException || e is IllegalArgumentException) e.message else "No se pudo preparar el resumen. Puedes continuar manualmente") } }
        }
    }
}

@Composable
internal fun CandidateSummaryPanel(services: FirebaseServices, jobId: String, candidates: List<Candidate>) {
    val uid = services.auth.currentUser?.uid ?: return
    val model: CandidateSummaryViewModel = viewModel(key = "summary/$uid/$jobId", factory = remember(services, jobId) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = CandidateSummaryViewModel(CandidateSummaryRepository(EdgeServiceClient(services)), jobId) as T
        }
    })
    val state by model.state.collectAsStateWithLifecycle()
    var open by remember { mutableStateOf(false) }; var consent by remember { mutableStateOf(false) }
    val available = candidates.filter { it.status in setOf("pending", "reviewing", "shortlisted", "interview", "selected") }
    LaunchedEffect(candidates) { model.invalidate(available.map { it.id }.toSet()) }
    if (available.isEmpty()) return
    OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) { Text("Revisar evidencias con Empu") }
    if (open) AlertDialog(onDismissRequest = { if (!state.busy) open = false }, title = { Text("Evidencias de candidaturas") }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Selecciona hasta diez. Se revisa solo información profesional ya compartida, sin nombres, fotos, edad ni notas internas. Empu no ordena ni elige personas.")
            available.forEach { person -> Row { Checkbox(person.id in state.selection, { model.select(person.id, it) }, enabled = !state.busy); Text(person.name, Modifier.padding(top = 12.dp)) } }
            if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            state.result?.let { result ->
                Text("La decisión es tuya. Revisa cada evidencia y consulta lo que no está indicado.", style = MaterialTheme.typography.bodySmall)
                result.rows.forEach { row ->
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(available.firstOrNull { it.id == row.candidateId }?.name ?: "Candidatura", style = MaterialTheme.typography.titleSmall)
                            result.criteria.forEach { criterion ->
                                val cell = row.cells.firstOrNull { it.requirementId == criterion.id }
                                Text(criterion.text)
                                Text(when (cell?.status) { "SUPPORTED" -> "Respaldo en lo declarado"; "PARTIAL" -> "Respaldo parcial"; else -> "No indicado en la información revisada" }, style = MaterialTheme.typography.labelLarge)
                                cell?.quotes?.forEach { Text("«$it»", style = MaterialTheme.typography.bodySmall) }
                            }
                        }
                    }
                }
            }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }, confirmButton = { TextButton(enabled = !state.busy && state.selection.isNotEmpty(), onClick = { consent = true }) { Text("Preparar resumen") } },
        dismissButton = { TextButton(enabled = !state.busy, onClick = { open = false }) { Text("Cerrar") } })
    if (consent) AlertDialog(onDismissRequest = { consent = false }, title = { Text("Confirmar revisión con IA") }, text = { Text("El servidor comprobará tus permisos y enviará a Google los criterios y fragmentos profesionales seleccionados. Se registra la solicitud sin guardar el contenido del CV en el historial de auditoría. Límite de diez solicitudes al día.") },
        confirmButton = { TextButton(onClick = { consent = false; model.summarize() }) { Text("Confirmar") } }, dismissButton = { TextButton(onClick = { consent = false }) { Text("Cancelar") } })
}
