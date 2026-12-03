package pe.tuempuje.app.data

import com.google.firebase.auth.FirebaseAuth
import pe.tuempuje.app.domain.repository.SessionRepository
import pe.tuempuje.app.domain.repository.Subscription

/** Adaptador de Firebase Authentication para la capa de dominio/presentación. */
class FirebaseSessionRepository(private val services: FirebaseServices) : SessionRepository {
    override fun isAnonymous(): Boolean = services.auth.currentUser?.isAnonymous == true

    override fun currentUserId(): String? = services.auth.currentUser?.uid

    override fun observeAuthState(callback: (String?) -> Unit): Subscription {
        val listener = FirebaseAuth.IdTokenListener { callback(it.currentUser?.uid) }
        services.auth.addIdTokenListener(listener)
        return Subscription { services.auth.removeIdTokenListener(listener) }
    }
}
