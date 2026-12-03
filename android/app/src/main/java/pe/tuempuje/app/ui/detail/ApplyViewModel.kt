package pe.tuempuje.app.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pe.tuempuje.app.data.ApplicationCvGateway
import pe.tuempuje.app.data.ApplicationCvChoice
import pe.tuempuje.app.data.ApplicationDraftStore
import pe.tuempuje.app.data.CandidacyAssistantGateway
import pe.tuempuje.app.data.CvSectionChange
import pe.tuempuje.app.data.assistantErrorMessage
import pe.tuempuje.app.domain.model.*
import pe.tuempuje.app.domain.repository.OpportunityRepository
import pe.tuempuje.app.domain.usecase.ApplyToOpportunityUseCase
import pe.tuempuje.app.profile.ResumeDraft
import java.util.UUID

internal enum class ApplyStep(val label: String) { MATCH("Encaje"), CV("Tu CV"), PRESENTATION("Presentación"), QUESTIONS("Preguntas"), AVAILABILITY("Disponibilidad"), REVIEW("Revisión") }
internal data class ApplyPending(val id: String, val step: ApplyStep, val message: String)
internal data class ApplyUiState(val step: ApplyStep = ApplyStep.MATCH, val choices: List<ApplicationCvChoice> = emptyList(), val cv: ApplicationCvChoice? = null,
    val limit: Int = 700_000, val checkingAccount: Boolean = true, val accountIssue: String? = null, val presentation: String = "", val answers: Map<String, String> = emptyMap(), val availability: Boolean = false,
    val reviewed: Boolean = false, val busy: Boolean = false, val sending: Boolean = false, val sent: Boolean = false, val error: String? = null,
    val quick: Boolean = false, val focusTarget: String = "", val focusRevision: Int = 0, val sectionChanges: List<CvSectionChange> = emptyList(), val selectedChanges: Set<String> = emptySet())

