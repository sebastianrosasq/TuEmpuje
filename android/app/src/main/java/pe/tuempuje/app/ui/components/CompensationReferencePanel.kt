package pe.tuempuje.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pe.tuempuje.app.domain.model.*
import java.math.BigDecimal
import java.math.RoundingMode

@Composable
internal fun CompensationReferencePanel(category: String, unit: String, offers: List<Opportunity>, now: Long) {
    val sample = remember(category, unit, offers, now) { compensationReference(category, unit, offers, now) } ?: return
    fun money(value: BigDecimal) = "S/ ${value.setScale(2, RoundingMode.HALF_UP).toPlainString()}"
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Referencia de ofertas consultadas", style = MaterialTheme.typography.titleMedium)
            Text("Mediana ${money(sample.median)} · ${sample.unit.lowercase()}", style = MaterialTheme.typography.bodyLarge)
            Text("${sample.count} ofertas de ${sample.publishers} publicadores · $category. Rango ${money(sample.minimum)}–${money(sample.maximum)}", style = MaterialTheme.typography.bodySmall)
            Text("Muestra de ofertas vigentes cargadas en TuEmpuje; no es una estadística del mercado ni una recomendación salarial. Las tareas, horas y condiciones pueden ser distintas.", style = MaterialTheme.typography.bodySmall)
        }
    }
}
