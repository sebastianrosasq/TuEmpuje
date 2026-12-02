package pe.tuempuje.app.ui.activity

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pe.tuempuje.app.domain.model.applicationStage
import pe.tuempuje.app.presentation.OpportunityViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.tuempuje.app.ui.components.AppEmptyState
import pe.tuempuje.app.ui.components.AppNotice
import pe.tuempuje.app.ui.components.AppLoadingState
import pe.tuempuje.app.ui.components.EmpuAccessory
import pe.tuempuje.app.domain.model.lifecycle
import pe.tuempuje.app.ui.components.EmpuMood
import pe.tuempuje.app.ui.components.EmptyIllustration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

import pe.tuempuje.app.ui.*
import pe.tuempuje.app.ui.explore.*
import pe.tuempuje.app.ui.components.*
import pe.tuempuje.app.ui.detail.*
import pe.tuempuje.app.ui.publish.*
import pe.tuempuje.app.ui.activity.*
import pe.tuempuje.app.ui.candidates.*
import pe.tuempuje.app.ui.profile.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ActivityScreen(model: OpportunityViewModel, activityRevision: Int, openDestination: (String) -> Unit, open: (String) -> Unit) {
    val state by model.uiState.collectAsStateWithLifecycle()
    val reduceMotion = LocalAppPreferences.current?.reduceMotion == true
    val preferences = LocalAppPreferences.current
    val myPosts = state.feed.filter { it.own }
    val myApplications = state.feed.filter { it.id in state.applications }
    val myExperiences = myApplications.filter { state.applications[it.id] == "completed" && state.confirmedWork[it.id] == true }
    val isCompany = state.profileAccountType == "company"
    // Solo se muestran las secciones que aplican a la cuenta: una persona sin publicaciones no ve «Publicaciones (0)».
    val showPosts = isCompany || myPosts.isNotEmpty()
    val showApplications = !isCompany || myApplications.isNotEmpty()
    var section by rememberSaveable(activityRevision) { mutableStateOf(if (showApplications && !isCompany) "Postulaciones" else "Publicaciones") }
    LazyColumn(contentPadding = PaddingValues(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { ScreenTitle("Tu actividad", "Qué pasó y cuál es tu siguiente paso", EmpuMood.IDLE, if (isCompany) EmpuAccessory.BUSINESS else EmpuAccessory.WORK) }
        if (state.userId == null) item { AppEmptyState("Inicia sesión para ver tu actividad", "Tus publicaciones y postulaciones aparecerán aquí", "Ir a mi cuenta") { openDestination("perfil") } }
        if (state.loading || state.applicationsLoading) item { AppLoadingState("Cargando actividad") }
        (state.error ?: state.feedError ?: state.applicationsError ?: state.ownError)?.let { message -> item { AppNotice(message, isError = true); TextButton(onClick = model::retry) { Text("Reintentar") } } }
        item {
            // FlowRow en vez de una fila desplazable: ninguna sección queda cortada a la mitad.
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showPosts) FilterChip(selected = section == "Publicaciones", onClick = { section = "Publicaciones" }, label = { Text("Publicaciones (${myPosts.size})") })
                if (showApplications) FilterChip(selected = section == "Postulaciones", onClick = { section = "Postulaciones" }, label = { Text("Postulaciones (${myApplications.size})") })
                if (!isCompany || myExperiences.isNotEmpty()) FilterChip(selected = section == "Experiencias", onClick = { section = "Experiencias" }, label = { Text("Experiencias (${myExperiences.size})") })
            }
        }
        if (state.userId != null) item {
            Text(when (section) { "Publicaciones" -> "Oportunidades que publicaste"; "Experiencias" -> "Trabajos confirmados por ambas partes"; else -> "Oportunidades a las que postulaste" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
        if (state.userId == null || (section == "Publicaciones" && state.ownError != null && myPosts.isEmpty()) || (section != "Publicaciones" && (state.applicationsLoading || state.applicationsError != null) && myApplications.isEmpty())) {
            Unit
        } else if (section == "Experiencias") {
            if (myExperiences.isEmpty()) item { AppEmptyState("Aún no hay experiencias confirmadas", "Cuando ambas partes confirmen un trabajo aparecerá aquí") }
            items(myExperiences, key = { "experience-${it.id}" }) { item -> OpportunityCard(item, modifier = if (reduceMotion) Modifier else Modifier.animateItem(), status = "Experiencia confirmada", availabilityConfirmed = !state.feedFromCache) { open(item.id) } }
        } else if (myPosts.isEmpty() && myApplications.isEmpty()) {
            item {
                AnimatedContent(
                    targetState = section,
                    transitionSpec = { fadeIn(tween(if (reduceMotion) 0 else 180)) togetherWith fadeOut(tween(if (reduceMotion) 0 else 120)) },
                    label = "actividad",
                ) { current ->
                    if (current == "Publicaciones") {
                        AppEmptyState("Aún no tienes publicaciones", "Crea una oportunidad para encontrar apoyo", "Crear publicación", EmptyIllustration.Posts) { openDestination("publicar") }
                    } else {
                        AppEmptyState("Aún no tienes postulaciones", "Explora las oportunidades y encuentra una para ti", "Explorar oportunidades", EmptyIllustration.Applications) { openDestination("explorar") }
                    }
                }
            }
        } else if (section == "Publicaciones") {
            if (myPosts.isEmpty()) item { AppEmptyState("Aún no tienes publicaciones", "Crea una oportunidad para encontrar apoyo", "Crear publicación", EmptyIllustration.Posts) { openDestination("publicar") } }
            items(myPosts, key = { "post-${it.id}" }) { item -> OpportunityCard(item, modifier = if (reduceMotion) Modifier else Modifier.animateItem(), status = item.lifecycle(Instant.now().epochSecond).label, availabilityConfirmed = !state.feedFromCache) { open(item.id) } }
        } else {
            if (myApplications.isEmpty()) item { AppEmptyState("Aún no tienes postulaciones", "Explora las oportunidades y encuentra una para ti", "Explorar oportunidades", EmptyIllustration.Applications) { openDestination("explorar") } }
            items(myApplications, key = { "application-${it.id}" }) { item ->
                val stage = applicationStage(state.applications[item.id].orEmpty(), (state.applicationViewedAt[item.id] ?: 0L) > 0L)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = if (reduceMotion) Modifier else Modifier.animateItem()) {
                    ApplicationJourney(stage, state.applicationSubmittedAt[item.id] ?: 0L, state.applicationHasCv[item.id] == true)
                    OpportunityCard(item, status = stage.label, availabilityConfirmed = !state.feedFromCache) { open(item.id) }
                    if (preferences != null) ApplicationPrivateNote(item.id, preferences.applicationNote(item.id), preferences::saveApplicationNote)
                }
            }
        }
    }
}

@Composable
internal fun ApplicationPrivateNote(opportunityId: String, existing: String, onSave: (String, String) -> Unit) {
    var editing by rememberSaveable(opportunityId) { mutableStateOf(false) }
    var value by rememberSaveable(opportunityId) { mutableStateOf(existing) }
    LaunchedEffect(existing) { if (!editing) value = existing }
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Nota privada", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            if (editing) {
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it.take(300) },
                    label = { Text("Recordatorio para esta postulación") },
                    supportingText = { Text("Solo se guarda en este dispositivo") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { value = existing; editing = false }) { Text("Cancelar") }
                    Button(onClick = { onSave(opportunityId, value); editing = false }) { Text("Guardar nota") }
                }
            } else {
                Text(if (existing.isBlank()) "Añade un recordatorio para saber qué revisar o cuándo escribir." else existing, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { editing = true }, contentPadding = PaddingValues(0.dp)) { Text(if (existing.isBlank()) "Añadir nota" else "Editar nota") }
            }
        }
    }
}

