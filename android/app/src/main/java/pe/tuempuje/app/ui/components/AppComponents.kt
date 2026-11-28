package pe.tuempuje.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pe.tuempuje.app.ui.theme.AppSpacing
import pe.tuempuje.app.ui.LocalAppPreferences
import pe.tuempuje.app.ui.InterfaceStyle
import pe.tuempuje.app.R

/**
 * Translucent material used only by the Impulso interface. The animated scene remains visible
 * through the panel while the layered edge keeps text readable in light and dark palettes.
 */
@Composable
fun Modifier.impulsoGlass(shape: Shape, emphasized: Boolean = false): Modifier {
    val colors = MaterialTheme.colorScheme
    val fill = Brush.linearGradient(
        listOf(
            colors.surface.copy(alpha = if (emphasized) .86f else .76f),
            colors.surfaceContainerHigh.copy(alpha = if (emphasized) .72f else .60f),
            colors.primaryContainer.copy(alpha = if (emphasized) .28f else .16f),
        ),
    )
    val edge = Brush.linearGradient(
        listOf(
            colors.onSurface.copy(alpha = .28f),
            colors.primary.copy(alpha = .46f),
            colors.onSurface.copy(alpha = .10f),
        ),
    )
    return background(fill, shape)
        .border(1.dp, edge, shape)
        .border(0.5.dp, colors.surfaceTint.copy(alpha = .24f), shape)
}

@Composable
fun AppNotice(message: String, modifier: Modifier = Modifier, isError: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.medium,
        color = if (isError) colors.errorContainer else colors.secondaryContainer,
        contentColor = if (isError) colors.onErrorContainer else colors.onSecondaryContainer,
    ) {
        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
            Icon(if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
fun AppLoadingState(message: String) {
    Row(
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }.padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (LocalAppPreferences.current?.showMascot != false) Empu(EmpuMood.LOADING, Modifier.size(52.dp))
        else CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 3.dp)
        Text(message, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun OpportunityLoadingState() {
    val placeholder = MaterialTheme.colorScheme.surfaceVariant
    Column(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite; contentDescription = "Cargando oportunidades" }, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(2) {
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth().clearAndSetSemantics {}) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.width(112.dp).height(20.dp).background(placeholder, RoundedCornerShape(8.dp)))
                    Box(Modifier.fillMaxWidth(.78f).height(24.dp).background(placeholder, RoundedCornerShape(8.dp)))
                    Box(Modifier.fillMaxWidth(.52f).height(14.dp).background(placeholder, RoundedCornerShape(8.dp)))
                    Spacer(Modifier.height(4.dp))
                    Box(Modifier.fillMaxWidth().height(48.dp).background(placeholder, RoundedCornerShape(12.dp)))
                }
            }
        }
    }
}

enum class EmptyIllustration { General, Intro, Search, Posts, Applications, Messages }

