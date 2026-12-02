package pe.tuempuje.app.domain.repository

import pe.tuempuje.app.domain.model.ApplyToOpportunityCommand
import pe.tuempuje.app.domain.model.EditOpportunityCommand
import pe.tuempuje.app.domain.model.PublishOpportunityCommand
import pe.tuempuje.app.domain.model.ApplicationProfile
import pe.tuempuje.app.domain.model.Candidate
import pe.tuempuje.app.domain.model.Opportunity

fun interface Subscription { fun cancel() }

data class OpportunityProfileSnapshot(
    val exists: Boolean,
    val applicationProfile: ApplicationProfile,
    val role: String?,
    val accountType: String?,
    val interests: Set<String>,
    val organization: String,
    val businessSector: String,
    val businessDescription: String,
    val profileReady: Boolean,
)

data class OpportunityFeedSnapshot(val opportunities: List<Opportunity>, val fromCache: Boolean)
data class ApplicationSnapshot(
    val statuses: Map<String, String>,
    val confirmedWork: Map<String, Boolean>,
    /** Server timestamp of the last application sent by this account. */
    val submittedAtSeconds: Map<String, Long> = emptyMap(),
    /** Whether this application includes a PDF stored in its private record. */
    val cvAttached: Map<String, Boolean> = emptyMap(),
    val viewedAtSeconds: Map<String, Long> = emptyMap(),
    val changedAtSeconds: Map<String, Long> = emptyMap(),
)

/** Contrato del dominio: no conoce Firebase, Retrofit ni componentes Android. */
interface OpportunityRepository {
    fun observeProfile(uid: String, callback: (Result<OpportunityProfileSnapshot>) -> Unit): Subscription
    fun observeOwn(uid: String, callback: (Result<List<Opportunity>>) -> Unit): Subscription
    fun observePublished(uid: String, callback: (Result<OpportunityFeedSnapshot>) -> Unit): Subscription
    suspend fun loadRemotePublished(uid: String): OpportunityFeedSnapshot?
    fun observeApplications(uid: String, callback: (Result<ApplicationSnapshot>) -> Unit): Subscription
    fun observeOpportunity(uid: String, opportunityId: String, callback: (Result<Opportunity?>) -> Unit): Subscription
    fun observeCandidates(ownerId: String, opportunityId: String, callback: (Result<List<Candidate>>) -> Unit): Subscription
    suspend fun markViewed(ownerId: String, opportunityId: String, applicantId: String) {}
    suspend fun publish(command: PublishOpportunityCommand)
    suspend fun apply(command: ApplyToOpportunityCommand)
    suspend fun edit(command: EditOpportunityCommand)
    suspend fun remove(ownerId: String, opportunityId: String)
    suspend fun removePublicBusiness(ownerId: String, opportunityId: String)
    suspend fun candidateCv(opportunityId: String, applicantId: String): ByteArray?
    suspend fun selectCandidate(ownerId: String, opportunityId: String, applicantId: String)
    suspend fun withdraw(applicantId: String, opportunityId: String)
    suspend fun changeStatus(ownerId: String, opportunityId: String, close: Boolean)
    suspend fun updateCandidateStatus(ownerId: String, opportunityId: String, applicantId: String, status: String)
    suspend fun cancelSelection(ownerId: String, opportunityId: String, applicantId: String)
    suspend fun completeCandidate(ownerId: String, opportunityId: String, applicantId: String)
    suspend fun confirmCompletedWork(applicantId: String, opportunityId: String)
}
