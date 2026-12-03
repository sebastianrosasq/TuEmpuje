package pe.tuempuje.app.data

import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.delay
import org.json.JSONObject

/** A checkpoint is committed on the server between batches; an interrupted call is safe to resume. */
internal class AccountDeletionRepository(private val auth: FirebaseAuth) {
    suspend fun delete(): Boolean {
        val uid = auth.currentUser?.uid ?: error("Inicia sesión")
        val client = EdgeServiceClient(auth)
        repeat(16) {
            check(auth.currentUser?.uid == uid) { "La sesión cambió" }
            val result = client.post("delete-account", JSONObject().put("confirm", "ELIMINAR"))
            if (result.optBoolean("completed")) return true
            delay(300)
        }
        return false
    }
}
