package pe.tuempuje.app.data

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.MetadataChanges
import kotlinx.coroutines.tasks.await
import pe.tuempuje.app.domain.model.WorkReference
import pe.tuempuje.app.domain.repository.Subscription
import pe.tuempuje.app.domain.repository.TrustRepository

/** Implementación Firebase de referencias y reportes; la UI no conoce Firestore. */
class FirebaseTrustRepository(private val services: FirebaseServices) : TrustRepository {
    private val firestore get() = services.firestore

    private fun com.google.firebase.firestore.DocumentSnapshot.toReference() = WorkReference(
        id = id,
        workerId = getString("workerId").orEmpty(),
        authorName = getString("authorName").orEmpty(),
        title = getString("title").orEmpty(),
        text = getString("text").orEmpty(),
        visible = getBoolean("visible") == true,
        moderationHidden = getBoolean("moderationHidden") == true,
    )

    private fun subscription(registration: com.google.firebase.firestore.ListenerRegistration) = Subscription { registration.remove() }

    override fun observeReference(opportunityId: String, applicantId: String, callback: (Result<WorkReference?>) -> Unit): Subscription = subscription(
        firestore.collection("workReferences").document("${opportunityId}_${applicantId}")
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) callback(Result.failure(error))
                else callback(Result.success(snapshot?.takeIf { it.exists() && !it.metadata.hasPendingWrites() }?.toReference()))
            },
    )

    override fun observePublicReferences(applicantId: String, callback: (Result<List<WorkReference>>) -> Unit): Subscription = subscription(
        firestore.collection("workReferences").whereEqualTo("workerId", applicantId).whereEqualTo("visible", true)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) callback(Result.failure(error))
                else callback(Result.success(snapshot?.documents.orEmpty().filterNot { it.metadata.hasPendingWrites() }.map { it.toReference() }))
            },
    )

    override suspend fun writeReference(opportunityId: String, reference: WorkReference, authorId: String) {
        firestore.collection("workReferences").document(reference.id).set(
            mapOf(
                "opportunityId" to opportunityId, "workerId" to reference.workerId,
                "authorId" to authorId, "authorName" to reference.authorName, "title" to reference.title,
                "text" to reference.text, "visible" to false, "createdAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
    }

    override suspend fun setReferenceVisibility(referenceId: String, workerId: String, visible: Boolean) {
        require(services.auth.currentUser?.uid == workerId) { "Tu sesión cambió; vuelve a intentarlo" }
        firestore.collection("workReferences").document(referenceId).update("visible", visible).await()
    }

    override suspend fun disputeReference(referenceId: String, workerId: String, details: String) {
        require(services.auth.currentUser?.uid == workerId) { "Tu sesión cambió; vuelve a intentarlo" }
        firestore.collection("referenceDisputes").document(referenceId).set(
            mapOf("referenceId" to referenceId, "workerId" to workerId, "details" to details, "status" to "open", "createdAt" to FieldValue.serverTimestamp()),
        ).await()
    }

    override suspend fun reportOpportunity(reporterId: String, opportunityId: String, title: String?, reason: String, details: String) {
        require(services.auth.currentUser?.uid == reporterId) { "Tu sesión cambió; vuelve a intentarlo" }
        firestore.collection("reports").document("${reporterId}_${opportunityId}").set(
            mapOf("reporterId" to reporterId, "opportunityId" to opportunityId, "reason" to reason, "details" to details,
                "status" to "open", "createdAt" to FieldValue.serverTimestamp()) + (title?.let { mapOf("opportunityTitle" to it) } ?: emptyMap()),
        ).await()
    }
}
