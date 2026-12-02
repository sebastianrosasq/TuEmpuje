package pe.tuempuje.app.ui.candidates

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import pe.tuempuje.app.domain.model.CandidateBucket
import pe.tuempuje.app.domain.model.inBucket
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pe.tuempuje.app.domain.model.needsReview
import pe.tuempuje.app.domain.model.Opportunity
import pe.tuempuje.app.presentation.OpportunityViewModel
import androidx.core.content.FileProvider
import pe.tuempuje.app.ui.components.AppEmptyState
import pe.tuempuje.app.ui.components.AppNotice
import pe.tuempuje.app.ui.components.AppLoadingState
import pe.tuempuje.app.ui.components.Empu
import pe.tuempuje.app.ui.components.EmpuMood
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import java.io.File

import pe.tuempuje.app.ui.*
import pe.tuempuje.app.ui.explore.*
import pe.tuempuje.app.ui.components.*
import pe.tuempuje.app.ui.detail.*
import pe.tuempuje.app.ui.publish.*
import pe.tuempuje.app.ui.activity.*
import pe.tuempuje.app.ui.candidates.*
import pe.tuempuje.app.ui.profile.*

@Composable
internal fun CandidatesScreen(opportunity: Opportunity?, model: OpportunityViewModel, onBack: () -> Unit, onChat: (String, String) -> Unit, services: pe.tuempuje.app.data.FirebaseServices? = null, onTemplate: (String, String, String) -> Unit = { _, _, _ -> }) {
    val context = LocalContext.current
    val cvScope = rememberCoroutineScope()
    var cvMessage by remember { mutableStateOf<String?>(null) }
    var bucket by rememberSaveable(opportunity?.id) { mutableStateOf(CandidateBucket.ALL.name) }
    var filterConditions by remember { mutableStateOf(false) }
    var openingCv by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<pe.tuempuje.app.data.Candidate?>(null) }
    var completing by remember { mutableStateOf<pe.tuempuje.app.data.Candidate?>(null) }
    var rejecting by remember { mutableStateOf<pe.tuempuje.app.data.Candidate?>(null) }
    var cancelling by remember { mutableStateOf<pe.tuempuje.app.data.Candidate?>(null) }
    var referenceCandidate by remember { mutableStateOf<pe.tuempuje.app.data.Candidate?>(null) }
    var publicCandidate by remember { mutableStateOf<pe.tuempuje.app.data.Candidate?>(null) }
    referenceCandidate?.let { candidate -> opportunity?.let { job -> ReferenceDialog(model, job, candidate.id, canWrite = true, onDismiss = { referenceCandidate = null }) } }
    publicCandidate?.let { candidate -> PublicReferencesDialog(model, candidate.id, candidate.name, onDismiss = { publicCandidate = null }) }
    rejecting?.let { candidate -> AlertDialog(onDismissRequest = { rejecting = null }, title = { Text("¿No seleccionar a ${candidate.name}?") },
        text = { Text("La persona podrá ver que no fue seleccionada para esta oportunidad") },
        confirmButton = { TextButton(enabled = !model.busy, onClick = { opportunity?.let { model.updateCandidateStatus(it.id, candidate.id, "rejected") }; rejecting = null }) { Text("Confirmar") } },
        dismissButton = { TextButton(onClick = { rejecting = null }) { Text("Volver") } }) }
    cancelling?.let { candidate -> AlertDialog(onDismissRequest = { cancelling = null }, title = { Text("¿Cancelar selección?") },
        text = { Text("${candidate.name} dejará de estar seleccionado y la vacante se liberará") },
        confirmButton = { TextButton(enabled = !model.busy, onClick = { opportunity?.let { model.cancelSelection(it.id, candidate.id) }; cancelling = null }) { Text("Cancelar selección") } },
        dismissButton = { TextButton(onClick = { cancelling = null }) { Text("Volver") } }) }
    completing?.let { candidate ->
        AlertDialog(
            onDismissRequest = { completing = null },
            icon = { Empu(EmpuMood.THINKING, Modifier.size(112.dp)) },
            title = { Text("Finalizar trabajo") },
            text = { Text("Marcarás como finalizado el trabajo de ${candidate.name}. Esto no acredita una compensación") },
            confirmButton = { TextButton(enabled = !model.busy, onClick = { opportunity?.let { model.completeCandidate(it.id, candidate.id) }; completing = null }) { Text("Finalizar") } },
            dismissButton = { TextButton(onClick = { completing = null }) { Text("Cancelar") } },
        )
    }
    DisposableEffect(opportunity?.id) {
        if (opportunity?.own == true) model.observeCandidates(opportunity.id)
        onDispose { model.stopObservingCandidates() }
    }
    selected?.let { candidate ->
        AlertDialog(
            onDismissRequest = { selected = null },
            icon = { Empu(EmpuMood.THINKING, Modifier.size(112.dp)) },
            title = { Text("Seleccionar postulante") },
            text = { Text("Seleccionarás a ${candidate.name} para esta oportunidad. Revisa las condiciones antes de coordinar") },
            confirmButton = { TextButton(enabled = !model.busy && opportunity != null, onClick = { opportunity?.let { model.selectCandidate(it.id, candidate.id) }; selected = null }) { Text("Seleccionar") } },
            dismissButton = { TextButton(onClick = { selected = null }) { Text("Cancelar") } },
        )
    }
    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TextButton(onClick = onBack, contentPadding = PaddingValues(0.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Volver")
        }
        if (opportunity == null || !opportunity.own) {
            AppEmptyState("Publicación no disponible", "Regresa a tu actividad para revisar tus publicaciones")
        } else {
            Text("Candidatos", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(opportunity.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${opportunity.selectedCount} de ${opportunity.vacancies} vacantes seleccionadas", style = MaterialTheme.typography.bodyMedium)
            if (!model.candidatesLoading && model.candidateError == null) EmployerStats(model.candidates)
            if (!model.candidatesLoading && model.candidateError == null && services != null) CandidateSummaryPanel(services, opportunity.id, model.candidates.toList())
            if (model.candidatesLoading) AppLoadingState("Cargando postulaciones")
            model.candidateError?.let { AppNotice(it, isError = true); TextButton(onClick = { model.observeCandidates(opportunity.id) }) { Text("Reintentar") } }
            model.error?.let { AppNotice(it, isError = true) }
            cvMessage?.let { AppNotice(it, isError = true) }
            if (!model.candidatesLoading && model.candidateError == null && model.candidates.isEmpty()) {
                AppEmptyState("Aún no hay postulaciones", "Cuando alguien postule aparecerá en esta sección")
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CandidateBucket.entries) { stage ->
                    val count = model.candidates.count { it.inBucket(stage) }
                    FilterChip(bucket == stage.name, { bucket = stage.name }, label = { Text("${stage.label} ($count)") })
                }
            }
            val flagged = model.candidates.filter { person -> person.screeningQuestions.any { question -> question.needsReview(person.screeningAnswers.firstOrNull { it.questionId == question.id }?.value.orEmpty()) } }
            if (flagged.isNotEmpty()) FilterChip(filterConditions, { filterConditions = !filterConditions }, label = { Text("Revisar condiciones (${flagged.size})") })
            val shown = (if (filterConditions) flagged else model.candidates).filter { it.inBucket(CandidateBucket.valueOf(bucket)) }
            if (!model.candidatesLoading && model.candidates.isNotEmpty() && shown.isEmpty()) Text("No hay candidaturas en esta etapa con los filtros actuales")
            shown.forEach { candidate ->
                CandidateCard(candidate, canManage = opportunity.status in setOf("published", "closed") && !model.busy, canSelect = candidate.status in setOf("pending", "reviewing", "shortlisted", "interview") && opportunity.status in setOf("published", "closed") && opportunity.selectedCount < opportunity.vacancies && !model.busy,
                    onSelect = { selected = candidate }, onReview = { model.updateCandidateStatus(opportunity.id, candidate.id, "reviewing") }, onReject = { rejecting = candidate }, onCancelSelection = { cancelling = candidate },
                    onComplete = { completing = candidate }, onChat = { onChat(opportunity.id, candidate.id) }, onReference = { referenceCandidate = candidate }, onPublicReferences = { publicCandidate = candidate },
                    onShortlist = { model.updateCandidateStatus(opportunity.id, candidate.id, "shortlisted") }, onViewed = { model.markCandidateViewed(opportunity.id, candidate.id) }, onInterview = { model.updateCandidateStatus(opportunity.id, candidate.id, "interview") },
                    privateExtras = {
                        if (services != null) CandidateNotesPanel(services, opportunity.id, candidate.id)
                        EmployerTemplateMenu(candidate.status in setOf("pending", "reviewing", "shortlisted", "interview", "selected", "completed")) { text -> onTemplate(opportunity.id, candidate.id, text) }
                    },
                    onCv = {
                        if (!openingCv) cvScope.launch {
                            openingCv = true; cvMessage = null
                            try {
                                val data = model.candidateCv(opportunity.id, candidate.id)
                                if (data == null) cvMessage = "Esta persona no adjuntó un CV"
                                else {
                                    val uri = withContext(Dispatchers.IO) {
                                        val folder = File(context.cacheDir, "cv-preview").apply { mkdirs() }
                                        val name = java.security.MessageDigest.getInstance("SHA-256").digest("${opportunity.id}/${candidate.id}".toByteArray()).joinToString("") { "%02x".format(it) }
                                        val file = File(folder, "$name.pdf"); file.writeBytes(data)
                                        FileProvider.getUriForFile(context, "${context.packageName}.files", file)
                                    }
                                    context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/pdf").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
                                }
                            } catch (e: CancellationException) { throw e }
                            catch (_: ActivityNotFoundException) { cvMessage = "No hay una aplicación para abrir PDF" }
                            catch (_: Exception) { cvMessage = "No se pudo cargar el CV. Revisa la conexión e inténtalo de nuevo" }
                            finally { openingCv = false }
                        }
                    })
            }
        }
    }
}

