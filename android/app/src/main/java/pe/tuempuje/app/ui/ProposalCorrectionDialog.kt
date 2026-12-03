package pe.tuempuje.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pe.tuempuje.app.domain.model.*

@Composable
internal fun ProposalCorrectionDialog(item: ProfileProposalItem, onDismiss: () -> Unit, onSave: (ProfileProposalItem) -> Unit) {
    var title by remember(item.id) { mutableStateOf(item.proposalTitle()) }
    var organization by remember(item.id) { mutableStateOf(when (item) { is ProfileProposalItem.Work -> item.value.organization; is ProfileProposalItem.Study -> item.value.institution; else -> "" }) }
    var tasks by remember(item.id) { mutableStateOf((item as? ProfileProposalItem.Work)?.value?.tasks?.joinToString("\n").orEmpty()) }
    var start by remember(item.id) { mutableStateOf(when (item) { is ProfileProposalItem.Work -> item.value.start; is ProfileProposalItem.Study -> item.value.start; else -> "" }) }
    var end by remember(item.id) { mutableStateOf(when (item) { is ProfileProposalItem.Work -> item.value.end; is ProfileProposalItem.Study -> item.value.end; else -> "" }) }
    var current by remember(item.id) { mutableStateOf((item as? ProfileProposalItem.Work)?.value?.current == true) }
    var status by remember(item.id) { mutableStateOf((item as? ProfileProposalItem.Study)?.value?.status ?: "Sin indicar") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Corrige con tus datos") },
        text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Los cambios se guardarán como declarados por ti. Conservamos la cita original para distinguir la fuente de tu corrección.")
            OutlinedTextField(title, { title = it.take(if (item is ProfileProposalItem.Ability) 80 else if (item is ProfileProposalItem.Work) 120 else 160) }, label = { Text(when (item) { is ProfileProposalItem.Work -> "Cargo o actividad"; is ProfileProposalItem.Study -> "Programa"; else -> "Habilidad" }) })
            if (item !is ProfileProposalItem.Ability) {
                OutlinedTextField(organization, { organization = it.take(if (item is ProfileProposalItem.Work) 100 else 160) }, label = { Text(if (item is ProfileProposalItem.Study) "Institución" else "Organización · opcional") })
                OutlinedTextField(start, { start = it.take(7) }, label = { Text("Inicio YYYY-MM · opcional") })
                OutlinedTextField(end, { end = it.take(7) }, enabled = !current, label = { Text("Fin YYYY-MM · opcional") })
            }
            if (item is ProfileProposalItem.Work) {
                Row { Checkbox(current, onCheckedChange = { current = it; if (it) end = "" }); Text("Continúo en esta actividad") }
                OutlinedTextField(tasks, { tasks = it.take(4000) }, label = { Text("Tareas · una por línea, hasta ocho") }, minLines = 3)
            }
            if (item is ProfileProposalItem.Study) pe.tuempuje.app.ui.publish.EmploymentChoice("Estado de estudios", status, listOf("Sin indicar", "En curso", "Completado", "Incompleto")) { status = it }
            Text("Cita original: ${item.evidence.quote}", style = MaterialTheme.typography.bodySmall)
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        } },
        confirmButton = { TextButton(onClick = {
            val lines = tasks.lines().map(String::trim).filter(String::isNotBlank)
            error = when {
                title.trim().length < 2 -> "Completa el nombre del dato"
                item !is ProfileProposalItem.Ability && (!validCareerMonth(start) || !validCareerMonth(end) || (start.isNotBlank() && end.isNotBlank() && start > end)) -> "Revisa los meses y el orden de las fechas"
                item is ProfileProposalItem.Study && organization.trim().length < 2 -> "Completa la institución"
                item is ProfileProposalItem.Work && (lines.size > 8 || lines.any { it.length > 500 }) -> "Usa hasta ocho tareas de 500 caracteres"
                else -> null
            }
            if (error == null) onSave(when (item) {
                is ProfileProposalItem.Work -> item.copy(value = item.value.copy(role = title.trim(), organization = organization.trim(), start = start, end = end, current = current, tasks = lines))
                is ProfileProposalItem.Study -> item.copy(value = item.value.copy(program = title.trim(), institution = organization.trim(), start = start, end = end, status = status))
                is ProfileProposalItem.Ability -> item.copy(value = item.value.copy(name = title.trim()))
            })
        }) { Text("Aplicar corrección") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } })
}
