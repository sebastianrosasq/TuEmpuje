package pe.tuempuje.app.data

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ReportsState(
    val reports: List<ReportEntry> = emptyList(),
    val conversationReports: List<ReportEntry> = emptyList(),
    val loading: Boolean = true,
    val conversationLoading: Boolean = false,
    val error: Boolean = false,
    val conversationError: Boolean = false,
)

class ReportsViewModel(private val repository: ReportsRepository, private val uid: String, private val conversations: Boolean) : ViewModel() {
    private val mutableState = MutableStateFlow(ReportsState(conversationLoading = conversations))
    val state = mutableState.asStateFlow()
    private val listeners = mutableListOf<ListenerRegistration>()
    fun retry() {
        stop()
        mutableState.update { it.copy(loading = true, conversationLoading = conversations, error = false, conversationError = false) }
        listeners += repository.observe(uid, false) { result ->
            mutableState.update { old -> old.copy(loading = false, error = result.isFailure, reports = result.getOrNull() ?: old.reports) }
        }
        if (conversations) listeners += repository.observe(uid, true) { result ->
            mutableState.update { old -> old.copy(conversationLoading = false, conversationError = result.isFailure, conversationReports = result.getOrNull() ?: old.conversationReports) }
        }
    }
    fun stop() { listeners.forEach { it.remove() }; listeners.clear() }
    override fun onCleared() { stop() }
}

class ReportsViewModelFactory(private val repository: ReportsRepository, private val uid: String, private val conversations: Boolean) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = ReportsViewModel(repository, uid, conversations) as T
}
