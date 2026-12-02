package pe.tuempuje.app.domain.model

data class ResumeQualityIssue(val id: String, val title: String, val action: String)

fun inspectResumeQuality(skills: String, experience: String, education: String, pages: Int? = null,
    structured: CareerProfile = CareerProfile()): List<ResumeQualityIssue> = buildList {
    if (skills.isBlank()) add(ResumeQualityIssue("skills", "Faltan habilidades", "Incluye herramientas o tareas que realmente sepas realizar."))
    if (experience.isBlank()) add(ResumeQualityIssue("experience", "Muestra algo que ya hiciste", "Puedes usar un proyecto, actividad de clase, voluntariado o apoyo familiar. No hace falta inventar un empleo."))
    if (education.isBlank()) add(ResumeQualityIssue("education", "Falta tu formación", "Añade estudios o cursos indicando si están en curso o completados."))
    if (pages != null && pages > 2) add(ResumeQualityIssue("pages", "El PDF tiene $pages páginas", "Para una primera experiencia, revisa si puedes priorizar lo más relevante en una o dos páginas; no es un bloqueo."))
    if (structured.experiences.any { it.achievements.isEmpty() }) add(ResumeQualityIssue("results", "Cuenta qué cambió con tu trabajo", "¿Qué completaste, resolviste o aprendiste? Añade un resultado verdadero; no necesitas inventar una cifra."))
    if (structured.education.any { it.status == "Sin indicar" }) add(ResumeQualityIssue("status", "Aclara el estado de tus estudios", "Confirma qué formación está en curso, completada o incompleta."))
    val signatures = structured.experiences.map { "${it.role.trim().lowercase()}/${it.organization.trim().lowercase()}/${it.start}/${it.end}" }
    if (signatures.distinct().size < signatures.size) add(ResumeQualityIssue("duplicates", "Hay experiencias parecidas", "Comprueba si son actividades distintas o versiones del mismo registro antes de incluirlas en el CV."))
}
