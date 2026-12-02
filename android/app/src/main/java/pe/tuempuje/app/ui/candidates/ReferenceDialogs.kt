package pe.tuempuje.app.ui.candidates

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pe.tuempuje.app.domain.model.Opportunity
import pe.tuempuje.app.presentation.OpportunityViewModel
import pe.tuempuje.app.ui.components.AppNotice
import pe.tuempuje.app.ui.components.AppLoadingState

import pe.tuempuje.app.ui.*
import pe.tuempuje.app.ui.explore.*
import pe.tuempuje.app.ui.components.*
import pe.tuempuje.app.ui.detail.*
import pe.tuempuje.app.ui.publish.*
import pe.tuempuje.app.ui.activity.*
import pe.tuempuje.app.ui.candidates.*
import pe.tuempuje.app.ui.profile.*

@Composable
internal fun ReferenceDialog(model: OpportunityViewModel, opportunity: Opportunity, workerId: String, canWrite: Boolean, onDismiss: () -> Unit) {
    var text by rememberSaveable(opportunity.id, workerId) { mutableStateOf("") }
    var dispute by rememberSaveable(opportunity.id, workerId) { mutableStateOf(false) }
    var sent by rememberSaveable(opportunity.id, workerId) { mutableStateOf(false) }
    DisposableEffect(opportunity.id, workerId) {
        model.observeReference(opportunity.id, workerId)
        onDispose { model.stopObservingReferences() }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Referencia del trabajo") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (model.referencesLoading) AppLoadingState("Cargando referencia")
                model.referencesError?.let { AppNotice(it, isError = true) }
                model.error?.let { AppNotice(it, isError = true) }
                val ref = model.currentReference
                if (!model.referencesLoading && model.referencesError == null) {
                    if (ref == null && canWrite) {
                        Text("Describe la colaboración. La persona decidirá si comparte esta referencia")
                        OutlinedTextField(value = text, onValueChange = { text = it.take(500) }, label = { Text("Referencia") }, supportingText = { Text("Entre 10 y 500 caracteres") }, minLines = 3)
                    } else if (ref == null) Text("Aún no se ha escrito una referencia para este trabajo")
                    else {
                        Text(ref.text, style = MaterialTheme.typography.bodyLarge)
                        Text("${ref.authorName} · ${ref.title}", style = MaterialTheme.typography.bodySmall)
                        Text(if (ref.moderationHidden) "Oculta después de la revisión" else if (ref.visible) "Visible para otras personas de TuEmpuje" else "Solo visible para las partes", style = MaterialTheme.typography.bodySmall)
                        if (!canWrite) {
                            if (!ref.moderationHidden) OutlinedButton(enabled = !model.busy, onClick = { model.setReferenceVisibility(ref, !ref.visible) }) { Text(if (ref.visible) "Dejar de compartir" else "Compartir referencia") }
                            if (sent) AppNotice("Reporte enviado para revisión")
                            else if (!dispute) TextButton(onClick = { dispute = true; text = "" }) { Text("Reportar esta referencia") }
                            else {
                                OutlinedTextField(value = text, onValueChange = { text = it.take(500) }, label = { Text("¿Qué información es incorrecta?") }, minLines = 2)
                                TextButton(enabled = !model.busy, onClick = { model.disputeReference(ref, text) { sent = true; dispute = false } }) { Text("Enviar reporte") }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (canWrite && model.currentReference == null && !model.referencesLoading && model.referencesError == null) {
                TextButton(enabled = !model.busy && text.trim().length >= 10, onClick = { model.writeReference(opportunity, workerId, text) { text = "" } }) { Text("Enviar referencia") }
            } else TextButton(onClick = onDismiss) { Text("Cerrar") }
        },
        dismissButton = if (canWrite && model.currentReference == null) ({ TextButton(onClick = onDismiss) { Text("Cancelar") } }) else null,
    )
}

@Composable
internal fun PublicReferencesDialog(model: OpportunityViewModel, workerId: String, name: String, onDismiss: () -> Unit) {
    DisposableEffect(workerId) {
        model.observePublicReferences(workerId)
        onDispose { model.stopObservingReferences() }
    }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Referencias de $name") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (model.referencesLoading) AppLoadingState("Cargando referencias")
                model.referencesError?.let { AppNotice(it, isError = true) }
                if (!model.referencesLoading && model.referencesError == null && model.publicReferences.isEmpty()) Text("Aún no comparte referencias")
                model.publicReferences.forEach { reference ->
                    Text(reference.text, style = MaterialTheme.typography.bodyMedium)
                    Text("${reference.authorName} · ${reference.title}", style = MaterialTheme.typography.labelMedium)
                    HorizontalDivider()
                }
                Text("Las referencias reflejan lo declarado por quienes colaboraron; no verifican identidad ni acreditan condiciones económicas", style = MaterialTheme.typography.bodySmall)
            }
        }, confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } })
}
