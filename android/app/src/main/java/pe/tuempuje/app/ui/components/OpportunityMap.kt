package pe.tuempuje.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Representación local de zona aproximada: no usa GPS, Maps SDK ni direcciones privadas. */
@Composable
fun OpportunityMap(location: String, modifier: Modifier = Modifier) {
    val zone = approximateZone(location)
    val road = MaterialTheme.colorScheme.outline.copy(alpha = .27f)
    val accent = MaterialTheme.colorScheme.primary.copy(alpha = .25f)
    val pin = MaterialTheme.colorScheme.primary
    val landmark = MaterialTheme.colorScheme.outline.copy(alpha = .25f)
    Surface(modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = .55f)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Place, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.size(8.dp))
                Column {
                    Text("Zona aproximada", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text(zone.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
            }
            Canvas(Modifier.fillMaxWidth().height(112.dp).clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surface.copy(alpha = .62f))) {
                drawRoundRect(accent, Offset(size.width * .04f, size.height * .15f), Size(size.width * .92f, size.height * .70f), CornerRadius(26f, 26f))
                drawLine(road, Offset(0f, size.height * .33f), Offset(size.width, size.height * .69f), 7f)
                drawLine(road, Offset(size.width * .16f, 0f), Offset(size.width * .68f, size.height), 5f)
                drawCircle(pin.copy(alpha = .22f), radius = 20f, center = Offset(size.width * zone.x, size.height * zone.y))
                drawCircle(pin, radius = 11f, center = Offset(size.width * zone.x, size.height * zone.y))
                drawCircle(Color.White.copy(alpha = .88f), radius = 4f, center = Offset(size.width * zone.x, size.height * zone.y))
                drawCircle(landmark, radius = 16f, center = Offset(size.width * .82f, size.height * .23f), style = Stroke(3f))
            }
            Text("Referencia: ${zone.reference}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private data class ApproximateZone(val label: String, val reference: String, val x: Float, val y: Float)

private fun approximateZone(location: String): ApproximateZone = when {
    "cayma" in location.lowercase() -> ApproximateZone("Cayma, Arequipa", "entorno urbano del distrito", .56f, .34f)
    "yanahuara" in location.lowercase() -> ApproximateZone("Yanahuara, Arequipa", "entorno urbano del distrito", .48f, .42f)
    "cerro colorado" in location.lowercase() -> ApproximateZone("Cerro Colorado, Arequipa", "entorno urbano del distrito", .34f, .29f)
    "paucarpata" in location.lowercase() -> ApproximateZone("Paucarpata, Arequipa", "entorno urbano del distrito", .70f, .69f)
    "josé luis" in location.lowercase() || "jose luis" in location.lowercase() -> ApproximateZone("José Luis Bustamante y Rivero", "entorno urbano del distrito", .61f, .74f)
    else -> ApproximateZone(location.ifBlank { "Ubicación por confirmar" }, "confirma el lugar con quien publicó", .52f, .53f)
}
