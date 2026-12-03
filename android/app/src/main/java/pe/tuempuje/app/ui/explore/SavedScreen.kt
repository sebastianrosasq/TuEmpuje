package pe.tuempuje.app.ui.explore

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pe.tuempuje.app.presentation.OpportunityViewModel
import pe.tuempuje.app.ui.components.AppEmptyState
import pe.tuempuje.app.ui.components.AppNotice
import pe.tuempuje.app.ui.components.AppLoadingState
import pe.tuempuje.app.ui.components.EmptyIllustration

import pe.tuempuje.app.ui.*
import pe.tuempuje.app.ui.explore.*
import pe.tuempuje.app.ui.components.*
import pe.tuempuje.app.ui.detail.*
import pe.tuempuje.app.ui.publish.*
import pe.tuempuje.app.ui.activity.*
import pe.tuempuje.app.ui.candidates.*
import pe.tuempuje.app.ui.profile.*

@Composable
internal fun SavedScreen(model: OpportunityViewModel, onBack: () -> Unit, onExplore: () -> Unit, open: (String) -> Unit) {
    val preferences = LocalAppPreferences.current
    val reduceMotion = preferences?.reduceMotion == true
    val saved = preferences?.savedItems.orEmpty()
    LazyColumn(contentPadding = PaddingValues(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { TextButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null); Text("Volver") } }
        item { Text("Tus guardados", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold) }
        item { Text("Las oportunidades que marcas se guardan en este dispositivo", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        preferences?.savedError?.let { message -> item { AppNotice(message, isError = true) } }
        if (saved.isNotEmpty() && (model.feedFromCache || saved.any { model.find(it.id) == null })) {
            item { AppNotice("Algunas oportunidades son copias guardadas, su disponibilidad necesita conexión para confirmarse") }
        }
        if (preferences?.savedLoading == true) item { AppLoadingState("Cargando guardados") }
        if (saved.isEmpty() && preferences?.savedError == null && preferences?.savedLoading != true) {
            item { AppEmptyState("Aún no tienes guardados", "Marca una oportunidad para encontrarla aquí", "Explorar oportunidades", EmptyIllustration.Search, onAction = onExplore) }
        }
        items(saved, key = { it.id }) { item ->
            val current = model.find(item.id)
            val opportunity = current ?: item.asOpportunity()
            if (opportunity != null) {
                OpportunityCard(opportunity, modifier = if (reduceMotion) Modifier else Modifier.animateItem(), availabilityConfirmed = current != null && !model.feedFromCache, onClick = if (current != null) ({ open(item.id) }) else null)
            } else {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
                    Column(Modifier.fillMaxWidth().padding(18.dp)) {
                        Text("Oportunidad guardada", style = MaterialTheme.typography.titleMedium)
                        Text("Conéctate para recuperar sus detalles", style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = { preferences?.removeSaved(item.id) }) { Text("Quitar de guardados") }
                    }
                }
            }
        }
    }
}
