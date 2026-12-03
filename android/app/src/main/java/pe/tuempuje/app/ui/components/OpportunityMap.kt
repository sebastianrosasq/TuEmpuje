package pe.tuempuje.app.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.view.doOnLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.shape.RoundedCornerShape
import java.text.Normalizer
import java.util.Locale

private data class MapZone(val name: String, val latitude: Double, val longitude: Double) {
    // La vista muestra calles del distrito sin inventar un marcador del puesto de trabajo.
    val embedUrl: String get() {
        val west = longitude - 0.014
        val east = longitude + 0.014
        val south = latitude - 0.010
        val north = latitude + 0.010
        val box = String.format(Locale.US, "%.5f,%.5f,%.5f,%.5f", west, south, east, north)
        return "https://www.openstreetmap.org/export/embed.html?bbox=$box&layer=mapnik"
    }
}

private fun mapZone(location: String): MapZone? {
    val normalized = Normalizer.normalize(location.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
    return when {
        "jose luis bustamante" in normalized -> MapZone("José Luis Bustamante y Rivero", -16.431, -71.522)
        "cerro colorado" in normalized -> MapZone("Cerro Colorado", -16.375, -71.575)
        "paucarpata" in normalized -> MapZone("Paucarpata", -16.429, -71.491)
        "yanahuara" in normalized -> MapZone("Yanahuara", -16.388, -71.549)
        "miraflores" in normalized -> MapZone("Miraflores", -16.391, -71.514)
        "cayma" in normalized -> MapZone("Cayma", -16.375, -71.551)
        "cercado" in normalized || "plaza de armas" in normalized -> MapZone("Cercado de Arequipa", -16.399, -71.536)
        else -> null
    }
}

/** Cartografía real de una zona urbana aproximada; no revela ni afirma un punto de encuentro. */
@SuppressLint("SetJavaScriptEnabled") // El visor oficial de OSM necesita JS; no se añade puente nativo.
@Composable
fun OpportunityMap(location: String, modifier: Modifier = Modifier) {
    val zone = remember(location) { mapZone(location) }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.tertiaryContainer,
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Ubicación aproximada", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(location, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            if (zone == null) {
                Text("No hay un distrito reconocible para mostrar el mapa. Usa la búsqueda externa y confirma el punto de encuentro con quien publicó.", style = MaterialTheme.typography.bodySmall)
            } else {
                val context = LocalContext.current
                var failed by remember(zone) { mutableStateOf(false) }
                val webView = remember(zone, context) {
                    WebView(context).apply {
                        setBackgroundColor(AndroidColor.WHITE)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        settings.setGeolocationEnabled(false)
                        settings.loadsImagesAutomatically = true
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = true
                            override fun onPageFinished(view: WebView?, url: String?) {
                                // En WebView el visor oficial recibe alto cero. La atribución se
                                // presenta como una etiqueta nativa, visible y enlazada, sobre el mapa.
                                view?.evaluateJavascript("(function(){document.documentElement.style.height='216px';document.body.style.height='216px';document.getElementById('map').style.height='216px';var s=document.createElement('style');s.textContent='.maplibregl-ctrl-attrib{display:none!important}';document.head.appendChild(s);window.dispatchEvent(new Event('resize'))})()", null)
                            }
                            override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                                if (request?.isForMainFrame == true) failed = true
                            }
                        }
                        doOnLayout { loadUrl(zone.embedUrl) }
                    }
                }
                DisposableEffect(webView) {
                    onDispose {
                        webView.stopLoading()
                        webView.destroy()
                    }
                }
                if (failed) {
                    Text("El mapa no se pudo cargar. Puedes abrir la ubicación en tu aplicación de mapas.", style = MaterialTheme.typography.bodySmall)
                } else {
                    Box(Modifier.fillMaxWidth().height(216.dp).clip(MaterialTheme.shapes.medium)) {
                        AndroidView(factory = { webView }, modifier = Modifier.matchParentSize())
                        Text(
                            "© OpenStreetMap contributors",
                            modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
                                .background(Color.White.copy(alpha = 0.92f), RoundedCornerShape(4.dp))
                                .clickable {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.openstreetmap.org/copyright")))
                                }.padding(horizontal = 5.dp, vertical = 2.dp),
                            color = Color.Black,
                            fontSize = 11.sp,
                        )
                    }
                    Text("Mapa de ${zone.name} · no señala el lugar exacto del trabajo", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
