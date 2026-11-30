package pe.tuempuje.app.data

/** Estado de un mensaje propio desde que se escribe hasta que el servidor lo confirma (Fase 6). */
enum class OutgoingState(val label: String) {
    SENDING("Enviando…"),
    SENT("Enviado"),
    FAILED("No se envió"),
}

/**
 * Mensaje propio aún no confirmado. Su [id] se genera una sola vez y se reutiliza en cada
 * reintento, por lo que reenviar nunca crea un duplicado.
 */
data class OutgoingMessage(val id: String, val text: String, val state: OutgoingState)

/** Quita de la bandeja de salida los mensajes que el servidor ya devolvió en la conversación. */
fun pendingOutbox(server: List<ConversationMessage>, outbox: List<OutgoingMessage>): List<OutgoingMessage> {
    val confirmed = server.mapTo(HashSet()) { it.id }
    return outbox.filterNot { it.id in confirmed }
}

fun List<OutgoingMessage>.withState(id: String, state: OutgoingState): List<OutgoingMessage> =
    map { if (it.id == id) it.copy(state = state) else it }
