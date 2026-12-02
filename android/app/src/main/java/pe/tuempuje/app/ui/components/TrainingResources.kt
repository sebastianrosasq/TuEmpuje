package pe.tuempuje.app.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext

@Composable
internal fun TrainingResources() {
    val context = LocalContext.current
    var failed by remember { mutableStateOf(false) }
    Text("¿Quieres reforzar esta habilidad?", style = MaterialTheme.typography.labelLarge)
    Text("Que un dato no esté indicado no significa que no puedas hacerlo. Puedes añadir evidencia a tu perfil o explorar capacitación oficial; revisa requisitos y convocatorias en cada sitio.", style = MaterialTheme.typography.bodySmall)
    listOf("Capacíta-T · cursos del MTPE" to "https://capacitacionlaboral.trabajo.gob.pe/cursos/", "Jóvenes Productivos · información oficial" to "https://www.gob.pe/es/jovenes-productivos").forEach { (title,url) ->
        TextButton(onClick = { failed = runCatching { context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url))) }.isFailure }) { Text(title) }
    }
    if (failed) Text("No se encontró un navegador para abrir el recurso")
}
