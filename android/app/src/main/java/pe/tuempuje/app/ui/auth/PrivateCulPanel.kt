package pe.tuempuje.app.ui.auth

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import pe.tuempuje.app.data.*
import pe.tuempuje.app.ui.components.PdfPreviewCard

internal data class CulState(val current: PrivateCul? = null, val selection: SelectedCul? = null, val limit: Int = 700_000, val loading: Boolean = true, val busy: Boolean = false, val preview: Uri? = null, val error: String? = null)
internal class PrivateCulViewModel(private val repo: PrivateCulRepository): ViewModel() {
    private val mutable = MutableStateFlow(CulState()); val state = mutable.asStateFlow()
    private var observation: kotlinx.coroutines.Job? = null
    init { reload() }
    fun reload() { observation?.cancel(); observation = viewModelScope.launch {
        try { val limit = repo.limit(); repo.observe().collect { current -> mutable.value = state.value.copy(current = current, limit = limit, loading = false, error = null) } }
        catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (_: Exception) { mutable.value = state.value.copy(loading = false, error = "No se pudo consultar tu CUL. Comprueba la conexión") }
    } }
    private fun operation(block: suspend () -> Unit) { if (state.value.busy) return; mutable.value = state.value.copy(busy = true, error = null)
        viewModelScope.launch { try { block() }
        catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (e: Exception) { mutable.value = state.value.copy(error = (e as? IllegalArgumentException)?.message ?: "No se confirmó la operación. Actualiza el documento antes de reintentar") }
        finally { mutable.value = state.value.copy(busy = false) } }
    }
    fun select(uri: Uri) = operation { val selected = repo.select(uri, state.value.limit); mutable.value = state.value.copy(selection = selected, preview = selected.uri) }
    fun discard() { if (!state.value.busy) mutable.value = state.value.copy(selection = null, preview = null) }
    fun save() { val selected = state.value.selection ?: return; operation { repo.save(selected,state.value.limit); mutable.value = state.value.copy(selection = null, preview = null) } }
    fun remove() = operation { repo.remove(); mutable.value = state.value.copy(preview = null, selection = null) }
    fun preview() = operation { mutable.value = state.value.copy(preview = repo.preview()) }
}
@Composable
internal fun PrivateCulPanel(services: FirebaseServices, uid: String) {
    val context = LocalContext.current
    val factory = remember(services,uid) { object:ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST") override fun <T:ViewModel> create(modelClass:Class<T>):T = PrivateCulViewModel(PrivateCulRepository(services,uid,context.applicationContext)) as T
    } }
    val vm:PrivateCulViewModel = viewModel(key="cul/$uid",factory=factory)
    val state by vm.state.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) vm.select(uri) }
    var consent by remember(state.selection?.uri) { mutableStateOf(false) }
    var confirmRemove by remember { mutableStateOf(false) }
    var linkError by remember { mutableStateOf(false) }
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Text("Mi Certificado Único Laboral",style=MaterialTheme.typography.titleMedium)
            Text("Opcional y privado. No se envía a Empu ni a una empresa. TuEmpuje no valida el contenido y tenerlo no cambia tu valoración ni tu posición al postular.",style=MaterialTheme.typography.bodySmall)
            TextButton(onClick={ linkError = runCatching { context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://www.gob.pe/47089-obtener-tu-certificado-"))) }.isFailure }) { Text("Cómo obtener el CUL en el MTPE") }
            if (linkError) Text("No se pudo abrir el enlace. Intenta con un navegador")
            Text("PDF de hasta ${if(state.limit>700_000) "5 MB" else "700 kB"}",style=MaterialTheme.typography.labelLarge)
            if (state.loading || state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            state.current?.let { current ->
                Text("${current.name} · ${(current.size+999)/1000} kB · ${if(current.ready) "Guardado solo para ti" else "Guardado incompleto: quítalo y vuelve a elegir el archivo"}")
                if (current.ready) OutlinedButton(enabled=!state.busy,onClick=vm::preview) { Text("Ver mi documento") }
                TextButton(enabled=!state.busy,onClick={confirmRemove=true}) { Text("Quitar documento") }
            }
            if (state.current==null && state.selection==null) OutlinedButton(enabled=!state.busy && !state.loading,onClick={picker.launch(arrayOf("application/pdf"))}) { Text("Elegir CUL en PDF") }
            state.preview?.let { PdfPreviewCard(it) }
            if (state.selection!=null && state.current==null) {
                Text("Revisa el documento antes de guardarlo. Puede contener datos personales y antecedentes; guardarlo es una decisión tuya.",style=MaterialTheme.typography.bodySmall)
                Row { Checkbox(checked=consent,onCheckedChange={consent=it},enabled=!state.busy); Text("Quiero guardar este PDF privado") }
                Button(enabled=consent && !state.busy,onClick=vm::save) { Text("Confirmar y guardar") }
                TextButton(enabled=!state.busy,onClick=vm::discard) { Text("Descartar selección") }
            }
            state.error?.let { Text(it,color=MaterialTheme.colorScheme.error); TextButton(onClick=vm::reload,enabled=!state.busy) { Text("Actualizar estado") } }
        }
    }
    if(confirmRemove) AlertDialog(onDismissRequest={confirmRemove=false},title={Text("¿Quitar tu CUL?")},text={Text("Se eliminará el archivo privado guardado en TuEmpuje. El original de tu dispositivo se conserva.")},confirmButton={TextButton(onClick={confirmRemove=false;vm.remove()}) {Text("Quitar")}},dismissButton={TextButton(onClick={confirmRemove=false}) {Text("Conservar")}})
}
