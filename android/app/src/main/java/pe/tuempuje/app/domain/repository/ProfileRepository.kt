package pe.tuempuje.app.domain.repository

/** Preferencias que determinan el recorrido principal de una cuenta. */
data class ProfilePurpose(
    val role: String,
    val interests: Set<String>,
    val companyName: String = "",
)

/** Contrato de perfil: el dominio no sabe si se persiste en Firebase u otra fuente. */
interface ProfileRepository {
    suspend fun savePurpose(uid: String, purpose: ProfilePurpose)
}
