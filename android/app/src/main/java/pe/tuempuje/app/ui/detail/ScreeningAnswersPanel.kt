package pe.tuempuje.app.ui.detail

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import pe.tuempuje.app.domain.model.*

internal class ScreeningAnswersViewModel : ViewModel() {
    private val mutable = MutableStateFlow<Map<String, String>>(emptyMap())
    val answers = mutable.asStateFlow()
    fun answer(id: String, value: String) { mutable.update { it + (id to value.take(500)) } }
    fun snapshot(questions: List<ScreeningQuestion>) = questions.map { ScreeningAnswer(it.id, mutable.value[it.id].orEmpty().trim()) }
    fun reset() { mutable.value = emptyMap() }
}

@Composable
internal fun ScreeningAnswersPanel(questions: List<ScreeningQuestion>, answers: Map<String, String>, onAnswer: (String, String) -> Unit, focusId: String = "", focusRevision: Int = 0) {
    if (questions.isEmpty()) return
    Text("Preguntas de quien publica", style = MaterialTheme.typography.titleMedium)
    questions.forEach { question ->
        val position = remember(question.id) { BringIntoViewRequester() }
        LaunchedEffect(focusRevision) { if (focusRevision > 0 && focusId == question.id) { withFrameNanos { }; position.bringIntoView() } }
        Column(Modifier.fillMaxWidth().bringIntoViewRequester(position), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val value = answers[question.id].orEmpty()
        Text(question.prompt + if (question.required) " · Obligatoria" else " · Opcional")
        if (question.type == ScreeningType.BOOLEAN) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("Sí", "No").forEach { answer ->
                FilterChip(value == answer, { onAnswer(question.id, answer) }, label = { Text(answer) })
            } }
        } else OutlinedTextField(value, { onAnswer(question.id, it) }, label = { Text(if (question.type == ScreeningType.NUMBER) "Número" else "Tu respuesta") }, modifier = Modifier.fillMaxWidth())
        question.answerError(value)?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
        }
    }
}
