package pe.tuempuje.app.ui

import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import android.content.Context
import androidx.lifecycle.viewmodel.compose.viewModel
import pe.tuempuje.app.data.FirebaseServices
import pe.tuempuje.app.data.OutgoingState
import pe.tuempuje.app.data.pendingOutbox
import pe.tuempuje.app.BuildConfig
import pe.tuempuje.app.domain.model.Opportunity
import pe.tuempuje.app.ui.components.AppLoadingState
import pe.tuempuje.app.ui.components.AppNotice
import pe.tuempuje.app.ui.components.EmpuMood
import pe.tuempuje.app.ui.components.EmpuWalkIn
import java.text.DateFormat

@Composable
fun ConversationScreen(services: FirebaseServices?, opportunity: Opportunity?, applicantId: String, initialTemplate: String = "", onBack: () -> Unit) {
    val uid = services?.auth?.currentUser?.uid
    if (opportunity == null || uid == null || (uid != applicantId && !opportunity.own)) {
        Column(Modifier.padding(22.dp)) { AppNotice("Esta conversación no está disponible"); TextButton(onClick = onBack) { Text("Volver") } }
        return
    }
    val firestore = services.firestore
    val otherUid = if (uid == applicantId) opportunity.ownerId else applicantId
    if (otherUid.isBlank() || otherUid == uid) {
        Column(Modifier.padding(22.dp)) { AppNotice("No se pudo verificar a la otra persona de esta conversación"); TextButton(onClick = onBack) { Text("Volver") } }
        return
    }
    val context = LocalContext.current
    val session = remember(uid, opportunity.id, applicantId, opportunity.ownerId, opportunity.status) {
        ConversationSession(opportunity.id, applicantId, uid, opportunity.ownerId, opportunity.status)
    }
    val factory = remember(firestore, session, context) {
        ConversationViewModelFactory(firestore, session, context.getSharedPreferences("mensajes_leidos", Context.MODE_PRIVATE))
    }
    val model: ConversationViewModel = viewModel(key = "conversation/$uid/${opportunity.id}/$applicantId", factory = factory)
    val state by model.uiState.collectAsStateWithLifecycle()
    fun event(value: ConversationEvent) = model.onEvent(value)
    LaunchedEffect(model, initialTemplate) { if (initialTemplate.isNotBlank()) event(ConversationEvent.Template(initialTemplate)) }
    if (state.pendingTemplate != null) AlertDialog(onDismissRequest = { event(ConversationEvent.DismissTemplate) }, title = { Text("¿Usar la plantilla?") }, text = { Text("Ya tienes un borrador. La plantilla lo reemplazará, pero no se enviará hasta que pulses Enviar.") },
        confirmButton = { TextButton(onClick = { event(ConversationEvent.ConfirmTemplate) }) { Text("Reemplazar borrador") } }, dismissButton = { TextButton(onClick = { event(ConversationEvent.DismissTemplate) }) { Text("Conservar borrador") } })

    LaunchedEffect(model, opportunity.status) { event(ConversationEvent.OpportunityStatus(opportunity.status)) }
    DisposableEffect(model) {
        event(ConversationEvent.Start)
        onDispose { event(ConversationEvent.Stop) }
    }
    val blockedByMe = state.blockedByMe == true
    val blockedByOther = state.blockedByOther == true
    val blockReady = if (state.blockReady) 3 else 0
    val blockError = state.blockError
    val confirmBlock = state.confirmBlock
    val blockBusy = state.blockBusy
    val messages = state.messages
    val loading = state.loading
    val statusLoading = state.statusLoading
    val statusError = state.statusError
    val messagesError = state.messagesError
    val outbox = state.outbox
    val error = state.error
    val reporting = state.reporting
    val reportReason = state.reportReason
    val reportDetails = state.reportDetails
    val reportBusy = state.reportBusy
    val reportError = state.reportError
    val reportSent = state.reportSent
    val text = state.draft
    val canSend = state.canSend
    var previousCount by remember(opportunity.id, applicantId) { mutableIntStateOf(0) }
    val listState = rememberLazyListState()
    if (confirmBlock) AlertDialog(
        onDismissRequest = { event(ConversationEvent.DismissBlock) },
        title = { Text(if (blockedByMe) "¿Desbloquear conversación?" else "¿Bloquear conversación?") },
        text = { Text(if (blockedByMe) "Podrán volver a enviarse mensajes si la otra persona no mantiene un bloqueo y la postulación lo permite" else "Ninguna de las dos personas podrá enviar mensajes en esta conversación. El historial y la opción de reportar seguirán disponibles") },
        confirmButton = { TextButton(enabled = !blockBusy, onClick = {
            event(ConversationEvent.Block)
        }) { Text(if (blockedByMe) "Desbloquear" else "Bloquear") } },
        dismissButton = { TextButton(enabled = !blockBusy, onClick = { event(ConversationEvent.DismissBlock) }) { Text("Cancelar") } },
    )
    if (reporting) {
        AlertDialog(
            onDismissRequest = { event(ConversationEvent.DismissReport) },
            title = { Text("Reportar conversación") },
            text = {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Cuéntanos qué ocurrió. El historial de mensajes no se adjunta automáticamente")
                    listOf("Acoso o trato inapropiado", "Solicitud sospechosa", "Otro").forEach { reason ->
                        FilterChip(selected = reason == reportReason, onClick = { event(ConversationEvent.ReportReason(reason)) }, enabled = !reportBusy, label = { Text(reason) })
                    }
                    OutlinedTextField(value = reportDetails, onValueChange = { event(ConversationEvent.ReportDetails(it)) },
                        label = { Text("Detalles") }, supportingText = { Text("Entre 10 y 500 caracteres") },
                        minLines = 2, enabled = !reportBusy, modifier = Modifier.fillMaxWidth())
                    reportError?.let { AppNotice(it, isError = true) }
                }
            },
            confirmButton = {
                TextButton(enabled = !reportBusy && reportDetails.trim().length >= 10, onClick = {
                    event(ConversationEvent.Report)
                }) { Text("Enviar reporte") }
            },
            dismissButton = { TextButton(enabled = !reportBusy, onClick = { event(ConversationEvent.DismissReport) }) { Text("Cancelar") } },
        )
    }
    LaunchedEffect(messages.size) {
        val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
        if (messages.isNotEmpty() && (previousCount == 0 || lastVisible >= previousCount - 2 || messages.last().sender == uid)) {
            listState.animateScrollToItem(messages.lastIndex)
        }
        previousCount = messages.size
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver") }
            Column(Modifier.weight(1f)) {
                Text("Conversación", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(opportunity.title, style = MaterialTheme.typography.bodySmall, maxLines = 2)
            }
            EmpuWalkIn(EmpuMood.MESSAGING, Modifier.size(48.dp))
        }
        InterviewPanel(services, opportunity, applicantId, state.applicationStatus, state.canSend)
        error?.let { AppNotice(it, isError = true) }
        AppNotice("Por seguridad, no envíes contraseñas, códigos de verificación ni dinero para postular")
        if (blockError) {
            AppNotice("No se pudo verificar el bloqueo de la conversación", isError = true)
            TextButton(onClick = { event(ConversationEvent.Refresh) }) { Text("Reintentar") }
        } else if (blockReady != 3) {
            Text("Comprobando seguridad de la conversación", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else if (blockReady == 3) {
            TextButton(onClick = { event(ConversationEvent.ShowBlock) }, modifier = Modifier.align(Alignment.End)) { Text(if (blockedByMe) "Desbloquear conversación" else "Bloquear conversación") }
            if (blockedByMe || blockedByOther) AppNotice(if (blockedByMe) "Bloqueaste esta conversación" else "Esta conversación no admite mensajes por el momento")
        }
        if (BuildConfig.CONVERSATION_REPORTS_ENABLED) {
            if (reportSent) AppNotice("Reporte enviado para revisión")
            else TextButton(onClick = { event(ConversationEvent.ShowReport) }, modifier = Modifier.align(Alignment.End)) { Text("Reportar conversación") }
        }
        statusError?.let { AppNotice(it, isError = true) }
        messagesError?.let { AppNotice(it, isError = true) }
        if (statusError != null || messagesError != null) TextButton(onClick = { event(ConversationEvent.Refresh) }) { Text("Reintentar") }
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
                                TextButton(enabled = canSend, onClick = { event(ConversationEvent.Retry(outgoing.id)) }) { Text("Reintentar") }
                                TextButton(onClick = { event(ConversationEvent.Edit(outgoing.id)) }) { Text("Editar") }
                            }
                        }
                    }
                }
            }
        }
        if (!loading && !statusLoading && statusError == null && blockReady == 3 && !blockedByMe && !blockedByOther && !canSend) AppNotice("Esta conversación está disponible solo como historial")
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = text, onValueChange = { event(ConversationEvent.Draft(it)) }, enabled = canSend,
                label = { Text("Mensaje") }, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default), modifier = Modifier.weight(1f), maxLines = 4)
            FilledIconButton(enabled = canSend && text.isNotBlank(), onClick = {
                event(ConversationEvent.Send)
            }, modifier = Modifier.size(52.dp)) { Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Enviar mensaje") }
        }
    }
}
