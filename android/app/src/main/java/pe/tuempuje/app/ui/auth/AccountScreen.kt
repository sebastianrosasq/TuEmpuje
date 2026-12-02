package pe.tuempuje.app.ui.auth

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.credentials.CredentialManager
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.GoogleAuthProvider
import pe.tuempuje.app.data.SavedDatabase
import com.google.firebase.firestore.FirebaseFirestore
import pe.tuempuje.app.auth.AccountUiState
import pe.tuempuje.app.auth.AccountViewModel
import pe.tuempuje.app.auth.AccountViewModelFactory
import pe.tuempuje.app.ui.LocalAppPreferences
import pe.tuempuje.app.ui.components.AppNotice
import pe.tuempuje.app.ui.components.AppLoadingState
import pe.tuempuje.app.ui.components.Empu
import pe.tuempuje.app.ui.components.EmpuMood
import pe.tuempuje.app.BuildConfig
import pe.tuempuje.app.profile.ResumePdf
import pe.tuempuje.app.profile.ResumeDraftStore
import pe.tuempuje.app.data.FirebaseServices
import pe.tuempuje.app.domain.model.Opportunity
import pe.tuempuje.app.ui.ResumeAssistantScreen
import pe.tuempuje.app.ui.CvOpportunityContext
import pe.tuempuje.app.ui.TermsScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext

import pe.tuempuje.app.ui.auth.*
import pe.tuempuje.app.ui.auth.forms.*

