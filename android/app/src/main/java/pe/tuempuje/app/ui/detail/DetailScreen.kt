package pe.tuempuje.app.ui.detail

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pe.tuempuje.app.domain.model.Opportunity
import pe.tuempuje.app.presentation.OpportunityViewModel
import pe.tuempuje.app.profile.ResumeDraftStore
import pe.tuempuje.app.profile.readApplicationCvPdf
import pe.tuempuje.app.domain.model.answerError
import pe.tuempuje.app.domain.model.CvUpload
import pe.tuempuje.app.ui.components.AppEmptyState
import pe.tuempuje.app.ui.components.AppNotice
import pe.tuempuje.app.ui.components.AppPrimaryButton
import pe.tuempuje.app.ui.components.AppLoadingState
import pe.tuempuje.app.ui.components.AppMetricPill
import pe.tuempuje.app.ui.components.Empu
import pe.tuempuje.app.domain.model.OpportunityAction
import pe.tuempuje.app.domain.model.allowedActions
import pe.tuempuje.app.domain.model.lifecycle
import pe.tuempuje.app.ui.components.EmpuMood
import pe.tuempuje.app.ui.components.OpportunityMap
import pe.tuempuje.app.ui.components.stylePanel
import pe.tuempuje.app.ui.components.PdfPreviewCard
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import java.time.Instant
import java.util.Locale

import pe.tuempuje.app.ui.*
import pe.tuempuje.app.ui.explore.*
import pe.tuempuje.app.ui.components.*
import pe.tuempuje.app.ui.detail.*
import pe.tuempuje.app.ui.publish.*
import pe.tuempuje.app.ui.activity.*
import pe.tuempuje.app.ui.candidates.*
import pe.tuempuje.app.ui.profile.*

