package pe.tuempuje.app.ui.auth

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pe.tuempuje.app.data.FirebaseServices
import pe.tuempuje.app.domain.model.CareerOrigin
import pe.tuempuje.app.ui.components.AppNotice

@Composable
internal fun CareerProfilePanel(services: FirebaseServices, uid: String) {
    val model: CareerProfileViewModel = viewModel(key = "career/$uid", factory = CareerProfileFactory(services, uid))
    val state by model.state.collectAsStateWithLifecycle()
    var expanded by rememberSaveable(uid) { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Experiencias y evidencias", style = MaterialTheme.typography.titleLarge)
        Text("Esta información es privada. Al postular elegirás qué compartir.", style = MaterialTheme.typography.bodySmall)
        if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.error?.let { AppNotice(it, isError = true); TextButton(onClick = model::reload) { Text("Reintentar") } }
        state.profile.experiences.take(if (expanded) 100 else 3).forEach { experience ->
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(experience.role, style = MaterialTheme.typography.titleMedium)
                    if (experience.organization.isNotBlank()) Text(experience.organization)
                    Text(when (experience.origin) {
                        CareerOrigin.DECLARED -> "Declarada por ti"
                        CareerOrigin.CV -> "Importada de tu CV · revisada por ti"
                        CareerOrigin.JOURNAL -> "De tu bitácora"
                        CareerOrigin.CONFIRMED -> "Trabajo completado y confirmado"
                    }, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    if (experience.start.isNotBlank() || experience.end.isNotBlank()) Text("${experience.start.ifBlank { "Inicio sin indicar" }} · ${if (experience.current) "Actualidad" else experience.end.ifBlank { "Fin sin indicar" }}")
                    experience.tasks.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                    if (experience.achievements.isNotEmpty()) Text("Resultados", style = MaterialTheme.typography.labelLarge)
                    experience.achievements.forEach { Text(it) }
                }
            }
        }
        if (state.profile.experiences.size > 3) TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Ver menos experiencias" else "Ver todas las experiencias (${state.profile.experiences.size})") }
        if (!state.loading && state.error == null && state.profile.experiences.isEmpty()) {
            Text("Tus proyectos, trabajos y actividades pueden convertirse en experiencias. Regístralos en Mi impulso o prepara tu perfil con Empu.")
        }
    }
}
