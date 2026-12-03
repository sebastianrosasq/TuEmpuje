package pe.tuempuje.app.ui.auth.forms

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import pe.tuempuje.app.auth.AccountUiState
import pe.tuempuje.app.auth.AccountViewModel
import pe.tuempuje.app.ui.LocalAppPreferences
import pe.tuempuje.app.ui.components.AppNotice
import pe.tuempuje.app.ui.components.AppPrimaryButton

@Composable
internal fun RegistrationCredentials(account: AccountViewModel, loading: Boolean, onBack: () -> Unit) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var attempted by rememberSaveable { mutableStateOf(false) }
    val preferences = LocalAppPreferences.current
    var employer by rememberSaveable { mutableStateOf(preferences?.purpose == "employer") }
    BackHandler(enabled = !loading, onBack = onBack)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Primero, tu cuenta", style = MaterialTheme.typography.headlineSmall)
        Text("Después verificarás tu correo y completarás tu perfil en tres pasos breves.")
        FilterChip(selected = !employer, onClick = { employer = false }, label = { Text("Busco mi próxima experiencia") })
        FilterChip(selected = employer, onClick = { employer = true }, label = { Text("Busco personas para mi empresa") })
        OutlinedTextField(email, { email = it.take(254) }, enabled = !loading, singleLine = true,
            label = { Text("Correo electrónico") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            isError = attempted && !android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches(), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(password, { password = it }, enabled = !loading, singleLine = true,
            label = { Text("Contraseña · mínimo 8 caracteres") }, visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), isError = attempted && password.length < 8,
            modifier = Modifier.fillMaxWidth())
        OutlinedTextField(confirm, { confirm = it }, enabled = !loading, singleLine = true,
            label = { Text("Confirmar contraseña") }, visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), isError = attempted && confirm != password,
            modifier = Modifier.fillMaxWidth())
        if (attempted && (password.length < 8 || confirm != password)) AppNotice("Usa ocho caracteres o más y repite la misma contraseña", isError = true)
        AppPrimaryButton("Crear cuenta", enabled = !loading, onClick = {
            attempted = true
            if (password.length >= 8 && confirm == password) {
                preferences?.updatePurpose(if (employer) "employer" else "worker", preferences.interests)
                account.createAccount(email, password)
            }
        })
        TextButton(enabled = !loading, onClick = onBack) { Text("Ya tengo una cuenta") }
    }
}

/** Only presentation drafts live here; AccountViewModel validates and persists the profile. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MinimalProfileFlow(state: AccountUiState, account: AccountViewModel) {
    val preferences = LocalAppPreferences.current
    var step by rememberSaveable(state.uid) { mutableIntStateOf(0) }
    var name by rememberSaveable(state.uid) { mutableStateOf(state.displayName) }
    var phone by rememberSaveable(state.uid) { mutableStateOf(state.phone) }
    var district by rememberSaveable(state.uid) { mutableStateOf(state.district) }
    var organization by rememberSaveable(state.uid) { mutableStateOf(state.organization) }
    var availability by rememberSaveable(state.uid) { mutableStateOf(state.availability) }
    var selected by rememberSaveable(state.uid) { mutableStateOf(preferences?.interests?.toList().orEmpty()) }
    var attempted by rememberSaveable(state.uid) { mutableStateOf(false) }
    val employer = preferences?.purpose == "employer"
    val valid = when (step) {
        0 -> name.trim().length in 2..80 && phone.matches(Regex("9[0-9]{8}"))
        1 -> district.trim().length in 2..100
        else -> if (employer) organization.trim().length in 2..100 else availability.trim().length in 2..200
    }
    BackHandler(enabled = step > 0 && !state.loading) { step--; attempted = false }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Tu perfil · ${step + 1} de 3", style = MaterialTheme.typography.titleMedium)
        LinearProgressIndicator(progress = { (step + 1) / 3f }, modifier = Modifier.fillMaxWidth())
        Text(listOf("Así te conocerán", "Dónde y qué buscas", if (employer) "Tu empresa" else "Cuándo puedes empezar")[step], style = MaterialTheme.typography.headlineSmall)
        when (step) {
            0 -> {
                OutlinedTextField(name, { name = it.take(80) }, enabled = !state.loading, singleLine = true,
                    label = { Text("Nombre y apellido") }, isError = attempted && name.trim().length !in 2..80, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(phone, { phone = it.filter(Char::isDigit).take(9) }, enabled = !state.loading, singleLine = true,
                    label = { Text("Celular peruano") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    isError = attempted && !phone.matches(Regex("9[0-9]{8}")), modifier = Modifier.fillMaxWidth())
                Text("Tu celular permanece en tu perfil privado. El DNI es opcional y podrás añadirlo después.", style = MaterialTheme.typography.bodySmall)
            }
            1 -> {
                OutlinedTextField(district, { district = it.take(100) }, enabled = !state.loading, singleLine = true,
                    label = { Text("Distrito") }, isError = attempted && district.trim().length < 2, modifier = Modifier.fillMaxWidth())
                Text(if (employer) "Áreas donde necesitas apoyo · opcional" else "Qué te interesa · opcional")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Ayudantía", "Creativo", "Diseño y edición", "Programación", "Ventas y atención", "Administración", "Eventos", "Logística", "Educación", "Servicios", "Otro").forEach { value ->
                        FilterChip(selected = value in selected, enabled = !state.loading,
                            onClick = { selected = if (value in selected) selected - value else selected + value }, label = { Text(value) })
                    }
                }
            }
            else -> if (employer) {
                OutlinedTextField(organization, { organization = it.take(100) }, enabled = !state.loading,
                    label = { Text("Nombre de tu empresa") }, isError = attempted && organization.trim().length < 2, modifier = Modifier.fillMaxWidth())
                Text("Podrás completar el rubro y solicitar la verificación desde tu perfil.")
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Mañanas", "Tardes", "Noches", "Fines de semana", "Por coordinar").forEach { value ->
                        FilterChip(selected = availability == value, enabled = !state.loading, onClick = { availability = value }, label = { Text(value) })
                    }
                }
                OutlinedTextField(availability, { availability = it.take(200) }, enabled = !state.loading,
                    label = { Text("Disponibilidad · puedes precisar el horario") }, isError = attempted && availability.trim().length < 2,
                    modifier = Modifier.fillMaxWidth())
            }
        }
        if (attempted && !valid) AppNotice(when (step) { 0 -> "Completa tu nombre y un celular peruano de nueve dígitos"; 1 -> "Indica tu distrito"; else -> if (employer) "Escribe el nombre de la empresa" else "Selecciona o escribe tu disponibilidad" }, isError = true)
        AppPrimaryButton(if (step == 2) "Terminar y continuar" else "Continuar", enabled = !state.loading, onClick = {
            attempted = true
            if (valid) {
                if (step < 2) { step++; attempted = false }
                else {
                    preferences?.updatePurpose(if (employer) "employer" else "worker", selected.toSet())
                    account.completeRegistration(name, phone, district, selected.toSet(), availability, employer, organization)
                }
            }
        })
        if (step > 0) TextButton(enabled = !state.loading, onClick = { step--; attempted = false }) { Text("Atrás") }
        TextButton(enabled = !state.loading, onClick = account::signOut) { Text("Continuar en otro momento") }
    }
}
