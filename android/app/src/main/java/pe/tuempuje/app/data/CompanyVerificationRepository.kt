package pe.tuempuje.app.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await
import pe.tuempuje.app.domain.model.validCorporateDomain
import pe.tuempuje.app.domain.model.validRuc

class CompanyVerificationRepository(private val auth: FirebaseAuth, private val db: FirebaseFirestore) {
    fun observe(uid: String, privateRequest: Boolean, callback: (String?, String?, Throwable?) -> Unit): com.google.firebase.firestore.ListenerRegistration =
        db.collection(if (privateRequest) "companyVerificationRequests" else "companyVerifications").document(uid)
            .addSnapshotListener { snapshot, error -> callback(snapshot?.getString("status"), snapshot?.getString("organization"), error) }

    suspend fun request(uid: String, kind: String, raw: String) {
        val user = auth.currentUser
        require(user?.uid == uid && user.isEmailVerified && !user.isAnonymous) { "Verifica tu correo antes de solicitar la revisión" }
        val value = raw.trim().lowercase()
        require(if (kind == "ruc") validRuc(value) else kind == "domain" && validCorporateDomain(value, user.email.orEmpty())) {
            if (kind == "ruc") "Revisa los once dígitos y el dígito verificador del RUC" else "Usa el dominio de tu correo corporativo verificado"
        }
        val profile = db.collection("users").document(uid).get(Source.SERVER).await()
        require(profile.getString("accountType") == "company") { "Esta revisión está disponible para cuentas de empresa" }
        val organization = profile.getString("organization").orEmpty()
        require(organization.length in 2..100) { "Completa el nombre de tu empresa" }
        val ref = db.collection("companyVerificationRequests").document(uid)
        db.runTransaction { tx ->
            require(tx.get(ref).getString("status") != "pending") { "Ya tienes una revisión pendiente" }
            tx.set(ref, mapOf("ownerId" to uid, "organization" to organization, "kind" to kind, "value" to value,
                "status" to "pending", "requestedAt" to FieldValue.serverTimestamp()))
        }.await()
    }
}
