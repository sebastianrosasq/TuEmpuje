package pe.tuempuje.app.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pe.tuempuje.app.auth.AccountUiState
import pe.tuempuje.app.profile.ResumeDraft
import pe.tuempuje.app.profile.ResumeDraftSummary
import pe.tuempuje.app.ui.components.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ResumeLibraryScreen(profile: AccountUiState, onBack: () -> Unit, onOpen: (String?) -> Unit) {
    val uid = profile.uid ?: return
    val context = LocalContext.current
    val model: ResumeLibraryViewModel = viewModel(key = "resume-library/$uid", factory = ResumeLibraryFactory(context, uid))
    val state by model.state.collectAsStateWithLifecycle()
    var create by remember { mutableStateOf(false) }
    var rename by remember { mutableStateOf<ResumeDraftSummary?>(null) }
    var remove by remember { mutableStateOf<ResumeDraftSummary?>(null) }
    var name by remember { mutableStateOf("") }
    var copyBase by remember { mutableStateOf(true) }
    var formSaving by remember { mutableStateOf(false) }
    BackHandler(enabled = !state.busy, onBack = onBack)
    LaunchedEffect(model) { model.reload() }
    LaunchedEffect(state.busy, state.error, formSaving) {
        if (formSaving && !state.busy) {
            formSaving = false
            if (state.error == null) { create = false; rename = null }
        }
    }
    LaunchedEffect(state.openVersion) { state.openVersion?.let { model.consumeOpen(); onOpen(it) } }
    if (create || rename != null) AlertDialog(onDismissRequest = { if (!state.busy) { create = false; rename = null } }, title = { Text(if (create) "Nueva versión de tu CV" else "Renombrar CV") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(name, { name = it.take(60) }, label = { Text("Nombre · de 2 a 60 caracteres") }, enabled = !state.busy)
            if (create) Row { Checkbox(copyBase, onCheckedChange = { copyBase = it }, enabled = !state.busy); Text("Partir de mi CV base o de mi perfil") }
            state.error?.let { AppNotice(it, isError = true) }
        } }, confirmButton = { TextButton(enabled = !state.busy && name.trim().length in 2..60, onClick = {
            formSaving = true
            if (create) model.create(name, copyBase, ResumeDraft(skills = profile.skills, experience = profile.experience, education = profile.education, portfolio = profile.portfolio))
            else rename?.versionId?.let { model.rename(it, name) }

        }) { Text("Guardar") } }, dismissButton = { TextButton(enabled = !state.busy, onClick = { create = false; rename = null }) { Text("Cancelar") } })
    remove?.let { row -> AlertDialog(onDismissRequest = { remove = null }, title = { Text("¿Eliminar ${row.name}?") },
        text = { Text("Se eliminará este borrador y su referencia al PDF en TuEmpuje. Los PDF que hayas descargado y las postulaciones enviadas se conservan.") },
        confirmButton = { TextButton(enabled = !state.busy, onClick = { row.versionId?.let(model::delete); remove = null }) { Text("Eliminar versión") } },
        dismissButton = { TextButton(onClick = { remove = null }) { Text("Conservar") } }) }
    LazyColumn(contentPadding = PaddingValues(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { TextButton(enabled = !state.busy, onClick = onBack) { Text("Volver al perfil") } }
        item { Text("Mis CV", style = MaterialTheme.typography.headlineMedium) }
        item { Text("Prepara versiones para distintos objetivos. Tus borradores se guardan en este dispositivo y no se envían al crear una versión.") }
        item { AppPrimaryButton("Crear versión con nombre", enabled = !state.busy, onClick = { name = ""; copyBase = true; create = true }) }
        item { OutlinedButton(onClick = { onOpen(null) }, modifier = Modifier.fillMaxWidth()) { Text("Abrir mi CV base") } }
        if (state.busy) item { AppLoadingState("Actualizando tus versiones") }
        state.error?.let { message -> item { AppNotice(message, isError = true) } }
        items(state.rows.filter { it.versionId != null }, key = { it.versionId!! }) { row ->
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(row.name, style = MaterialTheme.typography.titleMedium)
                    if (row.goal.isNotBlank()) Text(row.goal, style = MaterialTheme.typography.bodySmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(enabled = !state.busy, onClick = { onOpen(row.versionId) }) { Text("Editar y exportar") }
                        TextButton(enabled = !state.busy, onClick = { name = row.name; rename = row }) { Text("Renombrar") }
                        TextButton(enabled = !state.busy, onClick = { remove = row }) { Text("Eliminar") }
                    }
                }
            }
        }
        if (state.rows.none { it.versionId != null } && !state.busy) item { Text("Crea una versión para tu primer empleo, un trabajo corto o un área que te interese.") }
    }
}
