package pe.tuempuje.app.ui.auth

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pe.tuempuje.app.data.FirebaseServices
import pe.tuempuje.app.ui.components.*

private data class DetailEditor(val kind: String, val id: String?, val name: String = "", val extra: String = "", val year: String = "", val url: String = "")

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CareerDetailsScreen(services: FirebaseServices, uid: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val model: CareerDetailsViewModel = viewModel(key = "career-details/$uid", factory = CareerDetailsFactory(services, uid, context))
    val state by model.state.collectAsStateWithLifecycle()
    var editor by remember { mutableStateOf<DetailEditor?>(null) }
    var pendingSave by remember { mutableStateOf(false) }
    var removal by remember { mutableStateOf<Pair<String, String>?>(null) }
    var openError by remember { mutableStateOf<String?>(null) }
    val photoPicker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            model.uploadPhoto(uri)
        }
    }
    BackHandler(enabled = !state.saving, onBack = onBack)
    LaunchedEffect(state.saving, pendingSave) {
        if (pendingSave && !state.saving) { pendingSave = false; if (state.error == null) editor = null }
    }
    fun open(url: String) {
        openError = try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))); null }
        catch (_: Exception) { "No hay una aplicación disponible para abrir este enlace" }
    }
    editor?.let { value ->
        AlertDialog(onDismissRequest = { if (!state.saving) editor = null }, title = { Text(when (value.kind) { "language" -> "Idioma y nivel"; "certification" -> "Certificación declarada"; else -> "Enlace profesional" }) },
            text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value.name, { editor = value.copy(name = it.take(if (value.kind == "certification") 160 else 80)) }, enabled = !state.saving,
                    label = { Text(when (value.kind) { "language" -> "Idioma"; "certification" -> "Nombre del certificado"; else -> "Nombre del enlace" }) })
                if (value.kind == "language") pe.tuempuje.app.ui.publish.EmploymentChoice("Nivel declarado", value.extra.ifBlank { "Sin indicar" }, listOf("Sin indicar", "A1", "A2", "B1", "B2", "C1", "C2", "Nativo")) { editor = value.copy(extra = it) }
                if (value.kind == "certification") {
                    OutlinedTextField(value.extra, { editor = value.copy(extra = it.take(160)) }, enabled = !state.saving, label = { Text("Institución emisora · opcional") })
                    OutlinedTextField(value.year, { editor = value.copy(year = it.filter(Char::isDigit).take(4)) }, enabled = !state.saving, label = { Text("Año de obtención · opcional") })
                }
                if (value.kind != "language") OutlinedTextField(value.url, { editor = value.copy(url = it.take(500)) }, enabled = !state.saving,
                    label = { Text(if (value.kind == "certification") "Enlace HTTPS · opcional" else "Enlace HTTPS") })
                Text("Esta información es privada y declarada por ti. Añadir un certificado no lo convierte en verificado.", style = MaterialTheme.typography.bodySmall)
                state.error?.let { AppNotice(it, isError = true) }
            } }, confirmButton = { TextButton(enabled = !state.saving, onClick = {
                pendingSave = true; model.save(value.kind, value.id, value.name, value.extra.ifBlank { if (value.kind == "language") "Sin indicar" else "" }, value.year, value.url)
            }) { Text("Guardar") } }, dismissButton = { TextButton(enabled = !state.saving, onClick = { editor = null }) { Text("Cancelar") } })
    }
    removal?.let { value -> AlertDialog(onDismissRequest = { removal = null }, title = { Text("¿Quitar este dato del perfil?") },
        text = { Text("Los PDF ya exportados conservan su contenido. Vuelve a guardarlos si quieres reflejar este cambio.") },
        confirmButton = { TextButton(enabled = !state.saving, onClick = { model.remove(value.first, value.second); removal = null }) { Text("Quitar") } },
        dismissButton = { TextButton(onClick = { removal = null }) { Text("Conservar") } }) }
    LazyColumn(contentPadding = PaddingValues(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { TextButton(enabled = !state.saving, onClick = onBack) { Text("Volver al perfil") } }
        item { Text("Tu perfil profesional", style = MaterialTheme.typography.headlineMedium) }
        item { Text("Idiomas, certificaciones y enlaces que puedes elegir para cada CV. Se mantienen privados hasta que decidas compartirlos.") }
        if (state.loading || state.saving) item { AppLoadingState(if (state.loading) "Cargando datos" else "Guardando cambios") }
        state.error?.let { message -> item { AppNotice(message, isError = true); TextButton(onClick = model::reload) { Text("Reintentar lectura") } } }
        state.message?.let { message -> item { AppNotice(message) } }
        openError?.let { message -> item { AppNotice(message, isError = true) } }
        item {
            Text("Foto opcional", style = MaterialTheme.typography.titleLarge)
            Text("La sincronización utiliza almacenamiento privado. Tu foto no se envía a Empu ni se hace pública al subirla.", style = MaterialTheme.typography.bodySmall)
            OutlinedButton(enabled = !state.saving && !state.loading, onClick = { photoPicker.launch(arrayOf("image/*")) }) { Text("Elegir y sincronizar foto privada") }
            if (state.details.photoPath.isNotBlank()) TextButton(enabled = !state.saving, onClick = model::useCloudPhoto) { Text("Usar la foto guardada en este dispositivo") }
        }
        item { Text("Idiomas", style = MaterialTheme.typography.titleLarge) }
        item { OutlinedButton(enabled = !state.loading && !state.saving, onClick = { editor = DetailEditor("language", null, extra = "Sin indicar") }) { Text("Añadir idioma") } }
        state.details.languages.forEach { language -> item(key = "language/${language.id}") {
            DetailRowCard("${language.name} · ${language.level}", "Nivel declarado por ti", onEdit = { editor = DetailEditor("language", language.id, language.name, language.level) }, onRemove = { removal = "language" to language.id })
        } }
        item { Text("Certificaciones", style = MaterialTheme.typography.titleLarge) }
        item { OutlinedButton(enabled = !state.loading && !state.saving, onClick = { editor = DetailEditor("certification", null) }) { Text("Añadir certificación") } }
        state.details.certifications.forEach { certificate -> item(key = "certificate/${certificate.id}") {
            DetailRowCard(certificate.title, listOf(certificate.issuer, certificate.year).filter(String::isNotBlank).joinToString(" · "),
                onEdit = { editor = DetailEditor("certification", certificate.id, certificate.title, certificate.issuer, certificate.year, certificate.url) }, onRemove = { removal = "certification" to certificate.id })
            if (certificate.url.isNotBlank()) TextButton(onClick = { open(certificate.url) }) { Text("Abrir acreditación") }
        } }
        item { Text("Enlaces profesionales", style = MaterialTheme.typography.titleLarge) }
        item { OutlinedButton(enabled = !state.loading && !state.saving, onClick = { editor = DetailEditor("link", null) }) { Text("Añadir enlace") } }
        state.details.links.forEach { link -> item(key = "link/${link.id}") {
            DetailRowCard(link.label, link.url, onEdit = { editor = DetailEditor("link", link.id, link.label, url = link.url) }, onRemove = { removal = "link" to link.id })
            TextButton(onClick = { open(link.url) }) { Text("Abrir ${link.label}") }
        } }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailRowCard(title: String, description: String, onEdit: () -> Unit, onRemove: () -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (description.isNotBlank()) Text(description, style = MaterialTheme.typography.bodySmall)
            FlowRow { TextButton(onClick = onEdit) { Text("Editar") }; TextButton(onClick = onRemove) { Text("Quitar") } }
        }
    }
}
