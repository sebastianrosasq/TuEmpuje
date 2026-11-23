package pe.tuempuje.app.ui.components

import android.view.ViewGroup
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions

/** Mapa aproximado por distrito: las oportunidades no solicitan una dirección privada. */
@Composable
fun OpportunityMap(location: String, modifier: Modifier = Modifier) {
    val normalized = location.lowercase()
    val point = when {
        "cayma" in normalized -> LatLng(-16.3550, -71.5473)
        "yanahuara" in normalized -> LatLng(-16.3872, -71.5400)
        "cerro colorado" in normalized -> LatLng(-16.3488, -71.5713)
        "paucarpata" in normalized -> LatLng(-16.4213, -71.5030)
        "josé luis" in normalized || "jose luis" in normalized -> LatLng(-16.4294, -71.5360)
        else -> LatLng(-16.3989, -71.5350) // Arequipa, ubicación aproximada
    }
    AndroidView(
        modifier = modifier.fillMaxWidth().height(180.dp),
        factory = { context -> MapView(context).apply {
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            onCreate(null)
            getMapAsync { map ->
                map.uiSettings.isMapToolbarEnabled = false
                map.uiSettings.isZoomControlsEnabled = false
                map.addMarker(MarkerOptions().position(point).title("Zona aproximada"))
                map.moveCamera(CameraUpdateFactory.newLatLngZoom(point, 12.5f))
            }
            onResume()
        } },
    )
}
