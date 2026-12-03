package pe.tuempuje.app.ui

import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import androidx.lifecycle.viewmodel.compose.viewModel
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

@Composable
fun InboxScreen(services: FirebaseServices?, model: OpportunityViewModel, onNotifications: () -> Unit = {}, onExplore: () -> Unit = {}, onOpen: (String, String) -> Unit) {
    val uid = model.userId
    val context = LocalContext.current
    val firestore = services?.firestore
    val factory = remember(firestore, uid, context) {
        InboxViewModelFactory(firestore, uid.orEmpty(), context.getSharedPreferences("mensajes_leidos", Context.MODE_PRIVATE))
    }
    val inbox: InboxViewModel = viewModel(key = "inbox/${uid.orEmpty()}", factory = factory)
    val state by inbox.uiState.collectAsStateWithLifecycle()
    val sources = InboxSources(model.opportunities.toList(), model.applications.toMap(), model.loading || model.applicationsLoading)
    LaunchedEffect(inbox, sources) { inbox.onEvent(InboxEvent.Sources(sources)) }
    DisposableEffect(inbox) {
        inbox.onEvent(InboxEvent.Start)
        onDispose { inbox.onEvent(InboxEvent.Stop) }
    }
    val allEntries = state.entries
    val error = state.error
    val modelError = model.applicationsError ?: model.ownError ?: model.feedError
    val empty = !sources.loading && !state.loading && allEntries.isEmpty() && error == null && modelError == null
    LazyColumn(contentPadding = PaddingValues(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { ScreenTitle("Mensajes", "Coordina solo con personas vinculadas a tus oportunidades", EmpuMood.MESSAGING) }
        if (!empty) item { OutlinedButton(onClick = onNotifications, modifier = Modifier.fillMaxWidth()) { Text("Historial de notificaciones") } }
        error?.let { message -> item { AppNotice(message, isError = true); TextButton(onClick = { inbox.onEvent(InboxEvent.Retry) }) { Text("Reintentar conversaciones") } } }
        modelError?.let { message -> item { AppNotice(message, isError = true); TextButton(onClick = model::retry) { Text("Reintentar") } } }
        if (sources.loading || state.loading) item { AppLoadingState("Cargando conversaciones") }
        if (empty) {
            item { AppEmptyState("Aún no tienes conversaciones", "Cuando haya una postulación podrás coordinar los detalles aquí", "Explorar oportunidades", EmptyIllustration.Messages, onAction = onExplore) }
            item { TextButton(onClick = onNotifications, modifier = Modifier.fillMaxWidth()) { Text("Ver historial de notificaciones") } }
        }
        items(allEntries, key = { "${it.jobId}/${it.applicantId}" }) { entry ->
            DisposableEffect(inbox, entry.key) {
                inbox.onEvent(InboxEvent.ShowRow(entry.key))
                onDispose { inbox.onEvent(InboxEvent.HideRow(entry.key)) }
            }
            val lastMessage = entry.lastMessage?.text
            val unread = entry.unread(uid.orEmpty())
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
