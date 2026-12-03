package pe.tuempuje.app.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import pe.tuempuje.app.data.*
import pe.tuempuje.app.domain.model.*
import pe.tuempuje.app.domain.repository.CareerRepository
import pe.tuempuje.app.profile.ResumeTextExtractor
import pe.tuempuje.app.profile.readCvForAnalysis

fun interface ResumePdfReader { suspend fun read(uri: Uri): ByteArray }

internal class AndroidResumePdfReader(context: Context) : ResumePdfReader {
    private val resolver = context.applicationContext.contentResolver
    override suspend fun read(uri: Uri): ByteArray = withContext(Dispatchers.IO) { readCvForAnalysis(resolver, uri) }
}

data class ResumeImportState(
    val source: ResumeSource? = null, val preparing: Boolean = false, val analyzing: Boolean = false,
    val textConsent: Boolean = false, val scanConsent: Boolean = false,
    val items: List<ProfileProposalItem> = emptyList(), val accepted: Set<String> = emptySet(), val saving: Set<String> = emptySet(),
    val discarded: Int = 0, val error: String? = null, val notice: String? = null, val scannedDraft: ResumeSuggestion? = null,
    val draftReady: ResumeSuggestion? = null,
)

class ResumeImportViewModel(
    private val uid: String, private val extractor: ResumeTextExtractor,
    private val assistant: ProfileExtractionGateway, private val legacyAssistant: AssistantGateway,
    private val career: CareerRepository, private val pdfReader: ResumePdfReader,
) : ViewModel() {
    private val mutableState = MutableStateFlow(ResumeImportState())
    val state = mutableState.asStateFlow()
    private var request: Job? = null
    private var selected: Uri? = null
    private var knownIdentity: List<String> = emptyList()
    private var revision = 0
    fun cancelAnalysis() { request?.cancel(); mutableState.update { it.copy(preparing = false, analyzing = false) } }
    fun consumeDraft() { mutableState.update { it.copy(draftReady = null) } }

    fun prepare(uri: Uri, identity: List<String>) {
        if (selected == uri && (state.value.source != null || state.value.preparing)) return
        selected = uri; knownIdentity = identity.toList()
        val generation = ++revision
        request?.cancel()
        mutableState.value = ResumeImportState(preparing = true)
        request = viewModelScope.launch {
            try {
                val source = extractor.extract(uri, identity)
                if (generation == revision) mutableState.value = ResumeImportState(source = source)
            } catch (cancelled: CancellationException) { throw cancelled
            } catch (failure: Exception) {
                if (generation == revision) mutableState.value = ResumeImportState(error = if (failure is IllegalArgumentException) failure.message else "No se pudo extraer texto. Usa un PDF sin contraseña o continúa manualmente")
            }
        }
    }
    fun editSource(text: String) {
        if (state.value.analyzing || state.value.saving.isNotEmpty()) return
        mutableState.update { it.copy(source = it.source?.copy(text = text.take(60_000)), textConsent = false, scanConsent = false, scannedDraft = null, items = emptyList(), accepted = emptySet(), error = null) }
    }
    fun consentText(value: Boolean) { mutableState.update { it.copy(textConsent = value) } }
    fun consentScan(value: Boolean) { mutableState.update { it.copy(scanConsent = value) } }
    fun analyze(adult: Boolean) {
        val current = state.value
        val source = current.source ?: return
        if (!adult || !current.textConsent || source.needsScanConsent || current.analyzing || current.saving.isNotEmpty()) return
        val (clean, count) = ResumePrivacy.minimize(source.text, knownIdentity)
        if (clean != source.text) {
            mutableState.update { it.copy(source = source.copy(text = clean, removedPersonalData = source.removedPersonalData + count), textConsent = false,
                notice = "Ocultamos datos personales añadidos al texto. Revísalo y confirma otra vez") }
            return
        }
        val generation = revision
        mutableState.update { it.copy(analyzing = true, error = null, notice = null, scannedDraft = null) }
        request = viewModelScope.launch {
            try {
                val proposal = assistant.extractProfile(clean)
                if (generation == revision) mutableState.update { it.copy(items = proposal.items, discarded = proposal.discarded, accepted = emptySet(),
                    notice = if (proposal.items.isEmpty()) "No encontramos datos con citas suficientes. Puedes corregir el texto o continuar manualmente" else "Revisa cada elemento. Solo se guarda lo que aceptes") }
            } catch (cancelled: CancellationException) { throw cancelled
            } catch (failure: Exception) { if (generation == revision) mutableState.update { it.copy(error = assistantErrorMessage(failure)) }
            } finally { if (generation == revision) mutableState.update { it.copy(analyzing = false) } }
        }
    }
    fun analyzeScan(adult: Boolean, requirements: String) {
        val uri = selected ?: return
        if (!adult || !state.value.scanConsent || state.value.source?.needsScanConsent != true || state.value.analyzing) return
        val generation = revision
        mutableState.update { it.copy(analyzing = true, error = null) }
        request = viewModelScope.launch {
            try {
                val bytes = pdfReader.read(uri)
                val draft = legacyAssistant.reviewResumePdf(bytes, requirements)
                if (generation == revision) mutableState.update { it.copy(scannedDraft = draft,
                    notice = "Este borrador no tiene citas verificables. Comprueba cada hecho antes de usarlo; no se añadió al perfil estructurado") }
            } catch (cancelled: CancellationException) { throw cancelled
            } catch (failure: Exception) { if (generation == revision) mutableState.update { it.copy(error = assistantErrorMessage(failure)) }
            } finally { if (generation == revision) mutableState.update { it.copy(analyzing = false) } }
        }
    }
    fun discard(id: String) {
        if (id in state.value.saving || id in state.value.accepted) return
        mutableState.update { it.copy(items = it.items.filterNot { item -> item.id == id }) }
    }
    fun correct(item: ProfileProposalItem): Boolean {
        if (item.id in state.value.saving || item.id in state.value.accepted) return false
        val corrected = when (item) {
            is ProfileProposalItem.Work -> item.copy(value = item.value.copy(origin = CareerOrigin.DECLARED))
            is ProfileProposalItem.Study -> item.copy(value = item.value.copy(origin = CareerOrigin.DECLARED))
            is ProfileProposalItem.Ability -> item.copy(value = item.value.copy(origin = CareerOrigin.DECLARED))
        }
        val error = when (corrected) {
            is ProfileProposalItem.Work -> corrected.value.validationError()
            is ProfileProposalItem.Study -> if (corrected.value.institution.trim().length !in 2..160 || corrected.value.program.trim().length !in 2..160) "Completa institución y programa" else null
            is ProfileProposalItem.Ability -> if (corrected.value.name.trim().length !in 2..80) "Revisa el nombre de la habilidad" else null
        }
        if (error != null) { mutableState.update { it.copy(error = error) }; return false }
        mutableState.update { it.copy(items = it.items.map { previous -> if (previous.id == corrected.id) corrected else previous }, error = null) }
        return true
    }
    fun accept(id: String) {
        val current = state.value
        if (id in current.accepted || id in current.saving || current.analyzing) return
        val item = current.items.firstOrNull { it.id == id } ?: return
        val generation = revision
        mutableState.update { it.copy(saving = it.saving + id, error = null) }
        viewModelScope.launch {
            try {
                when (item) {
                    is ProfileProposalItem.Work -> career.saveExperience(uid, item.value, listOf(item.evidence))
                    is ProfileProposalItem.Study -> career.saveEducation(uid, item.value, listOf(item.evidence))
                    is ProfileProposalItem.Ability -> career.saveSkill(uid, item.value, listOf(item.evidence))
                }
                if (generation == revision) mutableState.update { it.copy(accepted = it.accepted + id) }
            } catch (cancelled: CancellationException) { throw cancelled
            } catch (_: Exception) { if (generation == revision) mutableState.update { it.copy(error = "No se pudo guardar este elemento. Sigue disponible para reintentar") }
            } finally { if (generation == revision) mutableState.update { it.copy(saving = it.saving - id) } }
        }
    }
    fun acceptedDraft(): ResumeSuggestion {
        val accepted = state.value.items.filter { it.id in state.value.accepted }
        val skills = accepted.filterIsInstance<ProfileProposalItem.Ability>().joinToString(", ") { it.value.name }
        val work = accepted.filterIsInstance<ProfileProposalItem.Work>().joinToString("\n\n") {
            listOf(it.value.role, it.value.organization, it.value.tasks.joinToString("\n"), it.value.achievements.joinToString("\n")).filter(String::isNotBlank).joinToString("\n")
        }
        val education = accepted.filterIsInstance<ProfileProposalItem.Study>().joinToString("\n\n") { "${it.value.program}\n${it.value.institution} · ${it.value.status}" }
        val shortened = skills.length > 1500 || work.length > 2500 || education.length > 1500
        return ResumeSuggestion("", skills.take(1500), work.take(2500), education.take(1500), "",
            if (shortened) "Se abreviaron los textos para el borrador; los elementos completos se conservaron en tu perfil" else "Solo contiene datos que aceptaste")
    }
    fun useAccepted() {
        if (state.value.saving.isNotEmpty() || state.value.accepted.isEmpty()) return
        val draft = acceptedDraft()
        mutableState.update { it.copy(saving = it.saving + "__profile__", error = null) }
        viewModelScope.launch {
            try {
                career.fillEmptyLegacyFields(uid, draft.skills, draft.experience, draft.education)
                mutableState.update { it.copy(draftReady = draft) }
            } catch (cancelled: CancellationException) { throw cancelled
            } catch (_: Exception) { mutableState.update { it.copy(error = "Los elementos aceptados están guardados, pero no se pudo actualizar el perfil. Reintenta para usar el borrador") }
            } finally { mutableState.update { it.copy(saving = it.saving - "__profile__") } }
        }
    }
}

internal class ResumeImportFactory(private val context: Context, private val services: FirebaseServices, private val uid: String) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(ResumeImportViewModel::class.java))
        val assistant = EmpuAssistant(services)
        return ResumeImportViewModel(uid, ResumeTextExtractor(context), assistant, assistant, FirebaseCareerRepository(services.auth, services.firestore), AndroidResumePdfReader(context)) as T
    }
}
