package pe.tuempuje.app.ui.auth.forms

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pe.tuempuje.app.auth.AccountUiState
import pe.tuempuje.app.auth.AccountViewModel
import pe.tuempuje.app.ui.components.AppNotice
import pe.tuempuje.app.ui.components.AppPrimaryButton
import pe.tuempuje.app.ui.components.AppLoadingState
import pe.tuempuje.app.ui.components.Empu
import pe.tuempuje.app.ui.components.EmpuMood

import pe.tuempuje.app.ui.auth.*
import pe.tuempuje.app.ui.auth.forms.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ExperienceEditor(state: AccountUiState, account: AccountViewModel, onBack: () -> Unit) {
    var skills by rememberSaveable(state.uid) { mutableStateOf(state.skills) }
    var experience by rememberSaveable(state.uid) { mutableStateOf(state.experience) }
    var availability by rememberSaveable(state.uid) { mutableStateOf(state.availability) }
    var district by rememberSaveable(state.uid) { mutableStateOf(state.district) }
    val organization = state.organization
    var education by rememberSaveable(state.uid) { mutableStateOf(state.education) }
    var portfolio by rememberSaveable(state.uid) { mutableStateOf(state.portfolio) }
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    val hasDraft = skills != state.skills || experience != state.experience || availability != state.availability || district != state.district || organization != state.organization || education != state.education || portfolio != state.portfolio
    val leave = { if (!state.loading) { if (hasDraft) confirmDiscard = true else onBack() } }
    BackHandler { leave() }
    LaunchedEffect(state.loading, state.error, saving) {
        if (saving && !state.loading) {
            saving = false
            if (state.error == null) onBack()
        }
    }
    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            icon = { Empu(EmpuMood.THINKING, Modifier.size(112.dp)) },
            title = { Text("¿Descartar los cambios?") },
            text = { Text("Los cambios que no guardaste se perderán") },
            confirmButton = { TextButton(onClick = { confirmDiscard = false; onBack() }) { Text("Salir") } },
            dismissButton = { TextButton(onClick = { confirmDiscard = false }) { Text("Seguir revisando") } },
        )
    }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TextButton(onClick = leave, enabled = !state.loading) { Text("Volver al perfil") }
        Text("Mi perfil laboral", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        AppNotice("Al postular se comparten tus datos laborales. Si adjuntas un CV, revisa también los datos de contacto que incluiste en el documento")
        state.error?.let { AccountError(it) }
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Habilidades y disponibilidad", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text("Tus conocimientos también pueden venir de estudios o proyectos personales", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val completed = listOf(skills.trim().length >= 2, availability.trim().length >= 2).count { it }
                Text("Datos laborales para postular: $completed de 2", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                OutlinedTextField(value = skills, onValueChange = { skills = it.take(500) }, enabled = !state.loading, label = { Text("Habilidades") }, placeholder = { Text("Edición de video") }, modifier = Modifier.fillMaxWidth())
                Text("Agrega habilidades o escríbelas con tus palabras", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Edición de video", "Atención al cliente", "Excel", "Programación", "Diseño").forEach { suggestion ->
                        val entries = skills.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                        val selected = entries.any { it.equals(suggestion, ignoreCase = true) }
                        FilterChip(selected = selected, enabled = !state.loading, onClick = {
                            val updated = if (selected) entries.filterNot { it.equals(suggestion, ignoreCase = true) } else entries + suggestion
                            val result = updated.joinToString(", ")
                            if (result.length <= 500) skills = result
                        }, label = { Text(suggestion) })
                    }
                }
                OutlinedTextField(value = availability, onValueChange = { availability = it.take(200) }, enabled = !state.loading, label = { Text("Disponibilidad") }, placeholder = { Text("Fines de semana") }, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Mañanas", "Tardes", "Fines de semana", "Por coordinar").forEach { suggestion ->
                        FilterChip(selected = availability == suggestion, enabled = !state.loading, onClick = { availability = suggestion }, label = { Text(suggestion) })
                    }
                }
                Text("Experiencia y proyectos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(value = experience, onValueChange = { experience = it.take(1500) }, enabled = !state.loading, label = { Text("Proyectos o experiencia") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                Text("Si aún no tienes experiencia puedes dejar este campo vacío", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Habilidades y disponibilidad son necesarias para postular, la experiencia es opcional", style = MaterialTheme.typography.bodySmall)
                Text("Formación y ubicación", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(value = district, onValueChange = { district = it.take(100) }, enabled = !state.loading, label = { Text("Distrito") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = education, onValueChange = { education = it.take(500) }, enabled = !state.loading, label = { Text("Estudios o formación") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = portfolio, onValueChange = { portfolio = it.take(500) }, enabled = !state.loading, label = { Text("Portafolio o proyectos") }, modifier = Modifier.fillMaxWidth())
                AppPrimaryButton("Guardar cambios", enabled = hasDraft && !state.loading, onClick = { saving = true; account.saveExperience(skills, experience, availability, district, organization, education, portfolio) })
                if (state.loading) AppLoadingState("Guardando perfil")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BusinessEditor(state: AccountUiState, account: AccountViewModel, onBack: () -> Unit) {
    val type = "NEGOCIO"
    var organization by rememberSaveable(state.uid) { mutableStateOf(state.organization) }
    var district by rememberSaveable(state.uid) { mutableStateOf(state.district) }
    var sector by rememberSaveable(state.uid) { mutableStateOf(state.businessSector) }
    var description by rememberSaveable(state.uid) { mutableStateOf(state.businessDescription) }
    var discard by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var attempted by rememberSaveable { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    val changed = organization != state.organization || district != state.district || sector != state.businessSector || description != state.businessDescription
    val leave = { if (!state.loading) { if (changed) discard = true else onBack() } }
    BackHandler { leave() }
    LaunchedEffect(state.loading, state.error, saving) {
        if (saving && !state.loading) { saving = false; if (state.error == null) onBack() }
    }
    LaunchedEffect(state.error) { if (state.error != null) scrollState.animateScrollTo(0) }
    if (discard) AlertDialog(onDismissRequest = { discard = false }, title = { Text("¿Descartar los cambios?") },
        text = { Text("Los datos que no guardaste se perderán") },
        confirmButton = { TextButton(onClick = onBack) { Text("Descartar") } },
        dismissButton = { TextButton(onClick = { discard = false }) { Text("Seguir editando") } })
    Column(Modifier.verticalScroll(scrollState).padding(22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TextButton(onClick = leave, enabled = !state.loading) { Text("Volver al perfil") }
        Text("Datos para publicar", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Cuéntanos desde dónde ofreces oportunidades", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        state.error?.let { AccountError(it) }
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Perfil de empresa", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(value = organization, onValueChange = { organization = it.take(100) }, enabled = !state.loading,
                    label = { Text(if (type == "NEGOCIO") "Nombre del negocio" else "Negocio u organización, opcional") }, singleLine = true,
                    isError = attempted && type == "NEGOCIO" && organization.trim().length !in 2..100,
                    supportingText = if (attempted && type == "NEGOCIO" && organization.trim().length !in 2..100) { { Text("Ingresa el nombre del negocio") } } else null,
                    modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = district, onValueChange = { district = it.take(100) }, enabled = !state.loading,
                    label = { Text("Distrito") }, singleLine = true, isError = attempted && district.trim().length !in 2..100,
                    supportingText = if (attempted && district.trim().length !in 2..100) { { Text("Ingresa tu distrito") } } else null,
                    modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = sector, onValueChange = { sector = it.take(80) }, enabled = !state.loading,
                    label = { Text("Rubro, opcional") }, placeholder = { Text("Fotografía, comercio o servicios") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it.take(500) }, enabled = !state.loading,
                    label = { Text("A qué te dedicas, opcional") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                Text("Tus datos son privados, al crear o editar una oportunidad podrás elegir si compartes el nombre, el rubro y la descripción del negocio", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Los cambios no actualizan automáticamente las publicaciones anteriores", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                AppPrimaryButton("Guardar datos", enabled = changed && !state.loading, onClick = { attempted = true; saving = true; account.saveBusinessProfile(type, organization, district, sector, description) })
                if (state.loading) AppLoadingState("Guardando datos")
            }
        }
    }
}
