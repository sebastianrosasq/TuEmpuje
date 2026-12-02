package pe.tuempuje.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pe.tuempuje.app.data.FirebaseServices
import pe.tuempuje.app.domain.model.inspectResumeQuality
import pe.tuempuje.app.ui.components.*

@Composable
internal fun ResumeQualityPanel(services: FirebaseServices, uid: String, skills: String, experience: String, education: String,
    pdfUri: String?, adult: Boolean, onBusy: (Boolean) -> Unit, onExperience: (String) -> Unit) {
    val context = LocalContext.current
    val model: ResumeQualityViewModel = viewModel(key = "cv-quality/$uid", factory = ResumeQualityFactory(services, uid, context))
    val state by model.state.collectAsStateWithLifecycle()
    var consent by remember(experience) { mutableStateOf(false) }
    LaunchedEffect(pdfUri) { model.inspectPdf(pdfUri) }
    LaunchedEffect(state.loading) { onBusy(state.loading) }
    DisposableEffect(model) { onDispose { model.clear(); onBusy(false) } }
    val issues = remember(skills, experience, education, state.profile, state.pages) { inspectResumeQuality(skills, experience, education, state.pages, state.profile) }
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Antes de compartir tu CV", style = MaterialTheme.typography.titleMedium)
            issues.forEach { issue ->
                Text(issue.title, style = MaterialTheme.typography.titleSmall)
                Text(issue.action, style = MaterialTheme.typography.bodySmall)
            }
            if (issues.isEmpty()) Text("La revisión básica no detectó campos vacíos. Comprueba que los hechos sean correctos y relevantes para esta oportunidad.")
            if (experience.isNotBlank()) {
                Text("Empu puede organizar tu experiencia en puntos sin añadir hechos. La propuesta conserva fragmentos literales, que podrás revisar antes de aplicarla.", style = MaterialTheme.typography.bodySmall)
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(consent, enabled = !state.loading, role = Role.Checkbox, onValueChange = { consent = it }), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(consent, onCheckedChange = null, enabled = !state.loading)
                    Text("Acepto enviar solo el texto de experiencia para esta revisión", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                }
                OutlinedButton(enabled = !state.loading && consent && adult && !services.isLocal, onClick = { model.organize(experience, consent) }, modifier = Modifier.fillMaxWidth()) { Text("Organizar experiencia con citas") }
                if (state.loading) AppLoadingState("Empu selecciona fragmentos de tu experiencia")
                state.error?.let { AppNotice(it, isError = true) }
                if (state.fragments.isNotEmpty()) {
                    Text("Propuesta · cada punto procede de tu texto", style = MaterialTheme.typography.titleSmall)
                    val proposal = state.fragments.joinToString("\n") { "• $it" }
                    Text(proposal)
                    if (state.source != experience) AppNotice("El texto cambió después del análisis. Solicita otra propuesta para evitar reemplazar tus cambios")
                    AppPrimaryButton("Aplicar esta organización", enabled = state.source == experience && !state.loading, onClick = { onExperience(proposal); model.clear() })
                    TextButton(onClick = model::clear) { Text("Conservar mi texto") }
                }
            }
            Text("Esta revisión no certifica tus capacidades ni garantiza selección. Tu CV puede funcionar sin usar IA.", style = MaterialTheme.typography.bodySmall)
        }
    }
}
