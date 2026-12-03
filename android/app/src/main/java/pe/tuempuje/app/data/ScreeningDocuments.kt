package pe.tuempuje.app.data

import pe.tuempuje.app.domain.model.*

internal fun ScreeningQuestion.fields(): Map<String, Any> = mapOf("id" to id, "prompt" to prompt, "type" to type.name,
    "required" to required, "eliminatory" to eliminatory, "expectedAnswer" to expectedAnswer)

internal fun screeningQuestions(value: Any?): List<ScreeningQuestion> = (value as? List<*>)?.mapNotNull { item ->
    val row = item as? Map<*, *> ?: return@mapNotNull null
    val type = ScreeningType.entries.firstOrNull { it.name == row["type"] } ?: return@mapNotNull null
    ScreeningQuestion(row["id"] as? String ?: "", row["prompt"] as? String ?: "", type,
        row["required"] as? Boolean ?: true, row["eliminatory"] as? Boolean ?: false, row["expectedAnswer"] as? String ?: "")
        .takeIf { it.validationError() == null }
} ?: emptyList()

internal fun screeningAnswers(value: Any?): List<ScreeningAnswer> = (value as? List<*>)?.mapNotNull { item ->
    val row = item as? Map<*, *> ?: return@mapNotNull null
    ScreeningAnswer(row["questionId"] as? String ?: return@mapNotNull null, row["value"] as? String ?: "")
} ?: emptyList()
