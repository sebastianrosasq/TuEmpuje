package pe.tuempuje.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pe.tuempuje.app.data.FirebaseServices
import pe.tuempuje.app.ui.auth.*
import pe.tuempuje.app.ui.components.AppNotice

@Composable
internal fun CareerDetailsToCvAction(services: FirebaseServices, uid: String, onSelected: (String, String, String) -> Boolean) {
    val context = LocalContext.current
    val model: CareerDetailsViewModel = viewModel(key = "career-details/$uid", factory = CareerDetailsFactory(services, uid, context))
    val state by model.state.collectAsStateWithLifecycle()
    var show by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var error by remember { mutableStateOf<String?>(null) }
    OutlinedButton(enabled = !state.loading, onClick = { show = true; selected = emptySet(); error = null }) { Text("Elegir idiomas, certificaciones y enlaces de mi perfil") }
    if (show) AlertDialog(onDismissRequest = { show = false }, title = { Text("Elige qué incluir en este CV") },
        text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Los datos no seleccionados permanecen privados. Esta selección modifica solo el borrador actual.")
            state.error?.let { AppNotice(it, isError = true); TextButton(onClick = model::reload) { Text("Reintentar") } }
            val rows = state.details.languages.map { it.id to "${it.name} · ${it.level}" } +
                state.details.certifications.map { it.id to listOf(it.title, it.issuer, it.year).filter(String::isNotBlank).joinToString(" · ") } +
                state.details.links.map { it.id to "${it.label}: ${it.url}" }
            if (rows.isEmpty() && state.error == null) Text("Todavía no hay datos en estos apartados. Puedes añadirlos en Perfil → Idiomas, certificaciones y enlaces.")
            rows.forEach { (id, label) -> Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(id in selected, role = Role.Checkbox,
                onValueChange = { selected = if (it) selected + id else selected - id }), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(id in selected, onCheckedChange = null)
                Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
            } }
            error?.let { AppNotice(it, isError = true) }
        } }, confirmButton = { TextButton(enabled = selected.isNotEmpty(), onClick = {
            val languages = state.details.languages.filter { it.id in selected }.joinToString("\n") { "${it.name} · ${it.level}" }
            val certificates = state.details.certifications.filter { it.id in selected }.joinToString("\n") {
                listOf(it.title, it.issuer, it.year, it.url).filter(String::isNotBlank).joinToString(" · ")
            }
            val links = state.details.links.filter { it.id in selected }.joinToString("\n") { "${it.label}: ${it.url}" }
            if (onSelected(languages, certificates, links)) show = false
            else error = "No cabe toda la selección en este borrador. Elige menos elementos o acorta el texto existente"
        }) { Text("Añadir seleccionados") } }, dismissButton = { TextButton(onClick = { show = false }) { Text("Cancelar") } })
}
