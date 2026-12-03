package pe.tuempuje.app.domain.repository

/** Estado de sesión requerido por presentación, independiente del proveedor de identidad. */
interface SessionRepository {
    fun isAnonymous(): Boolean = false
    fun currentUserId(): String?
    fun observeAuthState(callback: (String?) -> Unit): Subscription
}
