package pe.tuempuje.app.ui.auth

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pe.tuempuje.app.auth.AccountUiState
import pe.tuempuje.app.auth.AccountViewModel
import pe.tuempuje.app.ui.components.*

@Composable
internal fun EmailVerificationScreen(state: AccountUiState, account: AccountViewModel) {
    Box(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(Modifier.widthIn(max = 480.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Empu(EmpuMood.THINKING, Modifier.size(128.dp))
            Text("Revisa tu correo", style = MaterialTheme.typography.headlineMedium)
            Text("Abre el enlace enviado a ${state.email}. Verificar tu correo protege tu cuenta y te permite publicar y postular.", textAlign = TextAlign.Center)
            state.error?.let { AppNotice(it, isError = true) }
            state.message?.let { AppNotice(it) }
            if (state.loading) CircularProgressIndicator()
            AppPrimaryButton("Ya verifiqué mi correo", enabled = !state.loading, onClick = account::checkEmailVerification)
            OutlinedButton(enabled = !state.loading, onClick = account::resendVerification) { Text("Reenviar enlace") }
            TextButton(enabled = !state.loading, onClick = account::signOut) { Text("Usar otra cuenta") }
        }
    }
}
