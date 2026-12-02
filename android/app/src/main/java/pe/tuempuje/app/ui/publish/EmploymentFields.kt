package pe.tuempuje.app.ui.publish

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import pe.tuempuje.app.domain.model.EmploymentConditions

@Composable
internal fun EmploymentChoice(label: String, value: String, options: List<String>, onValue: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Box {
            OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(value.ifBlank { "Sin indicar" }) }
            DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
                options.forEach { option -> DropdownMenuItem(text = { Text(option.ifBlank { "Cualquiera" }) }, onClick = { onValue(option); expanded = false }) }
            }
        }
    }
}

@Composable
internal fun EmploymentFields(contract: String, schedule: String, education: String, months: Int?,
    noExperience: Boolean, onContract: (String) -> Unit, onSchedule: (String) -> Unit,
    onEducation: (String) -> Unit, onMonths: (Int?) -> Unit) {
    EmploymentChoice("Vinculación o acuerdo", contract, EmploymentConditions.contracts, onContract)
    EmploymentChoice("Jornada", schedule, EmploymentConditions.schedules, onSchedule)
    EmploymentChoice("Educación mínima", education, EmploymentConditions.education, onEducation)
    if (!noExperience) {
        var text by remember(months) { mutableStateOf(months?.toString().orEmpty()) }
        OutlinedTextField(text, { raw ->
            text = raw.filter(Char::isDigit).take(3)
            onMonths(text.toIntOrNull()?.coerceAtMost(600))
        }, label = { Text("Meses de experiencia · opcional") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(),
            supportingText = { Text("Deja vacío si aún no has confirmado este requisito") })
    }
}
