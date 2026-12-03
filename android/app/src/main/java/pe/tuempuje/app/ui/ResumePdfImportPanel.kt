package pe.tuempuje.app.ui

import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pe.tuempuje.app.auth.AccountUiState
import pe.tuempuje.app.data.FirebaseServices
import pe.tuempuje.app.data.ResumeSuggestion
import pe.tuempuje.app.domain.model.*
import pe.tuempuje.app.ui.components.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ResumePdfImportPanel(uri: Uri, profile: AccountUiState, services: FirebaseServices, adult: Boolean,
    requirements: String, onBusy: (Boolean) -> Unit = {}, onImported: (ResumeSuggestion) -> Unit) {
    val context = LocalContext.current
    val uid = profile.uid ?: return
    val model: ResumeImportViewModel = viewModel(key = "resume-import/$uid", factory = ResumeImportFactory(context, services, uid))
    val state by model.state.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<ProfileProposalItem?>(null) }
    LaunchedEffect(uri) { model.prepare(uri, listOf(profile.displayName, profile.dni, profile.phone, profile.email)) }
    DisposableEffect(uri) { onDispose { model.cancelAnalysis(); onBusy(false) } }
    LaunchedEffect(state.draftReady) { state.draftReady?.let { onImported(it); model.consumeDraft() } }
    val busy = state.preparing || state.analyzing || state.saving.isNotEmpty()
    LaunchedEffect(busy) { onBusy(busy) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (state.preparing) AppLoadingState("Leyendo el texto en tu teléfono")
        state.error?.let { AppNotice(it, isError = true) }
        state.notice?.let { AppNotice(it) }
        if (state.source == null && !state.preparing) TextButton(onClick = { model.prepare(uri, listOf(profile.displayName, profile.dni, profile.phone, profile.email)) }) { Text("Reintentar lectura local") }
        state.source?.let { source ->
            if (!source.needsScanConsent) {
                Text("Texto que recibirá Empu", style = MaterialTheme.typography.titleSmall)
                Text("Ocultamos ${source.removedPersonalData} coincidencias de datos personales. El filtro puede omitir datos: revisa y corrige este texto antes de enviarlo.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(source.text, model::editSource, enabled = !busy && state.accepted.isEmpty(),
                    label = { Text("Texto del CV · puedes retirar información") }, minLines = 4, maxLines = 10, modifier = Modifier.fillMaxWidth())
                ImportConsent("Revisé el texto y acepto enviarlo al servicio de IA", state.textConsent, !busy, model::consentText)
                AppPrimaryButton(if (state.analyzing) "Analizando…" else "Extraer perfil con citas", onClick = { model.analyze(adult) },
                    enabled = !busy && adult && state.textConsent && state.accepted.isEmpty() && !services.isLocal)
            } else {
                AppNotice("Este PDF no tiene texto suficiente. Para analizar una imagen es necesario enviar el archivo completo; las citas no podrán verificarse. También puedes continuar manualmente.")
                ImportConsent("Acepto enviar el PDF completo, incluidos los datos personales que contenga", state.scanConsent, !busy, model::consentScan)
                OutlinedButton(onClick = { model.analyzeScan(adult, requirements) }, enabled = !busy && adult && state.scanConsent && !services.isLocal) { Text("Analizar imagen del CV") }
                state.scannedDraft?.let { draft ->
                    Text(listOf(draft.summary, draft.skills, draft.experience, draft.education).filter(String::isNotBlank).joinToString("\n\n"))
                    TextButton(enabled = !busy, onClick = { onImported(draft.copy(notice = "Borrador de un PDF escaneado: revisa los hechos; no hay citas verificadas")) }) { Text("Usar como borrador y revisar") }
                }
            }
        }
        if (!adult) Text("Confirma tu mayoría de edad arriba para solicitar el análisis", style = MaterialTheme.typography.bodySmall)
        if (state.analyzing) AppLoadingState("Empu extrae datos y comprueba las citas")
        if (state.discarded > 0) AppNotice("Se omitieron ${state.discarded} elementos sin respaldo suficiente o fuera de los límites de esta lectura. Puedes añadirlos manualmente.")
        state.items.forEach { item ->
            val accepted = item.id in state.accepted
            val saving = item.id in state.saving
            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(item.proposalTitle(), style = MaterialTheme.typography.titleSmall)
                    Text(item.proposalDetails(), style = MaterialTheme.typography.bodyMedium)
                    Text("Cita del CV", style = MaterialTheme.typography.labelLarge)
                    Text(item.evidence.quote, style = MaterialTheme.typography.bodySmall)
                    if (accepted) Text("Aceptado y guardado en tu perfil", color = MaterialTheme.colorScheme.primary)
                    else {
                        Button(onClick = { model.accept(item.id) }, enabled = !busy) { Text(if (saving) "Guardando…" else "Aceptar este dato") }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(enabled = !busy, onClick = { editing = item }) { Text("Corregir") }
                            TextButton(enabled = !busy, onClick = { model.discard(item.id) }) { Text("Descartar") }
                        }
                    }
                }
            }
        }
        if (state.accepted.isNotEmpty()) {
            Text("${state.accepted.size} datos aceptados. Los demás no se guardan.")
            AppPrimaryButton("Usar datos aceptados en mi CV", onClick = model::useAccepted, enabled = !busy)
        }
    }
    editing?.let { item -> ProposalCorrectionDialog(item, onDismiss = { editing = null }, onSave = { if (model.correct(it)) editing = null }) }
}

@Composable
private fun ImportConsent(label: String, selected: Boolean, enabled: Boolean, onSelected: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value = selected, enabled = enabled, role = Role.Checkbox, onValueChange = onSelected), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(selected, onCheckedChange = null, enabled = enabled)
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f).padding(vertical = 8.dp))
    }
}

internal fun ProfileProposalItem.proposalTitle(): String = when (this) {
    is ProfileProposalItem.Work -> value.role
    is ProfileProposalItem.Study -> value.program
    is ProfileProposalItem.Ability -> value.name
}
internal fun ProfileProposalItem.proposalDetails(): String = when (this) {
    is ProfileProposalItem.Work -> listOf(value.organization, proposalPeriod(value.start, if (value.current) "Actualidad" else value.end), value.tasks.joinToString("\n"), value.achievements.joinToString("\n")).filter(String::isNotBlank).joinToString("\n")
    is ProfileProposalItem.Study -> "${value.institution}\n${value.status}\n${proposalPeriod(value.start, value.end)}"
    is ProfileProposalItem.Ability -> "Habilidad mencionada en el CV"
}

private fun proposalPeriod(start: String, end: String) = if (start.isBlank() && end.isBlank()) "Periodo sin indicar" else "${start.ifBlank { "Inicio sin indicar" }} · ${end.ifBlank { "Fin sin indicar" }}"
