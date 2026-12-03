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
import com.google.firebase.firestore.FirebaseFirestore
import androidx.lifecycle.viewmodel.compose.viewModel
import pe.tuempuje.app.ui.components.AppEmptyState
import pe.tuempuje.app.ui.components.AppLoadingState
import pe.tuempuje.app.ui.components.AppNotice
import pe.tuempuje.app.ui.components.Empu
import pe.tuempuje.app.ui.components.EmpuMood
import pe.tuempuje.app.ui.components.EmpuWardrobe
import pe.tuempuje.app.ui.components.LocalEmpuWardrobe
import pe.tuempuje.app.ui.components.LocalEmpuDirector
import pe.tuempuje.app.ui.components.EmpuPriority
import pe.tuempuje.app.data.JournalEntry
import pe.tuempuje.app.domain.model.Opportunity
import pe.tuempuje.app.domain.model.nextStep
import pe.tuempuje.app.domain.model.progressMilestones
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.ui.semantics.semantics

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ExperienceJournalScreen(uid: String, firestore: FirebaseFirestore, confirmedExperiences: List<Opportunity>, applicationStatuses: Collection<String> = emptyList(), onBack: () -> Unit, onAddToCv: (String) -> Unit, onSearchSkill: (String) -> Unit) {
    val appContext = androidx.compose.ui.platform.LocalContext.current
    val factory = remember(uid, firestore, appContext) { JournalViewModelFactory(firestore, uid, appContext) }
    val model: JournalViewModel = viewModel(key = "journal/$uid", factory = factory)
    val state by model.uiState.collectAsState()
    val empuDirector = LocalEmpuDirector.current
    var savedMoment by remember { mutableStateOf(false) }
    var retryMoment by remember { mutableStateOf(false) }
    LaunchedEffect(retryMoment) {
        if (retryMoment) {
            kotlinx.coroutines.delay(420)
            retryMoment = false
        }
    }
    LaunchedEffect(state.savedRevision) {
        if (state.savedRevision > 0) {
            savedMoment = true
            val cue = empuDirector?.request(EmpuPriority.OUTCOME, "experiencia", 1_350)
            try { kotlinx.coroutines.delay(1_350) } finally { savedMoment = false; empuDirector?.release(cue) }
        }
    }
    val conversion: JournalExperienceViewModel = viewModel(key = "journal-conversion/$uid", factory = JournalExperienceFactory(
        pe.tuempuje.app.data.FirebaseServices(com.google.firebase.auth.FirebaseAuth.getInstance(firestore.app), firestore, pe.tuempuje.app.BuildConfig.FIREBASE_LOCAL), uid))
    val conversionState by conversion.state.collectAsState()
    LaunchedEffect(conversionState.cvText) { conversionState.cvText?.let { conversion.clear(); onAddToCv(it) } }
    JournalExperienceDialog(conversionState, conversion)

    fun event(value: JournalEvent) = model.onEvent(value)
    val entries = state.entries
    val loading = state.loading
    val error = state.error
    val hasCv = state.hasCv
    val editing = state.editor != null
    val deleteEntry = state.deleteEntry
    val title = state.editor?.entry?.title.orEmpty()
    val description = state.editor?.entry?.description.orEmpty()
    val skills = state.editor?.entry?.skills.orEmpty()
    val kind = state.editor?.entry?.kind ?: "Proyecto"
    val context = state.editor?.entry?.context.orEmpty()
    val learning = state.editor?.entry?.learning.orEmpty()
    val period = state.editor?.entry?.period.orEmpty()
    val confirmDiscard = state.confirmDiscard
    val saving = state.saving
    fun edit(entry: JournalEntry?) = event(JournalEvent.Edit(entry))
    fun leave() = event(JournalEvent.Leave)
    BackHandler { leave() }
    LaunchedEffect(model, state.exitRequested) {
        if (state.exitRequested) { event(JournalEvent.ExitHandled); onBack() }
    }
    DisposableEffect(model) {
        event(JournalEvent.Start)
        onDispose { event(JournalEvent.Stop) }
    }
    if (confirmDiscard) AlertDialog(onDismissRequest = { event(JournalEvent.KeepEditing) }, title = { Text("¿Descartar cambios?") }, text = { Text("Los cambios de esta experiencia aún no están guardados") }, confirmButton = { TextButton(onClick = { event(JournalEvent.Discard) }) { Text("Descartar") } }, dismissButton = { TextButton(onClick = { event(JournalEvent.KeepEditing) }) { Text("Seguir editando") } })
    deleteEntry?.let { entry ->
        AlertDialog(onDismissRequest = { event(JournalEvent.RequestDelete(null)) }, title = { Text("¿Eliminar experiencia?") },
            text = { Text("Se eliminará «${entry.title}» de tu bitácora. Tus CV guardados no cambiarán") },
            confirmButton = { TextButton(enabled = !saving, onClick = { event(JournalEvent.Delete) }) { Text("Eliminar") } },
            dismissButton = { TextButton(enabled = !saving, onClick = { event(JournalEvent.RequestDelete(null)) }) { Text("Cancelar") } })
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
                    CompositionLocalProvider(LocalEmpuWardrobe provides EmpuWardrobe.LEARNER) {
                        Empu(when {
                            savedMoment -> EmpuMood.CELEBRATING
                            retryMoment -> EmpuMood.RETRYING
                            error != null -> EmpuMood.ALERT
                            loading -> EmpuMood.LOADING
                            editing -> EmpuMood.WRITING
                            else -> EmpuMood.LOOKING
                        }, Modifier.size(96.dp))
                    }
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
        error?.let { message -> item { AppNotice(message, isError = true); if (!editing) TextButton(onClick = { retryMoment = true; event(JournalEvent.Refresh) }) { Text("Reintentar") } } }
        if (editing) {
            item { Text("Tipo de experiencia", style = MaterialTheme.typography.titleMedium) }
            item { FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Proyecto", "Experiencia personal", "Voluntariado", "Trabajo").forEach { option ->
                    FilterChip(selected = kind == option, enabled = !saving, onClick = { event(JournalEvent.Change(JournalField.KIND, option)) }, label = { Text(option) })
                }
            } }
            item { OutlinedTextField(value = title, onValueChange = { event(JournalEvent.Change(JournalField.TITLE, it)) }, label = { Text("Título · obligatorio") }, placeholder = { Text("Apoyo en una tienda familiar") }, singleLine = true, enabled = !saving, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(value = context, onValueChange = { event(JournalEvent.Change(JournalField.CONTEXT, it)) }, label = { Text("Lugar o contexto · opcional") }, placeholder = { Text("Tienda familiar, proyecto de clase…") }, enabled = !saving, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(value = period, onValueChange = { event(JournalEvent.Change(JournalField.PERIOD, it)) }, label = { Text("¿Cuándo fue? · opcional") }, placeholder = { Text("2025, durante tres meses…") }, enabled = !saving, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(value = description, onValueChange = { event(JournalEvent.Change(JournalField.DESCRIPTION, it)) }, label = { Text("¿Qué hiciste? · obligatorio") }, placeholder = { Text("Organicé productos y ayudé a atender clientes") }, supportingText = { Text("Cuéntalo con tus propias palabras, al menos 10 caracteres") }, minLines = 3, enabled = !saving, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(value = learning, onValueChange = { event(JournalEvent.Change(JournalField.LEARNING, it)) }, label = { Text("¿Qué resultado obtuviste y qué aprendiste? · opcional") }, placeholder = { Text("Aprendí a organizar pedidos") }, enabled = !saving, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(value = skills, onValueChange = { event(JournalEvent.Change(JournalField.SKILLS, it)) }, label = { Text("Habilidades · opcional") }, placeholder = { Text("Organización, atención al cliente") }, enabled = !saving, modifier = Modifier.fillMaxWidth()) }
            item { Text("Puedes elegir solo las habilidades que realmente usaste", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            item { FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Organización", "Atención al cliente", "Trabajo en equipo", "Comunicación", "Edición digital").forEach { suggestion ->
                    val chosen = skills.split(',').any { it.trim().equals(suggestion, ignoreCase = true) }
                    FilterChip(selected = chosen, enabled = !saving, onClick = {
                        event(JournalEvent.ToggleSkill(suggestion))
                    }, label = { Text(suggestion) })
                }
            } }
            item { Text("Describe hechos reales. No hace falta que sea un empleo formal", style = MaterialTheme.typography.bodySmall) }
            item { Button(enabled = !saving && title.trim().length >= 2 && description.trim().length >= 10, modifier = Modifier.fillMaxWidth(), onClick = {
                event(JournalEvent.Save)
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
                            TextButton(onClick = { conversion.propose(entry) }, enabled = !conversionState.loading && !conversionState.saving) { Text("Preparar experiencia para el CV") }
                            val firstSkill = entry.skills.split(',').firstOrNull { it.isNotBlank() }?.trim()
                            if (firstSkill != null) TextButton(onClick = { onSearchSkill(firstSkill) }) { Text("Buscar por habilidad") }
                            TextButton(onClick = { edit(entry) }) { Text("Editar") }
                            TextButton(onClick = { event(JournalEvent.RequestDelete(entry)) }) { Text("Eliminar") }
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
                            TextButton(onClick = { conversion.confirmed(work) }, enabled = !conversionState.saving) { Text("Añadir experiencia confirmada al CV") }
                        }
                    }
                }
            }
        }
    }
}
