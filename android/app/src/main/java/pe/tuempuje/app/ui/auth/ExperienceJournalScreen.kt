package pe.tuempuje.app.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import pe.tuempuje.app.ui.components.AppEmptyState
import pe.tuempuje.app.ui.components.AppLoadingState
import pe.tuempuje.app.ui.components.AppNotice
import pe.tuempuje.app.ui.components.Empu
import pe.tuempuje.app.ui.components.EmpuMood
import pe.tuempuje.app.data.Opportunity

private data class JournalEntry(val id: String, val title: String, val description: String, val skills: String, val kind: String)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ExperienceJournalScreen(uid: String, firestore: FirebaseFirestore, confirmedExperiences: List<Opportunity>, onBack: () -> Unit, onAddToCv: (String) -> Unit) {
    val collection = remember(uid, firestore) { firestore.collection("users").document(uid).collection("journal") }
    var entries by remember(uid) { mutableStateOf<List<JournalEntry>>(emptyList()) }
    var loading by remember(uid) { mutableStateOf(true) }
    var error by remember(uid) { mutableStateOf<String?>(null) }
    var revision by remember(uid) { mutableIntStateOf(0) }
    var editing by remember(uid) { mutableStateOf(false) }
    var selected by remember(uid) { mutableStateOf<JournalEntry?>(null) }
    var newEntryId by remember(uid) { mutableStateOf("") }
    var deleteEntry by remember(uid) { mutableStateOf<JournalEntry?>(null) }
    var title by remember(uid) { mutableStateOf("") }
    var description by remember(uid) { mutableStateOf("") }
    var skills by remember(uid) { mutableStateOf("") }
    var kind by remember(uid) { mutableStateOf("Proyecto") }
    var saving by remember(uid) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun edit(entry: JournalEntry?) {
        selected = entry; newEntryId = entry?.id ?: collection.document().id; title = entry?.title.orEmpty(); description = entry?.description.orEmpty()
        skills = entry?.skills.orEmpty(); kind = entry?.kind ?: "Proyecto"; error = null; editing = true
    }
    BackHandler { if (editing && !saving) editing = false else if (!saving) onBack() }
    DisposableEffect(collection, revision) {
        loading = true; error = null
        val listener = collection.limit(50).addSnapshotListener { snapshot, failure ->
            loading = false
            if (failure != null) error = "No se pudo cargar tu bitácora. Revisa tu conexión"
            else entries = snapshot?.documents.orEmpty().filterNot { it.metadata.hasPendingWrites() }
                .sortedByDescending { it.getTimestamp("updatedAt")?.seconds ?: 0L }
                .map { JournalEntry(it.id, it.getString("title").orEmpty(), it.getString("description").orEmpty(), it.getString("skills").orEmpty(), it.getString("kind").orEmpty()) }
        }
        onDispose { listener.remove() }
    }
    deleteEntry?.let { entry ->
        AlertDialog(onDismissRequest = { if (!saving) deleteEntry = null }, title = { Text("¿Eliminar experiencia?") },
            text = { Text("Se eliminará «${entry.title}» de tu bitácora. Tus CV guardados no cambiarán") },
            confirmButton = { TextButton(enabled = !saving, onClick = {
                saving = true; error = null
                scope.launch {
                    try { withTimeout(15_000) { collection.document(entry.id).delete().await() }; deleteEntry = null }
                    catch (_: TimeoutCancellationException) { error = "No se confirmó la eliminación. Revisa tu bitácora antes de reintentar" }
                    catch (e: CancellationException) { throw e }
                    catch (_: Exception) { error = "No se pudo confirmar la eliminación. Revisa tu conexión" }
                    finally { saving = false }
                }
            }) { Text("Eliminar") } }, dismissButton = { TextButton(enabled = !saving, onClick = { deleteEntry = null }) { Text("Cancelar") } })
    }
    LazyColumn(contentPadding = PaddingValues(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            TextButton(enabled = !saving, onClick = { if (editing) editing = false else onBack() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null); Text("Volver")
            }
        }
        item {
            Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("MI BITÁCORA", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(if (editing) "Cuenta lo que hiciste" else "Cada experiencia cuenta", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text("Proyectos, apoyos y aprendizajes también pueden mostrar tus habilidades", style = MaterialTheme.typography.bodyMedium)
                    }
                    Empu(EmpuMood.HAPPY, Modifier.size(96.dp))
                }
            }
        }
        item { Text("Tu bitácora es privada. Solo se comparte lo que decidas añadir a tu CV o perfil", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        error?.let { message -> item { AppNotice(message, isError = true); if (!editing) TextButton(onClick = { revision++ }) { Text("Reintentar") } } }
        if (editing) {
            item { Text("Tipo de experiencia", style = MaterialTheme.typography.titleMedium) }
            item { FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Proyecto", "Experiencia personal", "Voluntariado", "Trabajo").forEach { option ->
                    FilterChip(selected = kind == option, enabled = !saving, onClick = { kind = option }, label = { Text(option) })
                }
            } }
            item { OutlinedTextField(value = title, onValueChange = { title = it.take(100) }, label = { Text("Título") }, placeholder = { Text("Apoyo en una tienda familiar") }, enabled = !saving, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(value = description, onValueChange = { description = it.take(1500) }, label = { Text("¿Qué hiciste y qué aprendiste?") }, placeholder = { Text("Organicé productos y ayudé a atender clientes") }, minLines = 3, enabled = !saving, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(value = skills, onValueChange = { skills = it.take(300) }, label = { Text("Habilidades · opcional") }, placeholder = { Text("Organización, atención al cliente") }, enabled = !saving, modifier = Modifier.fillMaxWidth()) }
            item { Text("Describe hechos reales. No hace falta que sea un empleo formal", style = MaterialTheme.typography.bodySmall) }
            item { Button(enabled = !saving && title.trim().length >= 2 && description.trim().length >= 10, modifier = Modifier.fillMaxWidth(), onClick = {
                saving = true; error = null
                val ref = collection.document(newEntryId)
                val data = mutableMapOf<String, Any>("title" to title.trim(), "description" to description.trim(), "skills" to skills.trim(), "kind" to kind, "updatedAt" to FieldValue.serverTimestamp())
                if (selected == null) data["createdAt"] = FieldValue.serverTimestamp()
                scope.launch {
                    try { withTimeout(15_000) { if (selected == null) ref.set(data).await() else ref.update(data).await() }; editing = false }
                    catch (_: TimeoutCancellationException) { error = "No se confirmó el guardado. Revisa tu bitácora antes de reintentar" }
                    catch (e: CancellationException) { throw e }
                    catch (_: Exception) { error = "No se pudo confirmar el guardado. Revisa tu conexión" }
                    finally { saving = false }
                }
            }) { Text(if (saving) "Guardando…" else "Guardar experiencia") } }
        } else {
            item { Button(enabled = !loading && error == null && entries.size < 50, onClick = { edit(null) }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Rounded.AutoAwesome, contentDescription = null); Spacer(Modifier.width(8.dp)); Text("Agregar experiencia") } }
            if (entries.size >= 50) item { AppNotice("Tu bitácora muestra hasta 50 experiencias. Elimina alguna si necesitas agregar otra") }
            if (loading) item { AppLoadingState("Cargando tu bitácora") }
            if (!loading && entries.isEmpty() && error == null) item { AppEmptyState("Comienza con algo que hiciste", "Un proyecto, ayuda a un familiar o voluntariado pueden ser el primer paso") }
            items(entries, key = { it.id }) { entry ->
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.BookmarkBorder, contentDescription = null, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(8.dp)); Text(entry.kind.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary) }
                        Text(entry.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        Text(entry.description, style = MaterialTheme.typography.bodyMedium)
                        if (entry.skills.isNotBlank()) Text("Habilidades: ${entry.skills}", style = MaterialTheme.typography.labelLarge)
                        Text("Declarada por ti", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(onClick = { onAddToCv("${entry.title}\n${entry.description}" + if (entry.skills.isNotBlank()) "\nHabilidades: ${entry.skills}" else "") }) { Text("Añadir al CV") }
                            TextButton(onClick = { edit(entry) }) { Text("Editar") }
                            TextButton(onClick = { deleteEntry = entry }) { Text("Eliminar") }
                        }
                    }
                }
            }
            if (confirmedExperiences.isNotEmpty()) {
                item { Text("Trabajos en TuEmpuje", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold) }
                items(confirmedExperiences, key = { "confirmed-${it.id}" }) { work ->
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("CONFIRMADO POR AMBAS PARTES", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text(work.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(work.publicBusinessName.ifBlank { work.organization }, style = MaterialTheme.typography.bodyMedium)
                            TextButton(onClick = { onAddToCv(work.title + "\n" + work.publicBusinessName.ifBlank { work.organization }) }) { Text("Añadir al CV") }
                        }
                    }
                }
            }
        }
    }
}
