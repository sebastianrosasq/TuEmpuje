package pe.tuempuje.app.ui.explore

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pe.tuempuje.app.ui.components.EmpuAccessory
import pe.tuempuje.app.ui.components.EmpuHeroMoment
import pe.tuempuje.app.ui.components.BrandMark
import pe.tuempuje.app.ui.components.stylePanel
import pe.tuempuje.app.ui.components.impulsoGlass

import pe.tuempuje.app.ui.*
import pe.tuempuje.app.ui.explore.*
import pe.tuempuje.app.ui.components.*
import pe.tuempuje.app.ui.detail.*
import pe.tuempuje.app.ui.publish.*
import pe.tuempuje.app.ui.activity.*
import pe.tuempuje.app.ui.candidates.*
import pe.tuempuje.app.ui.profile.*

@Composable
internal fun BrandHeader(onSaved: () -> Unit, showEmpu: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) { BrandMark(Modifier.size(24.dp).semantics { contentDescription = "Símbolo de TuEmpuje" }) }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("TuEmpuje", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Oportunidades que conectan", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (showEmpu && LocalAppPreferences.current?.showMascot != false && LocalConfiguration.current.fontScale < 1.3f) {
            Empu(EmpuMood.HAPPY, Modifier.size(72.dp))
        }
        IconButton(onClick = onSaved) { Icon(Icons.Rounded.BookmarkBorder, contentDescription = "Oportunidades guardadas") }
    }
}

@Composable
internal fun Hero() {
    val preferences = LocalAppPreferences.current
    val interfaceStyle = preferences?.interfaceStyle ?: InterfaceStyle.IMPULSO
    val accessory = if (preferences?.purpose == "employer") EmpuAccessory.BUSINESS else EmpuAccessory.WORK
    val heroShape = when (interfaceStyle) {
            InterfaceStyle.EDITORIAL -> RoundedCornerShape(12.dp)
            InterfaceStyle.IMPULSO -> MaterialTheme.shapes.extraLarge
            InterfaceStyle.PASAPORTE -> RoundedCornerShape(18.dp)
        }
    Surface(
        modifier = Modifier.fillMaxWidth().then(if (interfaceStyle == InterfaceStyle.IMPULSO) Modifier.impulsoGlass(heroShape, emphasized = true) else Modifier),
        shape = heroShape,
        color = when (interfaceStyle) {
            InterfaceStyle.EDITORIAL -> MaterialTheme.colorScheme.surfaceContainerLowest
            InterfaceStyle.IMPULSO -> Color.Transparent
            InterfaceStyle.PASAPORTE -> MaterialTheme.colorScheme.surface
        },
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        border = if (interfaceStyle == InterfaceStyle.IMPULSO) null else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = .22f)),
    ) {
        val colors = MaterialTheme.colorScheme
        when (interfaceStyle) {
            InterfaceStyle.EDITORIAL -> Row(
                Modifier.stylePanel(preferences?.visualStyle ?: VisualStyle.FLUJO, colors.primary)
                    .padding(start = 20.dp, end = 6.dp, top = 18.dp, bottom = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("TU PRIMER", style = MaterialTheme.typography.headlineSmall, color = colors.onSurface)
                    Text("TRABAJO,", style = MaterialTheme.typography.headlineMedium, color = colors.onSurface)
                    Surface(color = colors.primary, shape = RoundedCornerShape(2.dp)) {
                        Text("MÁS CERCA.", modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp), style = MaterialTheme.typography.headlineSmall, color = colors.onPrimary)
                    }
                    Spacer(Modifier.height(5.dp))
                    Text("OPORTUNIDADES REALES PARA EMPEZAR", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                }
                if (LocalConfiguration.current.fontScale < 1.3f && preferences?.showMascot != false) EmpuHeroMoment(
                    if (preferences?.purpose == "employer") "Hagamos que tu aviso destaque" else "Empecemos con lo que ya sabes",
                    Modifier.width(124.dp).height(142.dp), accessory,
                )
            }
            InterfaceStyle.IMPULSO -> Row(
                Modifier.stylePanel(preferences?.visualStyle ?: VisualStyle.FLUJO, colors.primary)
                    .padding(start = 20.dp, end = 7.dp, top = 17.dp, bottom = 17.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Oportunidades hoy para", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = colors.onPrimaryContainer)
                    Text("impulsar tu carrera", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = colors.primary)
                    Text("Encuentra una experiencia y conviértela en evidencia profesional.", style = MaterialTheme.typography.bodyMedium, color = colors.onPrimaryContainer)
                }
                if (LocalConfiguration.current.fontScale < 1.3f && preferences?.showMascot != false) EmpuHeroMoment(
                    if (preferences?.purpose == "employer") "Puedo ayudarte a publicar mejor" else "Busquemos por lo que ya sabes hacer",
                    Modifier.width(134.dp).height(144.dp), accessory,
                )
            }
            InterfaceStyle.PASAPORTE -> Column(
                Modifier.stylePanel(preferences?.visualStyle ?: VisualStyle.FLUJO, colors.primary).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Surface(shape = RoundedCornerShape(4.dp), border = androidx.compose.foundation.BorderStroke(1.5.dp, colors.tertiary), color = Color.Transparent) {
                            Text("PASAPORTE LABORAL", modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = colors.tertiary)
                        }
                        Spacer(Modifier.height(9.dp))
                        Text("Tu entrada al mundo laboral", style = MaterialTheme.typography.headlineSmall, color = colors.onSurface)
                    }
                    if (LocalConfiguration.current.fontScale < 1.3f && preferences?.showMascot != false) EmpuHeroMoment(
                        "Tu primera experiencia también cuenta",
                        Modifier.width(118.dp).height(132.dp), accessory,
                    )
                }
                HorizontalDivider(color = colors.outlineVariant)
                Text("PRIMER EMPLEO  ·  TRABAJOS CORTOS  ·  EXPERIENCIA REAL", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
            }
        }
    }
}
