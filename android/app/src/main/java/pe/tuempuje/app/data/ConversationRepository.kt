package pe.tuempuje.app.data

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.CancellationException
import java.util.Date

data class ConversationMessage(val id: String, val sender: String, val text: String, val sentAt: Date?)

class ConversationRepository(private val firestore: FirebaseFirestore) : ConversationGateway {
    private fun application(jobId: String, applicantId: String) =
        firestore.collection("opportunities").document(jobId).collection("applications").document(applicantId)

    override fun observeSecurity(jobId: String, applicantId: String, uid: String, otherUid: String, callback: (Boolean?, Boolean?, Throwable?) -> Unit): List<ConversationSubscription> {
        val root = application(jobId, applicantId).collection("blocks")
        var mine: Boolean? = null
        var theirs: Boolean? = null
        var mineError: Throwable? = null
        var theirError: Throwable? = null
        return listOf(
            root.document(uid).addSnapshotListener(MetadataChanges.INCLUDE) { snap, error ->
                mineError = error
                mine = if (error == null) snap?.exists() else null
                callback(mine, theirs, mineError ?: theirError)
            }.asSubscription(),
            root.document(otherUid).addSnapshotListener(MetadataChanges.INCLUDE) { snap, error ->
                theirError = error
                theirs = if (error == null) snap?.exists() else null
                callback(mine, theirs, mineError ?: theirError)
            }.asSubscription(),
        )
    }

    override fun observeApplication(jobId: String, applicantId: String, callback: (String?, Throwable?) -> Unit): ConversationSubscription =
        application(jobId, applicantId).addSnapshotListener { snap, error -> callback(snap?.getString("status"), error) }.asSubscription()

    override fun observeMessages(jobId: String, applicantId: String, callback: (List<ConversationMessage>?, Throwable?) -> Unit): ConversationSubscription =
        application(jobId, applicantId).collection("messages").orderBy("createdAt").addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            callback(snapshot?.documents?.filterNot { it.metadata.hasPendingWrites() }?.map { doc ->
                ConversationMessage(doc.id, doc.getString("senderId").orEmpty(), doc.getString("text").orEmpty(), doc.getTimestamp("createdAt")?.toDate())
            }, error)
        }.asSubscription()

    override suspend fun setBlocked(jobId: String, applicantId: String, uid: String, blocked: Boolean) {
        val reference = application(jobId, applicantId).collection("blocks").document(uid)
        if (blocked) reference.set(mapOf("createdAt" to FieldValue.serverTimestamp())).await() else reference.delete().await()
    }

    /** Identificador estable para un mensaje nuevo; se reutiliza en los reintentos. */
    override fun newMessageId(jobId: String, applicantId: String): String =
        application(jobId, applicantId).collection("messages").document().id

    /**
     * Envío idempotente: si un intento anterior ya llegó al servidor, la regla rechaza la
     * sobrescritura y se comprueba que el documento exista para darlo por enviado.
     */
    override suspend fun send(jobId: String, applicantId: String, uid: String, text: String, messageId: String) {
        val reference = application(jobId, applicantId).collection("messages").document(messageId)
        try {
            reference.set(mapOf("senderId" to uid, "text" to text, "createdAt" to FieldValue.serverTimestamp())).await()
        } catch (failure: Exception) {
            if (failure is CancellationException) throw failure
            val stored = try { reference.get(Source.SERVER).await() }
                catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { null }
            if (stored?.exists() != true || stored.getString("senderId") != uid) throw failure
        }
        pe.tuempuje.app.notifications.NotificationEvents.enqueue(uid, jobId, applicantId, "message", messageId)
    }

    override suspend fun report(reportId: String, uid: String, jobId: String, applicantId: String, reason: String, details: String) {
        firestore.collection("conversationReports").document(reportId).set(mapOf(
            "reporterId" to uid, "opportunityId" to jobId, "applicantId" to applicantId,
            "reason" to reason, "details" to details, "status" to "open", "createdAt" to FieldValue.serverTimestamp(),
        )).await()
    }
}

private fun ListenerRegistration.asSubscription() = ConversationSubscription { remove() }
