package pe.tuempuje.app.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.CalendarContract
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pe.tuempuje.app.data.FirebaseServices
import pe.tuempuje.app.data.InterviewsRepository
import pe.tuempuje.app.domain.model.Interview
import pe.tuempuje.app.domain.model.Opportunity
import pe.tuempuje.app.domain.model.validationError
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

private val interviewZone = ZoneId.of("America/Lima")
private fun interviewDate(value: Interview) = Instant.ofEpochMilli(value.startsAtMillis).atZone(interviewZone)
    .format(DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm", Locale.forLanguageTag("es-PE"))) + " · hora de Perú"
private fun interviewLabel(status: String) = when (status) { "accepted" -> "Aceptada"; "reschedule" -> "Solicita otro horario"; "cancelled" -> "Cancelada"; else -> "Pendiente de respuesta" }

@Composable
internal fun InterviewPanel(services: FirebaseServices, opportunity: Opportunity, applicantId: String, applicationStatus: String?, enabled: Boolean) {
    val uid = services.auth.currentUser?.uid ?: return
    val context = LocalContext.current
    val owner = uid == opportunity.ownerId
    val model: InterviewViewModel = viewModel(key = "interviews/${opportunity.id}/$applicantId/$uid", factory = remember(services, opportunity.id, applicantId) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = InterviewViewModel(InterviewsRepository(services, opportunity.id, applicantId)) as T
        }
    })
    val state by model.state.collectAsStateWithLifecycle()
    var details by rememberSaveable { mutableStateOf(false) }
    var calendarError by remember { mutableStateOf<String?>(null) }
    val current = state.interviews.firstOrNull()
    Column {
        if (current != null) TextButton(onClick = { details = true }) { Text("Agenda · ${interviewLabel(current.status)}") }
        if (owner && applicationStatus in setOf("pending", "reviewing", "shortlisted", "interview")) TextButton(enabled = enabled && !state.busy && !state.loading, onClick = { model.edit(true) }) { Text(if (current == null) "Proponer entrevista" else "Proponer nuevo horario") }
        if (state.error != null && !state.editing && state.responding == null) Text(state.error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }
    if (details && current != null) AlertDialog(onDismissRequest = { if (!state.busy) details = false }, title = { Text("Entrevista · ${interviewLabel(current.status)}") }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(interviewDate(current)); Text("${current.durationMinutes} minutos · ${current.mode}")
            Text(current.place.ifBlank { current.meetingUrl })
            Text("El calendario guarda una copia: actualízala manualmente si cambia o se cancela la entrevista.", style = MaterialTheme.typography.bodySmall)
            if (current.responseNote.isNotBlank()) Text("Disponibilidad propuesta: ${current.responseNote}")
            if (current.status == "accepted" && applicationStatus in setOf("interview", "selected") && current.startsAtMillis > System.currentTimeMillis()) OutlinedButton(onClick = {
                try {
                    context.startActivity(Intent(Intent.ACTION_INSERT).setData(CalendarContract.Events.CONTENT_URI)
                        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, current.startsAtMillis).putExtra(CalendarContract.EXTRA_EVENT_END_TIME, current.startsAtMillis + current.durationMinutes * 60_000L)
                        .putExtra(CalendarContract.Events.TITLE, "Entrevista · ${opportunity.title}")
                        .putExtra(CalendarContract.Events.EVENT_LOCATION, current.place.ifBlank { current.meetingUrl })
                        .putExtra(CalendarContract.Events.DESCRIPTION, "Entrevista coordinada en TuEmpuje. Revisa los mensajes si cambia el horario."))
                    calendarError = null
                } catch (_: ActivityNotFoundException) { calendarError = "No hay una aplicación de calendario disponible" }
                catch (_: SecurityException) { calendarError = "No se pudo abrir el calendario" }
            }) { Text("Añadir a mi calendario") }
            if (!owner && enabled && applicationStatus == "interview" && current.status in setOf("proposed", "accepted") && current.startsAtMillis > System.currentTimeMillis()) {
                if (current.status == "proposed") Button(enabled = !state.busy, onClick = { model.respond(current, true) }) { Text("Aceptar entrevista") }
                OutlinedButton(enabled = !state.busy, onClick = { details = false; model.reschedule(current) }) { Text("Solicitar otro horario") }
            }
            state.interviews.drop(1).forEach { old -> Text("Anterior: ${interviewDate(old)} · ${interviewLabel(old.status)}", style = MaterialTheme.typography.bodySmall) }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }; calendarError?.let { Text(it) }
        }
    }, confirmButton = { TextButton(enabled = !state.busy, onClick = { details = false }) { Text("Cerrar") } })
    if (state.editing) InterviewForm(state.busy, state.error, { model.edit(false) }, model::propose)
    state.responding?.let { invitation ->
        var note by rememberSaveable(invitation.id) { mutableStateOf("") }
        AlertDialog(onDismissRequest = { model.reschedule(null) }, title = { Text("Solicitar otro horario") }, text = {
            Column { Text("Indica cuándo podrías asistir. Quien publica enviará una nueva propuesta."); OutlinedTextField(note, { note = it.take(500) }, label = { Text("Tu disponibilidad") }); state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) } }
        }, confirmButton = { TextButton(enabled = !state.busy && note.trim().length >= 2, onClick = { model.respond(invitation, false, note) }) { Text("Enviar solicitud") } },
            dismissButton = { TextButton(enabled = !state.busy, onClick = { model.reschedule(null) }) { Text("Cancelar") } })
    }
}

