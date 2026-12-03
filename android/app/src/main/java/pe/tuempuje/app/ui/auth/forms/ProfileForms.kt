package pe.tuempuje.app.ui.auth.forms

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import pe.tuempuje.app.auth.AccountUiState
import pe.tuempuje.app.auth.AccountViewModel
import pe.tuempuje.app.ui.LocalAppPreferences
import pe.tuempuje.app.ui.components.Empu
import pe.tuempuje.app.ui.components.EmpuMood
import pe.tuempuje.app.ui.components.SharedEmpu

import pe.tuempuje.app.ui.auth.*
import pe.tuempuje.app.ui.auth.forms.*

@Composable
internal fun ProfileForm(state: AccountUiState, account: AccountViewModel, isEmployer: Boolean, onShowExperience: () -> Unit, onSignOut: () -> Unit) {
    var editing by rememberSaveable(state.uid, state.needsProfile) { mutableStateOf(state.needsProfile) }
    var name by rememberSaveable(state.uid, state.displayName) { mutableStateOf(state.displayName) }
    var dni by rememberSaveable(state.uid, state.dni) { mutableStateOf(state.dni) }
    var documentType by rememberSaveable(state.uid, state.documentType) { mutableStateOf(state.documentType) }
    var phone by rememberSaveable(state.uid, state.phone) { mutableStateOf(state.phone) }
    var nationality by rememberSaveable(state.uid, state.nationality) { mutableStateOf(state.nationality) }
    var district by rememberSaveable(state.uid, state.district) { mutableStateOf(state.district) }
    var organization by rememberSaveable(state.uid, state.organization) { mutableStateOf(state.organization) }
    val preferences = LocalAppPreferences.current
    LaunchedEffect(state.loading) {
        if (!state.loading && state.error == null && !state.needsProfile) editing = false
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (editing) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    if (state.needsProfile) "Completa tu perfil" else "Tu cuenta",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                if (preferences?.showMascot != false) SharedEmpu(88.dp) { Empu(EmpuMood.HAPPY, it) }
            }
        }
            if (editing) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre") },
                    enabled = !state.loading,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                DocumentField(documentType, dni, !state.loading, onTypeChange = { documentType = it; dni = "" }, onValueChange = { dni = it })
                OutlinedTextField(
                    value = phone, onValueChange = { phone = it.filter(Char::isDigit).take(9) },
                    label = { Text("Celular") }, enabled = !state.loading, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(value = nationality, onValueChange = { nationality = it.take(80) }, label = { Text("Nacionalidad (opcional)") }, enabled = !state.loading, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (isEmployer) {
                    OutlinedTextField(value = district, onValueChange = { district = it.take(100) }, label = { Text("Distrito donde necesitas apoyo") }, enabled = !state.loading, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = organization, onValueChange = { organization = it.take(100) }, label = { Text("Nombre de la empresa") }, enabled = !state.loading, modifier = Modifier.fillMaxWidth())
                }
                Text("Tu documento y celular se guardan en tu perfil privado, su formato no verifica tu identidad", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(
                    onClick = { account.saveProfile(name, dni, phone, nationality, preferences?.purpose, preferences?.interests.orEmpty(), district, organization, documentType) },
                    enabled = !state.loading,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text("Guardar perfil") }
                if (!state.needsProfile) {
                    TextButton(enabled = !state.loading, onClick = { name = state.displayName; dni = state.dni; documentType = state.documentType; phone = state.phone; nationality = state.nationality; district = state.district; organization = state.organization; editing = false }) { Text("Cancelar") }
                }
            } else {
                AccountIdentityCard(state, isEmployer)
                ProfileCompletionCard(state, isEmployer, onAccount = { editing = true }, onWork = onShowExperience)
                ProfileWorkPreview(state, isEmployer, onShowExperience)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("DATOS DE CONTACTO", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    if (state.nationality.isNotBlank()) Text(state.nationality, style = MaterialTheme.typography.bodyMedium)
                    Text(if (state.dni.isBlank()) "Documento no declarado · ${state.phone}" else "${documentLabel(state.documentType)} ••••${state.dni.takeLast(4)} · ${state.phone}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                OutlinedButton(enabled = !state.loading, onClick = { editing = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Icon(Icons.Rounded.Edit, contentDescription = null); Spacer(Modifier.width(8.dp)); Text("Editar perfil") }
            }
            TextButton(enabled = !state.loading, onClick = onSignOut) { Text("Cerrar sesión") }
    }
}

@Composable
internal fun ProfileWorkPreview(state: AccountUiState, isCompany: Boolean, onEdit: () -> Unit) {
    val description = if (isCompany) state.businessDescription else state.experience.ifBlank { state.education }
    val detail = if (isCompany) state.businessSector else state.skills
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (isCompany) "Perfil del negocio" else "Perfil laboral", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(if (isCompany) "Datos que puedes incluir al publicar" else "Información que compartes al postular", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(enabled = !state.loading, onClick = onEdit) { Text("Editar") }
            }
            if (description.isNotBlank()) Text(description, maxLines = 3, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
            if (detail.isNotBlank()) Text(if (isCompany) "Rubro: $detail" else "Habilidades: $detail", maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
            if (!isCompany && state.availability.isNotBlank()) Text("Disponibilidad: " + state.availability, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
            if (description.isBlank() && detail.isBlank()) Text(if (isCompany) "Añade información sobre tu negocio" else "Añade tus habilidades y proyectos", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun ProfileCompletionCard(state: AccountUiState, isCompany: Boolean, onAccount: () -> Unit, onWork: () -> Unit) {
    val items = remember(state, isCompany) { profileCompletion(state, isCompany) }
    val complete = items.count { it.complete }
    val percent = completionPercent(items)
    val next = items.firstOrNull { !it.complete }
    var showDetails by rememberSaveable(state.uid, isCompany) { mutableStateOf(false) }
    if (showDetails) {
        AlertDialog(
            onDismissRequest = { showDetails = false },
            title = { Text("¿Qué cuenta para tu progreso?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items.forEach { item -> Text((if (item.complete) "Completado: " else "Pendiente: ") + item.label) }
                    Text(if (isCompany) "El progreso muestra la información básica de tu negocio, no verifica su identidad"
                    else "No necesitas experiencia laboral previa ni un CV para completar este indicador")
                }
            },
            confirmButton = { TextButton(onClick = { showDetails = false }) { Text("Entendido") } },
        )
    }
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = .72f), border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = .32f)), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Tu perfil", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("$percent %", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            LinearProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxWidth())
            Text("$complete de " + items.size + " datos básicos completos", style = MaterialTheme.typography.bodySmall)
            Text(if (isCompany) "Un perfil claro ayuda a las personas a conocer quién publica y entender mejor el negocio"
            else "Un perfil completo ayuda a quienes publican a conocer tus habilidades y disponibilidad", style = MaterialTheme.typography.bodyMedium)
            Text(if (isCompany) "Es una guía de información, no una verificación" else "No garantiza una selección ni requiere experiencia previa", style = MaterialTheme.typography.bodySmall)
            if (next != null) {
                Text("Siguiente: " + next.label, style = MaterialTheme.typography.labelLarge)
                Button(onClick = { if (next.section == ProfileSection.ACCOUNT) onAccount() else onWork() }) { Text("Completar perfil") }
            }
            TextButton(onClick = { showDetails = true }) { Text("Ver qué cuenta") }
        }
    }
}
