package pe.tuempuje.app.ui

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.asImageBitmap
import android.content.Intent
import android.net.Uri
import android.content.ActivityNotFoundException
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import pe.tuempuje.app.auth.AccountUiState
import pe.tuempuje.app.data.EmpuAssistant
import pe.tuempuje.app.data.FirebaseServices
import pe.tuempuje.app.profile.ResumePdf
import pe.tuempuje.app.profile.ResumeStyle
import pe.tuempuje.app.profile.ResumeDraft
import pe.tuempuje.app.profile.ResumeDraftStore
import pe.tuempuje.app.profile.readCvForAnalysis
import pe.tuempuje.app.profile.ReferenceResumeTemplates
import pe.tuempuje.app.ui.components.*
import pe.tuempuje.app.domain.model.reviewCvFit
import pe.tuempuje.app.domain.model.CvFitReview

data class CvOpportunityContext(val id: String, val title: String, val requirements: String)

private sealed interface ImportedPdfPreview {
    data object Loading : ImportedPdfPreview
    data class Ready(val bitmap: Bitmap, val pages: Int) : ImportedPdfPreview
    data class Error(val message: String) : ImportedPdfPreview
}

@Composable
fun ResumeAssistantScreen(profile: AccountUiState, services: FirebaseServices, opportunity: CvOpportunityContext? = null, journalEntry: String? = null, onJournalConsumed: () -> Unit = {}, versionId: String? = null, onBack: () -> Unit) {
    val context = LocalContext.current
    val draftStore = remember(context) { ResumeDraftStore(context) }
    val uid = profile.uid.orEmpty()
    val draftScopeId = versionId ?: opportunity?.id
    val initial = remember(uid, draftScopeId) {
        draftStore.load(uid, opportunity?.id, versionId) ?: opportunity?.let { draftStore.load(uid, null)?.copy(goal = it.title) }
            ?: ResumeDraft(goal = opportunity?.title.orEmpty(), skills = profile.skills, experience = profile.experience, education = profile.education, portfolio = profile.portfolio)
    }
    var step by rememberSaveable(uid, draftScopeId) { mutableIntStateOf(0) }
    var style by rememberSaveable(uid, draftScopeId) { mutableStateOf(initial.style.takeIf { value -> ReferenceResumeTemplates.styles.any { it.name == value } } ?: ResumeStyle.CENTRADO.name) }
    var goal by rememberSaveable(uid, draftScopeId) { mutableStateOf(initial.goal) }
    var summary by rememberSaveable(uid, draftScopeId) { mutableStateOf(initial.summary) }
    var skills by rememberSaveable(uid, draftScopeId) { mutableStateOf(initial.skills) }
    var experience by rememberSaveable(uid, draftScopeId) { mutableStateOf(initial.experience) }
    var education by rememberSaveable(uid, draftScopeId) { mutableStateOf(initial.education) }
    var instruction by rememberSaveable(uid, draftScopeId) { mutableStateOf(initial.instruction) }
    var languages by rememberSaveable(uid, draftScopeId) { mutableStateOf(initial.languages) }
    var portfolioLinks by rememberSaveable(uid, draftScopeId) { mutableStateOf(initial.portfolio.ifBlank { profile.portfolio }) }
    var references by rememberSaveable(uid, draftScopeId) { mutableStateOf(initial.references) }
    var photoUri by rememberSaveable(uid, draftScopeId) { mutableStateOf(initial.photoUri) }
    var answers by rememberSaveable(uid, draftScopeId) { mutableStateOf(initial.answers) }
    var questions by rememberSaveable(profile.uid) { mutableStateOf("") }
    var consent by rememberSaveable(profile.uid) { mutableStateOf(false) }
    var adult by rememberSaveable(profile.uid) { mutableStateOf(false) }
    var selectedImport by rememberSaveable(profile.uid, draftScopeId) { mutableStateOf<Uri?>(null) }
    var previewPage by rememberSaveable(profile.uid, draftScopeId) { mutableIntStateOf(0) }
    var documentBusy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var cvImportedMoment by remember { mutableStateOf(false) }
    val empuDirector = LocalEmpuDirector.current
    LaunchedEffect(cvImportedMoment) {
        if (cvImportedMoment) {
            val cue = empuDirector?.request(EmpuPriority.OUTCOME, "cv", 1_100)
            try { delay(1_100) } finally { cvImportedMoment = false; empuDirector?.release(cue) }
        }
    }
    var lastPdf by rememberSaveable(uid, draftScopeId) { mutableStateOf<String?>(null) }
    var exportedDraft by rememberSaveable(uid, draftScopeId) { mutableStateOf<Int?>(null) }
    var confirmExit by remember { mutableStateOf(false) }
    var confirmEmpty by remember { mutableStateOf(false) }
    var confirmCopyToBase by remember { mutableStateOf(false) }
    val assistantViewModel: AssistantViewModel = viewModel(
        key = "resume-assistant-${uid}-${draftScopeId.orEmpty()}",
        factory = remember(services) { AssistantViewModelFactory(EmpuAssistant(services)) },
    )
    val assistantState by assistantViewModel.uiState.collectAsStateWithLifecycle()
    val assistantBusy = assistantState is AssistantUiState.Loading
    val busy = documentBusy || assistantBusy
    val assistantError = (assistantState as? AssistantUiState.Error)?.message
    val suggestion = (((assistantState as? AssistantUiState.Success)?.result as? AssistantResult.Resume)?.suggestion)
    LaunchedEffect(journalEntry) {
        if (journalEntry != null) {
            val combined = listOf(experience.trim(), journalEntry.trim()).filter { it.isNotBlank() }.joinToString("\n\n")
            val existing = experience.trim()
            val entry = journalEntry.trim()
            val alreadyAdded = existing == entry || existing.startsWith("$entry\n\n") || existing.endsWith("\n\n$entry") || existing.contains("\n\n$entry\n\n")
            if (alreadyAdded) { step = 1; message = "Esta experiencia ya está en el borrador. Puedes revisarla o editarla" }
            else if (combined.length <= 2500) { experience = combined; step = 1; message = "Añadimos la experiencia al borrador. Revísala antes de guardar tu CV"; cvImportedMoment = true }
            else { message = "La experiencia no cabe en este borrador. Acorta el texto de experiencia antes de añadirla"; step = 1 }
            onJournalConsumed()
        }
    }
    val scope = rememberCoroutineScope()
    val selectImport = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val retained = runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }.isSuccess
            selectedImport = uri
            previewPage = 0
            error = if (retained) null else "El archivo puede dejar de estar disponible si cierras la aplicación. Puedes continuar o elegirlo otra vez"
        }
    }
    val importedPreview by produceState<ImportedPdfPreview?>(null, selectedImport, previewPage) {
        val uri = selectedImport
        if (uri == null) { value = null; return@produceState }
        value = ImportedPdfPreview.Loading
        value = try {
            withContext(Dispatchers.IO) {
                readCvForAnalysis(context.contentResolver, uri)
                val descriptor = context.contentResolver.openFileDescriptor(uri, "r")
                    ?: throw IllegalArgumentException("No se pudo abrir el PDF")
                descriptor.use { file ->
                    PdfRenderer(file).use { renderer ->
                        require(renderer.pageCount > 0) { "El PDF no contiene páginas" }
                        renderer.openPage(previewPage.coerceIn(0, renderer.pageCount - 1)).use { page ->
                            val width = 600
                            val height = (width.toLong() * page.height / page.width.coerceAtLeast(1)).coerceIn(1, 1600).toInt()
                            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                            try {
                                bitmap.eraseColor(AndroidColor.WHITE)
                                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                ImportedPdfPreview.Ready(bitmap, renderer.pageCount)
                            } catch (error: Exception) { bitmap.recycle(); throw error }
                        }
                    }
                }
            }
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { ImportedPdfPreview.Error((e as? IllegalArgumentException)?.message ?: "No se pudo mostrar este PDF. Elige otro archivo") }
    }
    val currentDraft = ResumeDraft(style, goal, summary, skills, experience, education, instruction, languages, references, photoUri, answers, portfolioLinks)
    val latestDraft by rememberUpdatedState(currentDraft)
    LaunchedEffect(uid, draftScopeId, currentDraft) {
        delay(350)
        if (uid.isNotBlank() && services.auth.currentUser?.uid == uid) draftStore.saveInBackground(uid, opportunity?.id, currentDraft, versionId)
    }
    DisposableEffect(uid, draftScopeId) {
        onDispose {
            if (uid.isNotBlank() && services.auth.currentUser?.uid == uid) draftStore.saveInBackground(uid, opportunity?.id, latestDraft, versionId)
        }
    }
    var pdfProfile by remember { mutableStateOf<AccountUiState?>(null) }
    var pendingPdfDraft by remember { mutableStateOf<ResumeDraft?>(null) }
    val savePdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val selected = pdfProfile
        val exported = pendingPdfDraft
        pdfProfile = null
        pendingPdfDraft = null
        if (uri != null && selected != null && exported != null) scope.launch {
            documentBusy = true
            try {
                withContext(Dispatchers.IO) { ResumePdf.write(context.contentResolver, uri, selected, ResumeStyle.valueOf(exported.style), exported.goal, exported.summary, exported.photoUri.takeIf { it.isNotBlank() }?.let(Uri::parse), exported.languages, exported.references) }
                val retained = runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }.isSuccess
                val remembered = retained && withContext(Dispatchers.IO) { draftStore.savePdfUri(uid, opportunity?.id, uri.toString(), versionId) }
                lastPdf = uri.toString()
                exportedDraft = exported.hashCode()
                message = if (remembered) "CV guardado. Ya puedes abrirlo o elegirlo al postular" else "CV guardado. Si lo adjuntas más tarde, vuelve a elegir el archivo"
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { error = "No se pudo guardar el CV. Inténtalo de nuevo" }
            finally { documentBusy = false }
        }
    }
    val selectPhoto = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val permission = runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }.isSuccess
            if (permission) scope.launch {
                val valid = withContext(Dispatchers.IO) {
                    val image = ReferenceResumeTemplates.photo(context.contentResolver, uri)
                    (image != null).also { image?.recycle() }
                }
                if (valid) { photoUri = uri.toString(); error = null }
                else error = "No se pudo abrir la imagen. Elige otra foto"
            } else error = "No se pudo conservar el acceso a la foto. Elige otra imagen"
        }
    }
    fun back() {
        assistantViewModel.onEvent(AssistantEvent.Clear)
        if (step > 0) step-- else confirmExit = true
    }
    BackHandler { if (!busy) back() }
    if (confirmExit) AlertDialog(onDismissRequest = { confirmExit = false }, title = { Text("¿Salir del creador de CV?") },
        text = { Text("Los cambios que no hayas guardado en este dispositivo se perderán") },
        confirmButton = { TextButton(onClick = onBack) { Text("Salir") } },
        dismissButton = { TextButton(onClick = { confirmExit = false }) { Text("Seguir editando") } })
    if (confirmEmpty) AlertDialog(onDismissRequest = { confirmEmpty = false }, title = { Text("¿Empezar desde cero?") },
        text = { Text("Se limpiarán las habilidades, proyectos y estudios de este borrador. Los datos de tu perfil seguirán guardados") },
        confirmButton = { TextButton(onClick = { skills = ""; experience = ""; education = ""; summary = ""; instruction = ""; languages = ""; references = ""; portfolioLinks = ""; answers = ""; questions = ""; confirmEmpty = false }) { Text("Limpiar borrador") } },
        dismissButton = { TextButton(onClick = { confirmEmpty = false }) { Text("Cancelar") } })
    if (confirmCopyToBase) AlertDialog(
        onDismissRequest = { confirmCopyToBase = false },
        title = { Text("¿Actualizar tu CV base?") },
        text = { Text("Copiarás los textos de esta versión a tu CV general. La versión adaptada para esta oportunidad se conservará por separado.") },
        confirmButton = { TextButton(onClick = {
            scope.launch {
                val existingBase = withContext(Dispatchers.IO) { draftStore.load(uid, null) }
                val baseCopy = currentDraft.copy(goal = existingBase?.goal.orEmpty())
                val saved = withContext(Dispatchers.IO) { draftStore.save(uid, null, baseCopy) }
                message = if (saved) "Actualizamos tu CV base sin modificar esta versión" else "No se pudo actualizar tu CV base"
                confirmCopyToBase = false
            }
        }) { Text("Actualizar CV base") } },
        dismissButton = { TextButton(onClick = { confirmCopyToBase = false }) { Text("Cancelar") } },
    )
    suggestion?.let { draft ->
        AlertDialog(onDismissRequest = { assistantViewModel.onEvent(AssistantEvent.Clear) }, title = { Text("Propuesta de Empu") },
            text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Comprueba que cada dato sea verdadero antes de usarlo")
                if (draft.summary.isNotBlank()) Text("Perfil: ${draft.summary}")
                if (draft.skills.isNotBlank()) Text("Habilidades: ${draft.skills}")
                if (draft.experience.isNotBlank()) Text("Proyectos o experiencia: ${draft.experience}")
                if (draft.education.isNotBlank()) Text("Formación: ${draft.education}")
                if (draft.questions.isNotBlank()) AppNotice(draft.questions)
                if (draft.notice.isNotBlank()) AppNotice(draft.notice)
            } },
            confirmButton = { TextButton(onClick = {
                if (draft.summary.isNotBlank()) summary = draft.summary
                if (draft.skills.isNotBlank()) skills = draft.skills
                if (draft.experience.isNotBlank()) experience = draft.experience
                if (draft.education.isNotBlank()) education = draft.education
                questions = draft.questions
                assistantViewModel.onEvent(AssistantEvent.Clear); step = 2
            }) { Text("Usar y editar") } },
            dismissButton = { TextButton(onClick = { assistantViewModel.onEvent(AssistantEvent.Clear) }) { Text("Descartar") } })
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TextButton(enabled = !busy, onClick = ::back) { Text("Volver") }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(versionId?.let { draftStore.versionName(uid, it) } ?: "Tu CV con Empu", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Paso ${step + 1} de 3", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            if (LocalAppPreferences.current?.showMascot != false) Empu(if (cvImportedMoment) EmpuMood.SUCCESS else if (busy) EmpuMood.LOADING else EmpuMood.REVIEWING_CV, Modifier.size(104.dp), accessory = EmpuAccessory.WORK)
        }
        LinearProgressIndicator(progress = { (step + 1) / 3f }, modifier = Modifier.fillMaxWidth())
        (error ?: assistantError)?.let { AppNotice(it, isError = true) }
        message?.let { AppNotice(it) }
        TextButton(enabled = !busy, onClick = {
            val draft = ResumeDraft(style, goal, summary, skills, experience, education, instruction, languages, references, photoUri, answers, portfolioLinks)
            scope.launch {
                val saved = withContext(Dispatchers.IO) { draftStore.save(uid, opportunity?.id, draft, versionId) }
                if (saved) { message = "Borrador guardado en este dispositivo"; error = null }
                else error = "No se pudo guardar el borrador en este dispositivo"
            }
        }) { Text("Guardar borrador") }
        if (step == 0) {
            Text("Elige un diseño", style = MaterialTheme.typography.titleLarge)
            Text("Desliza para comparar los diseños. Puedes cambiarlo antes de guardar el documento")
            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(if (opportunity == null) "CV base" else "Versión adaptada", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text(if (opportunity == null) "Este es tu documento general. Podrás crear una copia para cada oportunidad sin perderlo." else "Esta copia se asocia a ${opportunity.title}. Tu CV base seguirá intacto.", style = MaterialTheme.typography.bodySmall)
                }
            }
            val example = profile.copy(skills = "Tus habilidades", experience = "Tu experiencia o proyectos", education = "Tus estudios o cursos")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
                items(ReferenceResumeTemplates.styles, key = { it.name }) { option ->
                    ResumeTemplateOption(option, example, selected = style == option.name, modifier = Modifier.width(190.dp)) { style = option.name }
                }
            }
            AppNotice("Las vistas previas muestran la distribución del documento. Puedes cambiar el diseño y añadir una foto antes de guardar")
            Button(onClick = { step = 1 }, modifier = Modifier.fillMaxWidth()) { Text("Continuar") }
        } else if (step == 1) {
            Text("Cuéntame sobre ti", style = MaterialTheme.typography.titleLarge)
            Text("Puedes utilizar lo que ya guardaste en tu perfil y modificarlo para este CV")
            Row(Modifier.fillMaxWidth().toggleable(value = adult, enabled = !busy, role = Role.Checkbox, onValueChange = { adult = it }), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = adult, onCheckedChange = null, enabled = !busy)
                Text("Confirmo que tengo 18 años o más", style = MaterialTheme.typography.bodySmall)
            }
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("¿Ya tienes un CV?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Puedes seleccionar un PDF de hasta 4 MB para que Empu sugiera información. El archivo no se añade a una postulación automáticamente", style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(enabled = !busy, onClick = { selectImport.launch(arrayOf("application/pdf")) }) {
                        Text(if (selectedImport == null) "Elegir PDF" else "Cambiar PDF")
                    }
                    if (selectedImport != null) {
                        when (val preview = importedPreview) {
                            ImportedPdfPreview.Loading, null -> AppLoadingState("Preparando vista previa")
                            is ImportedPdfPreview.Error -> AppNotice(preview.message, isError = true)
                            is ImportedPdfPreview.Ready -> {
                                DisposableEffect(preview.bitmap) { onDispose { preview.bitmap.recycle() } }
                                Text("Vista previa · página " + (previewPage + 1) + " de " + preview.pages, style = MaterialTheme.typography.labelLarge)
                                Image(preview.bitmap.asImageBitmap(), contentDescription = "Página " + (previewPage + 1) + " del CV seleccionado", modifier = Modifier.fillMaxWidth().aspectRatio(preview.bitmap.width.toFloat() / preview.bitmap.height))
                                if (preview.pages > 1) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(enabled = !busy && previewPage > 0, onClick = { previewPage-- }) { Text("Anterior") }
                                    TextButton(enabled = !busy && previewPage + 1 < preview.pages, onClick = { previewPage++ }) { Text("Siguiente") }
                                }
                            }
                        }
                        ResumePdfImportPanel(selectedImport!!, profile, services, adult, opportunity?.requirements.orEmpty(), onBusy = { documentBusy = it }) { draft ->
                            if (draft.summary.isNotBlank()) summary = draft.summary
                            if (draft.skills.isNotBlank()) skills = draft.skills
                            if (draft.experience.isNotBlank()) experience = draft.experience
                            if (draft.education.isNotBlank()) education = draft.education
                            questions = draft.questions
                            message = draft.notice
                        }
                        if (services.isLocal) Text("El análisis necesita conexión al servicio de IA. Puedes continuar manualmente", style = MaterialTheme.typography.bodySmall)
                        TextButton(enabled = !busy, onClick = { selectedImport = null }) { Text("Quitar PDF") }
                    }
                }
            }
            TextButton(onClick = { confirmEmpty = true }, enabled = !busy) { Text("Empezar desde cero") }
            if (opportunity != null) {
                AppNotice("Preparando una versión para: ${opportunity.title}. Revisa el resultado antes de usarlo")
                ResumeFitCard(reviewCvFit(opportunity.title, opportunity.requirements, skills, experience, education))
            }
            if (questions.isNotBlank()) AppNotice(questions)
            if (questions.isNotBlank()) OutlinedTextField(value = answers, onValueChange = { answers = it.take(1200) }, label = { Text("Tus respuestas para Empu") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = goal, onValueChange = { goal = it.take(150) }, label = { Text("Puesto que buscas, opcional") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = skills, onValueChange = { skills = it.take(1500) }, label = { Text("Habilidades") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = experience, onValueChange = { experience = it.take(2500) }, label = { Text("Proyectos o experiencia") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = education, onValueChange = { education = it.take(1500) }, label = { Text("Estudios o cursos") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = languages, onValueChange = { languages = it.take(800) }, label = { Text("Idiomas y nivel, opcional") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = portfolioLinks, onValueChange = { portfolioLinks = it.take(2000) }, label = { Text("Portafolio y enlaces profesionales · opcional") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            CareerDetailsToCvAction(services, uid) { newLanguages, certificates, links ->
                fun merge(previous: String, addition: String) = (previous.lines() + addition.lines()).map(String::trim).filter(String::isNotBlank).distinct().joinToString("\n")
                val mergedLanguages = merge(languages, newLanguages)
                val mergedEducation = merge(education, certificates)
                val mergedLinks = merge(portfolioLinks, links)
                if (mergedLanguages.length > 800 || mergedEducation.length > 1500 || mergedLinks.length > 2000) {
                    error = "Selecciona menos datos o acorta el borrador antes de añadirlos. No se cambió tu contenido"
                    false
                } else {
                    languages = mergedLanguages; education = mergedEducation; portfolioLinks = mergedLinks
                    message = "Añadimos solo los datos seleccionados. Revísalos antes de exportar"
                    true
                }
            }
            OutlinedTextField(value = references, onValueChange = { references = it.take(1000) }, label = { Text("Referencias, opcional") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            OutlinedButton(onClick = { selectPhoto.launch(arrayOf("image/*")) }, enabled = !busy) { Text(if (photoUri.isBlank()) "Añadir foto opcional" else "Cambiar foto") }
            if (photoUri.isNotBlank()) TextButton(onClick = { photoUri = "" }) { Text("Quitar foto") }
            Text("Tu foto se guarda solo en el documento y no se envía a la IA", style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(value = instruction, onValueChange = { instruction = it.take(500) }, label = { Text("¿Qué quieres destacar? Opcional") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            Text("Para sugerir tu CV se envían al servicio de asistencia el puesto, requisitos y los textos que ingreses aquí. Evita DNI, teléfono y correo en esos campos", style = MaterialTheme.typography.bodySmall)
            Row(Modifier.fillMaxWidth().toggleable(value = consent, enabled = !busy, role = Role.Checkbox, onValueChange = { consent = it }), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = consent, onCheckedChange = null, enabled = !busy)
                Text("Acepto enviar estos datos", style = MaterialTheme.typography.bodySmall)
            }
            if (services.isLocal) AppNotice("Empu necesita conexión al servicio de IA. Puedes continuar manualmente")
            if (!consent || !adult || listOf(skills, experience, education).none { it.isNotBlank() }) Text("Para pedir sugerencias, completa al menos un campo y marca las dos casillas", style = MaterialTheme.typography.bodySmall)
            if (busy) AppLoadingState("Empu está preparando sugerencias")
            OutlinedButton(enabled = !busy && consent && adult && !services.isLocal && listOf(skills, experience, education).any { it.isNotBlank() }, onClick = {
                error = null
                assistantViewModel.onEvent(AssistantEvent.DraftResume(goal, skills, experience, education, instruction, opportunity?.requirements.orEmpty(), answers))
            }, modifier = Modifier.fillMaxWidth()) { Text("Pedir sugerencias a Empu") }
            Button(enabled = !busy, onClick = { step = 2 }, modifier = Modifier.fillMaxWidth()) { Text("Continuar sin IA") }
        } else {
            Text("Revisa tu CV", style = MaterialTheme.typography.titleLarge)
            Text("El PDF incluirá el nombre y los datos de contacto de tu perfil. Los cambios hechos aquí no modifican tu perfil")
            OutlinedTextField(value = summary, onValueChange = { summary = it.take(1200) }, label = { Text("Presentación, opcional") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = skills, onValueChange = { skills = it.take(1500) }, label = { Text("Habilidades") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = experience, onValueChange = { experience = it.take(2500) }, label = { Text("Proyectos o experiencia") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = education, onValueChange = { education = it.take(1500) }, label = { Text("Estudios o cursos") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            AppNotice("Diseño: ${ReferenceResumeTemplates.label(ResumeStyle.valueOf(style))} · ${goal.ifBlank { "CV general" }}")
            ResumeQualityPanel(services, uid, skills, experience, education,
                lastPdf?.takeIf { exportedDraft == currentDraft.hashCode() }, adult,
                onBusy = { documentBusy = it }, onExperience = { experience = it })
            Text("Vista previa de la primera página", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            ResumeDocumentPreview(profile.copy(skills = skills, experience = experience, education = education, portfolio = portfolioLinks), ResumeStyle.valueOf(style), goal, summary, photoUri, languages, references)
            if (opportunity != null) OutlinedButton(
                enabled = !busy,
                onClick = { confirmCopyToBase = true },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Actualizar mi CV base con esta versión") }
            if (questions.isNotBlank()) {
                AppNotice(questions)
                OutlinedButton(onClick = { step = 1 }, modifier = Modifier.fillMaxWidth()) { Text("Responder a Empu") }
            }
            Button(enabled = !busy, onClick = {
                error = null; message = null
                pdfProfile = profile.copy(skills = skills, experience = experience, education = education, portfolio = portfolioLinks)
                pendingPdfDraft = currentDraft
                savePdf.launch("TuEmpuje-CV.pdf")
            }, modifier = Modifier.fillMaxWidth()) { Text("Guardar PDF") }
            lastPdf?.let { saved ->
                if (exportedDraft != null && exportedDraft != currentDraft.hashCode()) {
                    AppNotice("Editaste el borrador después de guardar el PDF. Guarda otra copia para incluir los cambios")
                }
                OutlinedButton(onClick = {
                    try { context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(saved), "application/pdf").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)) }
                    catch (_: ActivityNotFoundException) { error = "No hay una aplicación para abrir PDF" }
                    catch (_: SecurityException) { error = "No se pudo abrir el archivo, vuelve a seleccionarlo desde el dispositivo" }
                }, modifier = Modifier.fillMaxWidth()) { Text("Abrir mi CV") }
                Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text(if (opportunity != null) "Volver a la oportunidad" else "Terminar") }
            }
        }
    }
}

@Composable
private fun ResumeFitCard(review: CvFitReview) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Revisión para esta oportunidad", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text("Empu compara solo palabras presentes en tu borrador y los requisitos; no evalúa ni inventa tus capacidades.", style = MaterialTheme.typography.bodySmall)
            if (review.matchedKeywords.isNotEmpty()) Text("Ya mencionas: ${review.matchedKeywords.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            if (review.missingKeywords.isNotEmpty()) Text("Revisa si puedes demostrar: ${review.missingKeywords.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
            review.suggestions.forEach { suggestion -> Text("• $suggestion", style = MaterialTheme.typography.bodySmall) }
        }
    }
}

@Composable
private fun ResumeDocumentPreview(profile: AccountUiState, style: ResumeStyle, goal: String, summary: String, photoUri: String = "", languages: String = "", references: String = "") {
    val context = LocalContext.current
    val bitmap by produceState<android.graphics.Bitmap?>(null, profile, style, goal, summary, photoUri, languages, references) {
        value = withContext(Dispatchers.Default) {
            val photo = ReferenceResumeTemplates.photo(context.contentResolver, photoUri.takeIf { it.isNotBlank() }?.let(Uri::parse))
            try { ReferenceResumeTemplates.preview(profile, style, goal, summary, photo, languages, references) }
            finally { photo?.recycle() }
        }
    }
    Surface(shape = RoundedCornerShape(6.dp), color = androidx.compose.ui.graphics.Color.White,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
        bitmap?.let { Image(it.asImageBitmap(), contentDescription = "Vista previa del CV ${ReferenceResumeTemplates.label(style)}", modifier = Modifier.fillMaxWidth().aspectRatio(595f / 842f)) }
            ?: Box(Modifier.fillMaxWidth().aspectRatio(595f / 842f), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
    }
}

@Composable
private fun ResumeTemplateOption(style: ResumeStyle, profile: AccountUiState, selected: Boolean, modifier: Modifier = Modifier, onSelect: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(onClick = onSelect, shape = MaterialTheme.shapes.large, modifier = modifier,
        color = if (selected) colors.primaryContainer else colors.surface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.primary else colors.outlineVariant)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(ReferenceResumeTemplates.label(style), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                RadioButton(selected = selected, onClick = null)
            }
            ResumeDocumentPreview(profile, style, "Puesto que buscas", "Tu presentación profesional", languages = "Tus idiomas")
        }
    }
}
