package pe.tuempuje.app.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.tasks.await

data class JournalEntry(val id: String, val title: String, val description: String, val skills: String, val kind: String, val context: String, val learning: String, val period: String)

class JournalRepository(firestore: FirebaseFirestore, uid: String) : JournalGateway {
    private val collection = firestore.collection("users").document(uid).collection("journal")
    override fun newId(): String = collection.document().id
    override fun observe(callback: (Result<List<JournalEntry>>) -> Unit): JournalSubscription =
        collection.limit(50).addSnapshotListener { snapshot, failure ->
            if (failure != null) callback(Result.failure(failure))
            else if (snapshot != null) callback(Result.success(snapshot.documents.filterNot { it.metadata.hasPendingWrites() }
                .sortedByDescending { it.getTimestamp("updatedAt")?.seconds ?: 0L }
                .map { JournalEntry(it.id, it.getString("title").orEmpty(), it.getString("description").orEmpty(), it.getString("skills").orEmpty(), it.getString("kind").orEmpty(), it.getString("context").orEmpty(), it.getString("learning").orEmpty(), it.getString("period").orEmpty()) }))
        }.let { listener -> JournalSubscription { listener.remove() } }
    override suspend fun delete(id: String) { collection.document(id).delete().await() }
    override suspend fun save(entry: JournalEntry, isNew: Boolean) {
        val data = mutableMapOf<String, Any>("title" to entry.title, "description" to entry.description, "skills" to entry.skills, "kind" to entry.kind, "context" to entry.context, "learning" to entry.learning, "period" to entry.period, "updatedAt" to FieldValue.serverTimestamp())
        if (isNew) data["createdAt"] = FieldValue.serverTimestamp()
        if (isNew) collection.document(entry.id).set(data).await() else collection.document(entry.id).update(data).await()
    }
}