@Composable
fun AppEmptyState(title: String, message: String, action: String? = null, illustration: EmptyIllustration = EmptyIllustration.General, showMascot: Boolean = true, onAction: (() -> Unit)? = null) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(AppSpacing.large), verticalArrangement = Arrangement.spacedBy(AppSpacing.small)) {
            val picture = when (illustration) {
                EmptyIllustration.Intro -> R.drawable.ilustracion_explorar
                EmptyIllustration.Search -> R.drawable.ilustracion_sin_resultados
                EmptyIllustration.Applications -> R.drawable.ilustracion_actividad
                EmptyIllustration.Messages -> R.drawable.ilustracion_mensajes
                else -> null
            }
            if (picture != null) {
                val maxHeight = if (LocalConfiguration.current.fontScale >= 1.5f) 104.dp else 144.dp
                BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    val illustrationHeight = minOf(maxWidth / 2.1f, maxHeight)
                    Box(Modifier.fillMaxWidth().height(illustrationHeight)) {
                        Image(
                            painterResource(picture),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (showMascot) EmpuEmptyScout(
                            message = when (illustration) {
                                EmptyIllustration.Search -> "Probemos otra palabra"
                                EmptyIllustration.Posts -> "¿Creamos una oportunidad?"
                                EmptyIllustration.Applications -> "Tu siguiente paso está cerca"
                                EmptyIllustration.Messages -> "Aquí aparecerán tus conversaciones"
                                else -> "Sigamos avanzando"
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            } else if (showMascot && LocalAppPreferences.current?.showMascot != false) {
                Empu(EmpuMood.EMPTY, Modifier.size(96.dp))
            } else EmptyOpportunityIllustration(illustration, Modifier.size(70.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (action != null && onAction != null) TextButton(onClick = onAction) { Text(action) }
        }
    }
}

@Composable
private fun EmptyOpportunityIllustration(kind: EmptyIllustration, modifier: Modifier = Modifier) {
    val paper = MaterialTheme.colorScheme.primaryContainer
    val line = MaterialTheme.colorScheme.onPrimaryContainer
    val accent = MaterialTheme.colorScheme.secondaryContainer
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(accent, topLeft = Offset(.10f * w, .25f * h), size = Size(.72f * w, .58f * h), cornerRadius = CornerRadius(.13f * w))
        drawRoundRect(paper, topLeft = Offset(.24f * w, .12f * h), size = Size(.63f * w, .65f * h), cornerRadius = CornerRadius(.12f * w))
        drawLine(line, Offset(.36f * w, .30f * h), Offset(.73f * w, .30f * h), strokeWidth = .035f * w)
        drawLine(line, Offset(.36f * w, .42f * h), Offset(.66f * w, .42f * h), strokeWidth = .035f * w)
        drawLine(line, Offset(.36f * w, .54f * h), Offset(.58f * w, .54f * h), strokeWidth = .035f * w)
        when (kind) {
            EmptyIllustration.Search -> {
                drawCircle(line, radius = .12f * w, center = Offset(.72f * w, .69f * h), style = Stroke(.035f * w))
                drawLine(line, Offset(.81f * w, .78f * h), Offset(.91f * w, .88f * h), strokeWidth = .04f * w)
            }
            EmptyIllustration.Posts -> {
                drawCircle(accent, radius = .16f * w, center = Offset(.76f * w, .73f * h))
                drawLine(line, Offset(.68f * w, .73f * h), Offset(.84f * w, .73f * h), strokeWidth = .035f * w)
                drawLine(line, Offset(.76f * w, .65f * h), Offset(.76f * w, .81f * h), strokeWidth = .035f * w)
            }
            EmptyIllustration.Applications -> {
                drawCircle(accent, radius = .16f * w, center = Offset(.76f * w, .73f * h))
                drawLine(line, Offset(.68f * w, .73f * h), Offset(.74f * w, .79f * h), strokeWidth = .035f * w)
                drawLine(line, Offset(.74f * w, .79f * h), Offset(.85f * w, .67f * h), strokeWidth = .035f * w)
            }
            EmptyIllustration.Intro, EmptyIllustration.Messages -> Unit
            EmptyIllustration.General -> Unit
        }
    }
}

@Composable
fun AppPrimaryButton(label: String, onClick: () -> Unit, enabled: Boolean = true) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reducedMotion = LocalAppPreferences.current?.reduceMotion == true
    val interfaceStyle = LocalAppPreferences.current?.interfaceStyle ?: InterfaceStyle.IMPULSO
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.985f else 1f,
        animationSpec = if (reducedMotion) tween(0) else spring(stiffness = Spring.StiffnessMedium),
        label = "pulsación",
    )
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaction,
        colors = ButtonDefaults.buttonColors(
            containerColor = when (interfaceStyle) {
                InterfaceStyle.EDITORIAL -> MaterialTheme.colorScheme.primary
                InterfaceStyle.IMPULSO -> MaterialTheme.colorScheme.primary
                InterfaceStyle.PASAPORTE -> MaterialTheme.colorScheme.tertiary
            },
            contentColor = when (interfaceStyle) {
                InterfaceStyle.PASAPORTE -> MaterialTheme.colorScheme.onTertiary
                else -> MaterialTheme.colorScheme.onPrimary
            },
        ),
        shape = when (interfaceStyle) {
            InterfaceStyle.EDITORIAL -> RoundedCornerShape(3.dp)
            InterfaceStyle.IMPULSO -> RoundedCornerShape(18.dp)
            InterfaceStyle.PASAPORTE -> RoundedCornerShape(9.dp)
        },
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = if (interfaceStyle == InterfaceStyle.IMPULSO) 5.dp else 0.dp,
            pressedElevation = if (interfaceStyle == InterfaceStyle.IMPULSO) 1.dp else 0.dp,
        ),
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).graphicsLayer { scaleX = scale; scaleY = scale },
    ) { Text(if (interfaceStyle == InterfaceStyle.EDITORIAL) label.uppercase() else label, fontWeight = FontWeight.Bold) }
}

/** A single hierarchy for every screen: eyebrow, title, supporting copy and optional action. */
@Composable
fun AppSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    eyebrow: String? = null,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val interfaceStyle = LocalAppPreferences.current?.interfaceStyle ?: InterfaceStyle.IMPULSO
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            if (!eyebrow.isNullOrBlank()) when (interfaceStyle) {
                InterfaceStyle.EDITORIAL -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Box(Modifier.width(22.dp).height(4.dp).background(MaterialTheme.colorScheme.primary))
                    Text(eyebrow.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Black)
                }
                InterfaceStyle.IMPULSO -> Text(eyebrow.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                InterfaceStyle.PASAPORTE -> Surface(shape = RoundedCornerShape(3.dp), color = MaterialTheme.colorScheme.tertiaryContainer, border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary)) {
                    Text(eyebrow.uppercase(), modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onTertiaryContainer, fontWeight = FontWeight.Bold)
                }
            }
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (!description.isNullOrBlank()) Text(
                description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (action != null && onAction != null) TextButton(onClick = onAction, modifier = Modifier.heightIn(min = 48.dp)) { Text(action) }
    }
}

@Composable
fun AppMetricPill(label: String, modifier: Modifier = Modifier, emphasized: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val interfaceStyle = LocalAppPreferences.current?.interfaceStyle ?: InterfaceStyle.IMPULSO
    Surface(
        modifier = modifier,
        shape = when (interfaceStyle) {
            InterfaceStyle.EDITORIAL -> RoundedCornerShape(6.dp)
            InterfaceStyle.IMPULSO -> RoundedCornerShape(50)
            InterfaceStyle.PASAPORTE -> RoundedCornerShape(10.dp)
        },
        color = if (emphasized) colors.primaryContainer else colors.surfaceContainerHigh,
        contentColor = if (emphasized) colors.onPrimaryContainer else colors.onSurfaceVariant,
        border = if (emphasized) null else BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Text(label, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}