@Composable
internal fun DetailScreen(opportunity: Opportunity?, model: OpportunityViewModel, onBack: () -> Unit, onCandidates: (String) -> Unit, onEdit: (String) -> Unit, onProfile: () -> Unit, onPrepareCv: (String) -> Unit, onChat: (String, String) -> Unit, onApplied: () -> Unit, onDuplicate: (String) -> Unit = {}, onSimilar: (String) -> Unit = {}, services: pe.tuempuje.app.data.FirebaseServices? = null) {
    val preferences = LocalAppPreferences.current
    val empuDirector = LocalEmpuDirector.current
    val following = followingModel(services, model.userId)
    val followingState = following?.state?.collectAsStateWithLifecycle()?.value
    var similarRequested by rememberSaveable(opportunity?.id) { mutableStateOf(false) }
    val similarDistrict = opportunity?.let { pe.tuempuje.app.domain.model.opportunityDistrict(it.location).orEmpty() }.orEmpty()
    val similarSaved = opportunity != null && preferences?.savedSearches.orEmpty().any { it.query.isBlank() && it.category == opportunity.category && it.location == similarDistrict && it.mode == opportunity.workMode.orEmpty() && it.onlyAvailable }
    var quickApplication by rememberSaveable(opportunity?.id) { mutableStateOf(false) }
    var confirmApplication by rememberSaveable(opportunity?.id) { mutableStateOf(false) }
    var justApplied by remember(opportunity?.id) { mutableStateOf(false) }
    LaunchedEffect(justApplied) {
        if (justApplied) {
            val cue = empuDirector?.request(EmpuPriority.OUTCOME, "postulacion", 1_350)
            try { kotlinx.coroutines.delay(1_350) } finally { justApplied = false; empuDirector?.release(cue) }
        }
    }
    var confirmWithdraw by rememberSaveable(opportunity?.id) { mutableStateOf(false) }
    var confirmRemove by rememberSaveable(opportunity?.id) { mutableStateOf(false) }
    var confirmClose by rememberSaveable(opportunity?.id) { mutableStateOf(false) }
    if (confirmClose && opportunity != null) AlertDialog(
        onDismissRequest = { confirmClose = false }, title = { Text("¿Pausar la convocatoria?") },
        text = { Text("Dejará de recibir nuevas postulaciones hasta que la reabras. Podrás seguir coordinando con quienes ya postularon") },
        confirmButton = { TextButton(enabled = !model.busy, onClick = { model.changeOpportunityStatus(opportunity.id, true) { confirmClose = false } }) { Text("Pausar convocatoria") } },
        dismissButton = { TextButton(onClick = { confirmClose = false }) { Text("Cancelar") } },
    )
    if (confirmWithdraw && opportunity != null) AlertDialog(
        onDismissRequest = { confirmWithdraw = false }, icon = { Empu(EmpuMood.THINKING, Modifier.size(112.dp)) },
        title = { Text("¿Retirar tu postulación?") },
        text = { Text(if (model.applications[opportunity.id] == "selected") "Si ya fuiste seleccionado, la vacante volverá a estar disponible" else "Podrás volver a postular mientras la oportunidad esté disponible") },
        confirmButton = { TextButton(enabled = !model.busy, onClick = { model.withdraw(opportunity.id) { confirmWithdraw = false } }) { Text("Retirar") } },
        dismissButton = { TextButton(onClick = { confirmWithdraw = false }) { Text("Cancelar") } },
    )
    if (confirmRemove && opportunity != null) AlertDialog(
        onDismissRequest = { confirmRemove = false }, icon = { Empu(EmpuMood.SAD, Modifier.size(112.dp)) },
        title = { Text("¿Eliminar publicación?") },
        text = { Text("Dejará de aparecer en la búsqueda, quienes ya postularon conservarán su historial") },
        confirmButton = { TextButton(enabled = !model.busy, onClick = { model.removeOpportunity(opportunity.id) { confirmRemove = false; onBack() } }) { Text("Eliminar") } },
        dismissButton = { TextButton(onClick = { confirmRemove = false }) { Text("Cancelar") } },
    )
    var mapUnavailable by rememberSaveable { mutableStateOf(false) }
    var showReport by rememberSaveable(opportunity?.id) { mutableStateOf(false) }
    var reportReason by rememberSaveable(opportunity?.id) { mutableStateOf("Información engañosa") }
    var reportDetails by rememberSaveable(opportunity?.id) { mutableStateOf("") }
    var reportSent by rememberSaveable(opportunity?.id) { mutableStateOf(false) }
    var confirmHideBusiness by rememberSaveable(opportunity?.id) { mutableStateOf(false) }
    if (confirmHideBusiness && opportunity != null) AlertDialog(
        onDismissRequest = { confirmHideBusiness = false }, title = { Text("Dejar de mostrar datos del negocio") },
        text = { Text("El nombre, el rubro y la descripción del negocio se retirarán de esta publicación") },
        confirmButton = { TextButton(enabled = !model.busy, onClick = { model.removePublicBusiness(opportunity.id) { confirmHideBusiness = false } }) { Text("Dejar de mostrar") } },
        dismissButton = { TextButton(onClick = { confirmHideBusiness = false }) { Text("Cancelar") } },
    )
    var showReference by rememberSaveable(opportunity?.id) { mutableStateOf(false) }
    if (showReference && opportunity != null && model.userId != null) {
        ReferenceDialog(model, opportunity, model.userId!!, canWrite = false, onDismiss = { showReference = false })
    }
    var confirmExperience by rememberSaveable(opportunity?.id) { mutableStateOf(false) }
    if (confirmExperience && opportunity != null) AlertDialog(
        onDismissRequest = { confirmExperience = false },
        title = { Text("Confirmar experiencia") },
        text = { Text("Confirma que realizaste este trabajo. Esta acción no certifica la relación ni acredita una compensación") },
        confirmButton = { TextButton(enabled = !model.busy, onClick = { model.confirmCompletedWork(opportunity.id); confirmExperience = false }) { Text("Confirmar") } },
        dismissButton = { TextButton(onClick = { confirmExperience = false }) { Text("Cancelar") } },
    )
    if (showReport && opportunity != null) {
        AlertDialog(
            onDismissRequest = { showReport = false },
            title = { Text("Reportar oportunidad") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    model.error?.let { AppNotice(it, isError = true) }
                    Text("Selecciona un motivo y explica lo ocurrido")
                    listOf("Información engañosa", "Compensación o condiciones", "Seguridad", "Otro").forEach { reason ->
                        androidx.compose.material3.FilterChip(selected = reportReason == reason, onClick = { reportReason = reason }, label = { Text(reason) })
                    }
                    OutlinedTextField(value = reportDetails, onValueChange = { reportDetails = it.take(500) }, label = { Text("Detalles") }, supportingText = { Text("Entre 10 y 500 caracteres") })
                }
            },
            confirmButton = { TextButton(enabled = !model.busy, onClick = { model.reportOpportunity(opportunity.id, reportReason, reportDetails) { reportSent = true; showReport = false } }) { Text("Enviar reporte") } },
            dismissButton = { TextButton(onClick = { showReport = false }) { Text("Cancelar") } },
        )
    }
    val context = LocalContext.current
    if (confirmApplication && opportunity != null && !opportunity.own && model.profileAccountType == "person" && services != null) {
        ApplyFlowDialog(services, opportunity, model.applicationProfile, quick = quickApplication, onClose = { confirmApplication = false }, onSent = { confirmApplication = false; justApplied = true; onApplied() })
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TextButton(onClick = onBack, contentPadding = PaddingValues(0.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Volver")
        }
        model.error?.let { AppNotice(it, isError = true) }
        if (opportunity == null) {
            AppEmptyState("Oportunidad no disponible", "Vuelve al listado para elegir otra")
        } else {
            val opensExternally = opportunity.applyMode == "external" && opportunity.sourceUrl.startsWith("https://")
            Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerLow, border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.stylePanel(LocalAppPreferences.current?.visualStyle ?: VisualStyle.FLUJO, MaterialTheme.colorScheme.primary).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PublisherMark(opportunity)
                        Column(Modifier.weight(1f)) {
                            Text(opportunity.publicBusinessName.ifBlank { opportunity.organization }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(opportunity.category.uppercase(Locale.forLanguageTag("es-PE")), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                        val sector = remember(opportunity.category, opportunity.title) {
                            EmpuWardrobe.forOpportunity(opportunity.category, opportunity.title)
                        }
                        if (sector != null && preferences?.showMascot != false) {
                            CompositionLocalProvider(LocalEmpuWardrobe provides sector) {
                                Empu(EmpuMood.LOOKING, Modifier.size(64.dp))
                            }
                        }
                    }
                    Text(opportunity.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        AppMetricPill(opportunity.location)
                        opportunity.workMode?.let { AppMetricPill(it) }
                        if (opportunity.noExperienceRequired == true) AppMetricPill("Primera experiencia", emphasized = true)
                    }
                    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("CONDICIONES PRINCIPALES", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            Text(opportunity.pay, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text(opportunity.duration, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }
            }
            if (opportunity.publicBusinessName.isNotBlank()) Text("Publicado por ${opportunity.organization}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (opportunity.sourceLabel.isNotBlank()) Text("Origen: ${opportunity.sourceLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                      val mapEligible = opportunity.workMode != "Remoto" && opportunity.location.isNotBlank() &&
                          opportunity.location.trim().lowercase(Locale.ROOT) !in setOf("remoto", "virtual", "en línea", "online")
                      if (mapEligible) {
                          OpportunityMap(opportunity.location)
                          TextButton(onClick = {
                              try {
                                  val query = Uri.encode(opportunity.location)
                                  context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$query")))
                                  mapUnavailable = false
                              } catch (_: ActivityNotFoundException) {
                                  mapUnavailable = true
                              }
                          }) { Icon(Icons.Rounded.Place, contentDescription = null); Spacer(Modifier.width(6.dp)); Text("Buscar ubicación en el mapa") }
                          if (mapUnavailable) Text("No se encontró una aplicación de mapas", style = MaterialTheme.typography.bodySmall)
                      } else {
                          Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                              Icon(Icons.Rounded.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                              DetailRow("Ubicación", opportunity.location.ifBlank { "Ubicación por confirmar" })
                          }
                    }
                    opportunity.workMode?.let { DetailRow("Modalidad", it) }
                    if (opportunity.contractType.isNotBlank()) DetailRow("Vinculación", opportunity.contractType)
                    if (opportunity.jornada.isNotBlank()) DetailRow("Jornada", opportunity.jornada)
                    if (opportunity.minimumEducation.isNotBlank()) DetailRow("Educación mínima", opportunity.minimumEducation)
                    opportunity.experienceMonths?.let { DetailRow("Experiencia requerida", if (it == 0) "Sin experiencia previa" else "$it meses") }
                    DetailRow("Compensación declarada", opportunity.pay)
                    DetailRow("Fecha y duración", opportunity.duration)
                    opportunity.applicationDeadlineSeconds?.let { DetailRow("Último día para postular", "${displayWorkDate(deadlinePickerMillis(it))} · hora de Perú") }
                    opportunity.sourceValidThroughSeconds?.let { DetailRow("Vigencia informada por la fuente", "${displayWorkDate(deadlinePickerMillis(it))} · hora de Perú") }
                    DetailRow("Vacantes", opportunity.vacancies.toString())
                }
            }
            pe.tuempuje.app.ui.publish.duplicatePayment(opportunity.pay)?.let { (_, unit) -> CompensationReferencePanel(opportunity.category, unit, model.opportunities.toList(), Instant.now().epochSecond) }
            Text("Sobre esta oportunidad", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(opportunity.description, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (opportunity.inclusive) AppNotice("Quien publica indica que puede coordinar ajustes en el proceso. Pregunta por las facilidades que necesitas; no tienes que enviar información médica para explorar esta oportunidad")
            if (opportunity.cvRequired) AppNotice("Para esta oportunidad se solicita un CV en PDF")
            Text("Conocimientos y requisitos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            opportunity.noExperienceRequired?.let { Text(if (it) "No requiere experiencia previa" else "Requiere experiencia previa", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary) }
            Text(opportunity.requirements, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (!opportunity.own && model.profileAccountType == "person") RequirementAssessmentPanel(services, opportunity, model.applicationProfile)
            else ConfirmedRequirements(services, opportunity.id)

            if (!opportunity.own) AppNotice("Cuida tu información: no pagues por postular ni compartas contraseñas o códigos de verificación. Si algo te parece sospechoso, reporta la oportunidad")
            Text("Quién publica", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PublisherMark(opportunity)
                        Column(Modifier.weight(1f)) {
                            Text(opportunity.publicBusinessName.ifBlank { opportunity.organization }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(if (opportunity.publicBusinessName.isBlank()) "Perfil personal" else "Perfil de negocio", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (services != null && opportunity.publicBusinessName.isNotBlank()) pe.tuempuje.app.ui.auth.VerifiedCompanyBadge(services, opportunity.ownerId, opportunity.publicBusinessName)
                    if (services != null && opportunity.publicBusinessName.isNotBlank()) CompanyReviewsPanel(services, opportunity, model.userId, model.applications[opportunity.id] == "completed" && model.confirmedWork[opportunity.id] == true)
                    if (opportunity.publicBusinessSector.isNotBlank()) DetailRow("Rubro", opportunity.publicBusinessSector)
                    if (opportunity.publicBusinessDescription.isNotBlank()) Text(opportunity.publicBusinessDescription, style = MaterialTheme.typography.bodyMedium)
                    Text("Datos declarados por quien publica. TuEmpuje no certifica identidad ni condiciones; confirma los detalles antes de compartir información.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (!opportunity.own && !model.isGuest) {
                if (following != null && opportunity.publicBusinessName.isNotBlank()) {
                    OutlinedButton(enabled = followingState?.busy != true, onClick = { following.toggle(opportunity.ownerId, opportunity.publicBusinessName) }) { Text(if (opportunity.ownerId in followingState?.companies.orEmpty()) "Dejar de seguir empresa" else "Seguir empresa") }
                    followingState?.error?.let { Text(it); TextButton(onClick = following::retry) { Text("Actualizar seguimiento") } }
                }
                TextButton(onClick = { preferences?.hideOpportunity(opportunity.id); onBack() }) { Text("Ocultar esta oferta en Explorar") }
                OutlinedButton(enabled = preferences != null && !similarSaved && (!similarRequested || preferences.savedError != null), onClick = {
                    preferences?.saveSearch("Similares · ${opportunity.category}".take(42), "", opportunity.category, pe.tuempuje.app.domain.model.opportunityDistrict(opportunity.location).orEmpty(), opportunity.workMode.orEmpty(), true, false, 0)
                    similarRequested = true
                }) { Text(if (similarSaved) "Búsqueda de similares guardada" else if (similarRequested && preferences?.savedError == null) "Guardando búsqueda…" else "Avísame de oportunidades similares") }
                if (similarSaved) Text("Se revisan al abrir Explorar. Activa los avisos de búsquedas en Ajustes; no son alertas instantáneas", style = MaterialTheme.typography.bodySmall)
                preferences?.savedError?.let { AppNotice(it, isError = true) }
            }
            val similar = pe.tuempuje.app.domain.model.similarOpportunities(opportunity, model.opportunities.filter { it.id !in preferences?.hiddenIds.orEmpty() }, Instant.now().epochSecond)
            if (similar.isNotEmpty()) {
                Text("Oportunidades similares", style = MaterialTheme.typography.titleLarge)
                Text("Misma categoría; primero la zona declarada cuando está disponible", style = MaterialTheme.typography.bodySmall)
                similar.forEach { item -> OutlinedButton(onClick = { onSimilar(item.id) }, modifier = Modifier.fillMaxWidth()) { Text("${item.title} · ${item.location}") } }
            }
            if (opensExternally) {
                OutlinedButton(onClick = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(opportunity.sourceUrl))) }
                }, modifier = Modifier.fillMaxWidth()) { Text("Abrir publicación original") }
                Text("Esta oportunidad proviene de una fuente asociada. La postulación se completará fuera de TuEmpuje y no compartiremos tu perfil ni CV sin otra confirmación.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val nowSeconds = Instant.now().epochSecond
            val lifecycle = opportunity.lifecycle(nowSeconds)
            val actions = opportunity.allowedActions(nowSeconds)
            lifecycle.notice?.let { AppNotice(it) }
            if (!opportunity.own) {
                val status = model.applications[opportunity.id]
                val canReapply = status in setOf("withdrawn", "cancelled")
                val applied = status != null && !canReapply
                if (status == "cancelled") AppNotice("La selección fue cancelada por quien publicó la oportunidad")
                if (OpportunityAction.APPLY in actions && !applied && model.profileAccountType == "person" && !opensExternally) {
                    Text("Podrás revisar tu perfil y adjuntar un CV antes de enviar", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (!model.profileReady) {
                        AppNotice("Completa tus habilidades y disponibilidad antes de postular")
                        OutlinedButton(onClick = onProfile, modifier = Modifier.fillMaxWidth()) { Text("Completar mi perfil") }
                    } else AppPrimaryButton(if (canReapply) "Volver a postular" else "Postular", onClick = {
                        quickApplication = false; model.clearError(); confirmApplication = true
                    }, enabled = !model.busy)
                    OutlinedButton(onClick = { onPrepareCv(opportunity.id) }, modifier = Modifier.fillMaxWidth()) { Text("Preparar mi CV para esta oportunidad") }
                    if (model.profileReady && model.applicationProfile.district.trim().length >= 2 && opportunity.screeningQuestions.isEmpty() && !opportunity.cvRequired) OutlinedButton(onClick = {
                        quickApplication = true; model.clearError(); confirmApplication = true
                    }, modifier = Modifier.fillMaxWidth()) { Text("Postulación rápida · revisar y enviar") }

                }
                if (OpportunityAction.APPLY in actions && !applied && model.profileAccountType == "person" && opensExternally) {
                    AppNotice("La postulación se completa en la fuente original. TuEmpuje no enviará tu perfil ni tu CV sin una confirmación específica.")
                }
                if (model.isGuest && opportunity.status == "published") {
                    AppPrimaryButton("Crear cuenta para postular", onClick = onProfile)
                    Text("Puedes seguir explorando. Tus guardados se conservarán al crear la cuenta.", style = MaterialTheme.typography.bodySmall)
                }
                if (opportunity.status == "published" && !applied && model.profileAccountType == "company") AppNotice("Las cuentas de empresa pueden consultar oportunidades y publicar, las postulaciones son para cuentas personales")
                if (justApplied) Empu(EmpuMood.CELEBRATING, Modifier.size(82.dp))
                if (applied) {
                    AppNotice(when (status) { "reviewing" -> "Tu postulación está en revisión"; "selected" -> "Fuiste seleccionado"; "rejected" -> "No fuiste seleccionado para esta oportunidad"; "completed" -> "Trabajo finalizado"; else -> "Postulación enviada" })
                    if (status == "completed") {
                        if (model.confirmedWork[opportunity.id] == true) {
                            AppNotice("Experiencia confirmada por ambas partes")
                            OutlinedButton(onClick = { showReference = true }, modifier = Modifier.fillMaxWidth()) { Text("Mi referencia") }
                        }
                        else {
                            Text("La persona que publicó indicó que el trabajo terminó, confirma si también lo finalizaste", style = MaterialTheme.typography.bodyMedium)
                            OutlinedButton(onClick = { confirmExperience = true }, enabled = !model.busy, modifier = Modifier.fillMaxWidth()) { Text("Confirmar mi experiencia") }
                        }
                    }
                    if (status in setOf("pending", "reviewing", "shortlisted", "interview", "selected")) OutlinedButton(onClick = { confirmWithdraw = true }, enabled = !model.busy, modifier = Modifier.fillMaxWidth()) { Text("Retirar postulación") }
                }
                if (status != null) model.userId?.let { applicant ->
                    OutlinedButton(onClick = { onChat(opportunity.id, applicant) }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (status in setOf("withdrawn", "cancelled", "rejected")) "Ver conversación anterior" else "Conversar")
                    }
                }
                if (model.busy) AppLoadingState("Procesando solicitud")
                if (OpportunityAction.REPORT in actions) {
                    if (reportSent) AppNotice("Reporte enviado para revisión")
                    else TextButton(onClick = { model.clearError(); showReport = true }) { Text("Reportar oportunidad") }
                }
            } else {
                OutlinedButton(onClick = { onDuplicate(opportunity.id) }, enabled = !model.busy, modifier = Modifier.fillMaxWidth()) { Text("Duplicar como nueva oportunidad") }
                Text("Es tu oportunidad · ${opportunity.selectedCount} de ${opportunity.vacancies} vacantes seleccionadas", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FilledTonalButton(onClick = { onCandidates(opportunity.id) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Ver postulaciones") }
                if (opportunity.publicBusinessName.isNotBlank()) TextButton(enabled = !model.busy, onClick = { confirmHideBusiness = true }) { Text("Dejar de mostrar datos del negocio") }
                if (OpportunityAction.PAUSE in actions) OutlinedButton(onClick = { confirmClose = true }, enabled = !model.busy, modifier = Modifier.fillMaxWidth()) { Text("Pausar convocatoria") }
                if (OpportunityAction.REOPEN in actions) OutlinedButton(onClick = { model.changeOpportunityStatus(opportunity.id, false) {} }, enabled = !model.busy, modifier = Modifier.fillMaxWidth()) { Text("Reabrir convocatoria") }
                if (opportunity.status == "closed" && OpportunityAction.REOPEN !in actions) Text("No hay vacantes disponibles para reabrir", style = MaterialTheme.typography.bodySmall)
                if (OpportunityAction.EDIT in actions) OutlinedButton(onClick = { onEdit(opportunity.id) }, enabled = !model.busy, modifier = Modifier.fillMaxWidth()) { Text("Editar publicación") }
                if (OpportunityAction.REMOVE in actions) TextButton(onClick = { confirmRemove = true }, enabled = !model.busy) { Text("Eliminar publicación") }
                if (opportunity.status == "published" && opportunity.selectedCount > 0) Text("No puedes editar ni retirar la publicación mientras haya personas seleccionadas", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
internal fun DetailRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
    }
}
