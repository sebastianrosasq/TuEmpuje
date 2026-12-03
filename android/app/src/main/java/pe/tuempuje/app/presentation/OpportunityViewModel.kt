package pe.tuempuje.app.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import pe.tuempuje.app.data.AppContainer
import pe.tuempuje.app.data.FirebaseServices
import pe.tuempuje.app.domain.model.ApplicationProfile
import pe.tuempuje.app.domain.model.Candidate
import pe.tuempuje.app.domain.model.Opportunity
import pe.tuempuje.app.domain.model.WorkReference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import pe.tuempuje.app.domain.model.ApplyToOpportunityCommand
import pe.tuempuje.app.domain.model.CvUpload
import pe.tuempuje.app.domain.model.EditOpportunityCommand
import pe.tuempuje.app.domain.model.OpportunityDraft
import pe.tuempuje.app.domain.model.PublishOpportunityCommand
import pe.tuempuje.app.domain.repository.OpportunityRepository
import pe.tuempuje.app.domain.repository.ProfilePurpose
import pe.tuempuje.app.domain.repository.ProfileRepository
import pe.tuempuje.app.domain.repository.SessionRepository
import pe.tuempuje.app.domain.repository.Subscription
import pe.tuempuje.app.domain.repository.TrustRepository
import pe.tuempuje.app.domain.usecase.ApplyToOpportunityUseCase
import pe.tuempuje.app.domain.usecase.EditOpportunityUseCase
import pe.tuempuje.app.domain.usecase.ManageOpportunityUseCase
import pe.tuempuje.app.domain.usecase.PublishOpportunityUseCase
import pe.tuempuje.app.domain.usecase.RemoveOpportunityUseCase

