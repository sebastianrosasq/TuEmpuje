package pe.tuempuje.app.domain.model

enum class ScreeningType { BOOLEAN, NUMBER, TEXT }
data class ScreeningQuestion(val id: String, val prompt: String, val type: ScreeningType = ScreeningType.BOOLEAN,
    val required: Boolean = true, val eliminatory: Boolean = false, val expectedAnswer: String = "")
data class ScreeningAnswer(val questionId: String, val value: String)

fun ScreeningQuestion.validationError(): String? = when {
    !id.matches(Regex("[A-Za-z0-9_-]{1,80}")) || prompt.trim().length !in 3..180 -> "Escribe una pregunta de 3 a 180 caracteres"
    !eliminatory && expectedAnswer.isNotEmpty() -> "La respuesta esperada solo se usa en condiciones de filtro"
    eliminatory && type == ScreeningType.BOOLEAN && expectedAnswer !in listOf("Sí", "No") -> "Indica la respuesta necesaria"
    eliminatory && type == ScreeningType.NUMBER && (expectedAnswer.takeIf { it.matches(Regex("[0-9]{1,6}(\\.[0-9]{1,6})?")) }?.toDoubleOrNull()?.let { it.isFinite() && it in 0.0..100000.0 } != true) -> "Indica el mínimo necesario entre 0 y 100000"
    type == ScreeningType.TEXT && expectedAnswer.isNotEmpty() -> "Las respuestas de texto se revisan manualmente"
    else -> null
}

fun ScreeningQuestion.answerError(value: String): String? = when {
    value.isBlank() -> if (required) "Responde esta pregunta" else null
    value.length > 500 -> "Usa hasta 500 caracteres"
    type == ScreeningType.BOOLEAN && value !in listOf("Sí", "No") -> "Elige Sí o No"
    type == ScreeningType.NUMBER && value.takeIf { it.matches(Regex("[0-9]{1,6}(\\.[0-9]{1,6})?")) }?.toDoubleOrNull()?.let { it.isFinite() && it in 0.0..100000.0 } != true -> "Escribe un número entre 0 y 100000"
    else -> null
}

fun ScreeningQuestion.needsReview(value: String): Boolean = eliminatory && value.isNotBlank() && when (type) {
    ScreeningType.BOOLEAN -> value != expectedAnswer
    ScreeningType.NUMBER -> (value.toDoubleOrNull() ?: 0.0) < (expectedAnswer.toDoubleOrNull() ?: 0.0)
    ScreeningType.TEXT -> true
}
