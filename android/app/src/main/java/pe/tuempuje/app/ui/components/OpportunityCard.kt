package pe.tuempuje.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pe.tuempuje.app.domain.model.Opportunity
import pe.tuempuje.app.ui.components.AppMetricPill
import pe.tuempuje.app.domain.model.OpportunityState
import pe.tuempuje.app.domain.model.lifecycle
import pe.tuempuje.app.domain.model.deadlineLabel
import pe.tuempuje.app.domain.model.deadlineIsNear
import pe.tuempuje.app.ui.components.impulsoGlass
import pe.tuempuje.app.ui.theme.AppSpacing
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import android.animation.ValueAnimator

import pe.tuempuje.app.ui.*
import pe.tuempuje.app.ui.explore.*
import pe.tuempuje.app.ui.components.*
import pe.tuempuje.app.ui.detail.*
import pe.tuempuje.app.ui.publish.*
import pe.tuempuje.app.ui.activity.*
import pe.tuempuje.app.ui.candidates.*
import pe.tuempuje.app.ui.profile.*

@Composable
internal fun OpportunityCard(opportunity: Opportunity, modifier: Modifier = Modifier, status: String? = null, availabilityConfirmed: Boolean = true, nowSeconds: Long = Instant.now().epochSecond, onClick: (() -> Unit)?) {
    val preferences = LocalAppPreferences.current
    val interfaceStyle = preferences?.interfaceStyle ?: InterfaceStyle.IMPULSO
    val saved = opportunity.id in preferences?.savedIds.orEmpty()
    val feedback = LocalHapticFeedback.current
    val empuDirector = LocalEmpuDirector.current
    val mayAnimateSave = preferences?.reduceMotion != true && ValueAnimator.areAnimatorsEnabled()
    val saveScale = remember(opportunity.id) { Animatable(1f) }
    var lastSaved by remember(opportunity.id) { mutableStateOf(saved) }
    LaunchedEffect(saved, mayAnimateSave) {
        if (lastSaved != saved) {
            lastSaved = saved
            if (mayAnimateSave) {
                if (saved) feedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                saveScale.snapTo(if (saved) 1.16f else .88f)
                saveScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh))
            }
            if (saved) {
                val cue = empuDirector?.request(EmpuPriority.OUTCOME, "guardado", 650)
                if (cue != null) {
                    try { kotlinx.coroutines.delay(650) } finally { empuDirector.release(cue) }
                }
            }
        }
    }
    val colors = MaterialTheme.colorScheme
    val remaining = (opportunity.vacancies - opportunity.selectedCount).coerceAtLeast(0)
    val state = opportunity.lifecycle(nowSeconds)
    val availability = when {
        state != OpportunityState.PUBLISHED -> state.label
        !availabilityConfirmed -> "Vacantes por confirmar"
        remaining == 1 -> "1 vacante"
        else -> "$remaining vacantes"
    }
    val cardShape = when (interfaceStyle) {
            InterfaceStyle.EDITORIAL -> RoundedCornerShape(10.dp)
            InterfaceStyle.IMPULSO -> MaterialTheme.shapes.large
            InterfaceStyle.PASAPORTE -> RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp, topEnd = 6.dp, bottomEnd = 6.dp)
        }
    Surface(
        modifier = modifier.fillMaxWidth()
            .then(if (interfaceStyle == InterfaceStyle.IMPULSO) Modifier.impulsoGlass(cardShape) else Modifier)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
        shape = cardShape,
        color = when (interfaceStyle) {
            InterfaceStyle.EDITORIAL -> colors.surfaceContainerLowest
            InterfaceStyle.IMPULSO -> Color.Transparent
            InterfaceStyle.PASAPORTE -> colors.surface
        },
        border = when (interfaceStyle) {
            InterfaceStyle.EDITORIAL -> androidx.compose.foundation.BorderStroke(2.dp, colors.outlineVariant)
            InterfaceStyle.PASAPORTE -> androidx.compose.foundation.BorderStroke(1.dp, colors.primary.copy(alpha = .46f))
            InterfaceStyle.IMPULSO -> null
        },
        tonalElevation = if (interfaceStyle == InterfaceStyle.IMPULSO) 1.dp else 0.dp,
    ) {
        // Sin patrones decorativos detrás del texto: la tarjeta es lo más leído de la app.
        Column(Modifier.padding(if (interfaceStyle == InterfaceStyle.EDITORIAL) 15.dp else AppSpacing.large), verticalArrangement = Arrangement.spacedBy(if (interfaceStyle == InterfaceStyle.EDITORIAL) 9.dp else 12.dp)) {
            when (interfaceStyle) {
                InterfaceStyle.EDITORIAL -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("VACANTE", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, color = colors.primary)
                    HorizontalDivider(Modifier.weight(1f), thickness = 2.dp, color = colors.primary)
                }
                InterfaceStyle.PASAPORTE -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("REGISTRO DE OPORTUNIDAD", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = colors.primary, modifier = Modifier.weight(1f))
                    Surface(shape = RoundedCornerShape(3.dp), color = colors.tertiaryContainer, border = androidx.compose.foundation.BorderStroke(1.dp, colors.tertiary)) {
                        Text(if (remaining > 0) "DISPONIBLE" else "COMPLETA", modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = colors.onTertiaryContainer)
                    }
                }
                InterfaceStyle.IMPULSO -> Unit
            }
            if (state == OpportunityState.PUBLISHED && (opportunity.urgent || (opportunity.createdAtSeconds > 0 && nowSeconds - opportunity.createdAtSeconds in 0 until 172800))) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (opportunity.createdAtSeconds > 0 && nowSeconds - opportunity.createdAtSeconds in 0 until 172800) AppMetricPill("Nuevo")
                    if (opportunity.urgent) AppMetricPill("Urgente · quien publica")
                }
            }
            if (opportunity.inclusive) Text("Inclusiva · ajustes por coordinar", style = MaterialTheme.typography.labelMedium, color = colors.primary)
            Row(verticalAlignment = Alignment.CenterVertically) {
                PublisherMark(opportunity)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(opportunity.publicBusinessName.ifBlank { opportunity.organization }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(opportunity.category.uppercase(Locale.forLanguageTag("es-PE")), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = colors.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (preferences != null) {
                    IconButton(onClick = { preferences.toggleSaved(opportunity) }, modifier = Modifier.graphicsLayer {
                        scaleX = saveScale.value
                        scaleY = saveScale.value
                    }) {
                        Icon(
                            if (saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = if (saved) "Quitar de guardados" else "Guardar oportunidad",
                            tint = if (saved) colors.primary else colors.onSurfaceVariant,
                        )
                    }
                }
            }
            Text(opportunity.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                if (opportunity.location.isNotBlank()) AppMetricPill(opportunity.location)
                opportunity.workMode?.takeIf { it.isNotBlank() }?.let { AppMetricPill(it) }
                if (opportunity.noExperienceRequired == true) AppMetricPill("Primera experiencia", emphasized = true)
                if (state == OpportunityState.PUBLISHED) deadlineLabel(opportunity.applicationDeadlineSeconds, nowSeconds)?.let {
                    AppMetricPill(it, emphasized = deadlineIsNear(opportunity.applicationDeadlineSeconds, nowSeconds))
                }
            }
            if (status != null) {
                val selected = status == "Seleccionada"
                AppMetricPill(status, emphasized = selected)
            }
            Surface(shape = when (interfaceStyle) {
                InterfaceStyle.EDITORIAL -> RoundedCornerShape(6.dp)
                InterfaceStyle.IMPULSO -> MaterialTheme.shapes.medium
                InterfaceStyle.PASAPORTE -> RoundedCornerShape(10.dp)
            }, color = colors.primaryContainer.copy(alpha = if (colors.background.luminance() > .5f) .66f else .46f), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(opportunity.pay, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.onPrimaryContainer, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(opportunity.duration, style = MaterialTheme.typography.bodySmall, color = colors.onPrimaryContainer, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(availability, style = MaterialTheme.typography.labelMedium, color = colors.onPrimaryContainer, textAlign = TextAlign.End)
                }
            }
            if (scheduledDatePassed(opportunity.duration) && opportunity.status == "published") Text("La fecha indicada ya pasó · confirma su vigencia", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            if (opportunity.createdAtSeconds > 0) {
                val date = remember(opportunity.createdAtSeconds) { Instant.ofEpochSecond(opportunity.createdAtSeconds).atZone(ZoneId.systemDefault()).toLocalDate().format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("es-PE"))) }
                val revised = opportunity.updatedAtSeconds.takeIf { it > opportunity.createdAtSeconds }?.let { Instant.ofEpochSecond(it).atZone(ZoneId.systemDefault()).toLocalDate().format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("es-PE"))) }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (revised == null) "Publicado el $date" else "Actualizado el $revised", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, modifier = Modifier.weight(1f))
                    if (onClick != null) {
                        Text("Ver oportunidad", style = MaterialTheme.typography.labelLarge, color = colors.primary)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
internal fun PublisherMark(opportunity: Opportunity) {
    val isCompany = opportunity.publicBusinessName.isNotBlank()
    val label = opportunity.publicBusinessName.ifBlank { opportunity.organization }.trim()
    val initials = publisherInitials(label)
    val index = (label.hashCode() and Int.MAX_VALUE) % 3
    val colors = listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.tertiaryContainer)
    val foreground = listOf(MaterialTheme.colorScheme.onPrimaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
    Surface(
        modifier = Modifier.padding(end = 10.dp).size(42.dp),
        shape = CircleShape,
        color = colors[index],
    ) {
        if (isCompany) {
            Text(initials, modifier = Modifier.padding(7.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = foreground[index])
        } else {
            Icon(Icons.Rounded.Person, contentDescription = "Persona: $label", modifier = Modifier.padding(10.dp), tint = foreground[index])
        }
    }
}

/** Handles blank labels and decorative characters without exposing a broken avatar. */
