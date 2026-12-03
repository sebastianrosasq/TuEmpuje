package pe.tuempuje.app.ui.candidates

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pe.tuempuje.app.domain.model.Candidate
import java.util.Locale

internal val employerTemplates = listOf(
    "Confirmar recepción" to "Gracias por postular. Recibimos tu candidatura y revisaremos la información que compartiste. Podemos coordinar por aquí.",
    "Coordinar horario" to "Nos gustaría conversar sobre la oportunidad. ¿Qué días y horarios tienes disponibles para coordinar una entrevista?",
    "Pedir un proyecto" to "¿Podrías compartir un proyecto o ejemplo de trabajo relacionado con las tareas de esta oportunidad? Puedes explicar qué hiciste y cuál fue tu aporte.",
    "Aclarar disponibilidad" to "Antes de continuar, ¿puedes confirmar tu disponibilidad para el horario y la modalidad indicados en la oportunidad?"
)

@Composable
internal fun EmployerTemplateMenu(enabled: Boolean, onTemplate: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, enabled = enabled, modifier = Modifier.fillMaxWidth()) { Text("Preparar mensaje con plantilla") }
        DropdownMenu(expanded, { expanded = false }) {
            employerTemplates.forEach { (label, text) -> DropdownMenuItem(text = { Text(label) }, onClick = { expanded = false; onTemplate(text) }) }
        }
    }
    Text("La plantilla abre un borrador: se revisa antes de enviar y no cambia la etapa de la candidatura.", style = MaterialTheme.typography.bodySmall)
}

@Composable
internal fun EmployerStats(candidates: List<Candidate>) {
    val delays = candidates.mapNotNull { item ->
        (item.firstEmployerReplyAtSeconds - item.createdAtSeconds).takeIf { item.createdAtSeconds > 0 && item.firstEmployerReplyAtSeconds > 0 && it >= 0 }
    }.sorted()
    val median = if (delays.isEmpty()) null else if (delays.size % 2 == 1) delays[delays.size / 2] else (delays[delays.size / 2 - 1] + delays[delays.size / 2]) / 2
    val response = when { median == null -> "—"; median < 60 -> "< 1 min"; median < 3600 -> "${median / 60} min"; median < 86400 -> String.format(Locale.forLanguageTag("es-PE"), "%.1f h", median / 3600.0); else -> "${median / 86400} días" }
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Tu proceso de selección", style = MaterialTheme.typography.titleSmall)
            Text("${candidates.size} postulaciones · ${candidates.count { it.viewedAtSeconds > 0 }} candidaturas abiertas")
            Text("Primera respuesta de la empresa: $response", style = MaterialTheme.typography.bodyMedium)
            Text(if (median == null) "Se muestra cuando hay fechas de envío y respuesta registradas." else "Mediana entre la postulación y el primer mensaje de la empresa · ${delays.size} registros", style = MaterialTheme.typography.bodySmall)
        }
    }
}
