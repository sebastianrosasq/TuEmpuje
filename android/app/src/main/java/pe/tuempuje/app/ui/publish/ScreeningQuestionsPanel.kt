package pe.tuempuje.app.ui.publish

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import pe.tuempuje.app.domain.model.*
import java.util.UUID

internal class ScreeningQuestionsViewModel(private val saved: androidx.lifecycle.SavedStateHandle) : ViewModel() {
    private val mutable = MutableStateFlow(runCatching {
        com.google.gson.Gson().fromJson<List<ScreeningQuestion>>(saved.get<String>("questionsJson") ?: "[]", object : com.google.gson.reflect.TypeToken<List<ScreeningQuestion>>() {}.type)
            .filter { it.validationError() == null }.take(3)
    }.getOrDefault(emptyList()))
    private fun persist() { saved["questionsJson"] = com.google.gson.Gson().toJson(mutable.value) }
    val questions = mutable.asStateFlow()
    fun save(question: ScreeningQuestion) {
        if (question.validationError() != null) return
        mutable.value = if (mutable.value.any { it.id == question.id }) mutable.value.map { if (it.id == question.id) question else it }
            else (mutable.value + question).take(3)
        persist()
    }
    fun remove(id: String) { mutable.value = mutable.value.filterNot { it.id == id }; persist() }
    fun reset() { mutable.value = emptyList(); persist() }
}

@Composable
internal fun ScreeningQuestionsPanel(model: ScreeningQuestionsViewModel, questions: List<ScreeningQuestion>) {
    var editing by remember { mutableStateOf<ScreeningQuestion?>(null) }
    Text("Preguntas para postular · ${questions.size}/3", style = MaterialTheme.typography.titleMedium)
    Text("Pregunta solo lo necesario para el trabajo. Evita datos personales sensibles. Los filtros separan respuestas para revisión; tú decides.", style = MaterialTheme.typography.bodySmall)
    questions.forEach { question ->
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text(question.prompt)
                Text(if (question.eliminatory) "Condición para revisar" else if (question.required) "Respuesta obligatoria" else "Opcional", style = MaterialTheme.typography.labelMedium)
                Row {
                    TextButton(onClick = { editing = question }) { Text("Editar") }
                    TextButton(onClick = { model.remove(question.id) }) { Text("Quitar") }
                }
            }
        }
    }
    if (questions.size < 3) {
        TextButton(onClick = { editing = ScreeningQuestion(UUID.randomUUID().toString(), "") }) { Text("Añadir pregunta") }
        TextButton(onClick = { editing = ScreeningQuestion(UUID.randomUUID().toString(), "¿Tienes disponibilidad los sábados?") }) { Text("Usar disponibilidad los sábados") }
    }
    editing?.let { initial ->
        var prompt by remember(initial) { mutableStateOf(initial.prompt) }
        var type by remember(initial) { mutableStateOf(initial.type) }
        var required by remember(initial) { mutableStateOf(initial.required) }
        var eliminatory by remember(initial) { mutableStateOf(initial.eliminatory) }
        var expected by remember(initial) { mutableStateOf(initial.expectedAnswer) }
        val value = initial.copy(prompt = prompt.trim(), type = type, required = required, eliminatory = eliminatory,
            expectedAnswer = if (!eliminatory || type == ScreeningType.TEXT) "" else expected.trim())
        AlertDialog(onDismissRequest = { editing = null }, title = { Text("Pregunta de filtro") }, text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(prompt, { prompt = it.take(180) }, label = { Text("Pregunta") })
                ScreeningType.entries.forEach { option -> FilterChip(type == option, { type = option; expected = "" }, label = { Text(when (option) {
                    ScreeningType.BOOLEAN -> "Sí / No"; ScreeningType.NUMBER -> "Número"; ScreeningType.TEXT -> "Texto breve"
                }) }) }
                Row { Checkbox(required, { required = it }); Text("Respuesta obligatoria", Modifier.padding(top = 12.dp)) }
                Row { Checkbox(eliminatory, { eliminatory = it; expected = "" }); Text("Condición de filtro", Modifier.padding(top = 12.dp)) }
                if (eliminatory && type == ScreeningType.BOOLEAN) Row { listOf("Sí", "No").forEach { answer -> FilterChip(expected == answer, { expected = answer }, label = { Text(answer) }) } }
                if (eliminatory && type == ScreeningType.NUMBER) OutlinedTextField(expected, { expected = it.take(12) }, label = { Text("Valor mínimo necesario") })
                if (eliminatory && type == ScreeningType.TEXT) Text("La empresa revisará esta condición manualmente.")
                value.validationError()?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
        }, confirmButton = { TextButton(enabled = value.validationError() == null, onClick = { model.save(value); editing = null }) { Text("Guardar") } },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancelar") } })
    }
}
