package pe.tuempuje.app.domain.model

/**
 * Ciclo de vida visible de una oportunidad (Fase 5). Se deriva del estado guardado, las vacantes
 * y la fecha límite, de modo que la app nunca ofrece una acción que las reglas rechazarían.
 *
 * Estado guardado → estado visible:
 * - `published` con plazo vencido → [EXPIRED]
 * - `published` con todas las vacantes cubiertas → [COVERED]
 * - `published` → [PUBLISHED]
 * - `closed` con vacantes libres → [PAUSED]; sin vacantes → [COVERED]
 * - cualquier otro (`removed`) → [REMOVED]
 */
enum class OpportunityState(val label: String, val notice: String?) {
    PUBLISHED("Publicada", null),
    PAUSED("Convocatoria pausada", "La convocatoria está pausada y no recibe nuevas postulaciones"),
    COVERED("Vacantes cubiertas", "Todas las vacantes están cubiertas"),
    EXPIRED("Plazo finalizado", "El plazo para postular a esta oportunidad terminó"),
    REMOVED("Publicación retirada", "Esta publicación fue retirada, su información se conserva en el historial"),
}

enum class OpportunityAction { APPLY, EDIT, PAUSE, REOPEN, REMOVE, REPORT, VIEW_CANDIDATES }

fun Opportunity.lifecycle(nowSeconds: Long): OpportunityState {
    val full = selectedCount >= vacancies
    val expired = applicationDeadlineSeconds?.let { it <= nowSeconds } == true
    return when (status) {
        "published" -> when {
            expired -> OpportunityState.EXPIRED
            full -> OpportunityState.COVERED
            else -> OpportunityState.PUBLISHED
        }
        "closed" -> if (full) OpportunityState.COVERED else OpportunityState.PAUSED
        else -> OpportunityState.REMOVED
    }
}

/**
 * Acciones válidas para quien mira la oportunidad. Las reglas de Firestore siguen siendo la
 * autoridad; esta tabla solo evita mostrar botones que terminarían en un error.
 */
fun Opportunity.allowedActions(nowSeconds: Long): Set<OpportunityAction> {
    val state = lifecycle(nowSeconds)
    return if (own) buildSet {
        add(OpportunityAction.VIEW_CANDIDATES)
        if (status == "published") add(OpportunityAction.PAUSE)
        if (state == OpportunityState.PAUSED) add(OpportunityAction.REOPEN)
        if (status == "published" && selectedCount == 0) { add(OpportunityAction.EDIT); add(OpportunityAction.REMOVE) }
    } else buildSet {
        if (state == OpportunityState.PUBLISHED) add(OpportunityAction.APPLY)
        if (status == "published") add(OpportunityAction.REPORT)
    }
}