@Composable
internal fun CandidateCard(candidate: pe.tuempuje.app.data.Candidate, canManage: Boolean, canSelect: Boolean, onSelect: () -> Unit, onReview: () -> Unit, onReject: () -> Unit, onCancelSelection: () -> Unit, onComplete: () -> Unit, onChat: () -> Unit, onReference: () -> Unit, onPublicReferences: () -> Unit, onCv: () -> Unit, onViewed: () -> Unit = {}, onInterview: () -> Unit = {}, onShortlist: () -> Unit = {}, privateExtras: @Composable () -> Unit = {}) {
    var expanded by rememberSaveable(candidate.id) { mutableStateOf(false) }
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.PersonOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                }
                Column {
                    Text(candidate.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(when (candidate.status) { "shortlisted" -> "Preseleccionada"; "interview" -> "Entrevista"; "reviewing" -> "En revisión"; "selected" -> "Seleccionado"; "rejected" -> "No seleccionado"; "cancelled" -> "Selección cancelada"; "completed" -> if (candidate.confirmed) "Experiencia confirmada por ambas partes" else "Finalizado · falta confirmación"; "withdrawn" -> "Postulación retirada"; else -> "Postulación recibida" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            OutlinedButton(onClick = { expanded = !expanded; if (expanded) onViewed() }, modifier = Modifier.fillMaxWidth()) { Text(if (expanded) "Cerrar candidatura" else "Abrir candidatura") }
            if (candidate.viewedAtSeconds > 0) Text("Candidatura vista", style = MaterialTheme.typography.labelMedium)
            if (expanded) {
            if (candidate.skills.isNotBlank()) DetailRow("Habilidades", candidate.skills)
            if (candidate.experience.isNotBlank()) DetailRow("Experiencia o proyectos", candidate.experience)
            if (candidate.availability.isNotBlank()) DetailRow("Disponibilidad", candidate.availability)
            if (candidate.district.isNotBlank()) DetailRow("Distrito", candidate.district)
            if (candidate.education.isNotBlank()) DetailRow("Estudios o formación", candidate.education)
            if (candidate.presentation.isNotBlank()) DetailRow("Presentación", candidate.presentation)
            if (candidate.availabilityConfirmed) Text("Confirmó disponibilidad al postular", style = MaterialTheme.typography.labelLarge)
            candidate.screeningQuestions.forEach { question ->
                val answer = candidate.screeningAnswers.firstOrNull { it.questionId == question.id }?.value.orEmpty()
                DetailRow(question.prompt, answer.ifBlank { "No indicada" })
                if (question.needsReview(answer)) Text("Revisar condición de filtro", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelLarge)
            }
            if (candidate.portfolio.isNotBlank()) DetailRow("Portafolio o proyectos", candidate.portfolio)
            if (candidate.status !in setOf("withdrawn", "cancelled")) OutlinedButton(onClick = onCv, modifier = Modifier.fillMaxWidth()) { Text("Abrir CV adjunto") }
            TextButton(onClick = onPublicReferences) { Text("Ver referencias compartidas") }
            OutlinedButton(onClick = onChat, modifier = Modifier.fillMaxWidth()) { Text(if (candidate.status in setOf("withdrawn", "rejected", "cancelled")) "Ver conversación anterior" else "Conversar") }
            CandidateStageMenu(candidate.status, canManage) { status -> when (status) {
                "reviewing" -> onReview(); "shortlisted" -> onShortlist(); "interview" -> onInterview(); "rejected" -> onReject()
            } }
            if (canManage && candidate.status in setOf("pending", "reviewing", "shortlisted", "interview")) {
                OutlinedButton(onClick = onSelect, enabled = canSelect, modifier = Modifier.fillMaxWidth()) { Text(if (canSelect) "Seleccionar" else "Vacantes cubiertas") }
            }
            if (canManage && candidate.status == "selected") {
                OutlinedButton(onClick = onComplete, modifier = Modifier.fillMaxWidth()) { Text("Finalizar trabajo") }
                TextButton(onClick = onCancelSelection) { Text("Cancelar selección") }
            }
            if (candidate.status == "completed" && candidate.confirmed) OutlinedButton(onClick = onReference, modifier = Modifier.fillMaxWidth()) { Text("Referencia de este trabajo") }
            privateExtras()
            }
        }
    }
}