@Composable
internal fun ApplicationJourney(stage: pe.tuempuje.app.domain.model.ApplicationStage, submittedAtSeconds: Long, cvAttached: Boolean) {
    val completed = when (stage) {
        pe.tuempuje.app.domain.model.ApplicationStage.SENT -> 1
        pe.tuempuje.app.domain.model.ApplicationStage.REVIEW, pe.tuempuje.app.domain.model.ApplicationStage.VIEWED, pe.tuempuje.app.domain.model.ApplicationStage.SHORTLISTED -> 2
        pe.tuempuje.app.domain.model.ApplicationStage.SELECTED, pe.tuempuje.app.domain.model.ApplicationStage.COMPLETED -> 4
        pe.tuempuje.app.domain.model.ApplicationStage.INTERVIEW -> 3
        else -> 0
    }
    val terminal = stage in setOf(pe.tuempuje.app.domain.model.ApplicationStage.NOT_SELECTED, pe.tuempuje.app.domain.model.ApplicationStage.WITHDRAWN, pe.tuempuje.app.domain.model.ApplicationStage.CANCELLED)
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stage.label, style = MaterialTheme.typography.labelLarge, color = if (terminal) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary)
            val nextAction = when (stage) {
                pe.tuempuje.app.domain.model.ApplicationStage.SENT -> "Siguiente paso: revisa si quien publicó actualiza el estado o te escribe."
                pe.tuempuje.app.domain.model.ApplicationStage.VIEWED -> "Quien publica abrió tu candidatura; esto no significa que ya tomó una decisión."
                pe.tuempuje.app.domain.model.ApplicationStage.SHORTLISTED -> "Tu candidatura fue preseleccionada. Revisa los mensajes para conocer los siguientes pasos."
                pe.tuempuje.app.domain.model.ApplicationStage.INTERVIEW -> "Revisa los mensajes para coordinar o confirmar tu entrevista."
                pe.tuempuje.app.domain.model.ApplicationStage.REVIEW -> "Siguiente paso: mantén disponible tu información y revisa los mensajes."
                pe.tuempuje.app.domain.model.ApplicationStage.SELECTED -> "Siguiente paso: confirma por el chat los detalles antes de asistir."
                pe.tuempuje.app.domain.model.ApplicationStage.COMPLETED -> "Siguiente paso: registra esta experiencia en Mi impulso si ambas partes la confirmaron."
                else -> "Este recorrido se conserva en tu historial."
            }
            Text(nextAction, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (submittedAtSeconds > 0L) {
                val sent = remember(submittedAtSeconds) {
                    Instant.ofEpochSecond(submittedAtSeconds).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm", Locale.forLanguageTag("es-PE")))
                }
                Text("Comprobante: enviada el $sent · perfil compartido${if (cvAttached) " · CV adjunto" else ""}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (!terminal) Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf("Enviada", "Revisión", "Entrevista", "Resultado").forEachIndexed { index, label ->
                    val reached = index < completed
                    Surface(shape = CircleShape, color = if (reached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.size(10.dp)) {}
                    Text(label, style = MaterialTheme.typography.labelSmall, color = if (reached) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                    if (index < 2) HorizontalDivider(modifier = Modifier.weight(1f), color = if (index + 1 < completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}
