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
import pe.tuempuje.app.ui.components.*

@Composable
internal fun CompanyVerificationPanel(services: FirebaseServices, uid: String) {
    val model: CompanyVerificationViewModel = viewModel(key = "company-request/$uid", factory = CompanyVerificationFactory(services, uid, true))
    val state by model.state.collectAsStateWithLifecycle()
    var kind by rememberSaveable(uid) { mutableStateOf("ruc") }
    var value by rememberSaveable(uid) { mutableStateOf("") }
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Verificación de empresa", style = MaterialTheme.typography.titleMedium)
            when (state.status) {
                "approved" -> Text("Revisión aprobada. La insignia identifica la empresa revisada; no garantiza las condiciones de cada oferta.")
                "pending" -> Text("Tu solicitud está pendiente de revisión. El RUC o dominio no se muestran públicamente.")
                else -> {
                    Text("Solicita una revisión con RUC o con el dominio de tu correo corporativo. Completar el formato no verifica la empresa automáticamente.")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(kind == "ruc", { kind = "ruc"; value = "" }, label = { Text("RUC") })
                        FilterChip(kind == "domain", { kind = "domain"; value = "" }, label = { Text("Dominio") })
                    }
                    OutlinedTextField(value, { value = it.take(if (kind == "ruc") 11 else 253) }, enabled = !state.busy,
                        label = { Text(if (kind == "ruc") "RUC · 11 dígitos" else "empresa.com") }, modifier = Modifier.fillMaxWidth())
                    AppPrimaryButton("Solicitar revisión", onClick = { model.submit(kind, value) }, enabled = !state.busy)
                }
            }
            state.error?.let { AppNotice(it, isError = true) }
        }
    }
}

@Composable
internal fun VerifiedCompanyBadge(services: FirebaseServices, uid: String, organization: String) {
    val model: CompanyVerificationViewModel = viewModel(key = "company-public/$uid", factory = CompanyVerificationFactory(services, uid, false))
    val state by model.state.collectAsStateWithLifecycle()
    if (state.status == "approved" && state.organization == organization && organization.isNotBlank()) {
        Text("Empresa verificada · revisión del equipo", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
    }
}