class OpportunityViewModel(
    repository: OpportunityRepository?,
    private val profileRepository: ProfileRepository?,
    private val trustRepository: TrustRepository?,
    private val sessionRepository: SessionRepository?,
) : ViewModel() {
    private val opportunityRepository = repository
    private val publishOpportunity = repository?.let(::PublishOpportunityUseCase)
    private val applyToOpportunity = repository?.let(::ApplyToOpportunityUseCase)
    private val editOpportunityUseCase = repository?.let(::EditOpportunityUseCase)
    private val removeOpportunityUseCase = repository?.let(::RemoveOpportunityUseCase)
    private val manageOpportunity = repository?.let(::ManageOpportunityUseCase)
    val opportunities = mutableStateListOf<Opportunity>()
    val applications = mutableStateMapOf<String, String>()
    val confirmedWork = mutableStateMapOf<String, Boolean>()
    val applicationSubmittedAt = mutableStateMapOf<String, Long>()
    val applicationChangedAt = mutableStateMapOf<String, Long>()
    val applicationViewedAt = mutableStateMapOf<String, Long>()
    val applicationHasCv = mutableStateMapOf<String, Boolean>()
    val candidates = mutableStateListOf<Candidate>()
    val publicReferences = mutableStateListOf<WorkReference>()
    var currentReference by mutableStateOf<WorkReference?>(null)
        private set
    var referencesLoading by mutableStateOf(false)
        private set
    var referencesError by mutableStateOf<String?>(null)
        private set
    var isGuest by mutableStateOf(false)
        private set
    var userId by mutableStateOf<String?>(null)
        private set
    var profileReady by mutableStateOf(false)
        private set
    var applicationProfile by mutableStateOf(ApplicationProfile())
        private set
    var profileLoaded by mutableStateOf(false)
        private set
    var profileRole by mutableStateOf<String?>(null)
        private set
    var profileAccountType by mutableStateOf<String?>(null)
        private set
    var profileInterests by mutableStateOf<Set<String>>(emptySet())
        private set
    var profileOrganization by mutableStateOf("")
        private set
    var profileBusinessSector by mutableStateOf("")
        private set
    var profileBusinessDescription by mutableStateOf("")
        private set
    private var profileListener: Subscription? = null
    private var ownListener: Subscription? = null
    private val personalListeners = mutableMapOf<String, Subscription>()
    private val publicItems = mutableMapOf<String, Pair<Opportunity, Long>>()
    private val ownItems = mutableMapOf<String, Pair<Opportunity, Long>>()
    private val personalItems = mutableMapOf<String, Pair<Opportunity, Long>>()
    var loading by mutableStateOf(false)
        private set
    var candidatesLoading by mutableStateOf(false)
        private set
    var applicationsLoading by mutableStateOf(false)
        private set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var feedError by mutableStateOf<String?>(null)
        private set
    var feedFromCache by mutableStateOf(true)
        private set
    var applicationsError by mutableStateOf<String?>(null)
        private set
    var ownError by mutableStateOf<String?>(null)
        private set
    var candidateError by mutableStateOf<String?>(null)
        private set

    private var opportunityListener: Subscription? = null
    private var restFeedJob: Job? = null
    private var applicationListener: Subscription? = null
    private var candidateListener: Subscription? = null
    private var referenceListener: Subscription? = null
    private var sessionSubscription: Subscription? = null

    init {
        if (sessionRepository == null) error = "No se pudo conectar con tu cuenta"
        else sessionSubscription = sessionRepository.observeAuthState(::observeUser)
    }

    // One snapshot projection, updated only when observed data changes, never per frame.
    // Eager observation keeps a signed-out account from retaining stale replayed data.
    val uiState: StateFlow<OpportunityUiState> = snapshotFlow { snapshotUiState() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, snapshotUiState())

    private fun snapshotUiState() = OpportunityUiState(
        feed = opportunities.toList(), applications = applications.toMap(), confirmedWork = confirmedWork.toMap(),
        applicationSubmittedAt = applicationSubmittedAt.toMap(), applicationHasCv = applicationHasCv.toMap(), applicationViewedAt = applicationViewedAt.toMap(), applicationChangedAt = applicationChangedAt.toMap(),
        candidates = candidates.toList(), publicReferences = publicReferences.toList(), currentReference = currentReference,
        referencesLoading = referencesLoading, referencesError = referencesError, userId = userId, isGuest = isGuest,
        profileReady = profileReady, applicationProfile = applicationProfile, profileLoaded = profileLoaded,
        profileRole = profileRole, profileAccountType = profileAccountType, profileInterests = profileInterests.toSet(),
        profileOrganization = profileOrganization, profileBusinessSector = profileBusinessSector, profileBusinessDescription = profileBusinessDescription,
        loading = loading, candidatesLoading = candidatesLoading, applicationsLoading = applicationsLoading, busy = busy,
        error = error, feedError = feedError, feedFromCache = feedFromCache,
        applicationsError = applicationsError, ownError = ownError, candidateError = candidateError,
    )

    private fun observeUser(uid: String?) {
        if (uid == userId && isGuest == (sessionRepository?.isAnonymous() == true) && (opportunityListener != null || restFeedJob != null)) return
        opportunityListener?.cancel()
        restFeedJob?.cancel()
        applicationListener?.cancel()
        candidateListener?.cancel()
        stopObservingReferences()
        profileListener?.cancel()
        ownListener?.cancel()
        personalListeners.values.forEach { it.cancel() }
        personalListeners.clear()
        publicItems.clear(); ownItems.clear(); personalItems.clear()
        profileReady = false; profileLoaded = false; profileRole = null; profileAccountType = null; profileInterests = emptySet()
        applicationProfile = ApplicationProfile()
        profileOrganization = ""; profileBusinessSector = ""; profileBusinessDescription = ""
        opportunityListener = null
        restFeedJob = null
        applicationListener = null
        candidateListener = null
        userId = uid
        isGuest = sessionRepository?.isAnonymous() == true
        opportunities.clear()
        applications.clear()
        confirmedWork.clear()
        applicationChangedAt.clear()
        applicationViewedAt.clear()
        applicationSubmittedAt.clear()
        applicationHasCv.clear()
        candidates.clear()
        error = null
        feedError = null
        feedFromCache = true
        applicationsError = null
        ownError = null
        if (uid == null || opportunityRepository == null) {
            loading = false
            applicationsLoading = false
            return
        }
        loading = true
        applicationsLoading = true
        if (isGuest) {
            applicationsLoading = false
            observeFirestoreOpportunityFeed(uid)
            return
        }
        profileListener = opportunityRepository.observeProfile(uid) { result ->
            if (uid != userId) return@observeProfile
            result.onFailure { profileLoaded = false; profileReady = false }.onSuccess { profile ->
                profileLoaded = profile.exists; profileReady = profile.profileReady; applicationProfile = profile.applicationProfile
                profileRole = profile.role; profileAccountType = profile.accountType; profileInterests = profile.interests
                profileOrganization = profile.organization; profileBusinessSector = profile.businessSector; profileBusinessDescription = profile.businessDescription
            }
        }
        ownListener = opportunityRepository.observeOwn(uid) { result ->
            if (uid != userId) return@observeOwn
            result.onFailure {
                    ownError = "No se pudieron cargar tus publicaciones, revisa tu conexión"
            }.onSuccess { own ->
                ownError = null
                ownItems.clear()
                own.forEach { ownItems[it.id] = it to it.createdAtSeconds }
                syncHistoryListeners(uid)
                refreshItems()
            }
        }
        observeOpportunityFeed(uid)
        applicationListener = opportunityRepository.observeApplications(uid) { result ->
                if (uid != userId) return@observeApplications
                applicationsLoading = false
                result.onFailure {
                    applicationsError = "No se pudieron cargar tus postulaciones, revisa tu conexión"
                }.onSuccess { snapshot ->
                applicationsError = null
                applications.clear()
                confirmedWork.clear()
                applicationChangedAt.clear()
        applicationViewedAt.clear()
        applicationSubmittedAt.clear()
                applicationHasCv.clear()
                applications.putAll(snapshot.statuses); confirmedWork.putAll(snapshot.confirmedWork); applicationSubmittedAt.putAll(snapshot.submittedAtSeconds); applicationHasCv.putAll(snapshot.cvAttached); applicationViewedAt.putAll(snapshot.viewedAtSeconds); applicationChangedAt.putAll(snapshot.changedAtSeconds)
                syncHistoryListeners(uid)
                refreshItems()
                }
            }
    }

    private fun observeOpportunityFeed(uid: String) {
        val repository = opportunityRepository ?: return
        restFeedJob = viewModelScope.launch {
            try {
                val remote = repository.loadRemotePublished(uid)
                if (uid != userId) return@launch
                if (remote == null) {
                    observeFirestoreOpportunityFeed(uid)
                    return@launch
                }
                feedError = null
                feedFromCache = remote.fromCache
                publicItems.clear()
                remote.opportunities.filter { it.status == "published" || it.own }.forEach { item ->
                    publicItems[item.id] = item to item.createdAtSeconds
                }
                loading = false
                syncHistoryListeners(uid)
                refreshItems()
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                // Mientras se valida el servicio remoto, el usuario conserva el mismo recorrido con Firestore.
                observeFirestoreOpportunityFeed(uid)
            }
        }
    }

    private fun observeFirestoreOpportunityFeed(uid: String) {
        val repository = opportunityRepository ?: return
        opportunityListener = repository.observePublished(uid) { result ->
                if (uid != userId) return@observePublished
                loading = false
                result.onFailure {
                    feedError = "No se pudieron cargar las oportunidades, revisa tu conexión"
                }.onSuccess { snapshot ->
                feedError = null
                feedFromCache = snapshot.fromCache
                publicItems.clear()
                snapshot.opportunities.forEach { publicItems[it.id] = it to it.createdAtSeconds }
                syncHistoryListeners(uid)
                refreshItems()
                }
            }
    }

    private fun syncHistoryListeners(uid: String) {
        val repository = opportunityRepository ?: return
        val needed = applications.keys.toSet() - publicItems.keys - ownItems.keys
        (personalListeners.keys.toSet() - needed).forEach { id ->
            personalListeners.remove(id)?.cancel()
            personalItems.remove(id)
        }
        needed.filterNot { it in personalListeners }.forEach { id ->
            personalListeners[id] = repository.observeOpportunity(uid, id) { result ->
                if (uid != userId) return@observeOpportunity
                result.onFailure {
                    applicationsError = "No se pudieron cargar algunas postulaciones, revisa tu conexión"
                }.onSuccess { job ->
                personalItems.remove(id)
                job?.let { personalItems[id] = it to it.createdAtSeconds }
                refreshItems()
                }
            }
        }
    }

    private fun refreshItems() {
        val items = (personalItems + ownItems + publicItems).values.sortedByDescending { it.second }.map { it.first }
        opportunities.clear(); opportunities.addAll(items)
    }

    fun savePurpose(role: String, interests: Set<String>, companyName: String = "", onResult: (Boolean) -> Unit = {}) {
        val uid = userId ?: run { onResult(false); return }
        val repository = profileRepository ?: run { onResult(false); return }
        if (!profileLoaded || role !in listOf("worker", "employer")) { onResult(false); return }
        viewModelScope.launch {
            try {
                repository.savePurpose(uid, ProfilePurpose(role, interests, companyName))
                onResult(userId == uid)
            }
            catch (exception: CancellationException) { throw exception }
            catch (_: Exception) { error = "No se pudieron guardar tus preferencias, vuelve a intentarlo"; onResult(false) }
        }
    }

    fun retry() {
        val uid = sessionRepository?.currentUserId()
        opportunityListener?.cancel()
        opportunityListener = null
        restFeedJob?.cancel()
        restFeedJob = null
        observeUser(uid)
    }

    fun find(id: String): Opportunity? = opportunities.find { it.id == id }

    fun clearError() { error = null }

    fun publish(title: String, description: String, location: String, pay: String, duration: String, requirements: String, vacancies: Int, category: String, noExperienceRequired: Boolean, workMode: String, includeBusiness: Boolean, applicationDeadlineMillis: Long?, contractType: String = "", jornada: String = "", minimumEducation: String = "", experienceMonths: Int? = null, structuredRequirements: List<pe.tuempuje.app.domain.model.Requirement> = emptyList(), screeningQuestions: List<pe.tuempuje.app.domain.model.ScreeningQuestion> = emptyList(), cvRequired: Boolean = false, urgent: Boolean = false, inclusive: Boolean = false, onSuccess: () -> Unit) {
        if (profileAccountType !in listOf("person", "company")) { error = "Selecciona el tipo de cuenta antes de publicar"; return }
        val uid = userId ?: run { error = "Inicia sesión para publicar"; return }
        val useCase = publishOpportunity ?: return
        operation("No se confirmó la publicación, revisa tu actividad antes de intentarlo otra vez") {
            useCase(PublishOpportunityCommand(uid, OpportunityDraft(title, description, location, pay, duration, requirements, vacancies, category, noExperienceRequired, workMode, includeBusiness, applicationDeadlineMillis ?: (System.currentTimeMillis() + 30L * 86_400_000), contractType, jornada, minimumEducation, if (noExperienceRequired) 0 else experienceMonths, structuredRequirements, screeningQuestions, cvRequired, urgent, inclusive)))
            onSuccess()
        }
    }

    fun apply(id: String, cv: CvUpload? = null, screeningAnswers: List<pe.tuempuje.app.domain.model.ScreeningAnswer> = emptyList(), onSuccess: () -> Unit) {
        if (profileAccountType != "person") { error = "Las postulaciones están disponibles para cuentas personales"; return }
        val uid = userId ?: run { error = "Inicia sesión para postular"; return }
        val useCase = applyToOpportunity ?: return
        val opportunity = find(id) ?: run { error = "La oportunidad ya no está disponible"; return }
        if (opportunity.applicationDeadlineSeconds?.let { it <= System.currentTimeMillis() / 1000 } == true) { error = "El plazo para postular terminó"; return }
        if (opportunity.own || (id in applications && applications[id] !in setOf("withdrawn", "cancelled"))) return
        if (!profileReady) { error = "Completa tus habilidades y disponibilidad en tu perfil antes de postular"; return }
        if (opportunity.selectedCount >= opportunity.vacancies) {
            error = "Las vacantes de esta oportunidad ya están cubiertas"
            return
        }
        operation("No se confirmó la postulación, revisa tu actividad antes de volver a intentarlo") {
            useCase(ApplyToOpportunityCommand(uid, id, cv, screeningAnswers))
            onSuccess()
        }
    }

    suspend fun candidateCv(opportunityId: String, applicantId: String): ByteArray? {
        return requireNotNull(manageOpportunity) { "Servicio no disponible" }.candidateCv(opportunityId, applicantId)
    }

    fun observeCandidates(id: String) {
        candidateListener?.cancel()
        candidates.clear()
        candidateError = null
        val repository = opportunityRepository ?: return
        if (find(id)?.own != true) return
        candidatesLoading = true
        candidateListener = repository.observeCandidates(userId.orEmpty(), id) { result ->
            candidatesLoading = false
            result.onSuccess { loaded ->
                candidates.clear(); candidates.addAll(loaded)
            }.onFailure {
                candidateError = "No se pudieron cargar las postulaciones, revisa tu conexión"
            }
        }
    }

    fun stopObservingCandidates() { candidateListener?.cancel(); candidateListener = null }

    fun selectCandidate(opportunityId: String, candidateId: String) {
        val uid = userId ?: return
        val useCase = manageOpportunity ?: return
        if (find(opportunityId)?.own != true) return
        operation("No se confirmó la selección, revisa la lista antes de intentarlo otra vez") {
            useCase.select(uid, opportunityId, candidateId)
        }
    }

    fun withdraw(id: String, onSuccess: () -> Unit) {
        val uid = userId ?: return
        val useCase = manageOpportunity ?: return
        operation("No se confirmó el retiro, revisa tu actividad antes de reintentar") {
            useCase.withdraw(uid, id)
            onSuccess()
        }
    }

    fun removeOpportunity(id: String, onSuccess: () -> Unit) {
        val uid = userId ?: return
        val useCase = removeOpportunityUseCase ?: return
        if (find(id)?.own != true) return
        operation("No se confirmó la eliminación, revisa tu actividad antes de reintentar") {
            useCase(uid, id)
            onSuccess()
        }
    }

    fun changeOpportunityStatus(id: String, close: Boolean, onSuccess: () -> Unit) {
        val uid = userId ?: return
        val useCase = manageOpportunity ?: return
        val job = find(id) ?: return
        if (!job.own || job.status != (if (close) "published" else "closed")) return
        operation("No se confirmó el cambio de estado, revisa tu publicación") {
            useCase.changeStatus(uid, id, close)
            onSuccess()
        }
    }

    fun markCandidateViewed(opportunityId: String, candidateId: String) {
        val uid = userId ?: return
        if (find(opportunityId)?.own != true || candidates.firstOrNull { it.id == candidateId }?.viewedAtSeconds != 0L) return
        operation("No se pudo registrar la lectura") { manageOpportunity?.markViewed(uid, opportunityId, candidateId) }
    }
    fun updateCandidateStatus(opportunityId: String, candidateId: String, status: String) {
        val uid = userId ?: return
        val useCase = manageOpportunity ?: return
        if (find(opportunityId)?.own != true || status !in setOf("reviewing", "rejected", "interview", "shortlisted")) return
        operation("No se confirmó el cambio de la postulación, revisa la lista") {
            useCase.updateCandidate(uid, opportunityId, candidateId, status)
        }
    }

    fun cancelSelection(opportunityId: String, candidateId: String) {
        val uid = userId ?: return
        val useCase = manageOpportunity ?: return
        if (find(opportunityId)?.own != true) return
        operation("No se confirmó la cancelación, revisa las vacantes antes de reintentar") {
            useCase.cancelSelection(uid, opportunityId, candidateId)
        }
    }

    fun removePublicBusiness(id: String, onSuccess: () -> Unit) {
        val uid = userId ?: return
        val repository = opportunityRepository ?: return
        if (find(id)?.own != true) return
        operation("No se confirmó el cambio, revisa la publicación antes de reintentar") {
            repository.removePublicBusiness(uid, id)
            onSuccess()
        }
    }

    fun editOpportunity(id: String, title: String, description: String, location: String, pay: String, duration: String,
        requirements: String, vacancies: Int, category: String, noExperienceRequired: Boolean?, workMode: String?, includeBusiness: Boolean, applicationDeadlineMillis: Long?, deadlineChanged: Boolean, contractType: String = "", jornada: String = "", minimumEducation: String = "", experienceMonths: Int? = null, urgent: Boolean = false, inclusive: Boolean = false, onSuccess: () -> Unit) {
        val uid = userId ?: return
        val useCase = editOpportunityUseCase ?: return
        if (find(id)?.own != true) return
        operation("No se confirmó el cambio, revisa la publicación antes de reintentar") {
            useCase(EditOpportunityCommand(uid, id, OpportunityDraft(
                title, description, location, pay, duration, requirements, vacancies, category,
                noExperienceRequired ?: false, workMode ?: "Presencial", includeBusiness, applicationDeadlineMillis, contractType, jornada, minimumEducation, if (noExperienceRequired == true) 0 else experienceMonths, urgent = urgent, inclusive = inclusive,
            ), deadlineChanged))
            onSuccess()
        }
    }

    fun completeCandidate(opportunityId: String, candidateId: String) {
        val uid = userId ?: return
        val useCase = manageOpportunity ?: return
        if (find(opportunityId)?.own != true) return
        operation("No se confirmó la finalización, revisa la lista antes de intentarlo otra vez") {
            useCase.complete(uid, opportunityId, candidateId)
        }
    }

    fun confirmCompletedWork(opportunityId: String) {
        val uid = userId ?: return
        val useCase = manageOpportunity ?: return
        if (applications[opportunityId] != "completed" || confirmedWork[opportunityId] == true) return
        operation("No se confirmó la experiencia, revisa tu actividad antes de reintentar") {
            useCase.confirmWork(uid, opportunityId)
        }
    }

    fun observeReference(opportunityId: String, applicantId: String) {
        stopObservingReferences()
        val repository = trustRepository ?: return
        referencesLoading = true
        referenceListener = repository.observeReference(opportunityId, applicantId) { result ->
            referencesLoading = false
            result.onSuccess { reference ->
                referencesError = null; currentReference = reference
            }.onFailure {
                referencesError = "No se pudo cargar la referencia"; currentReference = null
            }
        }
    }

    fun observePublicReferences(applicantId: String) {
        stopObservingReferences()
        val repository = trustRepository ?: return
        referencesLoading = true
        referenceListener = repository.observePublicReferences(applicantId) { result ->
            referencesLoading = false
            result.onSuccess { references ->
                referencesError = null; publicReferences.clear(); publicReferences.addAll(references)
            }.onFailure {
                referencesError = "No se pudieron cargar las referencias"; publicReferences.clear()
            }
        }
    }

    fun stopObservingReferences() {
        referenceListener?.cancel(); referenceListener = null
        currentReference = null; publicReferences.clear(); referencesError = null; referencesLoading = false
    }

    fun writeReference(opportunity: Opportunity, applicantId: String, text: String, onSuccess: () -> Unit) {
        val uid = userId ?: return
        val repository = trustRepository ?: return
        val clean = text.trim()
        if (!opportunity.own || clean.length !in 10..500) { error = "Escribe una referencia de 10 a 500 caracteres"; return }
        operation("No se confirmó el envío de la referencia, revisa antes de reintentar") {
            repository.writeReference(
                opportunity.id,
                WorkReference("${opportunity.id}_${applicantId}", applicantId, opportunity.organization, opportunity.title, clean, false, false),
                uid,
            )
            onSuccess()
        }
    }

    fun setReferenceVisibility(reference: WorkReference, visible: Boolean) {
        val uid = userId ?: return
        val repository = trustRepository ?: return
        if (reference.workerId != uid) return
        operation("No se confirmó el cambio de visibilidad") {
            repository.setReferenceVisibility(reference.id, uid, visible)
        }
    }

    fun disputeReference(reference: WorkReference, details: String, onSuccess: () -> Unit) {
        val uid = userId ?: return
        val repository = trustRepository ?: return
        val clean = details.trim()
        if (reference.workerId != uid || clean.length !in 10..500) { error = "Describe el problema con entre 10 y 500 caracteres"; return }
        operation("No se confirmó el reporte de la referencia") {
            repository.disputeReference(reference.id, uid, clean)
            onSuccess()
        }
    }

    fun reportOpportunity(opportunityId: String, reason: String, details: String, onSuccess: () -> Unit) {
        val uid = userId ?: return
        val repository = trustRepository ?: return
        val cleanDetails = details.trim()
        val title = find(opportunityId)?.title
        if (reason !in listOf("Información engañosa", "Compensación o condiciones", "Seguridad", "Otro") || cleanDetails.length !in 10..500) {
            error = "Describe el motivo con entre 10 y 500 caracteres"
            return
        }
        operation("No se confirmó el reporte, comprueba tu conexión antes de reintentar") {
            repository.reportOpportunity(uid, opportunityId, title, reason, cleanDetails)
            onSuccess()
        }
    }

    private fun operation(timeoutMessage: String, block: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = null
        viewModelScope.launch {
            try {
                withTimeout(15_000) { block() }
            } catch (_: TimeoutCancellationException) {
                error = timeoutMessage
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                error = "No se pudo completar la operación, comprueba tus datos y la conexión"
            } finally {
                busy = false
            }
        }
    }

    override fun onCleared() {
        stopObservingReferences()
        sessionSubscription?.cancel()
        opportunityListener?.cancel()
        restFeedJob?.cancel()
        applicationListener?.cancel()
        candidateListener?.cancel()
        profileListener?.cancel()
        ownListener?.cancel()
        personalListeners.values.forEach { it.cancel() }
    }
}

class OpportunityViewModelFactory(
    private val services: FirebaseServices?,
    private val container: AppContainer = AppContainer(services),
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(OpportunityViewModel::class.java))
        val dependencies = container.opportunityDependencies()
        return OpportunityViewModel(
            repository = dependencies?.opportunities,
            profileRepository = dependencies?.profiles,
            trustRepository = dependencies?.trust,
            sessionRepository = dependencies?.session,
        ) as T
    }
}
