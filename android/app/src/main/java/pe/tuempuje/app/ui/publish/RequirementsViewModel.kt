package pe.tuempuje.app.ui.publish

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pe.tuempuje.app.data.RequirementsGateway
import pe.tuempuje.app.data.assistantErrorMessage
import pe.tuempuje.app.domain.model.*
import java.util.UUID

internal data class RequirementsUiState(val items: List<Requirement> = emptyList(), val loading: Boolean = false, val error: String? = null) {
    val pending get() = loading || items.any { !it.confirmedByPublisher }
    val text get() = items.joinToString("\n") { "${if (it.kind == RequirementKind.MUST) "Obligatorio" else "Deseable"}: ${it.text}" }
}

internal class RequirementsViewModel(private val gateway: RequirementsGateway?) : ViewModel() {
    private val mutable = MutableStateFlow(RequirementsUiState())
    val state = mutable.asStateFlow()
    private var source = ""
    private var noExperience = false
    private var job: Job? = null

    fun sourceChanged(value: String, withoutExperience: Boolean) {
        if (source == value && noExperience == withoutExperience) return
        source = value; noExperience = withoutExperience
        job?.cancel()
        mutable.update { it.copy(loading = false, error = null, items = it.items.map { item -> item.copy(confirmedByPublisher = false) }) }
    }
    fun propose() {
        if (mutable.value.loading) return
        val service = gateway ?: run { mutable.update { it.copy(error = "Puedes añadir los criterios manualmente") }; return }
        val input = source; val withoutExperience = noExperience
        job = viewModelScope.launch {
            mutable.update { it.copy(loading = true, error = null) }
            try {
                val result = service.structureRequirements(input, withoutExperience)
                mutable.value = RequirementsUiState(result, error = if (result.isEmpty()) "No se encontraron criterios explícitos. Puedes añadirlos manualmente" else null)
            } catch (e: kotlinx.coroutines.TimeoutCancellationException) { mutable.update { it.copy(loading = false, error = "Empu tardó demasiado. Reintenta o añade los criterios manualmente") } }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { mutable.update { it.copy(loading = false, error = assistantErrorMessage(e)) } }
        }
    }
    fun save(value: Requirement) {
        val error = when {
            value.text.trim().length !in 2..500 -> "Escribe entre 2 y 500 caracteres"
            noExperience && value.kind == RequirementKind.MUST && value.category == RequirementCategory.EXPERIENCE -> "La oferta indica que no exige experiencia previa"
            else -> null
        }
        if (error != null) { mutable.update { it.copy(error = error) }; return }
        mutable.update { current ->
            val rows = if (current.items.any { it.id == value.id }) current.items.map { if (it.id == value.id) value else it }
                else current.items + value.copy(id = value.id.ifBlank { UUID.randomUUID().toString() })
            when {
                rows.size > 8 -> current.copy(error = "Usa hasta ocho criterios")
                rows.sumOf { it.text.length + 15 } > 1500 -> current.copy(error = "Acorta los criterios: el conjunto admite 1500 caracteres")
                else -> current.copy(items = rows, error = null)
            }
        }
    }
    fun remove(id: String) { mutable.update { it.copy(items = it.items.filterNot { row -> row.id == id }, error = null) } }
    fun reset() { job?.cancel(); mutable.value = RequirementsUiState() }
}
