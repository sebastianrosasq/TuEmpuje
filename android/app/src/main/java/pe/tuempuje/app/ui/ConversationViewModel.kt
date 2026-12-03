package pe.tuempuje.app.ui

import android.content.SharedPreferences
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import pe.tuempuje.app.data.*
import java.util.UUID

data class ConversationSession(val jobId: String, val applicantId: String, val uid: String, val ownerId: String, val opportunityStatus: String) {
    val otherUid: String get() = if (uid == applicantId) ownerId else applicantId
    val valid: Boolean get() = jobId.isNotBlank() && applicantId.isNotBlank() && uid.isNotBlank() &&
        ownerId.isNotBlank() && uid in setOf(applicantId, ownerId) && otherUid != uid
}

data class ConversationUiState(
    val messages: List<ConversationMessage> = emptyList(), val outbox: List<OutgoingMessage> = emptyList(),
    val loading: Boolean = true, val statusLoading: Boolean = true, val applicationStatus: String? = null,
    val blockedByMe: Boolean? = null, val blockedByOther: Boolean? = null, val blockError: Boolean = false,
    val statusError: String? = null, val messagesError: String? = null, val error: String? = null,
    val draft: String = "", val pendingTemplate: String? = null, val confirmBlock: Boolean = false, val blockBusy: Boolean = false,
    val reporting: Boolean = false, val reportReason: String = "Acoso o trato inapropiado", val reportDetails: String = "",
    val reportBusy: Boolean = false, val reportError: String? = null, val reportSent: Boolean = false,
    val opportunityAllowsMessages: Boolean = false,
) {
    val blockReady: Boolean get() = blockedByMe != null && blockedByOther != null
    val canSend: Boolean get() = blockReady && !blockError && blockedByMe == false && blockedByOther == false &&
        !blockBusy && !statusLoading && statusError == null && opportunityAllowsMessages &&
        applicationStatus in setOf("pending", "reviewing", "shortlisted", "interview", "selected", "completed")
}

sealed interface ConversationEvent {
    data object Start : ConversationEvent
    data object Stop : ConversationEvent
    data object Refresh : ConversationEvent
    data class Template(val text: String) : ConversationEvent
    data object ConfirmTemplate : ConversationEvent
    data object DismissTemplate : ConversationEvent
    data class Draft(val text: String) : ConversationEvent
    data class OpportunityStatus(val status: String) : ConversationEvent
    data object Send : ConversationEvent
    data class Retry(val id: String) : ConversationEvent
    data class Edit(val id: String) : ConversationEvent
    data object ShowBlock : ConversationEvent
    data object DismissBlock : ConversationEvent
    data object Block : ConversationEvent
    data object ShowReport : ConversationEvent
    data object DismissReport : ConversationEvent
    data class ReportReason(val text: String) : ConversationEvent
    data class ReportDetails(val text: String) : ConversationEvent
    data object Report : ConversationEvent
}

