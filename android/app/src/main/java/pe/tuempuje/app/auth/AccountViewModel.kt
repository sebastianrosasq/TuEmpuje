package pe.tuempuje.app.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

data class AccountUiState(
    val loading: Boolean = true,
    val uid: String? = null,
    val email: String = "",
    val anonymousSession: Boolean = false,
    val emailVerified: Boolean = false,
    val displayName: String = "",
    val dni: String = "",
    val documentType: String = "DNI",
    val phone: String = "",
    val nationality: String = "",
    val skills: String = "",
    val experience: String = "",
    val availability: String = "",
    val district: String = "",
    val organization: String = "",
    val businessType: String = "",
    val accountType: String = "",
    val businessSector: String = "",
    val businessDescription: String = "",
    val education: String = "",
    val portfolio: String = "",
    val needsProfile: Boolean = false,
    val profileLoadFailed: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    val recoveryEmail: String? = null,
    val recoveryComplete: Boolean = false,
    val deletionPending: Boolean = false,
)

class AccountViewModel(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
) : ViewModel() {
    private val profiles = AccountProfileRepository(firestore)
    private val mutableState = MutableStateFlow(AccountUiState())
    val state: StateFlow<AccountUiState> = mutableState.asStateFlow()
    private var verifiedResetCode: String? = null
    private var recoveryRevision = 0
    private var operationActive = false
    private var verificationRetryAt = 0L
    private var deletionListener: ListenerRegistration? = null
    private var revision = 0
    private val unconfirmedProfileMessage = "No se confirmó el guardado del perfil, la operación podría completarse al reconectar, revisa tu perfil antes de reintentar"

    private val authListener = FirebaseAuth.AuthStateListener { source ->
        if (!operationActive) refresh(source.currentUser)
    }

    init {
        auth.addAuthStateListener(authListener)
    }

    fun browseAnonymously() {
        if (auth.currentUser != null) return
        runOperation {
            withTimeout(12_000) { auth.signInAnonymously().await() }
            mutableState.value = AccountUiState(loading = false, anonymousSession = true)
        }
    }

    fun createAccount(email: String, password: String) {
        val cleanEmail = email.trim()
        validateCredentials(cleanEmail, password, registering = true)?.let {
            mutableState.value = mutableState.value.copy(error = it)
            return
        }
        runOperation(timeoutMessage = "No se confirmó el registro. Intenta iniciar sesión antes de repetirlo") {
            val user = withTimeout(12_000) {
                val guest = auth.currentUser?.takeIf { it.isAnonymous }
                if (guest != null) guest.linkWithCredential(EmailAuthProvider.getCredential(cleanEmail, password)).await().user
                else auth.createUserWithEmailAndPassword(cleanEmail, password).await().user
            } ?: error("No se creó la cuenta")
            mutableState.value = signedIn(user).copy(needsProfile = true)
            try {
                withTimeout(12_000) { sendVerification(user) }
                verificationRetryAt = android.os.SystemClock.elapsedRealtime() + 60_000
                mutableState.value = mutableState.value.copy(message = "Revisa tu correo para verificar tu cuenta")
            } catch (failure: CancellationException) {
                if (failure !is TimeoutCancellationException) throw failure
                mutableState.value = mutableState.value.copy(message = "Tu cuenta está creada. Puedes reenviar el enlace")
            } catch (_: Exception) {
                mutableState.value = mutableState.value.copy(message = "Tu cuenta está creada. Puedes reenviar el enlace")
            }
        }
    }

    fun completeRegistration(name: String, phone: String, district: String, interests: Set<String>,
        availability: String, employer: Boolean, organization: String) {
        val failure = validateName(name.trim()) ?: identityError("", phone.trim(), "DNI") ?: when {
            district.trim().length !in 2..100 -> "Selecciona tu distrito"
            !employer && availability.trim().length !in 2..200 -> "Indica cuándo estás disponible"
            employer && organization.trim().length !in 2..100 -> "Ingresa el nombre de la empresa"
            else -> null
        }
        if (failure != null) { mutableState.value = mutableState.value.copy(error = failure); return }
        val user = auth.currentUser?.takeIf { !it.isAnonymous } ?: return
        if (!user.isEmailVerified) { mutableState.value = mutableState.value.copy(error = "Primero verifica tu correo"); return }
        runOperation {
            withTimeout(12_000) {
                profiles.merge(user.uid, mapOf("uid" to user.uid, "displayName" to name.trim(), "email" to user.email.orEmpty(),
                    "phone" to phone.trim(), "dni" to "", "documentType" to "DNI", "district" to district.trim(),
                    "interests" to interests.sorted(), "availability" to availability.trim(),
                    "role" to if (employer) "employer" else "worker", "accountType" to if (employer) "company" else "person",
                    "organization" to organization.trim()))
            }
            loadProfile(user)
        }
    }

    fun signIn(email: String, password: String) {
        val emailValue = email.trim()
        val validation = validateCredentials(emailValue, password)
        if (validation != null) {
            mutableState.value = mutableState.value.copy(error = validation)
            return
        }
        runOperation {
            val user = withTimeout(12_000) { auth.signInWithEmailAndPassword(emailValue, password).await() }.user
                ?: error("La sesión no se inició")
            loadProfile(user)
        }
    }

    fun clearFeedback() { mutableState.value = mutableState.value.copy(error = null, message = null) }

    fun resendVerification() {
        val user = auth.currentUser ?: return
        val wait = verificationRetryAt - android.os.SystemClock.elapsedRealtime()
        if (wait > 0) {
            mutableState.value = mutableState.value.copy(message = "Espera ${(wait / 1000) + 1} segundos antes de reenviar")
            return
        }
        runOperation {
            withTimeout(12_000) { sendVerification(user) }
            verificationRetryAt = android.os.SystemClock.elapsedRealtime() + 60_000
            mutableState.value = mutableState.value.copy(loading = false, message = "Te enviamos el enlace. Revisa también correo no deseado")
        }
    }

    fun checkEmailVerification() {
        val user = auth.currentUser ?: return
        runOperation {
            withTimeout(12_000) { user.reload().await(); user.getIdToken(true).await() }
            loadProfile(user)
            if (!user.isEmailVerified) mutableState.value = mutableState.value.copy(message = "Abre el enlace de tu correo y vuelve a comprobar")
        }
    }

    private suspend fun sendVerification(user: FirebaseUser) {
        auth.setLanguageCode("es")
        user.sendEmailVerification().await()
    }

    fun resetPassword(email: String) {
        val cleanEmail = email.trim()
        if (cleanEmail.length > 254 || !Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            mutableState.value = mutableState.value.copy(error = "Ingresa un correo válido para recuperar tu cuenta", message = null)
            return
        }
        runOperation {
            withTimeout(12_000) { auth.sendPasswordResetEmail(cleanEmail).await() }
            mutableState.value = AccountUiState(loading = false, message = "Si la cuenta existe, recibirás un correo para recuperar el acceso")
        }
    }

    fun verifyResetCode(code: String) {
        val request = ++recoveryRevision
        verifiedResetCode = null
        mutableState.value = mutableState.value.copy(loading = true, error = null, message = null, recoveryEmail = null, recoveryComplete = false)
        viewModelScope.launch {
            try {
                val email = withTimeout(12_000) { auth.verifyPasswordResetCode(code).await() }
                if (request != recoveryRevision) return@launch
                verifiedResetCode = code
                mutableState.value = mutableState.value.copy(loading = false, recoveryEmail = email)
            } catch (exception: CancellationException) {
                if (exception !is TimeoutCancellationException) throw exception
                if (request == recoveryRevision) mutableState.value = mutableState.value.copy(loading = false, error = "No se pudo verificar el enlace, revisa tu conexión")
            } catch (_: Exception) {
                if (request == recoveryRevision) mutableState.value = mutableState.value.copy(loading = false, error = "El enlace no es válido o ya venció, solicita uno nuevo")
            }
        }
    }

    fun confirmResetPassword(password: String) {
        val code = verifiedResetCode ?: return
        if (password.length < 8) {
            mutableState.value = mutableState.value.copy(error = "La contraseña debe tener al menos 8 caracteres")
            return
        }
        val request = recoveryRevision
        mutableState.value = mutableState.value.copy(loading = true, error = null)
        viewModelScope.launch {
            try {
                withTimeout(12_000) { auth.confirmPasswordReset(code, password).await() }
                if (request != recoveryRevision) return@launch
                verifiedResetCode = null
                mutableState.value = mutableState.value.copy(loading = false, recoveryEmail = null, recoveryComplete = true)
            } catch (exception: CancellationException) {
                if (exception !is TimeoutCancellationException) throw exception
                if (request == recoveryRevision) mutableState.value = mutableState.value.copy(loading = false, error = "No se confirmó el cambio, intenta iniciar sesión antes de volver a solicitar un enlace")
            } catch (_: Exception) {
                if (request == recoveryRevision) mutableState.value = mutableState.value.copy(loading = false, error = "No se pudo cambiar la contraseña, solicita un nuevo enlace")
            }
        }
    }

    fun clearRecovery() {
        recoveryRevision++
        verifiedResetCode = null
        mutableState.value = mutableState.value.copy(loading = false, recoveryEmail = null, recoveryComplete = false, error = null, message = null)
    }

    fun signInWithGoogle(idToken: String) {
        if (idToken.isBlank()) {
            reportGoogleError("No se pudo obtener la credencial de Google")
            return
        }
        runOperation {
            val user = withTimeout(12_000) {
                val credential = GoogleAuthProvider.getCredential(idToken, null)
                val guest = auth.currentUser?.takeIf { it.isAnonymous }
                if (guest == null) auth.signInWithCredential(credential).await()
                else try { guest.linkWithCredential(credential).await() }
                catch (_: com.google.firebase.auth.FirebaseAuthUserCollisionException) {
                    auth.signInWithCredential(credential).await()
                }
            }.user ?: error("La sesión no se inició")
            val profile = withTimeout(12_000) { profiles.load(user.uid) }
            if (profile.exists()) {
                mutableState.value = fromProfile(user, profile)
            } else {
                val name = user.displayName?.trim()?.take(80).orEmpty()
                mutableState.value = signedIn(user, name).copy(needsProfile = true)
            }
        }
    }

    fun reportGoogleError(message: String) {
        mutableState.value = mutableState.value.copy(error = message, message = null)
    }

    fun register(name: String, email: String, password: String, dni: String, phone: String, nationality: String, role: String?, interests: Set<String>, district: String, organization: String, documentType: String = "DNI") {
        val cleanName = name.trim()
        val emailValue = email.trim()
        val cleanDni = dni.trim()
        val cleanPhone = phone.trim()
        val purposeError = when {
            role !in setOf("worker", "employer") -> "Selecciona el tipo de cuenta"
            role == "employer" && organization.trim().length !in 2..100 -> "Ingresa el nombre de la empresa"
            role == "employer" && district.trim().length !in 2..100 -> "Ingresa tu distrito para crear la cuenta"
            else -> null
        }
        val validation = validateName(cleanName) ?: validateCredentials(emailValue, password, registering = true) ?: identityError(cleanDni, cleanPhone, documentType) ?: (if (nationality.trim().length > 80) "La nacionalidad admite hasta 80 caracteres" else null) ?: purposeError
        if (validation != null) {
            mutableState.value = mutableState.value.copy(error = validation)
            return
        }
        runOperation(
            timeoutMessage = "No se confirmó la creación de la cuenta, intenta iniciar sesión antes de registrarte otra vez",
        ) {
            val user = withTimeout(12_000) {
                val guest = auth.currentUser?.takeIf { it.isAnonymous }
                if (guest != null) guest.linkWithCredential(EmailAuthProvider.getCredential(emailValue, password)).await()
                else auth.createUserWithEmailAndPassword(emailValue, password).await()
            }.user
                ?: error("No se creó la cuenta")
            try {
                writeProfile(user, cleanName, cleanDni, cleanPhone, nationality, role, interests, district, organization, documentType, creating = true)
                mutableState.value = signedIn(user, cleanName).copy(dni = cleanDni, documentType = documentType, phone = cleanPhone, nationality = nationality.trim(), district = district.trim(), organization = organization.trim(), accountType = if (role == "employer") "company" else "person")
                try {
                    withTimeout(12_000) { sendVerification(user) }
                    verificationRetryAt = android.os.SystemClock.elapsedRealtime() + 60_000
                    mutableState.value = mutableState.value.copy(message = "Revisa tu correo para verificar tu cuenta")
                } catch (failure: CancellationException) {
                    if (failure !is TimeoutCancellationException) throw failure
                    mutableState.value = mutableState.value.copy(message = "Tu cuenta está creada. Pulsa reenviar para recibir el enlace")
                } catch (_: Exception) {
                    mutableState.value = mutableState.value.copy(message = "Tu cuenta está creada. Pulsa reenviar para recibir el enlace")
                }
            } catch (exception: TimeoutCancellationException) {
                mutableState.value = signedIn(user).copy(
                    displayName = cleanName,
                    dni = cleanDni,
                    documentType = documentType,
                    phone = cleanPhone,
                    needsProfile = true,
                    error = unconfirmedProfileMessage,
                )
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                mutableState.value = signedIn(user).copy(
                    displayName = cleanName,
                    dni = cleanDni,
                    documentType = documentType,
                    phone = cleanPhone,
                    needsProfile = true,
                    error = unconfirmedProfileMessage,
                )
            }
        }
    }

    fun saveExperience(skills: String, experience: String, availability: String, district: String, organization: String, education: String, portfolio: String) {
        val cleanSkills = skills.trim()
        val cleanExperience = experience.trim()
        val cleanAvailability = availability.trim()
        val cleanDistrict = district.trim()
        val cleanOrganization = organization.trim()
        val cleanEducation = education.trim()
        val cleanPortfolio = portfolio.trim()
        if (cleanSkills.length > 500 || cleanExperience.length > 1500 || cleanAvailability.length > 200 || cleanDistrict.length > 100 || cleanOrganization.length > 100 || cleanEducation.length > 500 || cleanPortfolio.length > 500) {
            mutableState.value = mutableState.value.copy(error = "Revisa la longitud de los datos del perfil")
            return
        }
        val user = auth.currentUser ?: return
        val previous = mutableState.value
        runOperation {
            try {
                withTimeout(12_000) {
                    profiles.merge(user.uid,
                        mapOf("skills" to cleanSkills, "experience" to cleanExperience, "availability" to cleanAvailability,
                            "district" to cleanDistrict, "organization" to cleanOrganization, "education" to cleanEducation, "portfolio" to cleanPortfolio),
                    )
                }
                mutableState.value = previous.copy(loading = false, skills = cleanSkills, experience = cleanExperience, availability = cleanAvailability, district = cleanDistrict, organization = cleanOrganization,
                    education = cleanEducation, portfolio = cleanPortfolio, error = null)
            } catch (exception: TimeoutCancellationException) {
                mutableState.value = previous.copy(loading = false, error = unconfirmedProfileMessage)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                mutableState.value = previous.copy(loading = false, error = "No se pudieron guardar los datos del perfil, revisa tu conexión")
            }
        }
    }

    fun saveBusinessProfile(type: String, organization: String, district: String, sector: String, description: String) {
        val cleanOrganization = organization.trim()
        val cleanDistrict = district.trim()
        val cleanSector = sector.trim()
        val cleanDescription = description.trim()
        val validation = when {
            type !in listOf("PERSONA", "PROFESIONAL", "NEGOCIO") -> "Selecciona cómo ofreces oportunidades"
            mutableState.value.accountType == "company" && type != "NEGOCIO" -> "La cuenta de empresa conserva su perfil empresarial"
            mutableState.value.accountType == "person" && type == "NEGOCIO" -> "Una cuenta personal publica como particular"
            type == "NEGOCIO" && cleanOrganization.length !in 2..100 -> "Ingresa el nombre del negocio"
            cleanOrganization.length > 100 -> "El nombre del negocio es demasiado largo"
            cleanDistrict.length !in 2..100 -> "Ingresa tu distrito"
            cleanSector.length > 80 || cleanDescription.length > 500 -> "Revisa la longitud de los datos"
            else -> null
        }
        if (validation != null) { mutableState.value = mutableState.value.copy(error = validation); return }
        val user = auth.currentUser ?: return
        val previous = mutableState.value
        runOperation {
            try {
                withTimeout(12_000) {
                    profiles.update(user.uid, mapOf(
                        "businessType" to type, "organization" to cleanOrganization, "district" to cleanDistrict,
                        "businessSector" to cleanSector, "businessDescription" to cleanDescription,
                    ))
                }
                mutableState.value = previous.copy(loading = false, businessType = type, organization = cleanOrganization,
                    district = cleanDistrict, businessSector = cleanSector, businessDescription = cleanDescription, error = null)
            } catch (exception: TimeoutCancellationException) {
                mutableState.value = previous.copy(loading = false, error = unconfirmedProfileMessage)
            } catch (exception: CancellationException) { throw exception
            } catch (_: Exception) {
                mutableState.value = previous.copy(loading = false, error = "No se pudieron guardar los datos, revisa tu conexión")
            }
        }
    }

    fun saveProfile(name: String, dni: String, phone: String, nationality: String, role: String?, interests: Set<String>, district: String, organization: String, documentType: String = "DNI") {
        val cleanName = name.trim()
        val cleanDni = dni.trim()
        val cleanPhone = phone.trim()
        val validation = validateName(cleanName) ?: identityError(cleanDni, cleanPhone, documentType) ?: (if (nationality.trim().length > 80) "La nacionalidad admite hasta 80 caracteres" else null) ?: (if (role == "employer" && district.trim().length !in 2..100) "Ingresa tu distrito" else null) ?: if ((role == "employer" || mutableState.value.businessType == "NEGOCIO") && organization.trim().length !in 2..100) "Ingresa el nombre de la empresa" else null
        if (validation != null) {
            mutableState.value = mutableState.value.copy(error = validation)
            return
        }
        val user = auth.currentUser ?: run {
            mutableState.value = AccountUiState(loading = false, error = "Inicia sesión para guardar tu perfil")
            return
        }
        val previous = mutableState.value
        runOperation {
            try {
                writeProfile(user, cleanName, cleanDni, cleanPhone, nationality, role, interests, district, organization, documentType, creating = previous.needsProfile)
                mutableState.value = previous.copy(loading = false, displayName = cleanName, dni = cleanDni, documentType = documentType, phone = cleanPhone, nationality = nationality.trim(), district = district.trim(), organization = organization.trim(), needsProfile = false, error = null)
            } catch (exception: TimeoutCancellationException) {
                mutableState.value = previous.copy(loading = false, error = unconfirmedProfileMessage)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                mutableState.value = previous.copy(loading = false, error = unconfirmedProfileMessage)
            }
        }
    }

    fun requestAccountDeletion(credential: AuthCredential, clearLocalData: suspend (String) -> Unit) {
        val user = auth.currentUser ?: return
        if (operationActive) return
        operationActive = true
        revision++
        val previous = mutableState.value
        mutableState.value = previous.copy(loading = true, error = null)
        viewModelScope.launch {
            try {
                withTimeout(30_000) { user.reauthenticate(credential).await() }
                withTimeout(30_000) { user.getIdToken(true).await() }
                val completed = pe.tuempuje.app.data.AccountDeletionRepository(auth).delete()
                if (completed) {
                    val localCleanup = try { clearLocalData(user.uid); true } catch (exception: CancellationException) { throw exception } catch (_: Exception) { false }
                    auth.signOut()
                    mutableState.value = AccountUiState(loading = false, message = if (localCleanup) "Tu cuenta y sus datos fueron eliminados" else "Tu cuenta fue eliminada. Revisa los archivos descargados de este dispositivo")
                } else {
                    mutableState.value = previous.copy(loading = false, deletionPending = true, message = "La eliminación continúa pendiente. Pulsa eliminar cuenta para reanudarla; los pasos terminados no se repiten")
                }
            } catch (exception: CancellationException) {
                if (exception !is TimeoutCancellationException) throw exception
                mutableState.value = previous.copy(loading = false, error = "No se confirmó el final. Revisa tu conexión y vuelve a pulsar eliminar cuenta para continuar")
            } catch (exception: Exception) {
                mutableState.value = previous.copy(loading = false, error = "No se confirmó el final. Verifica tu identidad y conexión y vuelve a pulsar eliminar cuenta para reanudar")
            } finally {
                operationActive = false
            }
        }
    }

    fun retryProfile() {
        refresh(auth.currentUser)
    }

    fun signOut() {
        revision++
        operationActive = false
        auth.signOut()
        mutableState.value = AccountUiState(loading = false)
    }

    private fun refresh(user: FirebaseUser?) {
        val request = ++revision
        if (user == null || user.isAnonymous) {
            deletionListener?.remove()
            deletionListener = null
            mutableState.value = AccountUiState(loading = false, anonymousSession = user?.isAnonymous == true)
            return
        }
        deletionListener?.remove()
        deletionListener = profiles.observeDeletionRequest(user.uid) { pending, failure ->
            if (failure == null && auth.currentUser?.uid == user.uid) {
                mutableState.value = mutableState.value.copy(deletionPending = pending)
            }
        }
        mutableState.value = signedIn(user).copy(loading = true)
        viewModelScope.launch {
            try {
                val profile = withTimeout(12_000) {
                    profiles.load(user.uid)
                }
                if (request != revision || auth.currentUser?.uid != user.uid) return@launch
                if (profile.metadata.hasPendingWrites()) {
                    mutableState.value = signedIn(user).copy(profileLoadFailed = true, error = unconfirmedProfileMessage)
                } else if (profile.exists()) {
                    mutableState.value = fromProfile(user, profile)
                } else {
                    mutableState.value = signedIn(user).copy(needsProfile = true)
                }
            } catch (exception: TimeoutCancellationException) {
                if (request != revision || auth.currentUser?.uid != user.uid) return@launch
                mutableState.value = signedIn(user).copy(
                    profileLoadFailed = true,
                    error = "No se pudo consultar el perfil, comprueba tu conexión y reintenta",
                )
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                if (request != revision || auth.currentUser?.uid != user.uid) return@launch
                mutableState.value = signedIn(user).copy(
                    profileLoadFailed = true,
                    error = "No se pudo consultar el perfil, comprueba tu conexión y reintenta",
                )
            }
        }
    }

    private suspend fun loadProfile(user: FirebaseUser) {
        if (user.isAnonymous) {
            mutableState.value = AccountUiState(loading = false, anonymousSession = true)
            return
        }
        val profile = withTimeout(12_000) { profiles.load(user.uid) }
        mutableState.value = if (profile.metadata.hasPendingWrites()) {
            signedIn(user).copy(profileLoadFailed = true, error = unconfirmedProfileMessage)
        } else if (profile.exists()) {
            fromProfile(user, profile)
        } else {
            signedIn(user).copy(needsProfile = true)
        }
    }

    private suspend fun writeProfile(user: FirebaseUser, name: String, dni: String, phone: String, nationality: String, role: String? = null, interests: Set<String> = emptySet(), district: String = "", organization: String = "", documentType: String = "DNI", creating: Boolean = false) {
        val email = user.email ?: error("La cuenta no tiene correo")
        withTimeout(12_000) {
            profiles.merge(user.uid,
                (mapOf("uid" to user.uid, "displayName" to name, "email" to email, "dni" to dni, "documentType" to documentType, "phone" to phone, "nationality" to nationality.trim()) + (if (role in setOf("worker", "employer")) mapOf("role" to role, "interests" to interests.sorted(), "district" to district.trim(), "organization" to organization.trim()) else emptyMap()) + (if (creating && role in setOf("worker", "employer")) mapOf("accountType" to if (role == "employer") "company" else "person") else emptyMap())),
            )
        }
    }

    private fun runOperation(
        timeoutMessage: String = "No se pudo confirmar la operación, comprueba tu conexión y reintenta",
        block: suspend () -> Unit,
    ) {
        if (operationActive) return
        operationActive = true
        revision++
        mutableState.value = mutableState.value.copy(loading = true, error = null, message = null)
        viewModelScope.launch {
            try {
                block()
            } catch (exception: TimeoutCancellationException) {
                val user = auth.currentUser
                mutableState.value = if (user == null) {
                    AccountUiState(loading = false, error = timeoutMessage)
                } else {
                    signedIn(user).copy(profileLoadFailed = true, error = timeoutMessage)
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                val user = auth.currentUser
                mutableState.value = if (user == null) {
                    AccountUiState(loading = false, error = errorMessage(exception))
                } else {
                    signedIn(user).copy(profileLoadFailed = true, error = errorMessage(exception))
                }
            } finally {
                operationActive = false
            }
        }
    }

    private fun signedIn(user: FirebaseUser, name: String = "") = AccountUiState(
        loading = false,
        uid = user.uid.takeUnless { user.isAnonymous },
        anonymousSession = user.isAnonymous,
        email = user.email.orEmpty(),
        emailVerified = user.isEmailVerified,
        displayName = name,
    )

    private fun fromProfile(user: FirebaseUser, profile: DocumentSnapshot) = signedIn(user, profile.getString("displayName").orEmpty()).copy(
        dni = profile.getString("dni").orEmpty(),
        documentType = profile.getString("documentType") ?: "DNI",
        phone = profile.getString("phone").orEmpty(),
        nationality = profile.getString("nationality").orEmpty(),
        needsProfile = identityError(profile.getString("dni").orEmpty(), profile.getString("phone").orEmpty(), profile.getString("documentType") ?: "DNI") != null,
        skills = profile.getString("skills").orEmpty(),
        experience = profile.getString("experience").orEmpty(),
        availability = profile.getString("availability").orEmpty(),
        district = profile.getString("district").orEmpty(),
        organization = profile.getString("organization").orEmpty(),
        businessType = profile.getString("businessType").orEmpty(),
        accountType = profile.getString("accountType").orEmpty(),
        businessSector = profile.getString("businessSector").orEmpty(),
        businessDescription = profile.getString("businessDescription").orEmpty(),
        education = profile.getString("education").orEmpty(),
        portfolio = profile.getString("portfolio").orEmpty(),
        deletionPending = mutableState.value.deletionPending,
    )

    private fun validateCredentials(email: String, password: String, registering: Boolean = false): String? = when {
        email.length > 254 || !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> "Ingresa un correo válido"
        registering && password.length < 8 -> "La contraseña debe tener al menos 8 caracteres"
        password.length < 6 -> "Ingresa tu contraseña completa"
        else -> null
    }

    private fun validateName(name: String): String? =
        if (name.length !in 2..80) "El nombre debe tener entre 2 y 80 caracteres" else null

    private fun errorMessage(exception: Exception): String = when ((exception as? FirebaseAuthException)?.errorCode) {
        "ERROR_EMAIL_ALREADY_IN_USE" -> "Este correo ya tiene una cuenta"
        "ERROR_INVALID_EMAIL" -> "Ingresa un correo válido"
        "ERROR_WEAK_PASSWORD" -> "La contraseña no cumple los requisitos"
        "ERROR_INVALID_CREDENTIAL", "ERROR_WRONG_PASSWORD", "ERROR_USER_NOT_FOUND" -> "Correo o contraseña incorrectos"
        "ERROR_NETWORK_REQUEST_FAILED" -> "No se pudo conectar, revisa tu conexión"
        "ERROR_TOO_MANY_REQUESTS" -> "Demasiados intentos, vuelve a intentarlo más tarde"
        "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL" -> "Ya existe una cuenta con ese correo, inicia sesión con el método que usaste antes"
        else -> "No se pudo completar la operación, revisa tu conexión y vuelve a intentarlo"
    }

    override fun onCleared() {
        auth.removeAuthStateListener(authListener)
        deletionListener?.remove()
    }
}

class AccountViewModelFactory(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(AccountViewModel::class.java))
        return AccountViewModel(auth, firestore) as T
    }
}
