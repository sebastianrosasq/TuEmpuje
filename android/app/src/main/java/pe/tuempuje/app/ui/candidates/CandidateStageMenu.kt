package pe.tuempuje.app.ui.candidates

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import pe.tuempuje.app.domain.model.canMoveCandidate

@Composable
internal fun CandidateStageMenu(status: String, enabled: Boolean, onChange: (String) -> Unit) {
    val stages = listOf("reviewing" to "En revisión", "shortlisted" to "Preseleccionada", "interview" to "Entrevista", "rejected" to "No seleccionada")
        .filter { canMoveCandidate(status, it.first) }
    if (stages.isEmpty()) return
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, enabled = enabled, modifier = Modifier.fillMaxWidth()) { Text("Cambiar etapa") }
        DropdownMenu(expanded, { expanded = false }) {
            stages.forEach { (value, label) -> DropdownMenuItem(text = { Text(label) }, onClick = { expanded = false; onChange(value) }) }
        }
    }
}
