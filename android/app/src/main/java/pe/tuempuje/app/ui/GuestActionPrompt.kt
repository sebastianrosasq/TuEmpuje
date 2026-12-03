package pe.tuempuje.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pe.tuempuje.app.ui.components.*

@Composable
internal fun GuestActionPrompt(onAccount: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Empu(EmpuMood.THINKING, Modifier.size(112.dp))
            Text("Tu siguiente paso", style = MaterialTheme.typography.headlineSmall)
            Text("Puedes explorar y guardar oportunidades. Crea tu cuenta o inicia sesión para postular y conversar.")
            AppPrimaryButton("Ir a mi cuenta", onAccount)
        }
    }
}
