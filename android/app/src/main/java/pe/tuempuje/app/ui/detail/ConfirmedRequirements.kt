package pe.tuempuje.app.ui.detail

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.*
import pe.tuempuje.app.data.FirebaseCareerRepository
import pe.tuempuje.app.data.FirebaseServices
import pe.tuempuje.app.domain.model.Requirement
import pe.tuempuje.app.domain.model.RequirementKind
import pe.tuempuje.app.domain.repository.CareerRepository
import pe.tuempuje.app.ui.publish.label

internal data class ConfirmedRequirementsState(val items: List<Requirement> = emptyList(), val error: Boolean = false)
internal class ConfirmedRequirementsViewModel(repository: CareerRepository, id: String) : ViewModel() {
    val state = repository.observeRequirements(id).map { ConfirmedRequirementsState(it) }
        .catch { emit(ConfirmedRequirementsState(error = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ConfirmedRequirementsState())
}

@Composable
internal fun ConfirmedRequirements(services: FirebaseServices?, id: String) {
    if (services == null) return
    val model: ConfirmedRequirementsViewModel = viewModel(key = "requirements/$id/${services.auth.currentUser?.uid}", factory = remember(services, id) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                ConfirmedRequirementsViewModel(FirebaseCareerRepository(services.auth, services.firestore), id) as T
        }
    })
    val state by model.state.collectAsStateWithLifecycle()
    if (state.items.isNotEmpty()) {
        Text("Criterios confirmados por quien publica", style = MaterialTheme.typography.titleMedium)
        state.items.forEach { item ->
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${if (item.kind == RequirementKind.MUST) "Obligatorio" else "Deseable"} · ${item.category.label()}", style = MaterialTheme.typography.labelLarge)
                    Text(item.text)
                    if (item.evidenceExpected.isNotBlank()) Text("Puedes acreditarlo con: ${item.evidenceExpected}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
    if (state.error) Text("No se pudieron cargar los criterios adicionales. Consulta también los requisitos de la oferta.", style = MaterialTheme.typography.bodySmall)
}
