package pe.tuempuje.app.auth

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.tasks.await

/** Acceso a perfiles confirmados por el servidor. */
internal class AccountProfileRepository(private val firestore: FirebaseFirestore) {
    suspend fun load(uid: String): DocumentSnapshot =
        firestore.collection("users").document(uid).get(Source.SERVER).await()

    suspend fun merge(uid: String, fields: Map<String, Any?>) {
        firestore.collection("users").document(uid).set(fields, SetOptions.merge()).await()
    }

    suspend fun update(uid: String, fields: Map<String, Any>) {
        firestore.collection("users").document(uid).update(fields).await()
    }

    suspend fun requestDeletion(uid: String): Boolean {
        val request = firestore.collection("deletionRequests").document(uid)
        return firestore.runTransaction { transaction ->
            if (transaction.get(request).exists()) false
            else {
                transaction.set(request, mapOf("status" to "pending", "requestedAt" to FieldValue.serverTimestamp()))
                true
            }
        }.await()
    }

    fun observeDeletionRequest(uid: String, callback: (Boolean, Throwable?) -> Unit): ListenerRegistration =
        firestore.collection("deletionRequests").document(uid).addSnapshotListener { snapshot, error ->
            callback(snapshot?.exists() == true && snapshot.metadata.hasPendingWrites().not(), error)
        }
}
