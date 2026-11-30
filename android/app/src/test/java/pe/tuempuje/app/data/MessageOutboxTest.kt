package pe.tuempuje.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class MessageOutboxTest {
    private val outbox = listOf(
        OutgoingMessage("a", "Hola", OutgoingState.SENT),
        OutgoingMessage("b", "¿A qué hora?", OutgoingState.SENDING),
        OutgoingMessage("c", "Gracias", OutgoingState.FAILED),
    )

    @Test fun `los mensajes confirmados por el servidor salen de la bandeja`() {
        val server = listOf(ConversationMessage("a", "yo", "Hola", null))
        assertEquals(listOf("b", "c"), pendingOutbox(server, outbox).map { it.id })
    }

    @Test fun `reintentar conserva el mismo id y solo cambia el estado`() {
        val retried = outbox.withState("c", OutgoingState.SENDING)
        assertEquals(outbox.map { it.id }, retried.map { it.id })
        assertEquals(OutgoingState.SENDING, retried.first { it.id == "c" }.state)
        assertEquals(outbox.filter { it.id != "c" }, retried.filter { it.id != "c" })
    }

    @Test fun `un mensaje confirmado no se muestra dos veces`() {
        val server = outbox.map { ConversationMessage(it.id, "yo", it.text, null) }
        assertEquals(emptyList<OutgoingMessage>(), pendingOutbox(server, outbox))
    }
}
