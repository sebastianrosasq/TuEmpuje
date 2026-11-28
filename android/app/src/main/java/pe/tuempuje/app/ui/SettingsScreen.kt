package pe.tuempuje.app.ui

import android.content.Intent
import android.provider.Settings
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import pe.tuempuje.app.ui.components.Empu
import pe.tuempuje.app.ui.components.EmpuMood
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.material3.OutlinedButton

@Composable
fun SettingsScreen(preferences: AppPreferences, onTerms: () -> Unit = {}, onBack: () -> Unit) {
    val context = LocalContext.current
    var permissionDenied by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionDenied = !granted
        preferences.updateBackgroundNotifications(granted)
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TextButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
            Text("Volver")
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Personaliza tu espacio", modifier = Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            if (preferences.showMascot) Empu(EmpuMood.HAPPY, Modifier.size(104.dp))
        }
        Text("Elige cómo quieres usar TuEmpuje en este dispositivo", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(vertical = 10.dp)) {
                Text("Interfaz", modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp), style = MaterialTheme.typography.titleLarge)
                Text("Cambia la estructura, las tarjetas, los botones y la forma de recorrer la app", modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                InterfaceStyle.entries.forEach { style ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 68.dp).selectable(selected = preferences.interfaceStyle == style, role = Role.RadioButton, onClick = { preferences.updateInterfaceStyle(style) }).padding(horizontal = 18.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        InterfacePreview(style, Modifier.size(52.dp))
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(style.label, style = MaterialTheme.typography.titleMedium)
                            Text(style.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        RadioButton(selected = preferences.interfaceStyle == style, onClick = null)
                    }
                }
                HorizontalDivider(Modifier.padding(horizontal = 18.dp, vertical = 8.dp))
                Text("Paleta de color", modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp), style = MaterialTheme.typography.titleLarge)
                Text("La paleta se aplica dentro de la interfaz elegida", modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                listOf(VisualStyle.FLUJO, VisualStyle.PRISMA, VisualStyle.HORIZONTE).forEach { style ->
                    val sample = when (style) {
                        VisualStyle.ORIGINAL -> Color(0xFF187F76)
                        VisualStyle.PRISMA -> Color(0xFFA893FF)
                        VisualStyle.PULSO -> Color(0xFF50E3B1)
                        VisualStyle.PETROLEO -> Color(0xFFD28463)
                        VisualStyle.TINTA -> Color(0xFF527CF6)
                        VisualStyle.HORIZONTE -> Color(0xFFFF806B)
                        VisualStyle.FLUJO -> Color(0xFF20B3A0)
                    }
                    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).selectable(selected = preferences.visualStyle == style, role = Role.RadioButton, onClick = { preferences.updateVisualStyle(style) }).padding(horizontal = 18.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Spacer(Modifier.size(26.dp).background(sample, CircleShape))
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(style.label, style = MaterialTheme.typography.titleMedium)
                            Text(style.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        RadioButton(selected = preferences.visualStyle == style, onClick = null)
                    }
                }
                Text("Las tres paletas se adaptan al modo claro u oscuro. El fondo animado usa la paleta activa", modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(vertical = 10.dp)) {
                Text("Apariencia", modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp), style = MaterialTheme.typography.titleLarge)
                listOf(
                    DisplayMode.SYSTEM to "Igual que el dispositivo",
                    DisplayMode.LIGHT to "Claro",
                    DisplayMode.DARK to "Oscuro",
                ).forEach { (mode, label) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .selectable(selected = preferences.displayMode == mode, role = Role.RadioButton, onClick = { preferences.updateDisplayMode(mode) })
                            .padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        RadioButton(selected = preferences.displayMode == mode, onClick = null)
                    }
                }
            }
        }
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Accesibilidad", style = MaterialTheme.typography.titleLarge)
                Text("El tamaño del texto sigue la configuración de tu teléfono", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS)) } }, modifier = Modifier.fillMaxWidth()) { Text("Ajustar pantalla del dispositivo") }
            }
        }
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Privacidad", style = MaterialTheme.typography.titleLarge)
                Text("Tu documento, celular y correo de la cuenta son privados. Antes de postular revisa tu perfil y el contenido de cualquier CV que adjuntes", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(onClick = onTerms, modifier = Modifier.fillMaxWidth()) { Text("Términos y servicios") }
            }
        }
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Notificaciones", style = MaterialTheme.typography.titleLarge)
                PreferenceSwitch("Avisos de actividad", "Recibe novedades de tus conversaciones y postulaciones", preferences.backgroundNotifications) { enabled ->
                    if (!enabled) { permissionDenied = false; preferences.updateBackgroundNotifications(false) }
                    else if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    else { permissionDenied = false; preferences.updateBackgroundNotifications(true) }
                }
                if (preferences.backgroundNotifications) {
                    PreferenceSwitch("Mensajes", "Novedades en tus conversaciones", preferences.notifyMessages, preferences::updateNotifyMessages)
                    PreferenceSwitch("Postulaciones", "Cambios y nuevas postulaciones", preferences.notifyStatuses, preferences::updateNotifyStatuses)
                    PreferenceSwitch("Búsquedas guardadas", "Nuevas oportunidades que coincidan con tus filtros guardados", preferences.notifySavedSearches, preferences::updateNotifySavedSearches)
                    Text("Frecuencia de revisión", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(30 to "Cada 30 min", 60 to "Cada hora").forEach { (minutes, label) ->
                            FilterChip(selected = preferences.notificationMinutes == minutes, onClick = { preferences.updateNotificationMinutes(minutes) }, label = { Text(label) })
                        }
                    }
                    if (!preferences.notifyMessages && !preferences.notifyStatuses && !preferences.notifySavedSearches) Text("Elige al menos un tipo de aviso", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("Las revisiones requieren conexión y pueden demorarse por el ahorro de batería. La primera revisión establece una referencia", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (permissionDenied || (preferences.backgroundNotifications && !androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled())) {
                    Text("Activa las notificaciones en los ajustes del teléfono para recibir avisos", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    OutlinedButton(onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)) } }) { Text("Abrir ajustes de notificaciones") }
                }
            }
        }
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Experiencia", style = MaterialTheme.typography.titleLarge)
                PreferenceSwitch("Fondo animado", "Ondas en movimiento con los colores de tu estilo", preferences.animatedBackground, preferences::updateAnimatedBackground)
                if (preferences.animatedBackground && preferences.reduceMotion) Text("El fondo queda estático porque está activada la opción Reducir movimiento", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                HorizontalDivider()
                PreferenceSwitch("Mostrar a Empu", "Mostrar la mascota en la interfaz", preferences.showMascot, preferences::updateShowMascot)
                if (preferences.showMascot) {
                    PreferenceSwitch("Acciones ambientales", "Empu camina, observa y reacciona cuando una pantalla queda vacía", preferences.empuAmbientActions, preferences::updateEmpuAmbientActions)
                    PreferenceSwitch("Sugerencias de Empu", "Muestra una ayuda breve y contextual sin interrumpir tu tarea", preferences.empuSuggestions, preferences::updateEmpuSuggestions)
                }
                HorizontalDivider()
                PreferenceSwitch("Reducir movimiento", "Simplificar el movimiento decorativo y las transiciones", preferences.reduceMotion, preferences::updateReduceMotion)
            }
        }
        Text("Estos ajustes se guardan en el dispositivo, tus guardados se separan por cuenta", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun InterfacePreview(style: InterfaceStyle, modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val surface = MaterialTheme.colorScheme.surfaceContainerHigh
    Canvas(modifier) {
        drawRoundRect(surface, cornerRadius = androidx.compose.ui.geometry.CornerRadius(10.dp.toPx()))
        when (style) {
            InterfaceStyle.EDITORIAL -> {
                drawRect(primary, Offset(7.dp.toPx(), 8.dp.toPx()), Size(5.dp.toPx(), 35.dp.toPx()))
                drawRect(primary, Offset(17.dp.toPx(), 10.dp.toPx()), Size(26.dp.toPx(), 6.dp.toPx()))
                repeat(3) { i -> drawLine(primary.copy(alpha = .55f), Offset(17.dp.toPx(), (25 + i * 7).dp.toPx()), Offset((42 - i * 3).dp.toPx(), (25 + i * 7).dp.toPx()), 2.dp.toPx()) }
            }
            InterfaceStyle.IMPULSO -> {
                drawRoundRect(primary.copy(alpha = .25f), Offset(6.dp.toPx(), 7.dp.toPx()), Size(40.dp.toPx(), 20.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()))
                drawRoundRect(primary.copy(alpha = .55f), Offset(6.dp.toPx(), 32.dp.toPx()), Size(18.dp.toPx(), 13.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(6.dp.toPx()))
                drawRoundRect(primary.copy(alpha = .35f), Offset(28.dp.toPx(), 32.dp.toPx()), Size(18.dp.toPx(), 13.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(6.dp.toPx()))
            }
            InterfaceStyle.PASAPORTE -> {
                drawLine(primary.copy(alpha = .7f), Offset(11.dp.toPx(), 8.dp.toPx()), Offset(11.dp.toPx(), 44.dp.toPx()), 2.dp.toPx())
                repeat(3) { i ->
                    val y = (9 + i * 14).dp.toPx()
                    drawCircle(primary, 3.dp.toPx(), Offset(11.dp.toPx(), y))
                    drawRoundRect(primary.copy(alpha = .18f), Offset(18.dp.toPx(), y - 5.dp.toPx()), Size(28.dp.toPx(), 10.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()), style = Stroke(1.dp.toPx()))
                }
            }
        }
    }
}

@Composable
private fun PreferenceSwitch(title: String, description: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}
