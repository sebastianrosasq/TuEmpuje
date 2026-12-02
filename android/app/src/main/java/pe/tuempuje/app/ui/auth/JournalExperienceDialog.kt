package pe.tuempuje.app.ui.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pe.tuempuje.app.domain.model.ProfileProposalItem
import pe.tuempuje.app.ui.ProposalCorrectionDialog
import pe.tuempuje.app.ui.proposalDetails
import pe.tuempuje.app.ui.components.*

@Composable
internal fun JournalExperienceDialog(state: JournalExperienceState, model: JournalExperienceViewModel) {
    var editing by remember { mutableStateOf(false) }
    if (state.loading || state.proposal != null) AlertDialog(onDismissRequest = { model.clear() }, title = { Text("De tu experiencia a tu CV") },
        text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (state.loading) { AppLoadingState("Empu organiza lo que hiciste"); TextButton(onClick = model::useManual) { Text("Usar mis textos sin IA") } }
            state.proposal?.let {
                Text(it.value.role, style = MaterialTheme.typography.titleMedium)
                Text(it.proposalDetails())
                Text("Fuente: ${it.evidence.quote}", style = MaterialTheme.typography.bodySmall)
                Text("Revisa las tareas y los resultados. Confirmar un trabajo no certifica cada detalle que añadas.", style = MaterialTheme.typography.bodySmall)
                TextButton(enabled = !state.saving, onClick = { editing = true }) { Text("Corregir antes de guardar") }
            }
            state.error?.let { AppNotice(it, isError = true) }
        } }, confirmButton = { TextButton(enabled = !state.loading && !state.saving && state.proposal != null, onClick = model::save) { Text(if (state.saving) "Guardando…" else "Guardar y añadir al CV") } },
        dismissButton = { TextButton(enabled = !state.saving, onClick = model::clear) { Text("Cancelar") } })
    if (editing) state.proposal?.let { item -> ProposalCorrectionDialog(item, onDismiss = { editing = false }, onSave = {
        model.correct(it as ProfileProposalItem.Work); editing = false
    }) }
}
