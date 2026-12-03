package pe.tuempuje.app.data

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

internal data class CandidateNote(val text: String = "", val revision: String = "")
internal class CandidateNotesRepository(private val services: FirebaseServices, jobId: String, applicantId: String) {
    private val job = services.firestore.collection("opportunities").document(jobId)
    private val application = job.collection("applications").document(applicantId)
    private val ref = application.collection("notes").document("current")
    private fun DocumentSnapshot.note(): CandidateNote {
        val stamp = getTimestamp("updatedAt")
        return CandidateNote(getString("text").orEmpty(), stamp?.let { "${it.seconds.toString().padStart(12, '0')}:${it.nanoseconds.toString().padStart(9, '0')}" }.orEmpty())
    }
    val note = callbackFlow {
        val listener = ref.addSnapshotListener(MetadataChanges.INCLUDE) { value, error ->
            if (error != null) close(error)
            else if (value != null && !value.metadata.hasPendingWrites()) trySend(value.note())
        }
        awaitClose { listener.remove() }
    }
    suspend fun save(text: String, expected: String): CandidateNote {
        require(text.length <= 2000)
        val uid = services.auth.currentUser?.uid ?: error("Inicia sesión")
        services.firestore.runTransaction { tx ->
            val parent = tx.get(job); val applicant = tx.get(application); val previous = tx.get(ref)
            require(parent.getString("ownerId") == uid && applicant.exists()) { "No puedes guardar notas para esta candidatura" }
            require(previous.note().revision == expected) { "La nota cambió en otro dispositivo. Recarga su versión antes de guardar" }
            tx.set(ref, mapOf("ownerId" to uid, "text" to text.trim(), "schemaVersion" to 1,
                "createdAt" to (previous.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()), "updatedAt" to FieldValue.serverTimestamp()))
        }.await()
        return ref.get(Source.SERVER).await().note()
    }
}
