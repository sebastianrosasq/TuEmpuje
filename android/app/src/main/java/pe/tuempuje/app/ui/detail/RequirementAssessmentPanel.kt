package pe.tuempuje.app.ui.detail

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import pe.tuempuje.app.data.*
import pe.tuempuje.app.domain.model.*
import pe.tuempuje.app.domain.model.Opportunity
import pe.tuempuje.app.domain.model.ApplicationProfile
import pe.tuempuje.app.domain.repository.CareerRepository
import pe.tuempuje.app.domain.repository.RequirementAssessmentGateway

internal data class RequirementAssessmentUiState(val requirements: List<Requirement> = emptyList(), val assessments: List<RequirementAssessment> = emptyList(),
    val loading: Boolean = true, val analyzing: Boolean = false, val error: String? = null)

internal class RequirementAssessmentViewModel(repository: CareerRepository, uid: String, id: String, private val gateway: RequirementAssessmentGateway) : ViewModel() {
    private val mutable = MutableStateFlow(RequirementAssessmentUiState())
    val state = mutable.asStateFlow()
    private var career = CareerProfile()
    private var generation = 0
    private var request: Job? = null
    init {
        viewModelScope.launch {
            combine(repository.observeRequirements(id), repository.observe(uid)) { requirements, data -> requirements to data }
                .catch { mutable.value = RequirementAssessmentUiState(loading = false, error = "No se pudo cargar tu perfil o los criterios. Puedes revisar las condiciones y continuar manualmente") }
                .collect { (requirements, data) ->
                    request?.cancel(); generation++; career = data
                    val confirmed = requirements.filter { it.confirmedByPublisher }
                    mutable.value = RequirementAssessmentUiState(confirmed, assessRequirementsLocally(confirmed, data), loading = false)
                }
        }
    }
    fun assess() {
        if (mutable.value.loading || mutable.value.analyzing || mutable.value.requirements.isEmpty()) return
        val revision = generation; val requirements = mutable.value.requirements; val sources = careerAssessmentSources(career)
        request = viewModelScope.launch {
            mutable.update { it.copy(analyzing = true, error = null) }
            try {
                val response = gateway.assessRequirements(requirements, sources)
                if (revision == generation) mutable.update { it.copy(analyzing = false, assessments = response) }
            } catch (e: kotlinx.coroutines.TimeoutCancellationException) { if (revision == generation) mutable.update { it.copy(analyzing = false, error = "Empu tardó demasiado. Puedes revisar los criterios manualmente") } }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { if (revision == generation) mutable.update { it.copy(analyzing = false, error = assistantErrorMessage(e)) } }
        }
    }
}

@Composable
internal fun RequirementAssessmentPanel(services: FirebaseServices?, opportunity: Opportunity, profile: ApplicationProfile) {
    val uid = services?.auth?.currentUser?.takeUnless { it.isAnonymous }?.uid ?: return
    val model: RequirementAssessmentViewModel = viewModel(key = "assessment/${opportunity.id}/$uid", factory = remember(services, opportunity.id, uid) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = RequirementAssessmentViewModel(
                FirebaseCareerRepository(services.auth, services.firestore), uid, opportunity.id, EmpuAssistant(services)) as T
        }
    })
    val state by model.state.collectAsStateWithLifecycle()
    var consent by remember { mutableStateOf(false) }
    Text("Revisa cómo encajas en esta oportunidad", style = MaterialTheme.typography.titleMedium)
    Text("La información que falta se muestra como no indicada. Esta revisión te orienta; no predice una contratación.", style = MaterialTheme.typography.bodySmall)
    structuredConditionNotes(opportunity, profile).forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
    if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
    else if (state.requirements.isEmpty() && state.error == null) Text("La oferta no tiene criterios estructurados confirmados. Revisa los requisitos escritos y consulta tus dudas con quien publica.", style = MaterialTheme.typography.bodySmall)
    state.requirements.forEach { requirement ->
        val assessment = state.assessments.firstOrNull { it.requirementId == requirement.id } ?: RequirementAssessment(requirement.id)
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${if (requirement.kind == RequirementKind.MUST) "Obligatorio" else "Deseable"} · ${assessment.status.label}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(requirement.text)
                Text(assessment.note, style = MaterialTheme.typography.bodySmall)
                assessment.citations.forEach { citation -> Text("«${citation.quote}» · ${when (citation.origin) { "CONFIRMED" -> "experiencia con cierre confirmado; detalles declarados"; "CONFIRMATION" -> "del registro de cierre"; "CV", "CV_TEXT" -> "de tu CV"; "JOURNAL" -> "de tu bitácora"; "REFERENCE" -> "de una referencia"; else -> "declarado por ti" }}", style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
    if (state.requirements.any { r -> state.assessments.firstOrNull { it.requirementId == r.id }?.status in setOf(RequirementStatus.PARTIAL, RequirementStatus.NOT_STATED, RequirementStatus.CONFLICT) }) pe.tuempuje.app.ui.components.TrainingResources()
    if (state.requirements.isNotEmpty()) {
        Text("Al continuar, Empu recibe solo estos criterios y las evidencias profesionales de tu perfil, con minimización de datos personales. Se revisan hasta 48 fragmentos completos; si falta respaldo, el resultado será no indicado.", style = MaterialTheme.typography.bodySmall)
        OutlinedButton(onClick = { consent = true }, enabled = !state.loading && !state.analyzing, modifier = Modifier.fillMaxWidth()) { Text(if (state.analyzing) "Relacionando evidencias…" else "Revisar evidencias con Empu") }
    }
    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
    if (consent) AlertDialog(onDismissRequest = { consent = false }, title = { Text("Revisar evidencias con Empu") }, text = { Text("Se enviarán tus evidencias profesionales y los criterios a Google para proponer relaciones con citas. Revisa el resultado; no se compartirá con la empresa ni se enviará una postulación.") },
        confirmButton = { TextButton(onClick = { consent = false; model.assess() }) { Text("Continuar") } }, dismissButton = { TextButton(onClick = { consent = false }) { Text("Ahora no") } })
}
