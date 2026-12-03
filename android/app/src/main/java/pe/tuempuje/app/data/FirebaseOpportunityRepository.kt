package pe.tuempuje.app.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.DocumentSnapshot
import java.util.Date
import java.time.Instant
import kotlinx.coroutines.tasks.await
import pe.tuempuje.app.BuildConfig
import pe.tuempuje.app.domain.model.ApplyToOpportunityCommand
import pe.tuempuje.app.domain.model.CvUpload
import pe.tuempuje.app.domain.model.EditOpportunityCommand
import pe.tuempuje.app.domain.model.OpportunityDraft
import pe.tuempuje.app.domain.model.PublishOpportunityCommand
import pe.tuempuje.app.domain.repository.OpportunityRepository
import pe.tuempuje.app.domain.repository.Subscription
import pe.tuempuje.app.domain.repository.OpportunityProfileSnapshot
import pe.tuempuje.app.domain.repository.OpportunityFeedSnapshot
import pe.tuempuje.app.domain.repository.ApplicationSnapshot
import pe.tuempuje.app.domain.model.ApplicationProfile
import pe.tuempuje.app.domain.model.Candidate
import pe.tuempuje.app.domain.model.Opportunity
import pe.tuempuje.app.domain.model.canMoveCandidate
import pe.tuempuje.app.auth.identityError
import pe.tuempuje.app.domain.model.answerError

/** Implementación de datos: concentra Firebase y Retrofit fuera del dominio y de la UI. */
class FirebaseOpportunityRepository(private val services: FirebaseServices) : OpportunityRepository {
    private val firestore get() = services.firestore
    private val rest = BuildConfig.OPPORTUNITIES_API_BASE_URL.trim().takeIf { it.isNotBlank() }
        ?.let { RetrofitOpportunitiesRepository(it, services.auth) }
    private val cvStorage = SupabaseCvStorage(services)

    private fun OpportunityDraft.request() = OpportunityRequest(
        title.trim(), description.trim(), location.trim(), pay.trim(), duration.trim(), requirements.trim(),
        vacancies, category.trim(), noExperienceRequired, workMode, includeBusiness, applicationDeadlineMillis, contractType, jornada, minimumEducation, experienceMonths, structuredRequirements, screeningQuestions, cvRequired, urgent, inclusive,
    )

    private fun DocumentSnapshot.toOpportunity(uid: String): Opportunity? {
        val owner = getString("ownerId") ?: return null
        return Opportunity(
            id = id, ownerId = owner, title = getString("title").orEmpty(), organization = getString("ownerName").orEmpty(),
            category = getString("category").orEmpty(), location = getString("location").orEmpty(), pay = getString("pay").orEmpty(),
            duration = getString("duration").orEmpty(), description = getString("description").orEmpty(), requirements = getString("requirements").orEmpty(),
            vacancies = (getLong("vacancies") ?: 1).toInt(), selectedCount = (getLong("selectedCount") ?: 0).toInt(), own = owner == uid,
            contractType = getString("contractType").orEmpty(), jornada = getString("jornada").orEmpty(), minimumEducation = getString("minimumEducation").orEmpty(), experienceMonths = getLong("experienceMonths")?.toInt(),
            screeningQuestions = screeningQuestions(get("screeningQuestions")), cvRequired = getBoolean("cvRequired") == true, urgent = getBoolean("urgent") == true, inclusive = getBoolean("inclusive") == true,
            status = getString("status").orEmpty(), createdAtSeconds = getTimestamp("createdAt")?.seconds ?: 0L,
            noExperienceRequired = getBoolean("noExperienceRequired"), workMode = getString("workMode"),
            publicBusinessName = getString("publicBusinessName").orEmpty(), publicBusinessSector = getString("publicBusinessSector").orEmpty(),
            publicBusinessDescription = getString("publicBusinessDescription").orEmpty(), applicationDeadlineSeconds = getTimestamp("applicationDeadline")?.seconds,
            sourceType = getString("sourceType").orEmpty().ifBlank { "direct" }, sourceLabel = getString("sourceLabel").orEmpty(),
            sourceUrl = getString("sourceUrl").orEmpty(), updatedAtSeconds = getTimestamp("updatedAt")?.seconds ?: getTimestamp("createdAt")?.seconds ?: 0L,
            sourceId = getString("sourceId").orEmpty(), sourceFetchedAtSeconds = getTimestamp("sourceFetchedAt")?.seconds ?: 0L,
            sourceValidThroughSeconds = getTimestamp("sourceValidThrough")?.seconds, applyMode = getString("applyMode").orEmpty().ifBlank { "internal" },
        )
    }

