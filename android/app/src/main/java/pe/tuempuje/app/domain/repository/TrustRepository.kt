package pe.tuempuje.app.domain.repository

import pe.tuempuje.app.domain.model.WorkReference

/** Operaciones de confianza y seguridad asociadas a oportunidades. */
interface TrustRepository {
    fun observeReference(opportunityId: String, applicantId: String, callback: (Result<WorkReference?>) -> Unit): Subscription
    fun observePublicReferences(applicantId: String, callback: (Result<List<WorkReference>>) -> Unit): Subscription
    suspend fun writeReference(opportunityId: String, reference: WorkReference, authorId: String)
    suspend fun setReferenceVisibility(referenceId: String, workerId: String, visible: Boolean)
    suspend fun disputeReference(referenceId: String, workerId: String, details: String)
    suspend fun reportOpportunity(reporterId: String, opportunityId: String, title: String?, reason: String, details: String)
}