@Composable
private fun InterviewForm(busy: Boolean, error: String?, onClose: () -> Unit, onSend: (Interview) -> Unit) {
    val context = LocalContext.current
    val initial = remember { LocalDate.now(interviewZone).plusDays(1).atTime(9, 0).atZone(interviewZone).toInstant().toEpochMilli() }
    var instant by rememberSaveable { mutableLongStateOf(initial) }
    val id = rememberSaveable { UUID.randomUUID().toString() }
    var minutes by rememberSaveable { mutableStateOf("30") }
    var mode by rememberSaveable { mutableStateOf("Presencial") }
    var place by rememberSaveable { mutableStateOf("") }; var link by rememberSaveable { mutableStateOf("") }
    val local = Instant.ofEpochMilli(instant).atZone(interviewZone)
    val value = Interview(id, instant, minutes.toIntOrNull() ?: 0, mode, if (mode == "Presencial") place.trim() else "", if (mode == "Videollamada") link.trim() else "")
    AlertDialog(onDismissRequest = { if (!busy) onClose() }, title = { Text("Proponer entrevista") }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("La otra persona debe aceptar el horario. Si ya existe una propuesta, la nueva la sustituirá y requerirá otra aceptación. Ambas quedarán en el historial.")
            OutlinedButton(enabled = !busy, onClick = {
                DatePickerDialog(context, { _, year, month, day -> instant = LocalDate.of(year, month + 1, day).atTime(local.toLocalTime()).atZone(interviewZone).toInstant().toEpochMilli() }, local.year, local.monthValue - 1, local.dayOfMonth).show()
            }) { Text("Fecha: ${local.toLocalDate()}") }
            OutlinedButton(enabled = !busy, onClick = { TimePickerDialog(context, { _, hour, minute -> instant = local.toLocalDate().atTime(hour, minute).atZone(interviewZone).toInstant().toEpochMilli() }, local.hour, local.minute, true).show() }) { Text("Hora: ${local.toLocalTime()} · Perú") }
            OutlinedTextField(minutes, { minutes = it.filter(Char::isDigit).take(3) }, label = { Text("Duración en minutos") }, enabled = !busy)
            Row { listOf("Presencial", "Videollamada").forEach { option -> FilterChip(mode == option, { mode = option }, enabled = !busy, label = { Text(option) }) } }
            if (mode == "Presencial") OutlinedTextField(place, { place = it.take(200) }, label = { Text("Lugar acordado") }, enabled = !busy)
            else OutlinedTextField(link, { link = it.take(300) }, label = { Text("Enlace HTTPS") }, enabled = !busy)
            value.validationError()?.let { Text(it, style = MaterialTheme.typography.bodySmall) }; error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }, confirmButton = { TextButton(enabled = !busy && value.validationError() == null, onClick = { onSend(value) }) { Text("Enviar propuesta") } },
        dismissButton = { TextButton(enabled = !busy, onClick = onClose) { Text("Cancelar") } })
}