    private fun subscription(registration: com.google.firebase.firestore.ListenerRegistration) = Subscription { registration.remove() }

    override fun observeProfile(uid: String, callback: (Result<OpportunityProfileSnapshot>) -> Unit): Subscription = subscription(
        firestore.collection("users").document(uid).addSnapshotListener(MetadataChanges.INCLUDE) { profile, error ->
            if (error != null || profile == null) callback(Result.failure(error ?: IllegalStateException("Perfil no disponible")))
            else {
                if (profile.metadata.hasPendingWrites()) return@addSnapshotListener
                val snapshot = OpportunityProfileSnapshot(
                    exists = profile.exists(),
                    applicationProfile = ApplicationProfile(profile.getString("displayName").orEmpty(), profile.getString("skills").orEmpty(), profile.getString("experience").orEmpty(), profile.getString("availability").orEmpty(), profile.getString("district").orEmpty(), profile.getString("education").orEmpty(), profile.getString("portfolio").orEmpty()),
                    role = profile.getString("role"), accountType = profile.getString("accountType"),
                    interests = (profile.get("interests") as? List<*>)?.filterIsInstance<String>()?.toSet().orEmpty(),
                    organization = profile.getString("organization").orEmpty(), businessSector = profile.getString("businessSector").orEmpty(), businessDescription = profile.getString("businessDescription").orEmpty(),
                    profileReady = (profile.getString("skills")?.trim()?.length ?: 0) >= 2 && (profile.getString("availability")?.trim()?.length ?: 0) >= 2 && identityError(profile.getString("dni").orEmpty(), profile.getString("phone").orEmpty(), profile.getString("documentType") ?: "DNI") == null,
                )
                callback(Result.success(snapshot))
            }
        },
    )

