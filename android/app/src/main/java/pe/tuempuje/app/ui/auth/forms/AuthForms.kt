package pe.tuempuje.app.ui.auth.forms

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import pe.tuempuje.app.auth.AccountUiState
import pe.tuempuje.app.auth.AccountViewModel
import pe.tuempuje.app.ui.LocalAppPreferences
import pe.tuempuje.app.ui.components.AppNotice
import pe.tuempuje.app.ui.components.AppPrimaryButton
import pe.tuempuje.app.ui.components.AppLoadingState
import pe.tuempuje.app.ui.components.Empu
import pe.tuempuje.app.ui.components.EmpuMood
import pe.tuempuje.app.BuildConfig
import pe.tuempuje.app.R
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

import pe.tuempuje.app.ui.auth.*
import pe.tuempuje.app.ui.auth.forms.*

@Composable
internal fun AuthForm(account: AccountViewModel, loading: Boolean, hasError: Boolean, onRecover: () -> Unit) {
    var register by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var dni by rememberSaveable { mutableStateOf("") }
    var documentType by rememberSaveable { mutableStateOf("DNI") }
    var phone by rememberSaveable { mutableStateOf("") }
    var nationality by rememberSaveable { mutableStateOf("") }
    var district by rememberSaveable { mutableStateOf("") }
    var organization by rememberSaveable { mutableStateOf("") }
    val preferences = LocalAppPreferences.current
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var attempted by rememberSaveable { mutableStateOf(false) }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var emailFocused by remember { mutableStateOf(false) }
    var passwordFocused by remember { mutableStateOf(false) }
    var googleBusy by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val scope = rememberCoroutineScope()
    val mood = accountEmpuMood(loading, hasError, emailFocused, passwordFocused, passwordVisible)

    Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Empu(mood, Modifier.align(Alignment.CenterHorizontally).size(120.dp))
            Text(
                if (register) "Crear cuenta" else "Iniciar sesión",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            if (register) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(80) },
                    label = { Text("Nombre y apellido") },
                    enabled = !loading,
                    singleLine = true,
                    isError = attempted && name.trim().length !in 2..80,
                    supportingText = if (attempted && name.trim().length !in 2..80) { { Text("Ingresa tu nombre completo") } } else null,
                    modifier = Modifier.fillMaxWidth(),
                )
                DocumentField(documentType, dni, !loading, onTypeChange = { documentType = it; dni = "" }, onValueChange = { dni = it }, showError = attempted)
                OutlinedTextField(
                    value = phone, onValueChange = { phone = it.filter(Char::isDigit).take(9) },
                    label = { Text("Celular") }, enabled = !loading, singleLine = true,
                    isError = attempted && !phone.matches(Regex("9[0-9]{8}")),
                    supportingText = if (attempted && !phone.matches(Regex("9[0-9]{8}"))) { { Text("Ingresa un celular peruano de 9 dígitos") } } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(value = nationality, onValueChange = { nationality = it.take(80) }, label = { Text("Nacionalidad (opcional)") }, enabled = !loading, singleLine = true,
                    isError = attempted && nationality.trim().length > 80,
                    supportingText = if (attempted && nationality.trim().length > 80) { { Text("Máximo 80 caracteres") } } else null,
                    modifier = Modifier.fillMaxWidth())
                if (preferences?.purpose == "employer") {
                    OutlinedTextField(value = district, onValueChange = { district = it.take(100) }, label = { Text("Distrito donde necesitas apoyo") }, enabled = !loading, singleLine = true,
                        isError = attempted && district.trim().length !in 2..100,
                        supportingText = if (attempted && district.trim().length !in 2..100) { { Text("Ingresa tu distrito") } } else null,
                        modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = organization, onValueChange = { organization = it.take(100) }, label = { Text("Nombre de la empresa") }, enabled = !loading, singleLine = true, isError = attempted && organization.trim().length !in 2..100, supportingText = if (attempted && organization.trim().length !in 2..100) { { Text("Ingresa el nombre de la empresa") } } else null, modifier = Modifier.fillMaxWidth())
                }
                Text("Tu documento y celular se guardan en tu perfil privado, su formato no verifica tu identidad", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Correo electrónico") },
                enabled = !loading,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                isError = attempted && !android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches(),
                supportingText = if (attempted && !android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) { { Text("Ingresa un correo válido") } } else null,
                modifier = Modifier.fillMaxWidth().onFocusChanged { emailFocused = it.isFocused },
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Contraseña") },
                enabled = !loading,
                singleLine = true,
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                isError = attempted && password.length < (if (register) 8 else 6),
                supportingText = if (attempted && password.length < (if (register) 8 else 6)) { { Text(if (register) "Debe tener al menos 8 caracteres" else "Ingresa tu contraseña completa") } } else null,
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (passwordVisible) "Ocultar contraseña" else "Mostrar contraseña",
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth().onFocusChanged { passwordFocused = it.isFocused },
            )
            if (register) {
                OutlinedTextField(value = confirmPassword, onValueChange = { confirmPassword = it }, enabled = !loading,
                    label = { Text("Confirmar contraseña") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    isError = attempted && (confirmPassword.isEmpty() || confirmPassword != password),
                    supportingText = if (attempted && (confirmPassword.isEmpty() || confirmPassword != password)) { { Text("Las contraseñas deben coincidir") } } else null,
                    modifier = Modifier.fillMaxWidth())
            }
            AppPrimaryButton(
                label = if (register) "Crear cuenta" else "Entrar",
                onClick = {
                    attempted = true
                    if (register) {
                        if (confirmPassword.isNotEmpty() && confirmPassword == password) account.register(name, email, password, dni, phone, nationality, preferences?.purpose ?: "worker", preferences?.interests.orEmpty(), district, organization, documentType)
                    } else account.signIn(email, password)
                },
                enabled = !loading,
            )
            OutlinedButton(
                onClick = {
                    googleBusy = true
                    scope.launch {
                        try {
                            val option = GetSignInWithGoogleOption.Builder(BuildConfig.FIREBASE_WEB_CLIENT_ID).build()
                            val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
                            val credential = credentialManager.getCredential(context, request).credential
                            if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                                account.signInWithGoogle(GoogleIdTokenCredential.createFrom(credential.data).idToken)
                            } else {
                                account.reportGoogleError("No se pudo leer la credencial de Google")
                            }
                        } catch (_: GetCredentialCancellationException) {
                        } catch (_: NoCredentialException) {
                            account.reportGoogleError("No se encontró una cuenta de Google disponible en este dispositivo")
                        } catch (exception: CancellationException) {
                            throw exception
                        } catch (_: Exception) {
                            account.reportGoogleError("No se pudo iniciar sesión con Google, inténtalo nuevamente")
                        } finally {
                            googleBusy = false
                        }
                    }
                },
                enabled = !loading && !googleBusy && BuildConfig.FIREBASE_WEB_CLIENT_ID.isNotBlank(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = Color(0xFF1F1F1F), disabledContainerColor = Color.White, disabledContentColor = Color(0xFF747775)),
                border = BorderStroke(1.dp, Color(0xFF747775)),
            ) {
                Image(painter = painterResource(R.drawable.google_g), contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text(if (BuildConfig.FIREBASE_WEB_CLIENT_ID.isBlank()) "Acceso con Google no disponible por ahora" else "Continuar con Google")
            }
            if (!register) {
                TextButton(enabled = !loading, onClick = onRecover) { Text("Recuperar contraseña") }
            }
            TextButton(enabled = !loading, onClick = { register = !register; password = ""; confirmPassword = ""; attempted = false; account.clearFeedback() }) {
                Text(if (register) "Ya tengo una cuenta" else "Crear una cuenta")
            }
        }
    }
}

