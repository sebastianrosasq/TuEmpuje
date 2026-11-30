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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import pe.tuempuje.app.ui.components.AppEmptyState
import pe.tuempuje.app.ui.components.AppLoadingState
import pe.tuempuje.app.ui.components.AppNotice
import pe.tuempuje.app.ui.components.Empu
import pe.tuempuje.app.ui.components.EmpuMood
import pe.tuempuje.app.data.JournalEntry
import pe.tuempuje.app.data.JournalRepository
import pe.tuempuje.app.domain.model.Opportunity
import pe.tuempuje.app.domain.model.nextStep
import pe.tuempuje.app.domain.model.progressMilestones
import pe.tuempuje.app.profile.ResumeDraftStore
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.ui.semantics.semantics

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ExperienceJournalScreen(uid: String, firestore: FirebaseFirestore, confirmedExperiences: List<Opportunity>, applicationStatuses: Collection<String> = emptyList(), onBack: () -> Unit, onAddToCv: (String) -> Unit, onSearchSkill: (String) -> Unit) {
    val repository = remember(uid, firestore) { JournalRepository(firestore, uid) }
    val appContext = androidx.compose.ui.platform.LocalContext.current
    val hasCv = remember(uid) { ResumeDraftStore(appContext).load(uid, null) != null }
    var entries by remember(uid) { mutableStateOf<List<JournalEntry>>(emptyList()) }
    var loading by remember(uid) { mutableStateOf(true) }
    var error by remember(uid) { mutableStateOf<String?>(null) }
    var revision by remember(uid) { mutableIntStateOf(0) }
    var editing by rememberSaveable(uid) { mutableStateOf(false) }
    var editingExisting by rememberSaveable(uid) { mutableStateOf(false) }
    var newEntryId by rememberSaveable(uid) { mutableStateOf("") }
    var deleteEntry by remember(uid) { mutableStateOf<JournalEntry?>(null) }
    var title by rememberSaveable(uid) { mutableStateOf("") }
    var description by rememberSaveable(uid) { mutableStateOf("") }
    var skills by rememberSaveable(uid) { mutableStateOf("") }
    var kind by rememberSaveable(uid) { mutableStateOf("Proyecto") }
    var context by rememberSaveable(uid) { mutableStateOf("") }
    var learning by rememberSaveable(uid) { mutableStateOf("") }
    var period by rememberSaveable(uid) { mutableStateOf("") }
    var original by rememberSaveable(uid) { mutableStateOf("") }
    var confirmDiscard by remember { mutableStateOf(false) }
    var saving by remember(uid) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun edit(entry: JournalEntry?) {
        editingExisting = entry != null; newEntryId = entry?.id ?: repository.newId(); title = entry?.title.orEmpty(); description = entry?.description.orEmpty()
        skills = entry?.skills.orEmpty(); kind = entry?.kind ?: "Proyecto"; context = entry?.context.orEmpty(); learning = entry?.learning.orEmpty(); period = entry?.period.orEmpty()
        original = listOf(title, description, skills, kind, context, learning, period).joinToString("\u0000"); error = null; editing = true
    }
    fun leave() {
        if (saving) return
        if (editing && original != listOf(title, description, skills, kind, context, learning, period).joinToString("\u0000")) confirmDiscard = true
        else if (editing) editing = false else onBack()
    }
    BackHandler { leave() }
    DisposableEffect(repository, revision) {
        loading = true; error = null
        val listener = repository.observe { result ->
            loading = false
            result.onSuccess { entries = it }.onFailure { error = "No se pudo cargar tu bitácora. Revisa tu conexión" }
        }
        onDispose { listener.remove() }
    }
    if (confirmDiscard) AlertDialog(onDismissRequest = { confirmDiscard = false }, title = { Text("¿Descartar cambios?") }, text = { Text("Los cambios de esta experiencia aún no están guardados") }, confirmButton = { TextButton(onClick = { confirmDiscard = false; editing = false }) { Text("Descartar") } }, dismissButton = { TextButton(onClick = { confirmDiscard = false }) { Text("Seguir editando") } })
    deleteEntry?.let { entry ->
        AlertDialog(onDismissRequest = { if (!saving) deleteEntry = null }, title = { Text("¿Eliminar experiencia?") },
            text = { Text("Se eliminará «${entry.title}» de tu bitácora. Tus CV guardados no cambiarán") },
            confirmButton = { TextButton(enabled = !saving, onClick = {
                saving = true; error = null
                scope.launch {
                    try { withTimeout(15_000) { repository.delete(entry.id) }; deleteEntry = null }
                    catch (_: TimeoutCancellationException) { error = "No se confirmó la eliminación. Revisa tu bitácora antes de reintentar" }
                    catch (e: CancellationException) { throw e }
                    catch (_: Exception) { error = "No se pudo confirmar la eliminación. Revisa tu conexión" }
                    finally { saving = false }
                }
            }) { Text("Eliminar") } }, dismissButton = { TextButton(enabled = !saving, onClick = { deleteEntry = null }) { Text("Cancelar") } })
    }
    LazyColumn(contentPadding = PaddingValues(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            TextButton(enabled = !saving, onClick = ::leave) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null); Text("Volver")
            }
        }
        item {
            Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("MI IMPULSO", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(if (editing) "Cuenta lo que hiciste" else "Tu evidencia de progreso", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text("Proyectos, apoyos y aprendizajes pueden convertirse en habilidades visibles para un CV", style = MaterialTheme.typography.bodyMedium)
                    }
                    Empu(EmpuMood.WRITING, Modifier.size(96.dp))
                }
            }
        }
        item { Text("Tu impulso es privado. Solo se comparte lo que decidas añadir a tu CV o perfil", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (!editing && !loading) item {
            val progress = progressMilestones(entries.size, applicationStatuses, confirmedExperiences.size, hasCv)
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Tu progreso", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    progress.forEach { step ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.semantics(mergeDescendants = true) {}) {
                            Icon(if (step.reached) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, contentDescription = if (step.reached) "Logrado" else "Pendiente",
                                tint = if (step.reached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, modifier = Modifier.size(20.dp))
                            Text(step.milestone.label, style = MaterialTheme.typography.bodyMedium,
                                color = if (step.reached) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    progress.nextStep()?.let { Text("Siguiente paso: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        }
        error?.let { message -> item { AppNotice(message, isError = true); if (!editing) TextButton(onClick = { revision++ }) { Text("Reintentar") } } }
        if (editing) {
            item { Text("Tipo de experiencia", style = MaterialTheme.typography.titleMedium) }
            item { FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Proyecto", "Experiencia personal", "Voluntariado", "Trabajo").forEach { option ->
                    FilterChip(selected = kind == option, enabled = !saving, onClick = { kind = option }, label = { Text(option) })
                }
            } }
            item { OutlinedTextField(value = title, onValueChange = { title = it.take(100) }, label = { Text("Título · obligatorio") }, placeholder = { Text("Apoyo en una tienda familiar") }, singleLine = true, enabled = !saving, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(value = context, onValueChange = { context = it.take(200) }, label = { Text("Lugar o contexto · opcional") }, placeholder = { Text("Tienda familiar, proyecto de clase…") }, enabled = !saving, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(value = period, onValueChange = { period = it.take(80) }, label = { Text("¿Cuándo fue? · opcional") }, placeholder = { Text("2025, durante tres meses…") }, enabled = !saving, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(value = description, onValueChange = { description = it.take(1500) }, label = { Text("¿Qué hiciste? · obligatorio") }, placeholder = { Text("Organicé productos y ayudé a atender clientes") }, supportingText = { Text("Cuéntalo con tus propias palabras, al menos 10 caracteres") }, minLines = 3, enabled = !saving, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(value = learning, onValueChange = { learning = it.take(500) }, label = { Text("¿Qué aprendiste o lograste? · opcional") }, placeholder = { Text("Aprendí a organizar pedidos") }, enabled = !saving, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(value = skills, onValueChange = { skills = it.take(300) }, label = { Text("Habilidades · opcional") }, placeholder = { Text("Organización, atención al cliente") }, enabled = !saving, modifier = Modifier.fillMaxWidth()) }
            item { Text("Puedes elegir solo las habilidades que realmente usaste", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            item { FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Organización", "Atención al cliente", "Trabajo en equipo", "Comunicación", "Edición digital").forEach { suggestion ->
                    val chosen = skills.split(',').any { it.trim().equals(suggestion, ignoreCase = true) }
                    FilterChip(selected = chosen, enabled = !saving, onClick = {
                        val values = skills.split(',').map { it.trim() }.filter { it.isNotBlank() }.toMutableList()
                        if (chosen) values.removeAll { it.equals(suggestion, ignoreCase = true) } else values.add(suggestion)
                        val updated = values.joinToString(", "); if (updated.length <= 300) skills = updated
                    }, label = { Text(suggestion) })
                }
            } }
            item { Text("Describe hechos reales. No hace falta que sea un empleo formal", style = MaterialTheme.typography.bodySmall) }
            item { Button(enabled = !saving && title.trim().length >= 2 && description.trim().length >= 10, modifier = Modifier.fillMaxWidth(), onClick = {
                saving = true; error = null
                val entry = JournalEntry(newEntryId, title.trim(), description.trim(), skills.trim(), kind, context.trim(), learning.trim(), period.trim())
                scope.launch {
                    try { withTimeout(15_000) { repository.save(entry, !editingExisting) }; editing = false }
                    catch (_: TimeoutCancellationException) { error = "No se confirmó el guardado. Revisa tu bitácora antes de reintentar" }
                    catch (e: CancellationException) { throw e }
                    catch (_: Exception) { error = "No se pudo confirmar el guardado. Revisa tu conexión" }
                    finally { saving = false }
                }
            }) { Text(if (saving) "Guardando…" else "Guardar experiencia") } }
        } else {
            item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("Del registro a una oportunidad", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Describe una experiencia real, elige qué evidencia quieres llevar a tu CV y busca oportunidades relacionadas con las habilidades que usaste.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            item { Button(enabled = !loading && error == null && entries.size < 50, onClick = { edit(null) }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Rounded.AutoAwesome, contentDescription = null); Spacer(Modifier.width(8.dp)); Text("Agregar experiencia") } }
            if (entries.size >= 50) item { AppNotice("Tu bitácora muestra hasta 50 experiencias. Elimina alguna si necesitas agregar otra") }
            if (loading) item { AppLoadingState("Cargando tu bitácora") }
            if (!loading && entries.isEmpty() && confirmedExperiences.isEmpty() && error == null) item { AppEmptyState("Comienza con algo que hiciste", "Un proyecto, ayuda a un familiar o voluntariado pueden ser el primer paso") }
            items(entries, key = { it.id }) { entry ->
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.BookmarkBorder, contentDescription = null, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(8.dp)); Text(entry.kind.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary) }
                        Text(entry.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        if (entry.context.isNotBlank() || entry.period.isNotBlank()) Text(listOf(entry.context, entry.period).filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(entry.description, style = MaterialTheme.typography.bodyMedium)
                        if (entry.learning.isNotBlank()) Text("Aprendizaje: ${entry.learning}", style = MaterialTheme.typography.bodyMedium)
                        if (entry.skills.isNotBlank()) Text("Habilidades: ${entry.skills}", style = MaterialTheme.typography.labelLarge)
                        Text("Declarada por ti", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(onClick = { onAddToCv(listOf(entry.title, listOf(entry.context, entry.period).filter { it.isNotBlank() }.joinToString(" · "), entry.description, entry.learning.takeIf { it.isNotBlank() }?.let { "Aprendizaje: $it" }.orEmpty(), entry.skills.takeIf { it.isNotBlank() }?.let { "Habilidades: $it" }.orEmpty()).filter { it.isNotBlank() }.joinToString("\n")) }) { Text("Añadir al CV") }
                            val firstSkill = entry.skills.split(',').firstOrNull { it.isNotBlank() }?.trim()
                            if (firstSkill != null) TextButton(onClick = { onSearchSkill(firstSkill) }) { Text("Buscar por habilidad") }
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
