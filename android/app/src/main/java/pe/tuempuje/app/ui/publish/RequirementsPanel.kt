package pe.tuempuje.app.ui.publish

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pe.tuempuje.app.domain.model.*
import java.util.UUID

internal fun RequirementCategory.label() = when (this) {
    RequirementCategory.SKILL -> "Habilidad"; RequirementCategory.EXPERIENCE -> "Experiencia"
    RequirementCategory.EDUCATION -> "Formación"; RequirementCategory.AVAILABILITY -> "Disponibilidad"
    RequirementCategory.LOCATION -> "Ubicación"; RequirementCategory.DOCUMENT -> "Documento"
}

@Composable
internal fun RequirementsPanel(state: RequirementsUiState, model: RequirementsViewModel) {
    var editing by remember { mutableStateOf<Requirement?>(null) }
    Text("Criterios para evaluar postulaciones", style = MaterialTheme.typography.titleMedium)
    Text("Empu extrae lo que escribiste. Confirma cada criterio; estos datos ayudarán a las personas a preparar su postulación.", style = MaterialTheme.typography.bodySmall)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = model::propose, enabled = !state.loading) { Text(if (state.loading) "Leyendo…" else "Extraer con Empu") }
        TextButton(onClick = { editing = Requirement(UUID.randomUUID().toString(), "") }, enabled = !state.loading && state.items.size < 8) { Text("Añadir") }
    }
    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
    state.items.forEach { item ->
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${if (item.kind == RequirementKind.MUST) "Obligatorio" else "Deseable"} · ${item.category.label()}", style = MaterialTheme.typography.labelLarge)
                Text(item.text)
                if (item.sourceQuote.isNotBlank()) Text("Fuente: «${item.sourceQuote}»", style = MaterialTheme.typography.bodySmall)
                Text(if (item.confirmedByPublisher) "Confirmado por ti" else "Pendiente de tu confirmación", color = MaterialTheme.colorScheme.primary)
                Row {
                    TextButton(onClick = { editing = item }, enabled = !state.loading) { Text("Revisar") }
                    TextButton(onClick = { model.remove(item.id) }, enabled = !state.loading) { Text("Quitar") }
                }
            }
        }
    }
    editing?.let { initial ->
        var text by remember(initial) { mutableStateOf(initial.text) }
        var kind by remember(initial) { mutableStateOf(initial.kind) }
        var category by remember(initial) { mutableStateOf(initial.category) }
        var expected by remember(initial) { mutableStateOf(initial.evidenceExpected) }
        AlertDialog(onDismissRequest = { editing = null }, title = { Text("Confirmar criterio") }, text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(text, { text = it.take(500) }, label = { Text("Requisito") })
                Row { RequirementKind.entries.forEach { value ->
                    FilterChip(kind == value, { kind = value }, label = { Text(if (value == RequirementKind.MUST) "Obligatorio" else "Deseable") })
                } }
                RequirementCategory.entries.forEach { value ->
                    FilterChip(category == value, { category = value }, label = { Text(value.label()) })
                }
                OutlinedTextField(expected, { expected = it.take(500) }, label = { Text("Cómo se puede acreditar (opcional)") })
                Text("Confirmas que este criterio es necesario para el trabajo. No se descartará a nadie automáticamente.", style = MaterialTheme.typography.bodySmall)
            }
        }, confirmButton = { TextButton(enabled = text.trim().length >= 2, onClick = {
            model.save(initial.copy(text = text.trim(), kind = kind, category = category, evidenceExpected = expected.trim(), confirmedByPublisher = true))
            editing = null
        }) { Text("Confirmar") } }, dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancelar") } })
    }
}