internal fun documentLabel(type: String) = when (type) {
    "CE" -> "Carné de extranjería"
    "PASAPORTE" -> "Pasaporte"
    else -> "DNI"
}

@Composable
internal fun DocumentField(type: String, value: String, enabled: Boolean, onTypeChange: (String) -> Unit, onValueChange: (String) -> Unit, showError: Boolean = false) {
    var expanded by remember { mutableStateOf(false) }
    Text("Documento de identidad · opcional", style = MaterialTheme.typography.labelLarge)
    Text("Solo si quieres que quien publica vea que declaraste tu identidad. Puedes dejarlo vacío y agregarlo después", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Box {
        OutlinedButton(onClick = { expanded = true }, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(documentLabel(type)) }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            listOf("DNI", "CE", "PASAPORTE").forEach { option ->
                DropdownMenuItem(text = { Text(documentLabel(option)) }, onClick = { expanded = false; if (option != type) onTypeChange(option) })
            }
        }
    }
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            val clean = if (type == "PASAPORTE") raw.uppercase(java.util.Locale.ROOT).filter { it in 'A'..'Z' || it in '0'..'9' }.take(15)
            else raw.filter { it in '0'..'9' }.take(if (type == "DNI") 8 else 11)
            onValueChange(clean)
        },
        label = { Text(if (type == "DNI") "Número de DNI · opcional" else "Número de ${documentLabel(type).lowercase()} · opcional") },
        enabled = enabled, singleLine = true,
        isError = showError && pe.tuempuje.app.auth.identityError(value, "900000000", type) != null,
        supportingText = if (showError) pe.tuempuje.app.auth.identityError(value, "900000000", type)?.let { message -> { Text(message) } } else null,
        keyboardOptions = KeyboardOptions(keyboardType = if (type == "PASAPORTE") KeyboardType.Ascii else KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
internal fun RecoveryScreen(state: AccountUiState, account: AccountViewModel, onBack: () -> Unit) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var mismatch by remember { mutableStateOf(false) }
    BackHandler(enabled = !state.loading) { onBack() }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TextButton(onClick = onBack, enabled = !state.loading) { Text("Volver a iniciar sesión") }
        Empu(if (state.message != null) EmpuMood.SUCCESS else EmpuMood.THINKING, Modifier.align(Alignment.CenterHorizontally).size(112.dp))
        Text("Recuperar contraseña", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        state.error?.let { AccountError(it) }
        state.message?.let { AppNotice(it) }
        when {
            state.recoveryComplete -> {
                AppNotice("Contraseña actualizada, ya puedes iniciar sesión")
                AppPrimaryButton("Volver", onClick = onBack)
            }
            state.recoveryEmail != null -> {
                Text("Elige una contraseña nueva para ${state.recoveryEmail}")
                OutlinedTextField(value = password, onValueChange = { password = it; mismatch = false }, label = { Text("Contraseña nueva") }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), enabled = !state.loading, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = confirm, onValueChange = { confirm = it; mismatch = false }, label = { Text("Repite la contraseña") }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), enabled = !state.loading, modifier = Modifier.fillMaxWidth())
                if (mismatch) AccountError("Las contraseñas no coinciden")
                AppPrimaryButton("Guardar contraseña", onClick = { if (password == confirm) account.confirmResetPassword(password) else mismatch = true }, enabled = !state.loading)
            }
            else -> {
                Text("Escribe el correo de tu cuenta, te enviaremos un enlace para elegir una contraseña nueva")
                OutlinedTextField(value = email, onValueChange = { email = it.take(254) }, label = { Text("Correo electrónico") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), enabled = !state.loading, singleLine = true, modifier = Modifier.fillMaxWidth())
                AppPrimaryButton("Enviar enlace", onClick = { account.resetPassword(email) }, enabled = !state.loading)
                if (state.message != null) Text("Abre el enlace del correo para cambiar la contraseña", style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (state.loading) AppLoadingState("Verificando información")
    }
}
