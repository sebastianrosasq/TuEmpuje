package pe.tuempuje.app.ui

import android.content.Context
import androidx.lifecycle.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import pe.tuempuje.app.data.*
import pe.tuempuje.app.domain.model.*
import pe.tuempuje.app.domain.repository.CareerRepository

data class ResumeQualityState(val profile: CareerProfile = CareerProfile(), val pages: Int? = null,
    val source: String = "", val fragments: List<String> = emptyList(), val loading: Boolean = false, val error: String? = null)

fun interface PdfPageCounter { suspend fun count(uri: String): Int? }

internal class AndroidPdfPageCounter(context: Context) : PdfPageCounter {
    private val resolver = context.applicationContext.contentResolver
    override suspend fun count(uri: String): Int? = withContext(Dispatchers.IO) {
        try { resolver.openFileDescriptor(android.net.Uri.parse(uri), "r")?.use { file ->
            android.graphics.pdf.PdfRenderer(file).use { it.pageCount }
        } } catch (cancelled: CancellationException) { throw cancelled
        } catch (_: Exception) { null }
    }
}

class ResumeQualityViewModel(private val uid: String, career: CareerRepository, private val assistant: EmpuAssistant, private val pageCounter: PdfPageCounter) : ViewModel() {
    private val mutableState = MutableStateFlow(ResumeQualityState())
    val state = mutableState.asStateFlow()
    private var generation = 0
    private var request: Job? = null
    private var pageRequest: Job? = null
    init {
        viewModelScope.launch {
            try { career.observe(uid).collect { profile -> mutableState.update { it.copy(profile = profile) } }
            } catch (cancelled: CancellationException) { throw cancelled
            } catch (_: Exception) { /* The local text review remains usable when private structured data is unavailable. */ }
        }
    }
    fun inspectPdf(uri: String?) {
        pageRequest?.cancel(); mutableState.update { it.copy(pages = null) }
        if (uri == null) return
        pageRequest = viewModelScope.launch {
            val pages = pageCounter.count(uri)
            mutableState.update { it.copy(pages = pages) }
        }
    }
    fun organize(text: String, consent: Boolean) {
        if (!consent || text.isBlank() || state.value.loading) return
        val epoch = ++generation
        mutableState.update { it.copy(loading = true, source = text, fragments = emptyList(), error = null) }
        request = viewModelScope.launch {
            try {
                val fragments = assistant.organizeResumeSection(text)
                if (epoch == generation) mutableState.update { it.copy(fragments = fragments,
                    error = if (fragments.isEmpty()) "No encontramos una reorganización con citas suficientes. Puedes editar el texto manualmente" else null) }
            } catch (cancelled: CancellationException) { throw cancelled
            } catch (failure: Exception) { if (epoch == generation) mutableState.update { it.copy(error = assistantErrorMessage(failure)) }
            } finally { if (epoch == generation) mutableState.update { it.copy(loading = false) } }
        }
    }
    fun clear() { generation++; request?.cancel(); mutableState.update { it.copy(fragments = emptyList(), loading = false, error = null) } }
}

internal class ResumeQualityFactory(private val services: FirebaseServices, private val uid: String, private val context: Context) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(ResumeQualityViewModel::class.java))
        return ResumeQualityViewModel(uid, FirebaseCareerRepository(services.auth, services.firestore), EmpuAssistant(services), AndroidPdfPageCounter(context)) as T
    }
}
