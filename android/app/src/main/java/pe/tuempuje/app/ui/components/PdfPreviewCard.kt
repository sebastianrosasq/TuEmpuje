package pe.tuempuje.app.ui.components

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.util.concurrent.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private sealed interface PdfPageState {
    data object Loading : PdfPageState
    data class Ready(val bitmap: Bitmap, val pages: Int) : PdfPageState
    data class Error(val message: String) : PdfPageState
}

/** In-app PDF confirmation so the user never has to leave the application before sharing a CV. */
@Composable
fun PdfPreviewCard(uri: Uri, modifier: Modifier = Modifier) {
    val resolver = LocalContext.current.contentResolver
    var pageIndex by remember(uri) { mutableIntStateOf(0) }
    val state by produceState<PdfPageState>(PdfPageState.Loading, uri, pageIndex) {
        value = PdfPageState.Loading
        value = try {
            withContext(Dispatchers.IO) {
                val descriptor = resolver.openFileDescriptor(uri, "r") ?: error("No se pudo abrir el PDF")
                descriptor.use { file ->
                    PdfRenderer(file).use { renderer ->
                        require(renderer.pageCount > 0) { "El PDF no contiene páginas" }
                        val safePage = pageIndex.coerceIn(0, renderer.pageCount - 1)
                        renderer.openPage(safePage).use { page ->
                            val width = 560
                            val height = (width.toLong() * page.height / page.width.coerceAtLeast(1)).coerceIn(1, 1400).toInt()
                            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                            bitmap.eraseColor(Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            PdfPageState.Ready(bitmap, renderer.pageCount)
                        }
                    }
                }
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            PdfPageState.Error("No se pudo mostrar la vista previa. Vuelve a elegir el PDF")
        }
    }
    Surface(modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            when (val current = state) {
                PdfPageState.Loading -> AppLoadingState("Preparando vista previa")
                is PdfPageState.Error -> AppNotice(current.message, isError = true)
                is PdfPageState.Ready -> {
                    Image(
                        bitmap = current.bitmap.asImageBitmap(),
                        contentDescription = "Vista previa de la página ${pageIndex + 1} del CV",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp),
                    )
                    if (current.pages > 1) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(enabled = pageIndex > 0, onClick = { pageIndex-- }) { Text("Anterior") }
                        Text("${pageIndex + 1} de ${current.pages}", style = MaterialTheme.typography.labelMedium)
                        TextButton(enabled = pageIndex < current.pages - 1, onClick = { pageIndex++ }) { Text("Siguiente") }
                    }
                }
            }
        }
    }
}