    override fun observeOwn(uid: String, callback: (Result<List<Opportunity>>) -> Unit): Subscription = subscription(
        firestore.collection("opportunities").whereEqualTo("ownerId", uid).addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            if (error != null) callback(Result.failure(error))
            else callback(Result.success(snapshot?.documents.orEmpty().filterNot { it.metadata.hasPendingWrites() }.mapNotNull { it.toOpportunity(uid) }))
        },
    )

    override fun observePublished(uid: String, callback: (Result<OpportunityFeedSnapshot>) -> Unit): Subscription = subscription(
        firestore.collection("opportunities").whereEqualTo("status", "published").addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            if (error != null) callback(Result.failure(error))
            else callback(Result.success(OpportunityFeedSnapshot(snapshot?.documents.orEmpty().filterNot { it.metadata.hasPendingWrites() }.mapNotNull { it.toOpportunity(uid) }, snapshot?.metadata?.isFromCache != false)))
        },
    )

    override suspend fun loadRemotePublished(uid: String): OpportunityFeedSnapshot? {
        val remote = rest ?: return null
        val opportunities = remote.list().map { item ->
            val created = runCatching { item.createdAt?.let(Instant::parse)?.epochSecond ?: 0L }.getOrDefault(0L)
            val updated = runCatching { item.updatedAt?.let(Instant::parse)?.epochSecond ?: created }.getOrDefault(created)
            val deadline = runCatching { item.applicationDeadline?.let(Instant::parse)?.epochSecond }.getOrNull()
            val fetched = runCatching { item.sourceFetchedAt?.let(Instant::parse)?.epochSecond ?: 0L }.getOrDefault(0L)
            val sourceValidThrough = runCatching { item.sourceValidThrough?.let(Instant::parse)?.epochSecond }.getOrNull()
            Opportunity(
                id = item.id, ownerId = item.ownerId, title = item.title, organization = item.ownerName,
                category = item.category, location = item.location, pay = item.pay, duration = item.duration,
                description = item.description, requirements = item.requirements, vacancies = item.vacancies, screeningQuestions = item.screeningQuestions, cvRequired = item.cvRequired, urgent = item.urgent, inclusive = item.inclusive,
                selectedCount = item.selectedCount, own = item.ownerId == uid, status = item.status,
                createdAtSeconds = created, noExperienceRequired = item.noExperienceRequired, workMode = item.workMode,
                publicBusinessName = item.publicBusinessName, publicBusinessSector = item.publicBusinessSector,
                contractType = item.contractType, jornada = item.jornada, minimumEducation = item.minimumEducation, experienceMonths = item.experienceMonths,
                publicBusinessDescription = item.publicBusinessDescription, applicationDeadlineSeconds = deadline,
                sourceType = item.sourceType.ifBlank { "partner" }, sourceLabel = item.sourceLabel.ifBlank { "Fuente asociada" }, sourceUrl = item.sourceUrl,
                updatedAtSeconds = updated, sourceId = item.sourceId, sourceFetchedAtSeconds = fetched,
                sourceValidThroughSeconds = sourceValidThrough, applyMode = item.applyMode.ifBlank { "external" },
            )
        }
        return OpportunityFeedSnapshot(opportunities, fromCache = false)
    }

    override fun observeApplications(uid: String, callback: (Result<ApplicationSnapshot>) -> Unit): Subscription = subscription(
        firestore.collectionGroup("applications").whereEqualTo("applicantId", uid).addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            if (error != null) callback(Result.failure(error))
            else {
                val statuses = linkedMapOf<String, String>(); val confirmations = linkedMapOf<String, Boolean>(); val submitted = linkedMapOf<String, Long>(); val cvs = linkedMapOf<String, Boolean>(); val viewed = linkedMapOf<String, Long>(); val changed = linkedMapOf<String, Long>()
                snapshot?.documents.orEmpty().filterNot { it.metadata.hasPendingWrites() }.forEach { doc ->
                    val id = doc.reference.parent.parent?.id ?: return@forEach
                    statuses[id] = doc.getString("status").orEmpty(); confirmations[id] = doc.getTimestamp("workerConfirmedAt") != null
                    submitted[id] = doc.getTimestamp("createdAt")?.seconds ?: 0L
                    cvs[id] = doc.getBoolean("cvAttached") == true; viewed[id] = doc.getTimestamp("viewedAt")?.seconds ?: 0L
                    changed[id] = listOf("createdAt", "viewedAt", "reviewedAt", "shortlistedAt", "interviewAt", "selectedAt", "completedAt", "decisionAt", "withdrawnAt", "workerConfirmedAt").maxOf { doc.getTimestamp(it)?.seconds ?: 0L }
                }
                callback(Result.success(ApplicationSnapshot(statuses, confirmations, submitted, cvs, viewed, changed)))
            }
        },
    )

    override fun observeOpportunity(uid: String, opportunityId: String, callback: (Result<Opportunity?>) -> Unit): Subscription = subscription(
        firestore.collection("opportunities").document(opportunityId).addSnapshotListener { snapshot, error ->
            if (error != null) callback(Result.failure(error)) else callback(Result.success(snapshot?.takeIf { it.exists() }?.toOpportunity(uid)))
        },
    )

    override fun observeCandidates(ownerId: String, opportunityId: String, callback: (Result<List<Candidate>>) -> Unit): Subscription = subscription(
        firestore.collection("opportunities").document(opportunityId).collection("applications")
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) callback(Result.failure(error))
                else callback(Result.success(snapshot?.documents.orEmpty().filterNot { it.metadata.hasPendingWrites() }.map { doc ->
                    Candidate(
                        id = doc.id,
                        name = doc.getString("applicantName").orEmpty(),
                        status = doc.getString("status").orEmpty(),
                        skills = doc.getString("applicantSkills").orEmpty(),
                        experience = doc.getString("applicantExperience").orEmpty(),
                        availability = doc.getString("applicantAvailability").orEmpty(),
                        district = doc.getString("applicantDistrict").orEmpty(),
                        education = doc.getString("applicantEducation").orEmpty(),
                        portfolio = doc.getString("applicantPortfolio").orEmpty(),
                        viewedAtSeconds = doc.getTimestamp("viewedAt")?.seconds ?: 0L, createdAtSeconds = doc.getTimestamp("createdAt")?.seconds ?: 0L, firstEmployerReplyAtSeconds = doc.getTimestamp("firstEmployerReplyAt")?.seconds ?: 0L,
                        presentation = doc.getString("candidacy.presentation").orEmpty(), availabilityConfirmed = doc.getBoolean("candidacy.availabilityConfirmed") == true,
                        confirmed = doc.getTimestamp("workerConfirmedAt") != null,
                        screeningQuestions = screeningQuestions(doc.get("screeningQuestions")), screeningAnswers = screeningAnswers(doc.get("screeningAnswers")),
                    )
                }))
            },
    )

    override suspend fun publish(command: PublishOpportunityCommand) {
        require(services.auth.currentUser?.isEmailVerified == true) { "Verifica tu correo desde Perfil antes de continuar" }
        rest?.let { it.create(command.draft.request()); return }
        val profile = firestore.collection("users").document(command.ownerId).get(Source.SERVER).await()
        require(profile.exists()) { "Completa tu perfil antes de publicar" }
        require(profile.getString("accountType") in setOf("person", "company")) { "Selecciona el tipo de cuenta antes de publicar" }
        require(services.auth.currentUser?.uid == command.ownerId) { "Tu sesión cambió; vuelve a intentarlo" }
        val name = requireNotNull(profile.getString("displayName")) { "Completa tu perfil antes de publicar" }
        val business = if (command.draft.includeBusiness) {
            val organization = profile.getString("organization").orEmpty()
            require(organization.length in 2..100) { "Completa el perfil de empresa antes de publicar" }
            mapOf(
                "publicBusinessName" to organization,
                "publicBusinessSector" to profile.getString("businessSector").orEmpty(),
                "publicBusinessDescription" to profile.getString("businessDescription").orEmpty(),
            )
        } else emptyMap()
        val approvedPublisher = firestore.collection("publisherTrust").document(command.ownerId).get(Source.SERVER).await().getBoolean("approved") == true
        val draft = command.draft
        val ref = firestore.collection("opportunities").document()
        val batch = firestore.batch()
        batch.set(ref, mapOf(
            "ownerId" to command.ownerId, "ownerName" to name, "title" to draft.title.trim(),
            "description" to draft.description.trim(), "location" to draft.location.trim(), "pay" to draft.pay.trim(),
            "screeningQuestions" to draft.screeningQuestions.map { it.fields() }, "cvRequired" to draft.cvRequired, "urgent" to draft.urgent, "inclusive" to draft.inclusive,
            "duration" to draft.duration.trim(), "requirements" to draft.requirements.trim(), "category" to draft.category.trim(),
            "contractType" to draft.contractType, "jornada" to draft.jornada, "minimumEducation" to draft.minimumEducation, "experienceMonths" to draft.experienceMonths,
            "noExperienceRequired" to draft.noExperienceRequired, "workMode" to draft.workMode, "vacancies" to draft.vacancies,
            "selectedCount" to 0, "status" to if (approvedPublisher) "published" else "review", "sourceType" to "direct", "sourceLabel" to "TuEmpuje", "applyMode" to "internal",
            "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp(),
        ) + business + mapOf("applicationDeadline" to Timestamp(Date(draft.applicationDeadlineMillis ?: (System.currentTimeMillis() + 30L * 86_400_000)))))
        draft.structuredRequirements.forEach { item ->
            batch.set(ref.collection("requirements").document(item.id), item.fields() + mapOf("schemaVersion" to 1,
                "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()))
        }
        batch.commit().await()
    }

    override suspend fun apply(command: ApplyToOpportunityCommand) {
        require(services.auth.currentUser?.isEmailVerified == true) { "Verifica tu correo desde Perfil antes de continuar" }
        if (command.cv == null) rest?.let { it.apply(command.opportunityId, command.screeningAnswers, command.candidacy, command.expectedProfile); return }
        val profile = firestore.collection("users").document(command.applicantId).get(Source.SERVER).await()
        require(profile.exists() && profile.getString("accountType") == "person") { "Las postulaciones están disponibles para cuentas personales" }
        require(services.auth.currentUser?.uid == command.applicantId) { "Tu sesión cambió; vuelve a intentarlo" }
        val expected = command.expectedProfile
        if (expected != null) require(expected == ApplicationProfile(profile.getString("displayName").orEmpty(), profile.getString("skills").orEmpty(),
            profile.getString("experience").orEmpty(), profile.getString("availability").orEmpty(), profile.getString("district").orEmpty(), profile.getString("education").orEmpty(), profile.getString("portfolio").orEmpty())) {
            "Tu perfil cambió. Cierra y vuelve a abrir la postulación para revisar los datos actuales"
        }
        val skills = profile.getString("skills").orEmpty()
        val availability = profile.getString("availability").orEmpty()
        require(skills.length >= 2 && availability.length >= 2) { "Completa tus habilidades y disponibilidad antes de postular" }
        val opportunity = firestore.collection("opportunities").document(command.opportunityId).get(Source.SERVER).await()
        require(opportunity.getBoolean("cvRequired") != true || command.cv != null) { "Esta oferta solicita un CV. Adjunta un PDF antes de enviar" }
        require(opportunity.exists() && opportunity.getString("status") == "published" && opportunity.getString("ownerId") != command.applicantId) { "La oportunidad ya no está disponible" }
        require((opportunity.getTimestamp("applicationDeadline")?.seconds ?: Long.MAX_VALUE) > System.currentTimeMillis() / 1000) { "El plazo para postular terminó" }
        require((opportunity.getLong("selectedCount") ?: 0) < (opportunity.getLong("vacancies") ?: 0)) { "Las vacantes de esta oportunidad ya están cubiertas" }
        val name = requireNotNull(profile.getString("displayName")) { "Completa tu perfil antes de postular" }
        val ref = opportunity.reference.collection("applications").document(command.applicantId)
        val existing = ref.get(Source.SERVER).await()
        val reapplying = existing.exists() && existing.getString("status") in setOf("withdrawn", "cancelled")
        if (existing.exists() && command.candidacy != null && existing.get("candidacy.submissionId") == command.candidacy.submissionId) return
        require(!existing.exists() || reapplying) { "Ya postulaste a esta oportunidad" }
        val usePilotStorage = command.cv != null && command.cv.bytes.size > 700_000
        if (usePilotStorage) require(cvStorage.pilotEnabled()) {
            "Este PDF supera 700 kB. Elige un archivo más pequeño o usa una cuenta autorizada para documentos de hasta 5 MB"
        }
        val questions = screeningQuestions(opportunity.get("screeningQuestions"))
        require(command.screeningAnswers.size == questions.size && command.screeningAnswers.map { it.questionId }.distinct().size == questions.size) { "Responde las preguntas de la oferta" }
        questions.forEachIndexed { index, question ->
            val answer = command.screeningAnswers[index]
            require(answer.questionId == question.id && question.answerError(answer.value) == null) { question.answerError(answer.value) ?: "Recarga las preguntas de la oferta" }
        }
        val base = mapOf(
            "screeningQuestions" to questions.map { it.fields() }, "screeningAnswers" to command.screeningAnswers.map { mapOf("questionId" to it.questionId, "value" to it.value) },
            "applicantId" to command.applicantId, "applicantName" to name, "applicantSkills" to skills,
            "applicantAvailability" to availability, "applicantExperience" to profile.getString("experience").orEmpty(),
            "applicantDistrict" to profile.getString("district").orEmpty(), "applicantEducation" to profile.getString("education").orEmpty(),
            "applicantPortfolio" to profile.getString("portfolio").orEmpty(), "status" to "pending", "createdAt" to FieldValue.serverTimestamp(), "cvAttached" to (command.cv != null),
        ) + (command.candidacy?.let { value -> mapOf("candidacy" to mapOf("submissionId" to value.submissionId,
            "presentation" to value.presentation, "availabilityConfirmed" to value.availabilityConfirmed, "reviewed" to value.reviewed, "cvLabel" to value.cvLabel, "reviewedConditions" to value.reviewedConditions)) } ?: emptyMap())
        val previousCv = ref.collection("privateFiles").document("cv").get(Source.SERVER).await()
        var remoteCv: SupabaseCvStorage.StoredCv? = null
        if (command.cv != null && usePilotStorage) {
            remoteCv = cvStorage.upload(command.applicantId, command.cv)
            try {
                cvStorage.share(remoteCv.path, command.applicantId, opportunity.getString("ownerId").orEmpty(), command.opportunityId)
            } catch (error: Exception) {
                runCatching { cvStorage.delete(remoteCv.path) }
                throw error
            }
        }
        val batch = firestore.batch()
        if (reapplying) batch.update(ref, base + mapOf("withdrawnAt" to FieldValue.delete(), "selectedAt" to FieldValue.delete(), "completedAt" to FieldValue.delete(), "reviewedAt" to FieldValue.delete(), "decisionAt" to FieldValue.delete(), "viewedAt" to FieldValue.delete(), "interviewAt" to FieldValue.delete(), "currentInterviewId" to FieldValue.delete(), "shortlistedAt" to FieldValue.delete(), "firstEmployerReplyAt" to FieldValue.delete(), "firstEmployerReplyMessageId" to FieldValue.delete()) + if (command.candidacy == null) mapOf("candidacy" to FieldValue.delete()) else emptyMap())
        else batch.set(ref, base)
        val cvRef = ref.collection("privateFiles").document("cv")
        command.cv?.let { upload ->
            val stored = remoteCv
            if (stored == null) {
                batch.set(cvRef, mapOf("data" to Blob.fromBytes(upload.bytes), "contentType" to "application/pdf", "updatedAt" to FieldValue.serverTimestamp()))
            } else {
                batch.set(cvRef, mapOf("provider" to "supabase", "storagePath" to stored.path, "fileName" to stored.fileName, "size" to stored.size, "contentType" to stored.contentType, "status" to "available", "updatedAt" to FieldValue.serverTimestamp()))
            }
        }
        if (reapplying && command.cv == null) batch.delete(cvRef)
        try {
            batch.commit().await()
        } catch (error: Exception) {
            remoteCv?.let { runCatching { cvStorage.revokeShare(it.path) }; runCatching { cvStorage.delete(it.path) } }
            throw error
        }
        if (reapplying && previousCv.getString("provider") == "supabase") runCatching { cvStorage.revokeShare(previousCv.getString("storagePath").orEmpty()) }
        pe.tuempuje.app.notifications.NotificationEvents.enqueue(command.applicantId, command.opportunityId, command.applicantId, "application")
    }

    override suspend fun edit(command: EditOpportunityCommand) {
        rest?.let { it.update(command.opportunityId, command.draft.request()); return }
        val ref = firestore.collection("opportunities").document(command.opportunityId)
        val current = ref.get(Source.SERVER).await()
        require(current.exists() && current.getString("ownerId") == command.ownerId && current.getString("status") in setOf("published", "review") && (current.getLong("selectedCount") ?: 0L) == 0L) { "No puedes editar esta oportunidad" }
        val draft = command.draft
        val profile = firestore.collection("users").document(command.ownerId).get(Source.SERVER).await()
        val business = if (draft.includeBusiness) {
            val organization = profile.getString("organization").orEmpty()
            require(organization.length in 2..100) { "Completa el perfil de empresa antes de publicar" }
            mapOf("publicBusinessName" to organization, "publicBusinessSector" to profile.getString("businessSector").orEmpty(), "publicBusinessDescription" to profile.getString("businessDescription").orEmpty())
        } else mapOf("publicBusinessName" to FieldValue.delete(), "publicBusinessSector" to FieldValue.delete(), "publicBusinessDescription" to FieldValue.delete())
        val criteriaChanged = current.getString("description") != draft.description.trim() || current.getString("requirements") != draft.requirements.trim() || current.getBoolean("noExperienceRequired") != draft.noExperienceRequired
        val previousCriteria = if (criteriaChanged) ref.collection("requirements").get(Source.SERVER).await().documents else emptyList()
        firestore.runTransaction { tx ->
        val fresh = tx.get(ref)
        require(fresh.getTimestamp("updatedAt") == current.getTimestamp("updatedAt")) { "La oferta cambió; recarga antes de guardar" }
        previousCriteria.forEach { tx.delete(it.reference) }
        tx.update(ref, mapOf(
            "title" to draft.title.trim(), "description" to draft.description.trim(), "location" to draft.location.trim(),
            "pay" to draft.pay.trim(), "duration" to draft.duration.trim(), "requirements" to draft.requirements.trim(),
            "vacancies" to draft.vacancies, "category" to draft.category.trim(), "noExperienceRequired" to draft.noExperienceRequired,
            "contractType" to draft.contractType, "jornada" to draft.jornada, "minimumEducation" to draft.minimumEducation, "experienceMonths" to draft.experienceMonths,
            "urgent" to draft.urgent, "inclusive" to draft.inclusive, "workMode" to draft.workMode, "updatedAt" to FieldValue.serverTimestamp(),
        ) + business + if (command.deadlineChanged) mapOf("applicationDeadline" to (draft.applicationDeadlineMillis?.let { Timestamp(Date(it)) } ?: FieldValue.delete())) else emptyMap())
        }.await()
    }

    override suspend fun remove(ownerId: String, opportunityId: String) {
        rest?.let { it.remove(opportunityId); return }
        val ref = firestore.collection("opportunities").document(opportunityId)
        val current = ref.get(Source.SERVER).await()
        require(current.exists() && current.getString("ownerId") == ownerId && current.getString("status") in setOf("published", "closed", "review")) { "No puedes retirar esta oportunidad" }
        ref.update(mapOf("status" to "removed", "removedAt" to FieldValue.serverTimestamp())).await()
    }

    override suspend fun removePublicBusiness(ownerId: String, opportunityId: String) {
        val ref = firestore.collection("opportunities").document(opportunityId)
        val current = ref.get(Source.SERVER).await()
        require(current.exists() && current.getString("ownerId") == ownerId) { "No puedes modificar esta oportunidad" }
        ref.update(
            mapOf(
                "publicBusinessName" to FieldValue.delete(),
                "publicBusinessSector" to FieldValue.delete(),
                "publicBusinessDescription" to FieldValue.delete(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
    }

    override suspend fun candidateCv(opportunityId: String, applicantId: String): ByteArray? {
        val snapshot = firestore.collection("opportunities").document(opportunityId).collection("applications").document(applicantId)
            .collection("privateFiles").document("cv").get(Source.SERVER).await()
        if (snapshot.getString("provider") == "supabase") {
            val path = snapshot.getString("storagePath").orEmpty()
            require(path.isNotBlank()) { "El CV no está disponible" }
            val data = cvStorage.download(path)
            require(data.size in 5..5_000_000 && data.copyOfRange(0, 5).contentEquals("%PDF-".toByteArray()))
            return data
        }
        val data = snapshot.getBlob("data")?.toBytes() ?: return null
        require(data.size in 5..700_000 && data.copyOfRange(0, 5).contentEquals("%PDF-".toByteArray()))
        return data
    }

    override suspend fun selectCandidate(ownerId: String, opportunityId: String, applicantId: String) {
        val job = firestore.collection("opportunities").document(opportunityId)
        val application = job.collection("applications").document(applicantId)
        firestore.runTransaction { tx ->
            val currentJob = tx.get(job); val currentApplication = tx.get(application)
            val invitation = currentApplication.getString("currentInterviewId")?.takeIf { it.matches(Regex("[a-f0-9-]{36}")) }
                ?.let { tx.get(application.collection("interviews").document(it)) }
            val selected = currentJob.getLong("selectedCount") ?: 0L
            val vacancies = currentJob.getLong("vacancies") ?: 0L
            check(currentJob.getString("ownerId") == ownerId && currentJob.getString("status") in setOf("published", "closed") && selected < vacancies && currentApplication.getString("status") in setOf("pending", "reviewing", "shortlisted", "interview"))
            if (invitation?.exists() == true && invitation.getString("status") in setOf("proposed", "reschedule")) tx.update(invitation.reference, mapOf("status" to "cancelled", "updatedAt" to FieldValue.serverTimestamp(), "cancelledAt" to FieldValue.serverTimestamp()))
            tx.update(job, mapOf("selectedCount" to selected + 1, "lastSelectedApplicantId" to applicantId))
            tx.update(application, mapOf("status" to "selected", "selectedAt" to FieldValue.serverTimestamp()))
        }.await()
        pe.tuempuje.app.notifications.NotificationEvents.enqueue(ownerId, opportunityId, applicantId, "status")
    }

    override suspend fun withdraw(applicantId: String, opportunityId: String) {
        val job = firestore.collection("opportunities").document(opportunityId)
        val application = job.collection("applications").document(applicantId)
        val cv = application.collection("privateFiles").document("cv").get(Source.SERVER).await()
        if (cv.getString("provider") == "supabase") {
            val path = cv.getString("storagePath").orEmpty()
            require(path.isNotBlank()) { "No se pudo retirar la postulación; vuelve a intentarlo" }
            cvStorage.revokeShare(path)
        }
        firestore.runTransaction { tx ->
            val parent = tx.get(job); val current = tx.get(application)
            check(current.getString("applicantId") == applicantId)
            when (current.getString("status")) {
                "pending", "reviewing", "shortlisted", "interview" -> Unit
                "selected" -> {
                    val count = parent.getLong("selectedCount") ?: 0L
                    check(count > 0); tx.update(job, mapOf("selectedCount" to count - 1, "lastWithdrawnApplicantId" to applicantId))
                }
                else -> error("La postulación no puede retirarse")
            }
            tx.update(application, mapOf("status" to "withdrawn", "withdrawnAt" to FieldValue.serverTimestamp()))
            tx.delete(application.collection("privateFiles").document("cv"))
        }.await()
        pe.tuempuje.app.notifications.NotificationEvents.enqueue(applicantId, opportunityId, applicantId, "status")
    }

    override suspend fun changeStatus(ownerId: String, opportunityId: String, close: Boolean) {
        val job = firestore.collection("opportunities").document(opportunityId)
        val current = job.get(Source.SERVER).await()
        check(current.getString("ownerId") == ownerId && current.getString("status") == if (close) "published" else "closed")
        job.update(mapOf("status" to if (close) "closed" else "published", "statusChangedAt" to FieldValue.serverTimestamp())).await()
    }

    override suspend fun markViewed(ownerId: String, opportunityId: String, applicantId: String) {
        val job = firestore.collection("opportunities").document(opportunityId)
        val app = job.collection("applications").document(applicantId)
        firestore.runTransaction { tx ->
            val opportunity = tx.get(job); val application = tx.get(app)
            require(opportunity.getString("ownerId") == ownerId && services.auth.currentUser?.uid == ownerId) { "No puedes abrir esta candidatura" }
            if (application.exists() && application.getTimestamp("viewedAt") == null) tx.update(app, "viewedAt", FieldValue.serverTimestamp())
        }.await()
    }
    override suspend fun updateCandidateStatus(ownerId: String, opportunityId: String, applicantId: String, status: String) {
        require(status in setOf("reviewing", "shortlisted", "interview", "rejected"))
        val job = firestore.collection("opportunities").document(opportunityId)
        val app = job.collection("applications").document(applicantId)
        firestore.runTransaction { tx ->
            val opportunity = tx.get(job); val current = tx.get(app)
            val interviewId = current.getString("currentInterviewId")?.takeIf { it.matches(Regex("[a-f0-9-]{36}")) }
            val interview = interviewId?.let { tx.get(app.collection("interviews").document(it)) }
            require(opportunity.getString("ownerId") == ownerId && services.auth.currentUser?.uid == ownerId && opportunity.getString("status") in setOf("published", "closed")) { "No puedes gestionar esta candidatura" }
            require(canMoveCandidate(current.getString("status").orEmpty(), status)) { "La etapa cambió. Revisa el estado actual" }
            val timestampField = when (status) { "reviewing" -> "reviewedAt"; "shortlisted" -> "shortlistedAt"; "interview" -> "interviewAt"; else -> "decisionAt" }
            if (current.getString("status") == "interview" && status != "interview" && interview?.exists() == true && interview.getString("status") != "cancelled") {
                tx.update(interview.reference, mapOf("status" to "cancelled", "updatedAt" to FieldValue.serverTimestamp(), "cancelledAt" to FieldValue.serverTimestamp()))
            }
            tx.update(app, mapOf("status" to status, timestampField to FieldValue.serverTimestamp()))
        }.await()
        pe.tuempuje.app.notifications.NotificationEvents.enqueue(ownerId, opportunityId, applicantId, "status")
    }

    override suspend fun cancelSelection(ownerId: String, opportunityId: String, applicantId: String) {
        val job = firestore.collection("opportunities").document(opportunityId)
        val application = job.collection("applications").document(applicantId)
        firestore.runTransaction { tx ->
            val currentJob = tx.get(job); val currentApplication = tx.get(application)
            val count = currentJob.getLong("selectedCount") ?: 0L
            check(currentJob.getString("ownerId") == ownerId && currentJob.getString("status") in setOf("published", "closed") && count > 0 && currentApplication.getString("status") == "selected")
            tx.update(job, mapOf("selectedCount" to count - 1, "lastCancelledApplicantId" to applicantId))
            tx.update(application, mapOf("status" to "cancelled", "decisionAt" to FieldValue.serverTimestamp()))
        }.await()
        pe.tuempuje.app.notifications.NotificationEvents.enqueue(ownerId, opportunityId, applicantId, "status")
    }

    override suspend fun completeCandidate(ownerId: String, opportunityId: String, applicantId: String) {
        val job = firestore.collection("opportunities").document(opportunityId)
        val application = job.collection("applications").document(applicantId)
        firestore.runTransaction { tx ->
            check(tx.get(job).getString("ownerId") == ownerId && tx.get(application).getString("status") == "selected")
            tx.update(application, mapOf("status" to "completed", "completedAt" to FieldValue.serverTimestamp()))
        }.await()
        pe.tuempuje.app.notifications.NotificationEvents.enqueue(ownerId, opportunityId, applicantId, "status")
    }

    override suspend fun confirmCompletedWork(applicantId: String, opportunityId: String) {
        val application = firestore.collection("opportunities").document(opportunityId).collection("applications").document(applicantId)
        check(application.get(Source.SERVER).await().getString("status") == "completed")
        application.update("workerConfirmedAt", FieldValue.serverTimestamp()).await()
        pe.tuempuje.app.notifications.NotificationEvents.enqueue(applicantId, opportunityId, applicantId, "status")
    }
}
