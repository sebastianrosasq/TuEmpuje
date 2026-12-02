package pe.tuempuje.app.ui

import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import pe.tuempuje.app.data.*
import pe.tuempuje.app.domain.model.Opportunity

data class InboxEntry(val jobId: String, val applicantId: String, val title: String, val person: String, val readOnly: Boolean,
    val lastMessage: InboxLastMessage? = null, val lastRead: String? = null) {
    val key get() = "$jobId/$applicantId"
    fun unread(uid: String) = lastMessage?.let { it.id != lastRead && it.senderId != uid } == true
}

data class InboxSources(val jobs: List<Opportunity> = emptyList(), val applications: Map<String, String> = emptyMap(), val loading: Boolean = false)
data class InboxUiState(val entries: List<InboxEntry> = emptyList(), val loading: Boolean = false, val error: String? = null)
sealed interface InboxEvent {
    data class Sources(val input: InboxSources) : InboxEvent
    data class ShowRow(val key: String) : InboxEvent
    data class HideRow(val key: String) : InboxEvent
    data object Start : InboxEvent
    data object Stop : InboxEvent
    data object Retry : InboxEvent
}

class InboxViewModel(private val uid: String, private val repository: InboxGateway?, private val reads: InboxReadStore) : ViewModel() {
    private val _uiState = MutableStateFlow(InboxUiState())
    val uiState = _uiState.asStateFlow()
    private var input = InboxSources()
    private var active = false
    private var generation = 0
    private var jobGeneration = 0
    private var previewGeneration = 0
    private val owned = mutableMapOf<String, List<InboxApplication>>()
    private val pending = mutableSetOf<String>()
    private val errors = mutableSetOf<String>()
    private val jobListeners = mutableMapOf<String, InboxSubscription>()
    private val jobEpochs = mutableMapOf<String, Int>()
    private val visible = mutableSetOf<String>()
    private val previews = mutableMapOf<String, List<InboxSubscription>>()
    private val previewEpochs = mutableMapOf<String, Int>()
    private val lastMessages = mutableMapOf<String, InboxLastMessage?>()
    private val lastReads = mutableMapOf<String, String?>()

    fun onEvent(event: InboxEvent) {
        when (event) {
            is InboxEvent.Sources -> { input = event.input; if (active) observeJobs() else rebuild() }
            InboxEvent.Start -> if (!active) { active = true; observeJobs() }
            InboxEvent.Stop -> stop()
            InboxEvent.Retry -> { stop(); active = true; observeJobs() }
            is InboxEvent.ShowRow -> { visible += event.key; attachPreview(event.key) }
            is InboxEvent.HideRow -> { visible -= event.key; detachPreview(event.key) }
        }
    }

    private fun observeJobs() {
        val desired = input.jobs.filter { it.own }.map { it.id }.toSet()
        (jobListeners.keys - desired).forEach { id -> jobEpochs.remove(id); jobListeners.remove(id)?.remove(); owned.remove(id); pending.remove(id); errors.remove(id) }
        if (uid.isNotBlank() && repository != null) {
            for (id in desired - jobListeners.keys) {
                val epoch = generation
                val jobEpoch = ++jobGeneration
                jobEpochs[id] = jobEpoch
                pending += id
                jobListeners[id] = repository.observeApplications(id) { applications, failure ->
                    if (epoch == generation && jobEpochs[id] == jobEpoch && input.jobs.any { it.id == id && it.own }) {
                        pending -= id
                        if (failure == null) { errors -= id; owned[id] = applications.orEmpty() } else errors += id
                        rebuild()
                    }
                }
            }
        }
        rebuild()
    }

    private fun rebuild() {
        val rows = if (uid.isBlank()) emptyList() else input.jobs.flatMap { job ->
            if (job.own) owned[job.id].orEmpty().map { app -> row(job, app.id, app.name, app.status) }
            else if (job.id in input.applications) listOf(row(job, uid, job.organization, input.applications.getValue(job.id)))
            else emptyList()
        }.sortedWith(compareBy({ it.title }, { it.person }))
        val keys = rows.mapTo(mutableSetOf()) { it.key }
        (previews.keys - keys).forEach(::detachPreview)
        _uiState.value = InboxUiState(rows, input.loading || pending.isNotEmpty(), if (errors.isNotEmpty()) "No se pudieron cargar todas las conversaciones, revisa tu conexión" else null)
        visible.filter { it in keys }.forEach(::attachPreview)
    }

    private fun row(job: Opportunity, applicant: String, person: String, status: String): InboxEntry {
        val key = "${job.id}/$applicant"
        return InboxEntry(job.id, applicant, job.title, person,
            job.status !in setOf("published", "closed") || status in setOf("withdrawn", "rejected", "cancelled"), lastMessages[key], lastReads[key])
    }

    private fun attachPreview(key: String) {
        if (!active || key in previews || repository == null) return
        val row = _uiState.value.entries.firstOrNull { it.key == key } ?: return
        val epoch = ++previewGeneration
        previewEpochs[key] = epoch
        // Reserve before subscribing because fake/local sources can emit synchronously.
        previews[key] = emptyList()
        val message = repository.observeLastMessage(row.jobId, row.applicantId) { value, failure ->
            if (previewEpochs[key] == epoch && failure == null) { lastMessages[key] = value; updatePreview(key) }
        }
        val read = reads.observe(row.jobId, row.applicantId) { value ->
            if (previewEpochs[key] == epoch) { lastReads[key] = value; updatePreview(key) }
        }
        previews[key] = listOf(message, read)
    }

    private fun updatePreview(key: String) {
        _uiState.update { state -> state.copy(entries = state.entries.map { if (it.key == key) it.copy(lastMessage = lastMessages[key], lastRead = lastReads[key]) else it }) }
    }
    private fun detachPreview(key: String) { previewEpochs.remove(key); previews.remove(key)?.forEach { it.remove() } }
    private fun stop() {
        active = false; generation++
        jobListeners.values.forEach { it.remove() }; jobListeners.clear(); jobEpochs.clear(); pending.clear(); errors.clear(); owned.clear()
        previews.keys.toList().forEach(::detachPreview)
    }
    override fun onCleared() { stop(); super.onCleared() }
}

class InboxViewModelFactory(private val firestore: FirebaseFirestore?, private val uid: String, private val preferences: SharedPreferences) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(InboxViewModel::class.java))
        return InboxViewModel(uid, firestore?.let(::InboxRepository), PreferencesInboxReadStore(preferences, uid)) as T
    }
}
