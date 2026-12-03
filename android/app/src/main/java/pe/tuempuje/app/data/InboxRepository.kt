package pe.tuempuje.app.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query

data class InboxApplication(val id: String, val name: String, val status: String)
data class InboxLastMessage(val id: String, val senderId: String, val text: String)

class InboxRepository(private val firestore: FirebaseFirestore) : InboxGateway {
    override fun observeApplications(jobId: String, callback: (List<InboxApplication>?, Throwable?) -> Unit): InboxSubscription =
        firestore.collection("opportunities").document(jobId).collection("applications").addSnapshotListener { snapshot, error ->
            callback(snapshot?.documents?.filterNot { it.metadata.hasPendingWrites() }?.map { doc ->
                InboxApplication(doc.id, doc.getString("applicantName").orEmpty().ifBlank { "Postulante" }, doc.getString("status").orEmpty())
            }, error)
        }.let { listener -> InboxSubscription { listener.remove() } }

    override fun observeLastMessage(jobId: String, applicantId: String, callback: (InboxLastMessage?, Throwable?) -> Unit): InboxSubscription =
        firestore.collection("opportunities").document(jobId).collection("applications").document(applicantId)
            .collection("messages").orderBy("createdAt", Query.Direction.DESCENDING).limit(1).addSnapshotListener { snapshot, error ->
                val doc = snapshot?.documents?.firstOrNull { !it.metadata.hasPendingWrites() }
                callback(doc?.let { InboxLastMessage(it.id, it.getString("senderId").orEmpty(), it.getString("text").orEmpty()) }, error)
            }.let { listener -> InboxSubscription { listener.remove() } }
}
