package pe.tuempuje.app.ui.auth

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import pe.tuempuje.app.data.FirebaseServices
import pe.tuempuje.app.data.ReportsViewModel
import pe.tuempuje.app.data.ReportsViewModelFactory
import pe.tuempuje.app.BuildConfig
import pe.tuempuje.app.R
import pe.tuempuje.app.ui.components.AppEmptyState
import pe.tuempuje.app.ui.components.AppLoadingState
import pe.tuempuje.app.ui.components.AppNotice

@Composable
internal fun MyReportsScreen(uid: String, services: FirebaseServices, onBack: () -> Unit) {
    val factory = remember(uid, services) { ReportsViewModelFactory(services.reportsRepository, uid, BuildConfig.CONVERSATION_REPORTS_ENABLED) }
    val model: ReportsViewModel = viewModel(key = "reports/$uid", factory = factory)
    val state by model.state.collectAsStateWithLifecycle()
    DisposableEffect(model) { model.retry(); onDispose { model.stop() } }
    BackHandler(onBack = onBack)
    val allReports = (state.reports + state.conversationReports).sortedByDescending { it.createdAt }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TextButton(onClick = onBack) { Text("Volver") }
        Text("Mis reportes", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Consulta el estado de los reportes que enviaste", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (state.loading || state.conversationLoading) AppLoadingState("Cargando reportes")
        if (state.error || state.conversationError) {
            AppNotice("No se pudieron cargar todos tus reportes. Revisa tu conexión e inténtalo otra vez", isError = true)
            OutlinedButton(onClick = { model.retry() }) { Text("Reintentar") }
        }
        if (!state.loading && !state.conversationLoading && allReports.isEmpty() && !state.error && !state.conversationError) {
            Image(painter = painterResource(R.drawable.reports_empty), contentDescription = null,
                modifier = Modifier.align(Alignment.CenterHorizontally).fillMaxWidth(.75f).heightIn(max = 210.dp))
            AppEmptyState("Aún no tienes reportes", "Si una oportunidad o conversación parece sospechosa, puedes reportarla desde la aplicación")
        } else {
            allReports.forEach { report ->
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(report.title.ifBlank { "Oportunidad reportada" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(report.reason, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(when {
                            report.status != "resolved" -> "Pendiente de revisión"
                            report.resolution == "removed" -> "Revisado · publicación retirada"
                            report.resolution == "kept" -> "Revisado · publicación mantenida"
                            else -> "Revisado"
                        }, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                        Text(report.details, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