@Composable
fun AccountScreen(auth: FirebaseAuth, firestore: FirebaseFirestore, onSettings: () -> Unit, onSaved: () -> Unit, onChoosePurpose: () -> Unit = {}, resetCode: String? = null, onResetConsumed: () -> Unit = {}, authGate: Boolean = false, onHelp: () -> Unit = {}, openWorkProfile: Boolean = false, onWorkProfileOpened: () -> Unit = {}, profileHomeRevision: Int = 0, expectedAccountType: String? = null, cvOpportunity: CvOpportunityContext? = null, onCvClosed: () -> Unit = {}, confirmedExperiences: List<Opportunity> = emptyList(), onSearchSkill: (String) -> Unit = {}, applicationStatuses: Collection<String> = emptyList()) {
    val factory = remember(auth, firestore) { AccountViewModelFactory(auth, firestore) }
    val account: AccountViewModel = viewModel(factory = factory)
    val state by account.state.collectAsState()
    var showExperience by rememberSaveable(state.uid) { mutableStateOf(false) }
    var showReports by rememberSaveable(state.uid) { mutableStateOf(false) }
    var showJournal by rememberSaveable(state.uid) { mutableStateOf(false) }
    var journalToCv by rememberSaveable(state.uid) { mutableStateOf<String?>(null) }
    var showRecovery by rememberSaveable { mutableStateOf(false) }
    var showTerms by rememberSaveable { mutableStateOf(false) }
    val isEmployer = when (state.accountType) {
        "company" -> true
        "person" -> false
        else -> LocalAppPreferences.current?.purpose == "employer"
    }
    LaunchedEffect(openWorkProfile, state.uid, state.profileLoadFailed, state.loading) {
        if (openWorkProfile && state.uid != null && !state.profileLoadFailed && !state.loading && !isEmployer) {
            showExperience = true
            onWorkProfileOpened()
        }
    }
    val scrollState = rememberScrollState()
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val scope = rememberCoroutineScope()
    var pdfMessage by rememberSaveable(state.uid) { mutableStateOf<String?>(null) }
    var pdfBusy by remember { mutableStateOf(false) }
    var pdfProfile by remember { mutableStateOf<AccountUiState?>(null) }
    val createPdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { destination ->
        val profile = pdfProfile
        pdfProfile = null
        if (destination != null && profile != null) scope.launch {
            pdfBusy = true
            pdfMessage = try {
                withContext(Dispatchers.IO) { ResumePdf.write(context.contentResolver, destination, profile) }
                "CV guardado en el lugar que elegiste"
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                "No se pudo guardar el CV, inténtalo nuevamente"
            } finally {
                pdfBusy = false
            }
        }
    }
    var confirmSignOut by rememberSaveable(state.uid) { mutableStateOf(false) }
    var confirmDelete by rememberSaveable(state.uid) { mutableStateOf(false) }
    var deletePassword by remember { mutableStateOf("") }
    var deleteGoogleBusy by remember { mutableStateOf(false) }
    val hasPassword = auth.currentUser?.providerData?.any { it.providerId == "password" } == true
    val hasGoogle = auth.currentUser?.providerData?.any { it.providerId == "google.com" } == true
    val deletionPending = state.deletionPending
    val clearLocalData: suspend (String) -> Unit = { uid ->
        withContext(Dispatchers.IO) {
            pe.tuempuje.app.data.SavedRepository(context).use { it.clearAccount(uid) }
            ResumeDraftStore(context).clearAccount(uid)
            context.getSharedPreferences("perfil_visual", android.content.Context.MODE_PRIVATE).edit().remove("photo/$uid").remove("color/$uid").apply()
            context.getSharedPreferences("avisos_estado", android.content.Context.MODE_PRIVATE).edit().remove(uid).apply()
            context.getSharedPreferences("pending_profile_photos", android.content.Context.MODE_PRIVATE).edit().remove(uid).apply()
            val photoRoot = java.io.File(context.filesDir, "private-profile-photos").canonicalFile
            val photoDirectory = java.io.File(photoRoot, uid).canonicalFile
            require(photoDirectory.parentFile == photoRoot) { "La ruta de la foto no es válida" }
            if (photoDirectory.exists() && !photoDirectory.deleteRecursively()) error("No se pudo limpiar la foto local")
            val previews = java.io.File(context.cacheDir, "cv-preview")
            if (previews.exists() && !previews.deleteRecursively()) error("No se pudieron limpiar las vistas previas")
        }
    }
    var showCvAssistant by rememberSaveable(state.uid) { mutableStateOf(false) }
    var showCareerDetails by rememberSaveable(state.uid) { mutableStateOf(false) }
    var showCvLibrary by rememberSaveable(state.uid) { mutableStateOf(false) }
    var activeCvVersionId by rememberSaveable(state.uid) { mutableStateOf<String?>(null) }

    var observedProfileRevision by rememberSaveable { mutableIntStateOf(profileHomeRevision) }
    LaunchedEffect(profileHomeRevision) {
        if (profileHomeRevision != observedProfileRevision) {
            showCvAssistant = false; showCareerDetails = false; showCvLibrary = false; activeCvVersionId = null; showExperience = false; showRecovery = false; showReports = false; showJournal = false; journalToCv = null
            observedProfileRevision = profileHomeRevision
        }
    }
    LaunchedEffect(state.uid, state.accountType, expectedAccountType) {
        if (state.uid != null && !state.loading && expectedAccountType != null && state.accountType != expectedAccountType) account.retryProfile()
    }
    val signOut = {
        account.signOut()
        scope.launch {
            withContext(Dispatchers.IO) { java.io.File(context.cacheDir, "cv-preview").deleteRecursively() }
            runCatching { credentialManager.clearCredentialState(ClearCredentialStateRequest()) }
        }
        Unit
    }

    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            icon = { Empu(EmpuMood.THINKING, Modifier.size(112.dp)) },
            title = { Text("¿Cerrar sesión?") },
            text = { Text("Podrás volver a entrar con tu cuenta cuando quieras") },
            confirmButton = { TextButton(onClick = { confirmSignOut = false; signOut() }) { Text("Cerrar sesión") } },
            dismissButton = { TextButton(onClick = { confirmSignOut = false }) { Text("Quedarme") } },
        )
    }
    if (confirmDelete && state.uid != null) {
        AlertDialog(
            onDismissRequest = { if (!state.loading) { confirmDelete = false; deletePassword = "" } },
            icon = { Empu(EmpuMood.SAD, Modifier.size(112.dp)) },
            title = { Text("Solicitar eliminación") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("El equipo revisará tu solicitud y eliminará tu cuenta, perfil, publicaciones, postulaciones y datos asociados. Una vez eliminados, no se podrán recuperar")
                    Text("Al enviar la solicitud se borrarán los borradores y guardados de esta cuenta en este dispositivo", style = MaterialTheme.typography.bodySmall)
                    Text("Las copias de archivos descargadas en tus dispositivos debes borrarlas allí", style = MaterialTheme.typography.bodySmall)
                    Text(if (deletionPending) "Ya tienes una solicitud pendiente. La eliminación no es inmediata" else "La eliminación no es inmediata. Confirma tu identidad para enviar la solicitud")
                    if (!deletionPending && hasPassword) OutlinedTextField(value = deletePassword, onValueChange = { deletePassword = it },
                        label = { Text("Contraseña") }, singleLine = true, visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                }
            },
            confirmButton = {
                Column {
                    if (!deletionPending && hasPassword) TextButton(enabled = !state.loading && deletePassword.isNotEmpty(), onClick = {
                        val credential = EmailAuthProvider.getCredential(state.email, deletePassword)
                        deletePassword = ""; confirmDelete = false; account.requestAccountDeletion(credential, clearLocalData)
                    }) { Text("Solicitar con contraseña") }
                    if (!deletionPending && hasGoogle) TextButton(enabled = !state.loading && !deleteGoogleBusy && BuildConfig.FIREBASE_WEB_CLIENT_ID.isNotBlank(), onClick = {
                        deleteGoogleBusy = true
                        scope.launch {
                            try {
                                val option = GetSignInWithGoogleOption.Builder(BuildConfig.FIREBASE_WEB_CLIENT_ID).build()
                                val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
                                val credential = credentialManager.getCredential(context, request).credential
                                if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                                    val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
                                    confirmDelete = false
                                    account.requestAccountDeletion(GoogleAuthProvider.getCredential(token, null), clearLocalData)
                                } else account.reportGoogleError("No se pudo confirmar la cuenta de Google")
                            } catch (_: GetCredentialCancellationException) {
                            } catch (exception: CancellationException) { throw exception
                            } catch (_: Exception) { account.reportGoogleError("No se pudo confirmar la cuenta de Google")
                            } finally { deleteGoogleBusy = false }
                        }
                    }) { Text("Solicitar con Google") }
                }
            },
            dismissButton = { TextButton(enabled = !state.loading, onClick = { confirmDelete = false; deletePassword = "" }) { Text("Cancelar") } },
        )
    }
    LaunchedEffect(state.error) {
        if (state.error != null) scrollState.animateScrollTo(0)
    }

    LaunchedEffect(resetCode) {
        if (resetCode != null) {
            showRecovery = true
            account.verifyResetCode(resetCode)
            onResetConsumed()
        }
    }
    if (showTerms) {
        BackHandler { showTerms = false }
        TermsScreen { showTerms = false }
        return
    }
    if (showRecovery) {
        RecoveryScreen(state, account, onBack = { showRecovery = false; account.clearRecovery() })
        return
    }
    if (showCareerDetails && state.uid != null && !isEmployer) {
        CareerDetailsScreen(FirebaseServices(auth, firestore, BuildConfig.FIREBASE_LOCAL), state.uid!!) { showCareerDetails = false }
        return
    }
    if (activeCvVersionId != null && state.uid != null && !isEmployer) {
        ResumeAssistantScreen(state, FirebaseServices(auth, firestore, BuildConfig.FIREBASE_LOCAL), versionId = activeCvVersionId) {
            activeCvVersionId = null; showCvLibrary = true
        }
        return
    }
    if (showCvLibrary && state.uid != null && !isEmployer) {
        ResumeLibraryScreen(state, onBack = { showCvLibrary = false }, onOpen = { id ->
            showCvLibrary = false
            if (id == null) showCvAssistant = true else activeCvVersionId = id
        })
        return
    }
    if ((showCvAssistant || cvOpportunity != null) && state.uid != null && !isEmployer) {
        ResumeAssistantScreen(state, FirebaseServices(auth, firestore, BuildConfig.FIREBASE_LOCAL), cvOpportunity, journalToCv, { journalToCv = null }) { showCvAssistant = false; onCvClosed() }
        return
    }
    if (showJournal && state.uid != null && !isEmployer) {
        ExperienceJournalScreen(state.uid!!, firestore, confirmedExperiences, applicationStatuses = applicationStatuses, onBack = { showJournal = false }, onAddToCv = { journalToCv = it; showJournal = false; showCvAssistant = true }, onSearchSkill = onSearchSkill)
        return
    }
    if (showReports && state.uid != null) {
        MyReportsScreen(state.uid!!, firestore) { showReports = false }
        return
    }
    if (showExperience && state.uid != null) {
        if (isEmployer) BusinessEditor(state, account, onBack = { showExperience = false })
        else ExperienceEditor(state, account, onBack = { showExperience = false })
        return
    }
    if (authGate && state.loading && auth.currentUser != null && !showRecovery) {
        AccountLoadingScreen()
        return
    }

    Column(
        modifier = Modifier.verticalScroll(scrollState).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(if (authGate) "Bienvenido a TuEmpuje" else "Perfil", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (!authGate) IconButton(onClick = onSettings) { Icon(Icons.Rounded.Settings, contentDescription = "Personalizar aplicación") }
        }
        Text(
            if (authGate) "Inicia sesión o crea tu cuenta para continuar" else "Administra tu cuenta y personaliza tu experiencia",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (state.loading) {
            AppLoadingState("Cargando cuenta")
        }
        state.error?.let { AccountError(it) }
        state.message?.let { AppNotice(it) }
        when {
            state.uid == null && auth.currentUser?.isAnonymous == false -> Unit
            state.uid != null && state.loading && state.displayName.isBlank() -> Unit
            state.uid == null -> AuthForm(account, state.loading, state.error != null, onRecover = { account.clearFeedback(); showRecovery = true })
            state.needsProfile -> MinimalProfileFlow(state, account)
            state.profileLoadFailed -> ProfileUnavailable(account, state.loading) { confirmSignOut = true }
            else -> ProfileForm(state, account, isEmployer, onShowExperience = { showExperience = true }, onSignOut = { confirmSignOut = true })
        }
        if (authGate && state.uid == null && auth.currentUser == null) TextButton(enabled = !state.loading, onClick = onChoosePurpose) { Text("Cambiar tipo de cuenta") }
        if (authGate && state.uid == null) TextButton(onClick = { showTerms = true }) { Text("Términos y servicios") }
        if (state.uid != null && !authGate) {
            if (isEmployer) CompanyVerificationPanel(FirebaseServices(auth, firestore, BuildConfig.FIREBASE_LOCAL), state.uid!!)
            if (!isEmployer && !state.profileLoadFailed) {
                Text("Perfil profesional", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Prepara tu presentación para nuevas oportunidades", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                    Column {
                        ProfileMenuRow("Mi impulso", "Convierte proyectos y experiencias en evidencia", Icons.Rounded.BookmarkBorder) { showJournal = true }
                        ProfileMenuRow("Idiomas, certificaciones y enlaces", "Completa los datos que podrás elegir para tu CV", Icons.Rounded.Description) { showCareerDetails = true }
                        ProfileMenuRow("Mis CV y Empu", "Crea versiones con nombre y prepara tu currículum", Icons.Rounded.AutoAwesome) { showCvLibrary = true }
                        ProfileMenuRow(if (pdfBusy) "Guardando CV…" else "Guardar CV de mi perfil", "Crea un PDF con tus datos", Icons.Rounded.Description, enabled = !state.loading && !pdfBusy) {
                            pdfMessage = null
                            pdfProfile = state
                            createPdf.launch("TuEmpuje-CV.pdf")
                        }
                    }
                }
                pdfMessage?.let { AppNotice(it) }
                CareerProfilePanel(FirebaseServices(auth, firestore, BuildConfig.FIREBASE_LOCAL), state.uid!!)
            }
        }
        if (!authGate) {
            Text("Tu espacio", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                Column {
                    if (state.uid != null) ProfileMenuRow("Mis reportes", "Consulta el estado de los avisos que enviaste", Icons.Rounded.Flag) { showReports = true }
                    if (!isEmployer) ProfileMenuRow("Oportunidades guardadas", "Vuelve a las ofertas que te interesan", Icons.Rounded.BookmarkBorder, onClick = onSaved)
                    ProfileMenuRow("Ayuda y seguridad", "Resuelve dudas y revisa recomendaciones", Icons.AutoMirrored.Rounded.HelpOutline, onClick = onHelp)
                    ProfileMenuRow("Cambiar tipo de cuenta", if (isEmployer) "Actualmente usas una cuenta de empresa" else "Actualmente usas una cuenta personal", Icons.Rounded.SwapHoriz, enabled = !state.loading, onClick = onChoosePurpose)
                }
            }
            if (state.uid != null) TextButton(enabled = !state.loading, onClick = { confirmDelete = true }) { Text(if (deletionPending) "Solicitud de eliminación pendiente" else "Eliminar cuenta", color = MaterialTheme.colorScheme.error) }
        }
    }
}

@Composable
internal fun AccountLoadingScreen() {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.widthIn(max = 380.dp).fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 24.dp, vertical = 32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Empu(EmpuMood.LOADING, Modifier.size(128.dp))
                Text("Preparando tu espacio", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Text("Un momento, estamos cargando tu cuenta", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                CircularProgressIndicator(Modifier.padding(top = 8.dp).size(28.dp), strokeWidth = 3.dp)
            }
        }
    }
}

@Composable
internal fun ProfileUnavailable(account: AccountViewModel, loading: Boolean, onSignOut: () -> Unit) {
    OutlinedButton(enabled = !loading, onClick = account::retryProfile) { Text("Reintentar") }
    TextButton(enabled = !loading, onClick = onSignOut) { Text("Cerrar sesión") }
}

@Composable
internal fun AccountError(message: String) {
    AppNotice(message, isError = true)
}
