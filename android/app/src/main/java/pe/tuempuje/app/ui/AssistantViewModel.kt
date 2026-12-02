package pe.tuempuje.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import pe.tuempuje.app.data.AssistantGateway
import pe.tuempuje.app.data.OpportunityDraft
import pe.tuempuje.app.data.ResumeSuggestion
import pe.tuempuje.app.data.assistantErrorMessage

sealed interface AssistantUiState {
    data object Idle : AssistantUiState
    data object Loading : AssistantUiState
    data class Success(val result: AssistantResult) : AssistantUiState
    data class Error(val message: String) : AssistantUiState
}

sealed interface AssistantResult {
    data class Opportunity(val draft: OpportunityDraft) : AssistantResult
    data class Resume(val suggestion: ResumeSuggestion) : AssistantResult
}

sealed interface AssistantEvent {
    data class DraftOpportunity(
        val input: String,
        val noExperienceRequired: Boolean?,
        val category: String,
        val taskDetails: String,
    ) : AssistantEvent

    data class DraftResume(
        val goal: String,
        val skills: String,
        val experience: String,
        val education: String,
        val instruction: String,
        val opportunityRequirements: String,
        val answers: String,
    ) : AssistantEvent

    data class ReviewResumePdf(
        val pdf: ByteArray,
        val opportunityRequirements: String,
    ) : AssistantEvent

    data object Clear : AssistantEvent
}

class AssistantViewModel(private val assistant: AssistantGateway?) : ViewModel() {
    private val _uiState = MutableStateFlow<AssistantUiState>(AssistantUiState.Idle)
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()
    private var request: Job? = null

    fun onEvent(event: AssistantEvent) {
        if (event is AssistantEvent.Clear) {
            request?.cancel()
            request = null
            _uiState.value = AssistantUiState.Idle
            return
        }

        request?.cancel()
        _uiState.value = AssistantUiState.Loading
        request = viewModelScope.launch {
            val gateway = assistant
            if (gateway == null) {
                _uiState.value = AssistantUiState.Error("Empu necesita conexión al servicio de IA. Puedes continuar manualmente")
                return@launch
            }
            try {
                val result = when (event) {
                    is AssistantEvent.DraftOpportunity -> AssistantResult.Opportunity(
                        gateway.draftOpportunity(event.input, event.noExperienceRequired, event.category, event.taskDetails),
                    )
                    is AssistantEvent.DraftResume -> AssistantResult.Resume(
                        gateway.draftResume(
                            event.goal,
                            event.skills,
                            event.experience,
                            event.education,
                            event.instruction,
                            event.opportunityRequirements,
                            event.answers,
                        ),
                    )
                    is AssistantEvent.ReviewResumePdf -> AssistantResult.Resume(
                        gateway.reviewResumePdf(event.pdf, event.opportunityRequirements),
                    )
                    AssistantEvent.Clear -> return@launch
                }
                _uiState.value = AssistantUiState.Success(result)
            } catch (_: TimeoutCancellationException) {
                _uiState.value = AssistantUiState.Error(
                    if (event is AssistantEvent.DraftOpportunity) {
                        "La respuesta tardó demasiado. Inténtalo otra vez o usa el formulario manual"
                    } else {
                        "La respuesta tardó demasiado. Puedes continuar manualmente"
                    },
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: IllegalArgumentException) {
                _uiState.value = AssistantUiState.Error(
                    if (event is AssistantEvent.ReviewResumePdf) error.message ?: "Selecciona un PDF válido"
                    else assistantErrorMessage(error),
                )
            } catch (error: Exception) {
                _uiState.value = AssistantUiState.Error(assistantErrorMessage(error))
            }
        }
    }
}

class AssistantViewModelFactory(private val assistant: AssistantGateway?) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(AssistantViewModel::class.java))
        return AssistantViewModel(assistant) as T
    }
}
