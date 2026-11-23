package pe.tuempuje.app.data

import kotlinx.coroutines.tasks.await
import pe.tuempuje.app.domain.repository.ProfilePurpose
import pe.tuempuje.app.domain.repository.ProfileRepository

/** Adaptador de perfil para Firebase. Mantiene detalles de Firestore fuera de presentación. */
class FirebaseProfileRepository(private val services: FirebaseServices) : ProfileRepository {
    override suspend fun savePurpose(uid: String, purpose: ProfilePurpose) {
        require(purpose.role in setOf("worker", "employer")) { "Selecciona una opción válida" }
        require(services.auth.currentUser?.uid == uid) { "Tu sesión cambió; vuelve a intentarlo" }
        val profile = services.firestore.collection("users").document(uid)
        services.firestore.runTransaction { transaction ->
            val existing = transaction.get(profile)
            check(existing.exists()) { "Completa tu cuenta antes de continuar" }
            val accountType = if (purpose.role == "employer") "company" else "person"
            val updates = mutableMapOf<String, Any>(
                "role" to purpose.role,
                "accountType" to accountType,
                "interests" to purpose.interests.sorted(),
            )
            if (accountType == "company") {
                require(purpose.companyName.trim().length in 2..100) { "Indica el nombre de tu empresa" }
                updates["organization"] = purpose.companyName.trim()
                updates["businessType"] = "NEGOCIO"
            } else if (existing.getString("businessType") == "NEGOCIO") {
                updates["businessType"] = "PERSONA"
            }
            transaction.update(profile, updates)
        }.await()
    }
}
