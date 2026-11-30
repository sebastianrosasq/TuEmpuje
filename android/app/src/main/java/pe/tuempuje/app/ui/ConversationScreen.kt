package pe.tuempuje.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import pe.tuempuje.app.data.FirebaseServices
import pe.tuempuje.app.data.ConversationMessage
import pe.tuempuje.app.data.ConversationRepository
import pe.tuempuje.app.data.OutgoingMessage
import pe.tuempuje.app.data.OutgoingState
import pe.tuempuje.app.data.pendingOutbox
import pe.tuempuje.app.data.withState
import pe.tuempuje.app.BuildConfig
import pe.tuempuje.app.domain.model.Opportunity
import pe.tuempuje.app.ui.components.AppLoadingState
import pe.tuempuje.app.ui.components.AppNotice
import pe.tuempuje.app.ui.components.Empu
import pe.tuempuje.app.ui.components.EmpuMood
import pe.tuempuje.app.ui.components.EmpuWalkIn
import java.text.DateFormat
import java.util.Date
import java.util.UUID

@Composable
fun ConversationScreen(services: FirebaseServices?, opportunity: Opportunity?, applicantId: String, onBack: () -> Unit) {
    val uid = services?.auth?.currentUser?.uid
    if (opportunity == null || uid == null || (uid != applicantId && !opportunity.own)) {
        Column(Modifier.padding(22.dp)) { AppNotice("Esta conversación no está disponible"); TextButton(onClick = onBack) { Text("Volver") } }
        return
    }
    val repository = services?.firestore?.let { remember(it) { ConversationRepository(it) } } ?: return
    val otherUid = if (uid == applicantId) opportunity.ownerId else applicantId
    if (otherUid.isBlank() || otherUid == uid) {
        Column(Modifier.padding(22.dp)) { AppNotice("No se pudo verificar a la otra persona de esta conversación"); TextButton(onClick = onBack) { Text("Volver") } }
        return
    }

    var blockedByMe by remember(repository, uid) { mutableStateOf(false) }
    var blockedByOther by remember(repository, uid) { mutableStateOf(false) }
    var blockReady by remember(repository, uid) { mutableIntStateOf(0) }
    var blockError by remember(repository, uid) { mutableStateOf(false) }
    var confirmBlock by remember { mutableStateOf(false) }
    var blockBusy by remember { mutableStateOf(false) }
    var messages by remember(opportunity.id, applicantId) { mutableStateOf<List<ConversationMessage>>(emptyList()) }
    var applicationStatus by remember(opportunity.id, applicantId) { mutableStateOf<String?>(null) }
    var loading by remember(opportunity.id, applicantId) { mutableStateOf(true) }
    var statusLoading by remember(opportunity.id, applicantId) { mutableStateOf(true) }
    var statusError by remember(opportunity.id, applicantId) { mutableStateOf<String?>(null) }
    var messagesError by remember(opportunity.id, applicantId) { mutableStateOf<String?>(null) }
    var retryGeneration by remember(opportunity.id, applicantId) { mutableIntStateOf(0) }
    var outbox by remember(opportunity.id, applicantId) { mutableStateOf<List<OutgoingMessage>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var reporting by remember(opportunity.id, applicantId) { mutableStateOf(false) }
    var reportReason by rememberSaveable(opportunity.id, applicantId) { mutableStateOf("Acoso o trato inapropiado") }
    var reportDetails by rememberSaveable(opportunity.id, applicantId) { mutableStateOf("") }
    var reportBusy by remember { mutableStateOf(false) }
    var reportError by remember { mutableStateOf<String?>(null) }
    var reportSent by rememberSaveable(opportunity.id, applicantId) { mutableStateOf(false) }
    val reportId = rememberSaveable(opportunity.id, applicantId) { UUID.randomUUID().toString() }
    var text by rememberSaveable(opportunity.id, applicantId) { mutableStateOf("") }
    var previousCount by remember(opportunity.id, applicantId) { mutableIntStateOf(0) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    if (confirmBlock) AlertDialog(
        onDismissRequest = { if (!blockBusy) confirmBlock = false },
        title = { Text(if (blockedByMe) "¿Desbloquear conversación?" else "¿Bloquear conversación?") },
        text = { Text(if (blockedByMe) "Podrán volver a enviarse mensajes si la otra persona no mantiene un bloqueo y la postulación lo permite" else "Ninguna de las dos personas podrá enviar mensajes en esta conversación. El historial y la opción de reportar seguirán disponibles") },
        confirmButton = { TextButton(enabled = !blockBusy, onClick = {
            blockBusy = true
            scope.launch {
                try {
                    withTimeout(15_000) {
                        repository.setBlocked(opportunity.id, applicantId, uid, !blockedByMe)
                    }
                    confirmBlock = false
                } catch (_: TimeoutCancellationException) { error = "No se confirmó el cambio. Revisa el estado antes de intentarlo de nuevo" }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { error = "No se pudo cambiar el bloqueo. Revisa tu conexión" }
                finally { blockBusy = false }
            }
        }) { Text(if (blockedByMe) "Desbloquear" else "Bloquear") } },
        dismissButton = { TextButton(enabled = !blockBusy, onClick = { confirmBlock = false }) { Text("Cancelar") } },
    )
    DisposableEffect(repository, retryGeneration) {
        blockReady = 0; blockError = false
        val listeners = repository.observeSecurity(opportunity.id, applicantId, uid, otherUid) { mine, theirs, failure ->
            if (failure != null) blockError = true
            else { if (mine) { blockedByMe = true; blockReady = blockReady or 1 } else if (blockReady and 1 == 0) { blockedByMe = false; blockReady = blockReady or 1 }; if (theirs) { blockedByOther = true; blockReady = blockReady or 2 } else if (blockReady and 2 == 0) { blockedByOther = false; blockReady = blockReady or 2 } }
        }
        onDispose { listeners.forEach { it.remove() } }
    }
    if (reporting) {
        AlertDialog(
            onDismissRequest = { if (!reportBusy) reporting = false },
            title = { Text("Reportar conversación") },
            text = {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Cuéntanos qué ocurrió. El historial de mensajes no se adjunta automáticamente")
                    listOf("Acoso o trato inapropiado", "Solicitud sospechosa", "Otro").forEach { reason ->
                        FilterChip(selected = reason == reportReason, onClick = { reportReason = reason }, enabled = !reportBusy, label = { Text(reason) })
                    }
                    OutlinedTextField(value = reportDetails, onValueChange = { reportDetails = it.take(500) },
                        label = { Text("Detalles") }, supportingText = { Text("Entre 10 y 500 caracteres") },
                        minLines = 2, enabled = !reportBusy, modifier = Modifier.fillMaxWidth())
                    reportError?.let { AppNotice(it, isError = true) }
                }
            },
            confirmButton = {
                TextButton(enabled = !reportBusy && reportDetails.trim().length >= 10, onClick = {
                    reportBusy = true; reportError = null
                    scope.launch {
                        try {
                            withTimeout(15_000) {
                                repository.report(reportId, uid, opportunity.id, applicantId, reportReason, reportDetails.trim())
                            }
                            reportSent = true; reporting = false
                        } catch (_: TimeoutCancellationException) {
                            reportError = "No se confirmó el envío. Revisa tus reportes antes de intentarlo otra vez"
                        } catch (e: CancellationException) { throw e }
                        catch (_: Exception) { reportError = "No se pudo confirmar el envío. Revisa tus reportes o inténtalo más tarde" }
                        finally { reportBusy = false }
                    }
                }) { Text("Enviar reporte") }
            },
            dismissButton = { TextButton(enabled = !reportBusy, onClick = { reporting = false }) { Text("Cancelar") } },
        )
    }
    DisposableEffect(repository, retryGeneration) {
        loading = true; statusLoading = true; statusError = null; messagesError = null
        val appListener = repository.observeApplication(opportunity.id, applicantId) { status, failure ->
            statusLoading = false; if (failure != null) statusError = "No se pudo consultar el estado de la postulación" else { statusError = null; applicationStatus = status }
        }
        val messageListener = repository.observeMessages(opportunity.id, applicantId) { rows, failure ->
            loading = false; if (failure != null) messagesError = "No se pudo cargar la conversación, revisa tu conexión" else { messagesError = null; messages = rows.orEmpty() }
        }
        onDispose { appListener.remove(); messageListener.remove() }
    }
    LaunchedEffect(messages.size) {
        val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
        if (messages.isNotEmpty() && (previousCount == 0 || lastVisible >= previousCount - 2 || messages.last().sender == uid)) {
            listState.animateScrollToItem(messages.lastIndex)
        }
        previousCount = messages.size
    }
    LaunchedEffect(messages.lastOrNull()?.id, uid, opportunity.id, applicantId) {
        messages.lastOrNull()?.let { message ->
            context.getSharedPreferences("mensajes_leidos", Context.MODE_PRIVATE).edit()
                .putString(conversationReadKey(uid, opportunity.id, applicantId), message.id).apply()
        }
    }
    // Envía (o reenvía con el mismo id) y refleja el estado en la bandeja de salida.
    fun deliver(id: String, message: String) {
        outbox = if (outbox.any { it.id == id }) outbox.withState(id, OutgoingState.SENDING) else outbox + OutgoingMessage(id, message, OutgoingState.SENDING)
        error = null
        scope.launch {
            outbox = try {
                withTimeout(15_000) { repository.send(opportunity.id, applicantId, uid, message, id) }
                outbox.withState(id, OutgoingState.SENT)
            } catch (exception: CancellationException) {
                if (exception is TimeoutCancellationException) outbox.withState(id, OutgoingState.FAILED) else throw exception
            } catch (_: Exception) { outbox.withState(id, OutgoingState.FAILED) }
        }
    }
    val canSend = blockReady == 3 && !blockError && !blockedByMe && !blockedByOther && !statusLoading && statusError == null && opportunity.status in setOf("published", "closed") && applicationStatus in setOf("pending", "reviewing", "selected", "completed")
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver") }
            Column(Modifier.weight(1f)) {
                Text("Conversación", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(opportunity.title, style = MaterialTheme.typography.bodySmall, maxLines = 2)
            }
            EmpuWalkIn(EmpuMood.MESSAGING, Modifier.size(48.dp))
        }
        error?.let { AppNotice(it, isError = true) }
        AppNotice("Por seguridad, no envíes contraseñas, códigos de verificación ni dinero para postular")
        if (blockError) {
            AppNotice("No se pudo verificar el bloqueo de la conversación", isError = true)
            TextButton(onClick = { retryGeneration++ }) { Text("Reintentar") }
        } else if (blockReady != 3) {
            Text("Comprobando seguridad de la conversación", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else if (blockReady == 3) {
            TextButton(onClick = { confirmBlock = true }, modifier = Modifier.align(Alignment.End)) { Text(if (blockedByMe) "Desbloquear conversación" else "Bloquear conversación") }
            if (blockedByMe || blockedByOther) AppNotice(if (blockedByMe) "Bloqueaste esta conversación" else "Esta conversación no admite mensajes por el momento")
        }
        if (BuildConfig.CONVERSATION_REPORTS_ENABLED) {
            if (reportSent) AppNotice("Reporte enviado para revisión")
            else TextButton(onClick = { reporting = true; reportError = null }, modifier = Modifier.align(Alignment.End)) { Text("Reportar conversación") }
        }
        statusError?.let { AppNotice(it, isError = true) }
        messagesError?.let { AppNotice(it, isError = true) }
        if (statusError != null || messagesError != null) TextButton(onClick = { retryGeneration++ }) { Text("Reintentar") }
        if (loading) AppLoadingState("Cargando mensajes")
        LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
            if (!loading && messagesError == null && messages.isEmpty()) item { AppNotice("Coordinen aquí los detalles de la oportunidad") }
            items(messages, key = { it.id }) { message ->
                val mine = message.sender == uid
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                    Surface(shape = MaterialTheme.shapes.large, color = if (mine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.widthIn(max = 300.dp)) {
                        Column(Modifier.padding(14.dp)) {
                            Text(if (mine) "Tú" else "Otra persona", style = MaterialTheme.typography.labelSmall)
                            Text(message.text, style = MaterialTheme.typography.bodyLarge)
                            message.sentAt?.let { Text(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(it), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                    }
                }
            }
            items(pendingOutbox(messages, outbox), key = { "salida-${it.id}" }) { outgoing ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (outgoing.state == OutgoingState.FAILED) 1f else .72f), modifier = Modifier.widthIn(max = 300.dp)) {
                        Column(Modifier.padding(14.dp)) {
                            Text("Tú", style = MaterialTheme.typography.labelSmall)
                            Text(outgoing.text, style = MaterialTheme.typography.bodyLarge)
                            Text(outgoing.state.label, style = MaterialTheme.typography.labelSmall,
                                color = if (outgoing.state == OutgoingState.FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                            if (outgoing.state == OutgoingState.FAILED) Row {
                                TextButton(enabled = canSend, onClick = { deliver(outgoing.id, outgoing.text) }) { Text("Reintentar") }
                                TextButton(onClick = { outbox = outbox.filterNot { it.id == outgoing.id }; if (text.isBlank()) text = outgoing.text }) { Text("Editar") }
                            }
                        }
                    }
                }
            }
        }
        if (!loading && !statusLoading && statusError == null && blockReady == 3 && !blockedByMe && !blockedByOther && !canSend) AppNotice("Esta conversación está disponible solo como historial")
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = text, onValueChange = { text = it.take(2000) }, enabled = canSend && !busy,
                label = { Text("Mensaje") }, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default), modifier = Modifier.weight(1f), maxLines = 4)
            FilledIconButton(enabled = canSend && text.isNotBlank(), onClick = {
                val message = text.trim()
                if (message.isNotEmpty()) {
                    text = ""
                    deliver(repository.newMessageId(opportunity.id, applicantId), message)
                }
            }, modifier = Modifier.size(52.dp)) { Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Enviar mensaje") }
        }
    }
}
