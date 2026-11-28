package pe.tuempuje.app.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pe.tuempuje.app.ui.InterfaceStyle
import pe.tuempuje.app.ui.LocalAppPreferences
import pe.tuempuje.app.ui.VisualStyle
import pe.tuempuje.app.ui.components.stylePanel
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape

@Composable
internal fun ProfileActionTile(title: String, description: String, icon: ImageVector, enabled: Boolean = true, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val interfaceStyle = LocalAppPreferences.current?.interfaceStyle ?: InterfaceStyle.IMPULSO
    Surface(onClick = onClick, enabled = enabled, shape = when (interfaceStyle) {
        InterfaceStyle.EDITORIAL -> RoundedCornerShape(6.dp)
        InterfaceStyle.IMPULSO -> MaterialTheme.shapes.large
        InterfaceStyle.PASAPORTE -> RoundedCornerShape(12.dp)
    }, border = BorderStroke(if (interfaceStyle == InterfaceStyle.EDITORIAL) 2.dp else 1.dp, if (interfaceStyle == InterfaceStyle.PASAPORTE) colors.primary.copy(alpha = .5f) else colors.outlineVariant),
        color = if (interfaceStyle == InterfaceStyle.IMPULSO) colors.surfaceContainerHigh else colors.surface, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.stylePanel(LocalAppPreferences.current?.visualStyle ?: VisualStyle.FLUJO, colors.primary).padding(16.dp).heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(44.dp).background(colors.primaryContainer, MaterialTheme.shapes.medium), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = colors.onPrimaryContainer)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(description, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
internal fun ProfileMenuRow(title: String, description: String, icon: ImageVector, enabled: Boolean = true, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val interfaceStyle = LocalAppPreferences.current?.interfaceStyle ?: InterfaceStyle.IMPULSO
    Surface(onClick = onClick, enabled = enabled, color = if (interfaceStyle == InterfaceStyle.PASAPORTE) colors.surface else colors.surfaceContainerLow, shape = when (interfaceStyle) {
        InterfaceStyle.EDITORIAL -> RoundedCornerShape(4.dp)
        InterfaceStyle.IMPULSO -> MaterialTheme.shapes.medium
        InterfaceStyle.PASAPORTE -> RoundedCornerShape(10.dp)
    }, border = if (interfaceStyle == InterfaceStyle.EDITORIAL) BorderStroke(1.5.dp, colors.outline) else null, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.stylePanel(LocalAppPreferences.current?.visualStyle ?: VisualStyle.FLUJO, colors.primary).padding(horizontal = 14.dp, vertical = 11.dp).heightIn(min = 58.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(42.dp).background(colors.primaryContainer, MaterialTheme.shapes.medium), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = colors.onPrimaryContainer, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(description, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            Surface(shape = MaterialTheme.shapes.small, color = colors.surfaceContainerHigh) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.padding(8.dp).size(17.dp))
            }
        }
    }
}
