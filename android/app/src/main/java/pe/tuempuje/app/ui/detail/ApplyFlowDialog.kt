package pe.tuempuje.app.ui.detail

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pe.tuempuje.app.data.ApplicationCvRepository
import pe.tuempuje.app.data.ApplicationDraftStore
import pe.tuempuje.app.data.CandidacyAssistant
import pe.tuempuje.app.data.EmpuAssistant
import pe.tuempuje.app.data.FirebaseOpportunityRepository
import pe.tuempuje.app.data.FirebaseServices
import pe.tuempuje.app.domain.model.*
import pe.tuempuje.app.ui.components.PdfPreviewCard

@Composable
internal fun ApplyFlowDialog(services: FirebaseServices, opportunity: Opportunity, profile: ApplicationProfile, onClose: () -> Unit, quick: Boolean = false, onSent: () -> Unit) {
    val context = LocalContext.current
    val uid = services.auth.currentUser?.takeUnless { it.isAnonymous }?.uid ?: return
    val revision = remember { profile.hashCode() }
    val model: ApplyViewModel = viewModel(key = "apply/${opportunity.id}/$uid/$revision", factory = remember(services, uid, opportunity.id) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = ApplyViewModel(uid, opportunity, profile,
                FirebaseOpportunityRepository(services), ApplicationCvRepository(context, services, uid), CandidacyAssistant(EmpuAssistant(services)), ApplicationDraftStore(context)) as T
        }
    })
    val state by model.state.collectAsStateWithLifecycle()
    DisposableEffect(model) { onDispose { if ((context as? android.app.Activity)?.isChangingConfigurations != true) model.release() } }
    val reviewPosition = remember { BringIntoViewRequester() }
    val availabilityPosition = remember { BringIntoViewRequester() }
    val cvPosition = remember { BringIntoViewRequester() }
    LaunchedEffect(model) { model.refreshAccount() }
    LaunchedEffect(state.focusRevision) {
        if (state.focusRevision > 0) {
            withFrameNanos { }
            when (state.focusTarget) { "review" -> reviewPosition.bringIntoView(); "availability" -> availabilityPosition.bringIntoView(); "cv" -> cvPosition.bringIntoView() }
        }
    }
    LaunchedEffect(model, quick) { if (quick) model.startQuick() }
    var discard by remember { mutableStateOf(false) }
    fun close() { if (state.cv != null || state.presentation.isNotBlank() || state.answers.isNotEmpty()) discard = true else onClose() }
    var requestAi by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(state.sent) { if (state.sent) onSent() }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            model.choose(uri.toString())
        }
    }
    AlertDialog(onDismissRequest = { if (!state.sending && !state.busy) close() }, title = { Text("Tu postulación · ${state.step.label}") }, text = {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LinearProgressIndicator(progress = { (state.step.ordinal + 1f) / ApplyStep.entries.size }, modifier = Modifier.fillMaxWidth())
            Text("Paso ${state.step.ordinal + 1} de ${ApplyStep.entries.size} · ${model.opportunity.title}", style = MaterialTheme.typography.labelLarge)
            when (state.step) {
                ApplyStep.MATCH -> RequirementAssessmentPanel(services, model.opportunity, model.profile)
                ApplyStep.CV -> {
                    Text(if (model.opportunity.cvRequired) "Esta oferta solicita un CV en PDF. Revisa el archivo antes de enviarlo." else "Tu CV es opcional. Revisa el archivo antes de compartirlo con quien publica.")
                    Text("Límite de tu cuenta: ${if (state.limit > 700_000) "5 MB" else "700 kB"}", style = MaterialTheme.typography.labelLarge)
                    state.choices.forEach { choice -> OutlinedButton(enabled = !state.busy, onClick = { model.choose(choice.uri, choice) }, modifier = Modifier.fillMaxWidth()) { Text(choice.name) } }
                    OutlinedButton(enabled = !state.busy, onClick = { picker.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth().bringIntoViewRequester(cvPosition)) { Text("Elegir un PDF del dispositivo") }
                    state.cv?.let { file ->
                        Text(file.name)
                        PdfPreviewCard(Uri.parse(file.uri))
                        TextButton(onClick = model::removeCv, enabled = !state.busy) { Text(if (model.opportunity.cvRequired) "Quitar este archivo" else "Continuar sin adjuntar CV") }
                    }
                    Text("Puedes crear una copia adaptada a partir de los textos profesionales de tu perfil o de un CV creado en TuEmpuje. No se modifica un PDF importado ni tu CV original.", style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = { requestAi = "sections" }, enabled = !state.busy) { Text("Proponer cambios por sección con Empu") }
                    state.sectionChanges.forEach { change ->
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(when (change.field) { "skills" -> "Habilidades"; "education" -> "Estudios"; else -> "Experiencia" }, style = MaterialTheme.typography.titleSmall)
                                Text("Antes: ${change.before}", style = MaterialTheme.typography.bodySmall)
                                Text("Propuesta: ${change.after}", style = MaterialTheme.typography.bodySmall)
                                Row { Checkbox(change.field in state.selectedChanges, { model.selectChange(change.field, it) }); Text("Aceptar esta sección", Modifier.padding(top = 12.dp)) }
                            }
                        }
                    }
                    if (state.sectionChanges.isNotEmpty()) {
                        Button(onClick = model::acceptChanges, enabled = !state.busy && state.selectedChanges.isNotEmpty()) { Text("Crear y revisar copia adaptada") }
                        TextButton(onClick = model::discardChanges, enabled = !state.busy) { Text("Descartar cambios") }
                    }
                }
                ApplyStep.PRESENTATION -> {
                    Text("Explica por qué te interesa y qué puedes aportar. La presentación es opcional y editable.")
                    OutlinedTextField(state.presentation, model::presentation, label = { Text("Tu presentación") }, minLines = 4, enabled = !state.busy, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(onClick = { requestAi = "presentation" }, enabled = !state.busy) { Text("Preparar con mis evidencias") }
                }
                ApplyStep.QUESTIONS -> {
                    if (model.opportunity.screeningQuestions.isEmpty()) Text("Esta oportunidad no tiene preguntas adicionales.")
                    ScreeningAnswersPanel(model.opportunity.screeningQuestions, state.answers, model::answer, state.focusTarget, state.focusRevision)
                }
                ApplyStep.AVAILABILITY -> {
                    Text("Antes de enviar, comprueba las condiciones.")
                    Text("Horario: ${model.opportunity.duration}")
                    Text("Lugar y modalidad: ${model.opportunity.location} · ${model.opportunity.workMode.orEmpty()}")
                    Text("Compensación declarada: ${model.opportunity.pay}")
                    Text("Tu disponibilidad: ${model.profile.availability}")
                    Row(Modifier.bringIntoViewRequester(availabilityPosition)) { Checkbox(state.availability, model::availability); Text("Confirmo que puedo cumplir estas condiciones o que las coordinaré antes de aceptar", Modifier.padding(top = 12.dp)) }
                }
                ApplyStep.REVIEW -> {
                    Text("Así te verá quien publica", style = MaterialTheme.typography.titleMedium)
                    val pending = model.pending()
                    if (pending.isNotEmpty()) {
                        Text("Antes de enviar", style = MaterialTheme.typography.titleSmall)
                        pending.forEach { item -> TextButton(onClick = { model.goTo(item) }, enabled = !state.sending) { Text(item.message) } }
                    }
                    if (state.accountIssue != null) TextButton(onClick = model::refreshAccount, enabled = !state.checkingAccount) { Text("Volver a comprobar cuenta") }

                    Text("Horario: ${model.opportunity.duration}")
                    Text("Lugar: ${model.opportunity.location} · ${model.opportunity.workMode.orEmpty()}")
                    Text("Compensación: ${model.opportunity.pay}")
                    if (model.opportunity.jornada.isNotBlank()) Text("Jornada: ${model.opportunity.jornada}")
                    if (model.opportunity.minimumEducation.isNotBlank()) Text("Formación solicitada: ${model.opportunity.minimumEducation}")

                    Text(model.profile.name)
                    Text("Habilidades: ${model.profile.skills}")
                    Text("Experiencia: ${model.profile.experience.ifBlank { "No indicada" }}")
                    Text("Estudios: ${model.profile.education.ifBlank { "No indicados" }}")
                    Text("Disponibilidad: ${model.profile.availability}")
                    if (model.profile.district.isNotBlank()) Text("Distrito: ${model.profile.district}")
                    if (model.profile.portfolio.isNotBlank()) Text("Enlaces: ${model.profile.portfolio}")
                    Text("CV: ${state.cv?.name ?: "Sin archivo adjunto"}")
                    if (state.presentation.isNotBlank()) Text(state.presentation)
                    model.opportunity.screeningQuestions.forEach { question -> Text("${question.prompt}\n${state.answers[question.id].orEmpty().ifBlank { "No indicada" }}") }
                    Text("Se comparte esta copia de tus datos y el PDF elegido. No se comparte tu perfil privado completo ni tu cuenta.", style = MaterialTheme.typography.bodySmall)
                    if (state.quick) {
                        Text("Al pulsar «Confirmar disponibilidad y enviar» confirmas que revisaste estos datos y puedes cumplir las condiciones o coordinarlas antes de aceptar.", style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = model::editQuick) { Text("Añadir CV o presentación") }
                    } else Row(Modifier.bringIntoViewRequester(reviewPosition)) { Checkbox(state.reviewed, model::reviewed); Text("Revisé y autorizo enviar estos datos", Modifier.padding(top = 12.dp)) }
                }
            }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (state.busy || state.sending) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (state.step != ApplyStep.MATCH) TextButton(onClick = model::back, enabled = !state.busy && !state.sending) { Text("Paso anterior") }
        }
    }, confirmButton = {
        TextButton(onClick = { if (state.step == ApplyStep.REVIEW) { if (state.quick) model.confirmQuickAndSend() else model.send() } else model.next() }, enabled = !state.busy && !state.sending) { Text(if (state.step == ApplyStep.REVIEW) { if (state.quick) "Confirmar disponibilidad y enviar" else "Enviar postulación" } else "Continuar") }
    }, dismissButton = { TextButton(onClick = ::close, enabled = !state.busy && !state.sending) { Text("Cerrar") } })
    if (discard) AlertDialog(onDismissRequest = { discard = false }, title = { Text("¿Cerrar la postulación?") }, text = { Text("Guardaremos tu presentación y respuestas en este dispositivo. Al volver, deberás elegir de nuevo el CV y revisar las condiciones actuales antes de enviar.") },
        confirmButton = { TextButton(onClick = { discard = false; onClose() }) { Text("Guardar y cerrar") } }, dismissButton = {
            TextButton(onClick = { discard = false; model.discard(); onClose() }) { Text("Descartar borrador") }
        })
    requestAi?.let { action ->
        AlertDialog(onDismissRequest = { requestAi = null }, title = { Text("Usar Empu") }, text = { Text("Se enviarán a Google los textos profesionales y los requisitos para proponer fragmentos respaldados por tus datos. Revisa cada resultado. No se enviará la postulación automáticamente.") },
            confirmButton = { TextButton(onClick = { requestAi = null; if (action == "sections") model.proposeSections() else model.proposePresentation() }) { Text("Continuar") } },
            dismissButton = { TextButton(onClick = { requestAi = null }) { Text("Ahora no") } })
    }
}
