package pe.tuempuje.app.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

data class ReportEntry(val title: String, val reason: String, val details: String, val status: String, val resolution: String, val createdAt: Long)

class ReportsRepository(private val firestore: FirebaseFirestore) {
    fun observe(uid: String, conversations: Boolean, callback: (Result<List<ReportEntry>>) -> Unit): ListenerRegistration {
        val collection = if (conversations) "conversationReports" else "reports"
        return firestore.collection(collection).whereEqualTo("reporterId", uid).limit(50)
            .addSnapshotListener { snapshot, failure ->
                if (failure != null) callback(Result.failure(failure))
                else if (snapshot != null) callback(Result.success(snapshot.documents.map {
                    ReportEntry(if (conversations) "Conversación" else it.getString("opportunityTitle").orEmpty(),
                        it.getString("reason").orEmpty(), it.getString("details").orEmpty(),
                        it.getString("status").orEmpty(), it.getString("resolution").orEmpty(),
                        it.getTimestamp("createdAt")?.seconds ?: 0L)
                }))
            }
    }
}