class ConversationViewModel(
    private val session: ConversationSession,
    private val repository: ConversationGateway,
    private val savedState: SavedStateHandle,
    private val readStore: ConversationReadStore,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ConversationUiState(
        pendingTemplate = savedState["pendingTemplate"], draft = savedState["draft"] ?: "", reportReason = savedState["reportReason"] ?: "Acoso o trato inapropiado",
        reportDetails = savedState["reportDetails"] ?: "", reportSent = savedState["reportSent"] ?: false,
        outbox = restoreOutbox(), opportunityAllowsMessages = session.valid && session.opportunityStatus in setOf("published", "closed"),
    ))
    val uiState = _uiState.asStateFlow()
    private val listeners = mutableListOf<ConversationSubscription>()
    private val sends = mutableMapOf<String, Job>()
    private var generation = 0
    private var listening = false
    private val reportId = savedState.get<String>("reportId") ?: UUID.randomUUID().toString().also { savedState["reportId"] = it }

    fun onEvent(event: ConversationEvent) {
        when (event) {
            ConversationEvent.Start -> if (!listening) observe()
            ConversationEvent.Stop -> stop()
            ConversationEvent.Refresh -> { stop(); observe() }
            is ConversationEvent.Draft -> { savedState["draft"] = event.text.take(2000); _uiState.update { it.copy(draft = event.text.take(2000)) } }
            is ConversationEvent.Template -> {
                val text = event.text.take(2000)
                if (savedState.get<String>("lastTemplate") != text) {
                    savedState["lastTemplate"] = text
                    if (_uiState.value.draft.isBlank()) onEvent(ConversationEvent.Draft(text))
                    else { savedState["pendingTemplate"] = text; _uiState.update { it.copy(pendingTemplate = text) } }
                }
            }
            ConversationEvent.ConfirmTemplate -> {
                _uiState.value.pendingTemplate?.let { onEvent(ConversationEvent.Draft(it)) }
                savedState.remove<String>("pendingTemplate"); _uiState.update { it.copy(pendingTemplate = null) }
            }
            ConversationEvent.DismissTemplate -> { savedState.remove<String>("pendingTemplate"); _uiState.update { it.copy(pendingTemplate = null) } }
            is ConversationEvent.OpportunityStatus -> _uiState.update { it.copy(opportunityAllowsMessages = session.valid && event.status in setOf("published", "closed")) }
            ConversationEvent.Send -> {
                val state = _uiState.value
                if (!state.canSend || state.draft.isBlank()) return
                val id = repository.newMessageId(session.jobId, session.applicantId)
                onEvent(ConversationEvent.Draft(""))
                deliver(id, state.draft.trim())
            }
            is ConversationEvent.Retry -> _uiState.value.outbox.firstOrNull { it.id == event.id && it.state == OutgoingState.FAILED }
                ?.takeIf { _uiState.value.canSend }?.let { deliver(it.id, it.text) }
            is ConversationEvent.Edit -> {
                val outgoing = _uiState.value.outbox.firstOrNull { it.id == event.id && it.state == OutgoingState.FAILED } ?: return
                changeOutbox { it.filterNot { row -> row.id == outgoing.id } }
                if (_uiState.value.draft.isBlank()) onEvent(ConversationEvent.Draft(outgoing.text))
            }
            ConversationEvent.ShowBlock -> _uiState.update { it.copy(confirmBlock = true) }
            ConversationEvent.DismissBlock -> if (!_uiState.value.blockBusy) _uiState.update { it.copy(confirmBlock = false) }
            ConversationEvent.Block -> changeBlock()
            ConversationEvent.ShowReport -> _uiState.update { it.copy(reporting = true, reportError = null) }
            ConversationEvent.DismissReport -> if (!_uiState.value.reportBusy) _uiState.update { it.copy(reporting = false) }
            is ConversationEvent.ReportReason -> { savedState["reportReason"] = event.text; _uiState.update { it.copy(reportReason = event.text) } }
            is ConversationEvent.ReportDetails -> { savedState["reportDetails"] = event.text.take(500); _uiState.update { it.copy(reportDetails = event.text.take(500)) } }
            ConversationEvent.Report -> report()
        }
    }

    private fun observe() {
        if (!session.valid) { _uiState.update { it.copy(loading = false, statusLoading = false, error = "Esta conversación no está disponible") }; return }
        listening = true
        val epoch = ++generation
        _uiState.update { it.copy(loading = true, statusLoading = true, statusError = null, messagesError = null, blockError = false, blockedByMe = null, blockedByOther = null) }
        listeners += repository.observeSecurity(session.jobId, session.applicantId, session.uid, session.otherUid) { mine, theirs, failure ->
            if (epoch == generation) _uiState.update { it.copy(blockedByMe = mine, blockedByOther = theirs, blockError = failure != null) }
        }
        listeners += repository.observeApplication(session.jobId, session.applicantId) { status, failure ->
            if (epoch == generation) _uiState.update { it.copy(statusLoading = false,
                applicationStatus = if (failure == null) status else it.applicationStatus,
                statusError = if (failure != null) "No se pudo consultar el estado de la postulación" else null) }
        }
        listeners += repository.observeMessages(session.jobId, session.applicantId) { rows, failure ->
            if (epoch == generation) {
                _uiState.update { it.copy(loading = false, messages = if (failure == null) rows.orEmpty() else it.messages,
                    messagesError = if (failure != null) "No se pudo cargar la conversación, revisa tu conexión" else null) }
                if (failure == null) {
                    rows?.lastOrNull()?.let { readStore.markRead(it.id) }
                    changeOutbox { pendingOutbox(rows.orEmpty(), it) }
                }
            }
        }
    }

    private fun stop() {
        ++generation
        listening = false
        listeners.forEach { it.remove() }; listeners.clear()
        _uiState.update { it.copy(blockedByMe = null, blockedByOther = null) }
    }

    private fun deliver(id: String, message: String) {
        if (sends[id]?.isActive == true) return
        changeOutbox { rows -> if (rows.any { it.id == id }) rows.withState(id, OutgoingState.SENDING) else rows + OutgoingMessage(id, message, OutgoingState.SENDING) }
        _uiState.update { it.copy(error = null) }
        sends[id] = viewModelScope.launch {
            val state = try {
                withTimeout(15_000) { repository.send(session.jobId, session.applicantId, session.uid, message, id) }
                OutgoingState.SENT
            } catch (_: TimeoutCancellationException) { OutgoingState.FAILED }
            catch (failure: CancellationException) { throw failure }
            catch (_: Exception) { OutgoingState.FAILED }
            changeOutbox { it.withState(id, state) }
        }
    }

    private fun changeOutbox(transform: (List<OutgoingMessage>) -> List<OutgoingMessage>) {
        _uiState.update { it.copy(outbox = transform(it.outbox)) }
        savedState["outbox"] = ArrayList(_uiState.value.outbox.flatMap { listOf(it.id, it.text, it.state.name) })
    }

    private fun restoreOutbox(): List<OutgoingMessage> = savedState.get<ArrayList<String>>("outbox").orEmpty().chunked(3).mapNotNull { row ->
        if (row.size != 3) null else OutgoingMessage(row[0], row[1], OutgoingState.FAILED)
    }

    private fun changeBlock() {
        val state = _uiState.value
        if (!state.blockReady || state.blockError || state.blockBusy || !session.valid) return
        val target = state.blockedByMe != true
        _uiState.update { it.copy(blockBusy = true, error = null) }
        viewModelScope.launch {
            try {
                withTimeout(15_000) { repository.setBlocked(session.jobId, session.applicantId, session.uid, target) }
                _uiState.update { it.copy(confirmBlock = false, blockedByMe = target) }
            } catch (_: TimeoutCancellationException) { _uiState.update { it.copy(error = "No se confirmó el cambio. Revisa el estado antes de intentarlo de nuevo") } }
            catch (failure: CancellationException) { throw failure }
            catch (_: Exception) { _uiState.update { it.copy(error = "No se pudo cambiar el bloqueo. Revisa tu conexión") } }
            finally { _uiState.update { it.copy(blockBusy = false) } }
        }
    }

    private fun report() {
        val state = _uiState.value
        if (!session.valid || state.reportBusy || state.reportSent || state.reportDetails.trim().length < 10) return
        _uiState.update { it.copy(reportBusy = true, reportError = null) }
        viewModelScope.launch {
            try {
                withTimeout(15_000) { repository.report(reportId, session.uid, session.jobId, session.applicantId, state.reportReason, state.reportDetails.trim()) }
                savedState["reportSent"] = true
                _uiState.update { it.copy(reportSent = true, reporting = false) }
            } catch (_: TimeoutCancellationException) { _uiState.update { it.copy(reportError = "No se confirmó el envío. Revisa tus reportes antes de intentarlo otra vez") } }
            catch (failure: CancellationException) { throw failure }
            catch (_: Exception) { _uiState.update { it.copy(reportError = "No se pudo confirmar el envío. Revisa tus reportes o inténtalo más tarde") } }
            finally { _uiState.update { it.copy(reportBusy = false) } }
        }
    }

    override fun onCleared() { stop(); super.onCleared() }
}

class ConversationViewModelFactory(
    private val firestore: FirebaseFirestore,
    private val session: ConversationSession,
    private val preferences: SharedPreferences,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        require(modelClass.isAssignableFrom(ConversationViewModel::class.java))
        return ConversationViewModel(session, ConversationRepository(firestore), extras.createSavedStateHandle(),
            ConversationReadStore { id -> preferences.edit().putString("${session.uid}/${session.jobId}/${session.applicantId}", id).apply() }) as T
    }
}
