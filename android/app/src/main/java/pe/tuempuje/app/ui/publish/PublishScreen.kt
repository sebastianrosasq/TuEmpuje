package pe.tuempuje.app.ui.publish

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import pe.tuempuje.app.presentation.OpportunityViewModel
import pe.tuempuje.app.data.FirebaseServices
import pe.tuempuje.app.ui.components.AppNotice
import pe.tuempuje.app.ui.components.AppPrimaryButton
import pe.tuempuje.app.ui.components.AppLoadingState
import pe.tuempuje.app.ui.components.Empu
import pe.tuempuje.app.ui.components.EmpuAccessory
import pe.tuempuje.app.ui.components.EmpuArrival
import pe.tuempuje.app.ui.components.SharedEmpu
import pe.tuempuje.app.ui.components.EmpuMood
import pe.tuempuje.app.ui.components.stylePanel
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.Instant
import java.time.ZoneOffset
import java.util.Locale

import pe.tuempuje.app.ui.*
import pe.tuempuje.app.ui.explore.*
import pe.tuempuje.app.ui.components.*
import pe.tuempuje.app.ui.detail.*
import pe.tuempuje.app.ui.publish.*
import pe.tuempuje.app.ui.activity.*
import pe.tuempuje.app.ui.candidates.*
import pe.tuempuje.app.ui.profile.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun PublishScreen(services: FirebaseServices?, model: OpportunityViewModel, onBack: () -> Unit, onAccount: () -> Unit, duplicate: pe.tuempuje.app.domain.model.Opportunity? = null, onPublished: () -> Unit) {
    val criteriaModel: RequirementsViewModel = androidx.lifecycle.viewmodel.compose.viewModel(factory = remember(services) {
        object : androidx.lifecycle.ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T =
                RequirementsViewModel(services?.let { pe.tuempuje.app.data.EmpuAssistant(it) }) as T
        }
    })
    val criteria by criteriaModel.state.collectAsStateWithLifecycle()
    val questionsModel: ScreeningQuestionsViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val questions by questionsModel.questions.collectAsStateWithLifecycle()
    var inclusive by rememberSaveable { mutableStateOf(false) }
    var urgent by rememberSaveable { mutableStateOf(false) }
    var cvRequired by rememberSaveable { mutableStateOf(false) }
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var location by rememberSaveable { mutableStateOf("") }
    var payAmount by rememberSaveable { mutableStateOf("") }
    var payUnit by rememberSaveable { mutableStateOf("Por tarea") }
    var duration by rememberSaveable { mutableStateOf("") }
    var selectedDate by rememberSaveable { mutableStateOf<Long?>(null) }
    var applicationDeadline by rememberSaveable { mutableStateOf<Long?>(null) }
    var flexibleDate by rememberSaveable { mutableStateOf(false) }
    var contractType by rememberSaveable { mutableStateOf("Por coordinar") }
    var jornada by rememberSaveable { mutableStateOf("Por coordinar") }
    var minimumEducation by rememberSaveable { mutableStateOf("Por coordinar") }
    var experienceMonths by rememberSaveable { mutableStateOf<Int?>(null) }
    var requirements by rememberSaveable { mutableStateOf("") }
    var vacancies by rememberSaveable { mutableStateOf("1") }
    var category by rememberSaveable { mutableStateOf("Ayudantía") }
    var noExperience by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var workMode by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(description, requirements, noExperience) { criteriaModel.sourceChanged("$description\n$requirements", noExperience == true) }
    val effectiveRequirements = criteria.text.ifBlank { requirements }
    val includeBusiness = model.profileAccountType == "company"
    var pendingTemplate by remember { mutableStateOf<WorkTemplate?>(null) }
    var showError by rememberSaveable { mutableStateOf(false) }
    var step by rememberSaveable { mutableIntStateOf(0) }
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    var confirmPublish by rememberSaveable { mutableStateOf(false) }
    var showCalendar by rememberSaveable { mutableStateOf(false) }
    var choosingDeadline by rememberSaveable { mutableStateOf(false) }
    var showAiInfo by rememberSaveable { mutableStateOf(false) }
    var pendingAiDraft by remember { mutableStateOf<AssistantOpportunity?>(null) }
    var duplicateLoaded by rememberSaveable(duplicate?.id) { mutableStateOf(false) }
    LaunchedEffect(duplicate?.id) {
        val original = duplicate?.takeIf { it.own } ?: return@LaunchedEffect
        if (!duplicateLoaded) {
            inclusive = original.inclusive; urgent = false; cvRequired = original.cvRequired; title = original.title; description = original.description; requirements = original.requirements
            location = original.location; category = original.category; vacancies = original.vacancies.toString()
            noExperience = original.noExperienceRequired; workMode = original.workMode
            contractType = original.contractType; jornada = original.jornada; minimumEducation = original.minimumEducation; experienceMonths = original.experienceMonths
            val payment = duplicatePayment(original.pay)
            payAmount = payment?.first.orEmpty(); payUnit = payment?.second ?: "Por tarea"
            duration = ""; selectedDate = null; flexibleDate = false; applicationDeadline = null
            criteriaModel.reset(); questionsModel.reset()
            original.screeningQuestions.forEach { questionsModel.save(it.copy(id = java.util.UUID.randomUUID().toString())) }
            duplicateLoaded = true
        }
    }
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val today = LocalDate.now()
    val todayMillis = dateAsUtcMillis(today)
    val deadlineTodayMillis = todayInPeruMillis()
    val schedule = workSchedule(selectedDate, duration, flexibleDate)
    val compensation = compensationText(payAmount, payUnit)
    val schedulePrefix = workSchedule(selectedDate, "", flexibleDate)
    val invalidVacancies = vacancies.toIntOrNull() !in 1..99
    val workErrors = listOf(
        title.trim().length !in 3..120,
        description.trim().length !in 10..3000,
        effectiveRequirements.trim().length !in 2..1500 || criteria.pending,
        noExperience == null,
        includeBusiness && model.profileOrganization.trim().length < 2,
    ).count { it }
    val conditionErrors = listOf(
        location.trim().length !in 2..120,
        compensation == null,
        schedule.length !in 2..120 || (selectedDate != null && selectedDate!! < todayMillis),
        invalidVacancies,
        workMode == null,
        applicationDeadline != null && applicationDeadline!! < deadlineTodayMillis,
    ).count { it }
    val invalidCount = if (step == 0) workErrors else conditionErrors
    val hasDraft = inclusive || urgent || cvRequired || contractType != "Por coordinar" || jornada != "Por coordinar" || minimumEducation != "Por coordinar" || experienceMonths != null || listOf(title, description, location, payAmount, duration, requirements).any { it.isNotBlank() } || selectedDate != null || applicationDeadline != null || flexibleDate || vacancies != "1" || category != "Ayudantía" || payUnit != "Por tarea" || noExperience != null || workMode != null

    fun applyTemplate(template: WorkTemplate) {
        title = template.title
        description = template.description
        requirements = template.requirements
        category = template.category
    }

    pendingTemplate?.let { template ->
        AlertDialog(onDismissRequest = { pendingTemplate = null }, title = { Text("¿Usar esta plantilla?") },
            text = { Text("Se reemplazarán el título, las tareas, los requisitos y la categoría que escribiste") },
            confirmButton = { TextButton(onClick = { applyTemplate(template); pendingTemplate = null }) { Text("Usar plantilla") } },
            dismissButton = { TextButton(onClick = { pendingTemplate = null }) { Text("Conservar") } })
    }

    BackHandler(enabled = hasDraft || step > 0) {
        if (step > 0) { step--; showError = false } else confirmDiscard = true
    }
    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            icon = { Empu(EmpuMood.SAD, Modifier.size(112.dp)) },
            title = { Text("¿Descartar esta publicación?") },
            text = { Text("Los datos que ingresaste se perderán") },
            confirmButton = {
                TextButton(onClick = { confirmDiscard = false; onBack() }) { Text("Descartar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDiscard = false }) { Text("Seguir editando") }
            },
        )
    }
    fun applyAssistant(result: AssistantOpportunity) {
        title = result.draft.title; description = result.draft.tasks; requirements = result.draft.requirements
        category = result.category; noExperience = result.noExperience; workMode = result.mode
        location = result.location; payAmount = result.amount; payUnit = result.payUnit
        vacancies = "1"; duration = ""
        flexibleDate = result.dateChoice == "Por coordinar"
        selectedDate = when (result.dateChoice) { "Hoy" -> todayMillis; "Mañana" -> dateAsUtcMillis(today.plusDays(1)); else -> null }
        showError = false; step = 2
        scope.launch { scrollState.animateScrollTo(0) }
    }
    if (showAiInfo) OpportunityAssistantDialog(services, if (model.profileAccountType == "company") model.profileOrganization else "", model.applicationProfile.district, onDismiss = { showAiInfo = false }, onUse = { result ->
        showAiInfo = false
        if (hasDraft) pendingAiDraft = result else applyAssistant(result)
    })
    pendingAiDraft?.let { draft ->
        AlertDialog(onDismissRequest = { pendingAiDraft = null }, title = { Text("¿Usar este borrador?") },
            text = { Text("La publicación creada con Empu reemplazará los datos que ya escribiste") },
            confirmButton = { TextButton(onClick = {
                applyAssistant(draft)
                pendingAiDraft = null
            }) { Text("Usar publicación") } },
            dismissButton = { TextButton(onClick = { pendingAiDraft = null }) { Text("Conservar texto") } })
    }
    if (confirmPublish) {
        AlertDialog(
            onDismissRequest = { if (!model.busy) confirmPublish = false },
            icon = { Empu(EmpuMood.THINKING, Modifier.size(112.dp)) },
            title = { Text("¿Publicar esta oportunidad?") },
            text = { Text("La primera oferta de una cuenta pasa por revisión antes de mostrarse. Consulta su estado en Actividad.") },
            confirmButton = {
                TextButton(enabled = !model.busy, onClick = {
                    model.publish(title, description, location, compensation.orEmpty(), schedule, effectiveRequirements, vacancies.toIntOrNull() ?: 0, category, noExperience == true, workMode.orEmpty(), includeBusiness, applicationDeadline?.let(::deadlineEndMillis), contractType, jornada, minimumEducation, experienceMonths, criteria.items, questions, cvRequired, urgent, inclusive) {
                        inclusive = false; urgent = false; cvRequired = false
                        questionsModel.reset()
                        criteriaModel.reset()
                        title = ""; description = ""; location = ""; payAmount = ""; payUnit = "Por tarea"; duration = ""; selectedDate = null; flexibleDate = false; requirements = ""; vacancies = "1"; category = "Ayudantía"
                        contractType = "Por coordinar"; jornada = "Por coordinar"; minimumEducation = "Por coordinar"; experienceMonths = null
                        noExperience = null; workMode = null; applicationDeadline = null; showError = false; confirmPublish = false; step = 0
                        onPublished()
                    }
                    confirmPublish = false
                }) { Text("Publicar") }
            },
            dismissButton = { TextButton(enabled = !model.busy, onClick = { confirmPublish = false }) { Text("Seguir revisando") } },
        )
    }
    if (showCalendar) {
        val context = LocalContext.current
        val currentConfiguration = LocalConfiguration.current
        val locale = remember { Locale.forLanguageTag("es-PE") }
        val configuration = remember(currentConfiguration, locale) { Configuration(currentConfiguration).apply { setLocale(locale) } }
        val localizedContext = remember(context, configuration) { context.createConfigurationContext(configuration) }
        val minDate = if (choosingDeadline) deadlineTodayMillis else todayMillis
        val selectable = remember(minDate) {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= minDate
                override fun isSelectableYear(year: Int) = year >= Instant.ofEpochMilli(minDate).atOffset(ZoneOffset.UTC).year
            }
        }
        val pickerSelection = if (choosingDeadline) applicationDeadline else selectedDate
        val datePicker = remember(pickerSelection, minDate, choosingDeadline) {
            DatePickerState(locale = locale, initialSelectedDateMillis = pickerSelection?.takeIf { it >= minDate }, selectableDates = selectable)
        }
        CompositionLocalProvider(LocalContext provides localizedContext, LocalConfiguration provides configuration) {
            DatePickerDialog(
                onDismissRequest = { showCalendar = false },
                confirmButton = {
                    TextButton(enabled = datePicker.selectedDateMillis != null, onClick = {
                        if (choosingDeadline) applicationDeadline = datePicker.selectedDateMillis
                        else { selectedDate = datePicker.selectedDateMillis; flexibleDate = false }
                        showCalendar = false
                    }) { Text("Usar fecha") }
                },
                dismissButton = { TextButton(onClick = { showCalendar = false }) { Text("Cancelar") } },
            ) {
                DatePicker(
                    state = datePicker,
                    title = { Text(if (choosingDeadline) "Último día para postular" else "Selecciona una fecha", modifier = Modifier.padding(start = 24.dp, top = 16.dp)) },
                    headline = { Text(datePicker.selectedDateMillis?.let(::displayWorkDate) ?: "Elige un día", modifier = Modifier.padding(start = 24.dp, bottom = 12.dp)) },
                )
            }
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(scrollState).padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.stylePanel(LocalAppPreferences.current?.visualStyle ?: VisualStyle.FLUJO, MaterialTheme.colorScheme.primary).padding(start = 18.dp, end = 6.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Publicar", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text("Cuéntanos qué apoyo necesitas y define las condiciones", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
                if (LocalConfiguration.current.fontScale < 1.3f && LocalAppPreferences.current?.showMascot != false) SharedEmpu(100.dp) { EmpuArrival(if (step == 2) EmpuMood.EXPLAINING else EmpuMood.THINKING, it, accessory = EmpuAccessory.BUSINESS) }
            }
        }
        if (model.userId == null) {
            AppNotice("Inicia sesión para publicar una oportunidad")
            OutlinedButton(onClick = onAccount, modifier = Modifier.fillMaxWidth()) { Text("Ir a mi cuenta") }
        }
        if (duplicate != null) AppNotice("Borrador nuevo: revisa pago y requisitos, y elige fecha y horario. No se copian postulaciones ni conversaciones.")
        model.error?.let { AppNotice(it, isError = true) }
        Text("Paso ${step + 1} de 3 · ${listOf("Trabajo", "Condiciones", "Revisión")[step]}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        LinearProgressIndicator(progress = { (step + 1) / 3f }, modifier = Modifier.fillMaxWidth())
        AnimatedVisibility(visible = showError && invalidCount > 0) {
            AppNotice("Revisa los campos marcados, faltan o necesitan corrección: $invalidCount", isError = true)
        }
        if (step == 0) {
            FormSectionHeading("01", "Trabajo", "Describe el apoyo que necesitas")
            Surface(
                onClick = { showAiInfo = true },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = .42f)),
            ) {
                Row(Modifier.stylePanel(LocalAppPreferences.current?.visualStyle ?: VisualStyle.FLUJO, MaterialTheme.colorScheme.primary).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Empu(EmpuMood.WRITING, Modifier.size(68.dp), accessory = EmpuAccessory.BUSINESS)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Crear con Empu", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Responde lo esencial y recibe una publicación completa para revisar", style = MaterialTheme.typography.bodySmall)
                    }
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                }
            }
            Text("Empezar con una plantilla", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("Úsala como punto de partida y adapta las tareas a lo que necesitas", style = MaterialTheme.typography.bodySmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(workTemplates) { template ->
                    AssistChip(onClick = {
                        if (listOf(title, description, requirements).any { it.isNotBlank() } || category != "Ayudantía") pendingTemplate = template else applyTemplate(template)
                    }, label = { Text(template.label) })
                }
            }
            Text("Tipo de trabajo", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(workInterests) { item ->
                    FilterChip(selected = category == item, onClick = { category = item }, label = { Text(item) })
                }
            }
            DraftField(title, { title = it }, "Título de la oportunidad", "Escribe entre 3 y 120 caracteres", showError, minLength = 3, maxLength = 120)
            DraftField(description, { description = it }, "Tareas a realizar", "Escribe entre 10 y 3000 caracteres", showError, multiline = true, minLength = 10, maxLength = 3000)
            DraftField(requirements, { requirements = it }, "Conocimientos o requisitos", "Escribe entre 2 y 1500 caracteres", showError, multiline = true, minLength = 2, maxLength = 1500)
            Text("¿Necesita experiencia previa?", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = noExperience == true, onClick = { noExperience = true }, label = { Text("No es necesaria") })
                FilterChip(selected = noExperience == false, onClick = { noExperience = false }, label = { Text("Sí es necesaria") })
            }
            if (showError && noExperience == null) Text("Selecciona una opción", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            Text("¿Quién ofrece esta oportunidad?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (model.profileAccountType == "company") {
                Column(Modifier.fillMaxWidth()) {
                    Text(if (model.profileOrganization.isBlank()) "Datos de la empresa" else model.profileOrganization, style = MaterialTheme.typography.bodyLarge)
                    Text("Se mostrarán los datos guardados en tu perfil empresarial", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (includeBusiness && model.profileOrganization.trim().length < 2) Text("Completa el nombre del negocio o desactiva esta opción", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            } else {
                Text("Publicarás como persona, con el nombre de tu cuenta", style = MaterialTheme.typography.bodySmall)
            }
        } else if (step == 1) {
            FormSectionHeading("02", "Condiciones", "Aclara el tiempo, el lugar y la compensación")
            Text("Modalidad de trabajo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Presencial", "Híbrido", "Remoto").forEach { mode ->
                    FilterChip(selected = workMode == mode, onClick = {
                        if (mode == "Remoto" && location.isBlank()) location = "Remoto"
                        else if (mode != "Remoto" && location.equals("Remoto", ignoreCase = true)) location = ""
                        workMode = mode
                    }, label = { Text(mode) })
                }
            }
            if (showError && workMode == null) Text("Selecciona una modalidad", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            DraftField(location, { location = it }, "Ubicación o remoto", "Escribe entre 2 y 120 caracteres", showError, minLength = 2, maxLength = 120)
            OutlinedTextField(
                value = payAmount,
                onValueChange = { payAmount = it.filter { char -> char.isDigit() || char == '.' || char == ',' }.take(9) },
                label = { Text("Monto en soles") },
                prefix = { Text("S/ ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                isError = showError && compensation == null,
                supportingText = if (showError && compensation == null) { { Text("Ingresa un monto desde S/ 1, con hasta dos decimales") } } else null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
            )
            Text("Unidad de compensación", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Por hora", "Por día", "Por tarea", "Por mes").forEach { unit ->
                    FilterChip(selected = payUnit == unit, onClick = { payUnit = unit }, label = { Text(unit) })
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(checked = urgent, onCheckedChange = { urgent = it }); Text("Necesito cubrir esta oportunidad con urgencia") }
            Text("Solo márcala si la necesidad es urgente; no cambia el orden de resultados ni garantiza respuestas", style = MaterialTheme.typography.bodySmall)
            pe.tuempuje.app.ui.components.CompensationReferencePanel(category, payUnit, model.opportunities.toList(), java.time.Instant.now().epochSecond)
            Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(checked = inclusive, onCheckedChange = { inclusive = it }); Text("Oferta inclusiva: podemos coordinar ajustes en el proceso") }
            Text("Describe en la oferta qué facilidades puedes ofrecer. No solicites diagnósticos ni datos médicos; la etiqueta no certifica accesibilidad.", style = MaterialTheme.typography.bodySmall)
            EmploymentFields(contractType, jornada, minimumEducation, experienceMonths, noExperience == true,
                { contractType = it }, { jornada = it }, { minimumEducation = it }, { experienceMonths = it })
            Text("¿Cuándo será?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("Puedes elegir hoy o una fecha futura, o dejar la fecha por coordinar", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FilterChip(selected = selectedDate == todayMillis, onClick = { selectedDate = todayMillis; flexibleDate = false }, label = { Text("Hoy") }) }
                item { FilterChip(selected = selectedDate == dateAsUtcMillis(today.plusDays(1)), onClick = { selectedDate = dateAsUtcMillis(today.plusDays(1)); flexibleDate = false }, label = { Text("Mañana") }) }
                item { FilterChip(selected = flexibleDate, onClick = { selectedDate = null; flexibleDate = true }, label = { Text("Por coordinar") }) }
            }
            OutlinedButton(onClick = { choosingDeadline = false; showCalendar = true }, modifier = Modifier.fillMaxWidth()) {
                Text(selectedDate?.let { "Cambiar fecha · ${displayWorkDate(it)}" } ?: "Elegir una fecha en el calendario")
            }
            if (showError && selectedDate != null && selectedDate!! < todayMillis) Text("Elige una fecha de hoy en adelante", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            DraftField(
                duration, { duration = it }, "Duración u horario",
                if (schedulePrefix.isEmpty()) "Indica una duración u horario o elige una fecha" else "Acorta la duración u horario",
                showError, minLength = if (schedulePrefix.isEmpty()) 2 else 0, maxLength = if (schedulePrefix.isEmpty()) 120 else 117 - schedulePrefix.length,
            )
            Text("4 horas, por las tardes o por coordinar", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("4 horas", "1 día", "Por las tardes").forEach { suggestion ->
                    AssistChip(onClick = { duration = suggestion }, label = { Text(suggestion) })
                }
            }
            Text("Vigencia de la convocatoria", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("Elige el último día para recibir solicitudes, hasta las 11:59 p. m. de Perú. La fecha del trabajo se indica por separado", style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = { choosingDeadline = true; showCalendar = true }, modifier = Modifier.fillMaxWidth()) { Text(applicationDeadline?.let { "Hasta el ${displayWorkDate(it)}" } ?: "Elegir último día") }
            if (applicationDeadline != null) TextButton(onClick = { applicationDeadline = null }) { Text("Usar vigencia de 30 días") }
            if (showError && applicationDeadline != null && applicationDeadline!! < deadlineTodayMillis) Text("Elige un día de hoy en adelante", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(
                value = vacancies,
                onValueChange = { vacancies = it.filter(Char::isDigit).take(2) },
                label = { Text("Número de vacantes") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                isError = showError && invalidVacancies,
                supportingText = if (showError && invalidVacancies) { { Text("Indica entre 1 y 99 vacantes") } } else null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
            )
        } else {
            FormSectionHeading("03", "Revisión", "Comprueba la información antes de publicar")
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    DetailRow("Tipo de trabajo", category)
                    DetailRow("Título", title.trim())
                    DetailRow("Tareas", description.trim())
                    DetailRow("Conocimientos", effectiveRequirements.trim())
                    questions.forEach { DetailRow("Pregunta", it.prompt) }
                    if (inclusive) DetailRow("Inclusión declarada", "Se pueden coordinar ajustes")
                    if (urgent) DetailRow("Prioridad declarada", "Urgente")
                    DetailRow("CV para postular", if (cvRequired) "Solicitado" else "Opcional")
                    DetailRow("Experiencia previa", if (noExperience == true) "No es necesaria" else "Es necesaria")
                    if (includeBusiness) {
                        DetailRow("Negocio", model.profileOrganization)
                        if (model.profileBusinessSector.isNotBlank()) DetailRow("Rubro", model.profileBusinessSector)
                        if (model.profileBusinessDescription.isNotBlank()) DetailRow("Descripción del negocio", model.profileBusinessDescription)
                    }
                    DetailRow("Ubicación", location.trim())
                    DetailRow("Modalidad", workMode.orEmpty())
                    DetailRow("Vinculación", contractType)
                    DetailRow("Jornada", jornada)
                    DetailRow("Educación mínima", minimumEducation)
                    experienceMonths?.takeIf { noExperience != true }?.let { DetailRow("Experiencia requerida", "$it meses") }
                    DetailRow("Compensación", compensation.orEmpty())
                    DetailRow("Fecha y duración", schedule)
                    DetailRow("Postulaciones", applicationDeadline?.let { "Hasta el ${displayWorkDate(it)}" } ?: "Sin fecha límite indicada")
                    DetailRow("Vacantes", vacancies)
                }
            }
            Text("La publicación mostrará el nombre de tu cuenta", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { step = 0; showError = false; scope.launch { scrollState.animateScrollTo(0) } }) { Text("Editar trabajo") }
                OutlinedButton(onClick = { step = 1; showError = false; scope.launch { scrollState.animateScrollTo(0) } }) { Text("Editar condiciones") }
            }
        }
        if (step < 2) {
            AppPrimaryButton("Continuar", enabled = !model.busy, onClick = {
                if (invalidCount == 0) { step++; showError = false } else showError = true
                scope.launch { scrollState.animateScrollTo(0) }
            })
        } else {
            AppPrimaryButton("Publicar oportunidad", enabled = model.userId != null && !model.busy, onClick = {
                if (workErrors > 0 || conditionErrors > 0) {
                    step = if (workErrors > 0) 0 else 1
                    showError = true
                    scope.launch { scrollState.animateScrollTo(0) }
                } else confirmPublish = true
            })
        }
        if (step > 0) TextButton(enabled = !model.busy, onClick = { step--; showError = false; scope.launch { scrollState.animateScrollTo(0) } }) { Text("Paso anterior") }
        if (model.busy) AppLoadingState("Publicando oportunidad")
    }
}
