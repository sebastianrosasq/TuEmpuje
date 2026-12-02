package pe.tuempuje.app.ui.auth

import androidx.lifecycle.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import pe.tuempuje.app.data.*
import pe.tuempuje.app.domain.model.*
import pe.tuempuje.app.domain.model.Opportunity
import pe.tuempuje.app.domain.repository.CareerRepository

data class JournalExperienceState(val proposal: ProfileProposalItem.Work? = null, val loading: Boolean = false,
    val saving: Boolean = false, val error: String? = null, val cvText: String? = null)

/** Conversion has its own state, independent of the CRUD editor and its draft. */
class JournalExperienceViewModel(private val uid: String, private val assistant: EmpuAssistant, private val career: CareerRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(JournalExperienceState())
    val state = mutableState.asStateFlow()
    private var request: Job? = null
    private var selected: JournalEntry? = null
    fun propose(entry: JournalEntry) {
        if (state.value.saving) return
        request?.cancel(); selected = entry
        mutableState.value = JournalExperienceState(loading = true)
        request = viewModelScope.launch {
            try { mutableState.value = JournalExperienceState(proposal = assistant.structureJournalEntry(entry) ?: manual(entry))
            } catch (cancelled: CancellationException) { throw cancelled
            } catch (_: Exception) { mutableState.value = JournalExperienceState(proposal = manual(entry), error = "Empu no respondió. Puedes revisar esta versión con tus textos originales") }
        }
    }
    private fun manual(entry: JournalEntry): ProfileProposalItem.Work {
        val evidence = Evidence("journal-source-${entry.id}", EvidenceSource.JOURNAL, entry.id, entry.description.take(1000))
        return ProfileProposalItem.Work(Experience("journal-${entry.id}", entry.title, tasks = entry.description.chunked(500),
            evidenceIds = listOf(evidence.id), origin = CareerOrigin.JOURNAL, sourceId = entry.id), evidence)
    }
    fun useManual() {
        val entry = selected ?: return
        request?.cancel(); mutableState.value = JournalExperienceState(proposal = manual(entry))
    }
    fun confirmed(work: Opportunity) {
        if (state.value.saving) return
        request?.cancel(); selected = null
        val evidence = Evidence("work-source-${work.id}", EvidenceSource.CONFIRMATION, work.id, work.title)
        mutableState.value = JournalExperienceState(proposal = ProfileProposalItem.Work(Experience("work-${work.id}", work.title,
            organization = work.publicBusinessName.ifBlank { work.organization }.take(100), evidenceIds = listOf(evidence.id),
            origin = CareerOrigin.CONFIRMED, sourceId = work.id), evidence))
    }
    fun correct(item: ProfileProposalItem.Work) {
        val previous = state.value.proposal ?: return
        if (state.value.saving) return
        if (previous.value.origin == CareerOrigin.CONFIRMED && (item.value.role != previous.value.role || item.value.organization != previous.value.organization)) {
            mutableState.update { it.copy(error = "El cargo y la organización deben conservar el registro del trabajo confirmado") }; return
        }
        mutableState.update { it.copy(proposal = item.copy(value = item.value.copy(origin = previous.value.origin, sourceId = previous.value.sourceId)), error = null) }
    }
    fun save() {
        val item = state.value.proposal ?: return
        if (state.value.saving) return
        mutableState.update { it.copy(saving = true, error = null) }
        request = viewModelScope.launch {
            try {
                career.saveExperience(uid, item.value, listOf(item.evidence))
                val text = listOf(item.value.role, item.value.organization, selected?.period?.takeIf(String::isNotBlank)?.let { "Periodo declarado: $it" }.orEmpty(), item.value.tasks.joinToString("\n"), item.value.achievements.joinToString("\n"),
                    selected?.learning?.takeIf(String::isNotBlank)?.let { "Aprendizaje: $it" }.orEmpty(),
                    selected?.skills?.takeIf(String::isNotBlank)?.let { "Habilidades: $it" }.orEmpty()).filter(String::isNotBlank).joinToString("\n")
                mutableState.value = JournalExperienceState(cvText = text)
            } catch (cancelled: CancellationException) { throw cancelled
            } catch (_: Exception) { mutableState.update { it.copy(saving = false, error = "No se pudo guardar la experiencia. Puedes reintentar") } }
        }
    }
    fun clear() { if (!state.value.saving) { request?.cancel(); mutableState.value = JournalExperienceState() } }
}

internal class JournalExperienceFactory(private val services: FirebaseServices, private val uid: String) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(JournalExperienceViewModel::class.java))
        return JournalExperienceViewModel(uid, EmpuAssistant(services), FirebaseCareerRepository(services.auth, services.firestore)) as T
    }
}
