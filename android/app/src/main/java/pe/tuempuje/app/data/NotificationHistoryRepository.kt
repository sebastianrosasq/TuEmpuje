package pe.tuempuje.app.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

internal data class NotificationEntry(val id: String, val title: String, val body: String, val destination: String, val jobId: String, val applicantId: String, val read: Boolean, val createdAt: Long)
internal class NotificationHistoryRepository(private val db: FirebaseFirestore, private val uid: String) {
    private val collection get() = db.collection("users").document(uid).collection("notifications")
    fun observe() = callbackFlow {
        val registration = collection.orderBy("createdAt", Query.Direction.DESCENDING).limit(100).addSnapshotListener { snapshot, error ->
            if (error != null) close(error)
            else trySend(snapshot?.documents.orEmpty().map { d -> NotificationEntry(d.id, d.getString("title").orEmpty(), d.getString("body").orEmpty(), d.getString("destination").orEmpty(), d.getString("opportunityId").orEmpty(), d.getString("applicantId").orEmpty(), d.getBoolean("read") == true, d.getTimestamp("createdAt")?.toDate()?.time ?: 0) })
        }
        awaitClose { registration.remove() }
    }
    suspend fun read(id: String) { collection.document(id).update("read", true).await() }
}
