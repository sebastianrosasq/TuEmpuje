package pe.tuempuje.app.domain.model

/**
 * Hitos sobrios de «Mi impulso» (Fase 7). Solo reconocen hechos que ya ocurrieron en la app;
 * no hay puntos, rachas ni comparaciones con otras personas.
 */
enum class Milestone(val label: String, val nextStep: String) {
    FIRST_ENTRY("Registraste tu primera experiencia", "Anota algo que hiciste: un proyecto, una ayuda o un trabajo corto"),
    FIRST_APPLICATION("Enviaste tu primera postulación", "Postula a una oportunidad que encaje con lo que ya sabes"),
    FIRST_COORDINATION("Te seleccionaron para coordinar un trabajo", "Sigue tus postulaciones y responde los mensajes"),
    FIRST_CONFIRMED("Tienes una experiencia confirmada por ambas partes", "Al terminar un trabajo, confirma la experiencia con quien publicó"),
    CV_READY("Tu CV base está guardado", "Prepara tu CV base con lo que registraste"),
}

data class MilestoneProgress(val milestone: Milestone, val reached: Boolean)

private val coordinated = setOf("selected", "completed")

fun progressMilestones(journalEntries: Int, applicationStatuses: Collection<String>, confirmedExperiences: Int, hasCv: Boolean): List<MilestoneProgress> =
    listOf(
        MilestoneProgress(Milestone.FIRST_ENTRY, journalEntries > 0 || confirmedExperiences > 0),
        MilestoneProgress(Milestone.FIRST_APPLICATION, applicationStatuses.isNotEmpty()),
        MilestoneProgress(Milestone.FIRST_COORDINATION, applicationStatuses.any { it in coordinated }),
        MilestoneProgress(Milestone.FIRST_CONFIRMED, confirmedExperiences > 0),
        MilestoneProgress(Milestone.CV_READY, hasCv),
    )

/** El primer hito pendiente es la única sugerencia que se muestra. */
fun List<MilestoneProgress>.nextStep(): String? = firstOrNull { !it.reached }?.milestone?.nextStep
