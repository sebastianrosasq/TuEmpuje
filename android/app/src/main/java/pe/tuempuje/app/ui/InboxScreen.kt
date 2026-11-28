package pe.tuempuje.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import android.content.Context
import pe.tuempuje.app.data.FirebaseServices
import pe.tuempuje.app.data.InboxRepository
import pe.tuempuje.app.presentation.OpportunityViewModel
import pe.tuempuje.app.ui.components.AppEmptyState
import pe.tuempuje.app.ui.components.EmptyIllustration
import pe.tuempuje.app.ui.components.AppLoadingState
import pe.tuempuje.app.ui.components.AppNotice
import pe.tuempuje.app.ui.components.Empu
import pe.tuempuje.app.ui.components.EmpuMood
import pe.tuempuje.app.ui.components.EmpuWalkIn
import pe.tuempuje.app.ui.components.SharedEmpu
import pe.tuempuje.app.ui.components.stylePanel

private data class InboxEntry(val jobId: String, val applicantId: String, val title: String, val person: String, val readOnly: Boolean)

internal fun conversationReadKey(uid: String, jobId: String, applicantId: String) = "$uid/$jobId/$applicantId"

@Composable
fun InboxScreen(services: FirebaseServices?, model: OpportunityViewModel, onOpen: (String, String) -> Unit) {
    val uid = model.userId
    val repository = services?.firestore?.let { remember(it) { InboxRepository(it) } }
    val jobs = model.opportunities.toList()
    val applications = model.applications.toMap()
    val ownJobs = jobs.filter { it.own }
    val others = jobs.filter { !it.own && it.id in applications }
    val entries = remember(uid) { mutableStateMapOf<String, List<InboxEntry>>() }
    val pending = remember(uid) { mutableStateMapOf<String, Boolean>() }
    var error by remember(uid) { mutableStateOf<String?>(null) }
    var retryGeneration by remember(uid) { mutableIntStateOf(0) }
    DisposableEffect(uid, ownJobs.map { Triple(it.id, it.title, it.status) }, retryGeneration) {
        entries.clear(); pending.clear(); error = null
        val listeners = if (uid == null || repository == null) emptyList() else ownJobs.map { job ->
            pending[job.id] = true
            repository.observeApplications(job.id) { applications, exception ->
                pending[job.id] = false
                if (exception != null) error = "No se pudieron cargar todas las conversaciones, revisa tu conexión"
                else entries[job.id] = applications.orEmpty().map { application ->
                    InboxEntry(job.id, application.id, job.title, application.name, job.status !in setOf("published", "closed") || application.status in setOf("withdrawn", "rejected", "cancelled"))
                }
            }
        }
        onDispose { listeners.forEach { it.remove() } }
    }
    val workerEntries = if (uid == null) emptyList() else others.map { job -> InboxEntry(job.id, uid, job.title, job.organization, job.status !in setOf("published", "closed") || applications[job.id] in setOf("withdrawn", "rejected", "cancelled")) }
    val allEntries = (workerEntries + entries.values.flatten()).sortedWith(compareBy({ it.title }, { it.person }))
    val modelError = model.applicationsError ?: model.ownError ?: model.feedError
    LazyColumn(contentPadding = PaddingValues(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.primaryContainer, border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = .22f)), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.stylePanel(LocalAppPreferences.current?.visualStyle ?: VisualStyle.FLUJO, MaterialTheme.colorScheme.primary).padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Mensajes", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text("Coordina solo con personas vinculadas a tus oportunidades", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    if (LocalAppPreferences.current?.showMascot != false) SharedEmpu(104.dp) { EmpuWalkIn(EmpuMood.MESSAGING, it) }
                }
            }
        }
        error?.let { message -> item { AppNotice(message, isError = true); TextButton(onClick = { retryGeneration++ }) { Text("Reintentar conversaciones") } } }
        modelError?.let { message -> item { AppNotice(message, isError = true); TextButton(onClick = model::retry) { Text("Reintentar") } } }
        if (model.loading || model.applicationsLoading || pending.values.any { it }) item { AppLoadingState("Cargando conversaciones") }
        if (!model.loading && !model.applicationsLoading && pending.values.none { it } && allEntries.isEmpty() && error == null && modelError == null) {
            item { AppEmptyState("Aún no tienes conversaciones", "Cuando haya una postulación podrás coordinar los detalles aquí", illustration = EmptyIllustration.Messages) }
        }
        items(allEntries, key = { "${it.jobId}/${it.applicantId}" }) { entry ->
            val context = LocalContext.current
            var lastMessage by remember(entry.jobId, entry.applicantId) { mutableStateOf<String?>(null) }
            var lastMessageId by remember(entry.jobId, entry.applicantId) { mutableStateOf<String?>(null) }
            var lastSender by remember(entry.jobId, entry.applicantId) { mutableStateOf<String?>(null) }
            val readKey = uid?.let { conversationReadKey(it, entry.jobId, entry.applicantId) }
            var lastRead by remember(readKey) { mutableStateOf(if (readKey == null) null else context.getSharedPreferences("mensajes_leidos", Context.MODE_PRIVATE).getString(readKey, null)) }
            DisposableEffect(readKey) {
                val preferences = context.getSharedPreferences("mensajes_leidos", Context.MODE_PRIVATE)
                val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, changed ->
                    if (changed == readKey && readKey != null) lastRead = preferences.getString(readKey, null)
                }
                preferences.registerOnSharedPreferenceChangeListener(listener)
                onDispose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
            }
            DisposableEffect(services, entry.jobId, entry.applicantId) {
                val listener = repository?.observeLastMessage(entry.jobId, entry.applicantId) { message, exception ->
                    if (exception == null) { lastMessage = message?.text; lastMessageId = message?.id; lastSender = message?.senderId }
                }
                onDispose { listener?.remove() }
            }
            val unread = lastMessageId != null && lastMessageId != lastRead && lastSender != null && lastSender != uid
            Surface(modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { onOpen(entry.jobId, entry.applicantId) }, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow, border = androidx.compose.foundation.BorderStroke(1.dp, if (unread) MaterialTheme.colorScheme.primary.copy(alpha = .45f) else MaterialTheme.colorScheme.outlineVariant)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(shape = MaterialTheme.shapes.medium, color = if (unread) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null, tint = if (unread) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(11.dp).size(22.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(entry.person, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(entry.title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        lastMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        if (unread) Text("NUEVO MENSAJE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        if (entry.readOnly) Text("Conversación en historial", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