internal class ApplyViewModel(private val uid: String, val opportunity: Opportunity, val profile: ApplicationProfile,
    repository: OpportunityRepository, private val files: ApplicationCvGateway, private val assistant: CandidacyAssistantGateway,
    private val drafts: ApplicationDraftStore) : ViewModel() {
    private val mutable = MutableStateFlow(ApplyUiState())
    val state = mutable.asStateFlow()
    private val submit = ApplyToOpportunityUseCase(repository)
    private var submissionId = UUID.randomUUID().toString()
    private var request: Job? = null
    private var discardOnClose = false
    private var cvBytes: CvUpload? = null
    private var draft = ResumeDraft(goal = opportunity.title, skills = profile.skills, experience = profile.experience, education = profile.education, portfolio = profile.portfolio)
    init {
        drafts.load(uid, opportunity.id)?.let { saved ->
            mutable.update { it.copy(presentation = saved.presentation,
                answers = saved.answers.filterKeys { id -> opportunity.screeningQuestions.any { question -> question.id == id } }) }
        }
        viewModelScope.launch {
            runCatching { files.limit() }.onSuccess { limit -> mutable.update { it.copy(limit = limit) } }
            runCatching { files.available() }.onSuccess { choices -> mutable.update { it.copy(choices = choices) } }
        }
    }
    val quickEligible get() = !opportunity.cvRequired && opportunity.screeningQuestions.isEmpty() && profile.name.trim().length >= 2 && profile.skills.trim().length >= 2 && profile.availability.trim().length >= 2 && profile.district.trim().length >= 2
    fun startQuick() {
        if (quickEligible && !mutable.value.busy && !mutable.value.sending) mutable.update { it.copy(step = ApplyStep.REVIEW, quick = true) }
    }
    fun editQuick() { mutable.update { it.copy(step = ApplyStep.CV, quick = false) } }
    fun confirmQuickAndSend() {
        if (!quickEligible || !mutable.value.quick) return
        mutable.update { it.copy(availability = true, reviewed = true) }
        send()
    }
    fun back() { if (!mutable.value.busy && !mutable.value.sending) mutable.update { it.copy(step = ApplyStep.entries[(it.step.ordinal - 1).coerceAtLeast(0)], error = null) } }
    fun next() {
        if (mutable.value.busy || mutable.value.sending) return
        val s = mutable.value
        val problem = when (s.step) {
            ApplyStep.CV -> if (opportunity.cvRequired && cvBytes == null) "Esta oferta solicita un CV. Elige un PDF válido" else null
            ApplyStep.QUESTIONS -> opportunity.screeningQuestions.firstNotNullOfOrNull { it.answerError(s.answers[it.id].orEmpty()) }
            ApplyStep.AVAILABILITY -> if (!s.availability) "Confirma tu disponibilidad o vuelve para revisar las condiciones" else null
            else -> null
        }
        if (problem != null) mutable.update { it.copy(error = problem) }
        else mutable.update { it.copy(step = ApplyStep.entries[(it.step.ordinal + 1).coerceAtMost(ApplyStep.REVIEW.ordinal)], error = null) }
    }
    private fun persist() { val current = mutable.value; drafts.save(uid, opportunity.id, ApplicationDraftStore.Draft(current.presentation, current.answers)) }
    fun presentation(value: String) { mutable.update { it.copy(presentation = value.take(1200), reviewed = false) }; persist() }
    fun answer(id: String, value: String) { mutable.update { it.copy(answers = it.answers + (id to value.take(500)), reviewed = false, error = null) }; persist() }
    fun availability(value: Boolean) { mutable.update { it.copy(availability = value, reviewed = false) } }
    fun reviewed(value: Boolean) { mutable.update { it.copy(reviewed = value) } }
    fun removeCv() { if (!mutable.value.busy && !mutable.value.sending) { cvBytes = null; mutable.update { it.copy(cv = null, reviewed = false, error = null) } } }
    fun choose(uri: String, choice: ApplicationCvChoice? = null) = operation {
        val bytes = files.read(uri, choice?.name ?: "CV.pdf")
        cvBytes = bytes
        draft = choice?.draft?.copy(goal = opportunity.title) ?: ResumeDraft(goal = opportunity.title, skills = profile.skills, experience = profile.experience, education = profile.education, portfolio = profile.portfolio)
        mutable.update { it.copy(cv = choice ?: ApplicationCvChoice("file/$uri", bytes.fileName, uri), reviewed = false) }
    }
    fun proposeSections() = operation {
        val changes = assistant.adaptCvSections(draft, opportunity.requirements)
        mutable.update { it.copy(sectionChanges = changes, selectedChanges = emptySet(), error = if (changes.isEmpty()) "No hay cambios útiles respaldados por tus textos. Puedes continuar con tu CV" else null) }
    }
    fun selectChange(field: String, selected: Boolean) { mutable.update { it.copy(selectedChanges = if (selected) it.selectedChanges + field else it.selectedChanges - field) } }
    fun discardChanges() { mutable.update { it.copy(sectionChanges = emptyList(), selectedChanges = emptySet()) } }
    fun acceptChanges() = operation {
        var next = draft
        mutable.value.sectionChanges.filter { it.field in mutable.value.selectedChanges }.forEach { change ->
            next = when (change.field) { "skills" -> next.copy(skills = change.after); "experience" -> next.copy(experience = change.after); "education" -> next.copy(education = change.after); else -> next }
        }
        val file = files.adapt(next, profile)
        cvBytes = files.read(file.uri, file.name)
        draft = next
        mutable.update { it.copy(cv = file, sectionChanges = emptyList(), selectedChanges = emptySet(), reviewed = false) }
    }
    fun proposePresentation() = operation {
        val text = assistant.draftPresentation(draft, opportunity.requirements)
        mutable.update { it.copy(presentation = text, reviewed = false) }
        persist()
    }
    private fun operation(block: suspend () -> Unit) {
        if (mutable.value.busy || mutable.value.sending) return
        request = viewModelScope.launch {
            mutable.update { it.copy(busy = true, error = null) }
            try { block() }
            catch (e: kotlinx.coroutines.TimeoutCancellationException) { mutable.update { it.copy(error = "La operación tardó demasiado. Puedes reintentar o continuar manualmente") } }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { mutable.update { it.copy(error = (e as? IllegalArgumentException)?.message ?: assistantErrorMessage(e)) } }
            finally { mutable.update { it.copy(busy = false) } }
        }
    }
    fun refreshAccount() {
        if (!mutable.value.checkingAccount && mutable.value.sending) return
        viewModelScope.launch {
            mutable.update { it.copy(checkingAccount = true) }
            try { val issue = files.accountIssue(); mutable.update { it.copy(checkingAccount = false, accountIssue = issue) } }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { mutable.update { it.copy(checkingAccount = false, accountIssue = "No se pudo comprobar tu cuenta. Reintenta con conexión antes de enviar") } }
        }
    }
    fun pending(): List<ApplyPending> {
        val s = mutable.value
        return buildList {
            if (s.checkingAccount) add(ApplyPending("account-check", ApplyStep.REVIEW, "Comprobando tu cuenta"))
            s.accountIssue?.let { add(ApplyPending("account", ApplyStep.REVIEW, it)) }
            if (profile.name.trim().length < 2 || profile.skills.trim().length < 2 || profile.availability.trim().length < 2) add(ApplyPending("profile", ApplyStep.MATCH, "Completa tu nombre, habilidades y disponibilidad desde tu perfil"))
            if (opportunity.cvRequired && cvBytes == null) add(ApplyPending("cv", ApplyStep.CV, "Adjunta el CV que solicita esta oferta"))
            opportunity.screeningQuestions.forEach { question -> question.answerError(s.answers[question.id].orEmpty())?.let { add(ApplyPending(question.id, ApplyStep.QUESTIONS, "${question.prompt}: $it")) } }
            if (!s.availability && !s.quick) add(ApplyPending("availability", ApplyStep.AVAILABILITY, "Confirma tu disponibilidad"))
            if (!s.reviewed && !s.quick) add(ApplyPending("review", ApplyStep.REVIEW, "Revisa y autoriza los datos que enviarás"))
        }
    }
    fun goTo(pending: ApplyPending) { if (!mutable.value.busy && !mutable.value.sending) mutable.update { it.copy(step = pending.step, error = pending.message, focusTarget = pending.id, focusRevision = it.focusRevision + 1) } }
    fun release() {
        if (mutable.value.sending) return
        if (discardOnClose || mutable.value.sent) drafts.clear(uid, opportunity.id) else persist()
        request?.cancel(); cvBytes = null; submissionId = UUID.randomUUID().toString()
        mutable.value = ApplyUiState(choices = mutable.value.choices, limit = mutable.value.limit, checkingAccount = mutable.value.checkingAccount, accountIssue = mutable.value.accountIssue)
        draft = ResumeDraft(goal = opportunity.title, skills = profile.skills, experience = profile.experience, education = profile.education, portfolio = profile.portfolio)
    }
    fun discard() { discardOnClose = true; drafts.clear(uid, opportunity.id) }
    fun send() {
        if (mutable.value.sending || mutable.value.busy || mutable.value.sent) return
        val first = pending().firstOrNull()
        if (first != null) { goTo(first); return }
        val s = mutable.value
        val candidacy = Candidacy(submissionId, s.presentation.trim(), s.availability, s.reviewed, s.cv?.name.orEmpty().take(100), opportunity.candidacyConditions())
        val questionError = opportunity.screeningQuestions.firstNotNullOfOrNull { it.answerError(s.answers[it.id].orEmpty()) }
        val error = candidacy.validationError() ?: questionError
        if (error != null) { mutable.update { it.copy(error = error) }; return }
        viewModelScope.launch {
            mutable.update { it.copy(sending = true, error = null) }
            try {
                val answers = opportunity.screeningQuestions.map { ScreeningAnswer(it.id, s.answers[it.id].orEmpty().trim()) }
                kotlinx.coroutines.withTimeout(45_000) { submit(ApplyToOpportunityCommand(uid, opportunity.id, cvBytes, answers, candidacy, profile)) }
                drafts.clear(uid, opportunity.id)
                mutable.update { it.copy(sending = false, sent = true) }
            } catch (e: kotlinx.coroutines.TimeoutCancellationException) { mutable.update { it.copy(sending = false, error = "No se confirmó el envío a tiempo. Revisa Actividad antes de volver a intentarlo") } }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { mutable.update { it.copy(sending = false, error = (e as? IllegalArgumentException)?.message ?: "No se confirmó el envío. Revisa Actividad antes de volver a intentarlo") } }
        }
    }
}
