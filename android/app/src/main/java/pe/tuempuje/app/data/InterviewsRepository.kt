package pe.tuempuje.app.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.MetadataChanges
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import pe.tuempuje.app.domain.model.Interview
import pe.tuempuje.app.domain.model.validationError
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

internal class InterviewsRepository(private val services: FirebaseServices, private val jobId: String, private val applicantId: String) {
    private val job get() = services.firestore.collection("opportunities").document(jobId)
    private val app get() = job.collection("applications").document(applicantId)
    val interviews = callbackFlow {
        val listener = app.collection("interviews").orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING).limit(10)
            .addSnapshotListener(MetadataChanges.INCLUDE) { rows, error ->
                if (error != null) close(error)
                else if (rows != null && !rows.metadata.hasPendingWrites()) trySend(rows.documents.map { doc ->
                    Interview(doc.id, doc.getTimestamp("startsAt")?.toDate()?.time ?: 0L, (doc.getLong("durationMinutes") ?: 30).toInt(),
                        doc.getString("mode").orEmpty(), doc.getString("place").orEmpty(), doc.getString("meetingUrl").orEmpty(), doc.getString("status").orEmpty(), doc.getString("responseNote").orEmpty())
                })
            }
        awaitClose { listener.remove() }
    }
    suspend fun propose(value: Interview) {
        value.validationError()?.let { error(it) }
        val uid = services.auth.currentUser?.uid ?: error("Inicia sesión")
        val ref = app.collection("interviews").document(value.id)
        services.firestore.runTransaction { tx ->
            val parent = tx.get(job); val application = tx.get(app); val existing = tx.get(ref)
            val ownBlock = tx.get(app.collection("blocks").document(uid)); val otherBlock = tx.get(app.collection("blocks").document(applicantId))
            val previousId = application.getString("currentInterviewId")
            val previous = previousId?.takeIf { it.matches(Regex("[a-f0-9-]{36}")) }?.let { tx.get(app.collection("interviews").document(it)) }
            require(parent.getString("ownerId") == uid && parent.getString("status") in setOf("published", "closed") && application.getString("status") in setOf("pending", "reviewing", "shortlisted", "interview") && !ownBlock.exists() && !otherBlock.exists()) { "No puedes proponer una entrevista en esta conversación" }
            if (existing.exists()) require(existing.getTimestamp("startsAt")?.toDate()?.time == value.startsAtMillis && existing.getLong("durationMinutes") == value.durationMinutes.toLong() &&
                existing.getString("mode") == value.mode && existing.getString("place") == value.place.trim() && existing.getString("meetingUrl") == value.meetingUrl.trim()) { "La propuesta anterior ya se guardó con otros datos. Revisa la agenda y crea una nueva" }
            if (!existing.exists()) {
                if (previous?.exists() == true && previous.getString("status") != "cancelled") tx.update(previous.reference, mapOf("status" to "cancelled", "updatedAt" to FieldValue.serverTimestamp(), "cancelledAt" to FieldValue.serverTimestamp()))
                tx.set(ref, mapOf("schemaVersion" to 1, "proposerId" to uid, "startsAt" to Timestamp(Date(value.startsAtMillis)), "durationMinutes" to value.durationMinutes,
                    "mode" to value.mode, "place" to value.place.trim(), "meetingUrl" to value.meetingUrl.trim(), "status" to "proposed", "responseNote" to "",
                    "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()))
                tx.update(app, mapOf("status" to "interview", "interviewAt" to FieldValue.serverTimestamp(), "currentInterviewId" to value.id))
                val date = Instant.ofEpochMilli(value.startsAtMillis).atZone(ZoneId.of("America/Lima")).format(DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm", Locale.forLanguageTag("es-PE")))
                tx.set(app.collection("messages").document("interview-${value.id}"), mapOf("senderId" to uid, "text" to "Propuesta de entrevista · $date (hora de Perú)\n${value.mode}: ${value.place.ifBlank { value.meetingUrl }}\nDuración: ${value.durationMinutes} minutos. Revisa la tarjeta para responder.", "createdAt" to FieldValue.serverTimestamp()))
            }
        }.await()
        services.auth.currentUser?.uid?.let { pe.tuempuje.app.notifications.NotificationEvents.enqueue(it, jobId, applicantId, "message", "interview-${value.id}"); pe.tuempuje.app.notifications.NotificationEvents.enqueue(it, jobId, applicantId, "status") }
    }
    suspend fun respond(id: String, accept: Boolean, note: String) {
        require(id.matches(Regex("[a-f0-9-]{36}")) && note.length <= 500)
        val uid = services.auth.currentUser?.uid ?: error("Inicia sesión")
        require(uid == applicantId)
        val ref = app.collection("interviews").document(id)
        services.firestore.runTransaction { tx ->
            val parent = tx.get(job); val application = tx.get(app); val invitation = tx.get(ref)
            val ownBlock = tx.get(app.collection("blocks").document(uid)); val otherBlock = tx.get(app.collection("blocks").document(parent.getString("ownerId").orEmpty()))
            val status = if (accept) "accepted" else "reschedule"
            require(parent.getString("status") in setOf("published", "closed") && application.getString("currentInterviewId") == id && application.getString("status") == "interview" && !ownBlock.exists() && !otherBlock.exists()) { "La propuesta ya no está disponible" }
            if (invitation.getString("status") != status) {
                require(invitation.getString("status") in setOf("proposed", "accepted") && (invitation.getTimestamp("startsAt")?.toDate()?.time ?: 0L) > System.currentTimeMillis()) { "La fecha o el estado de esta propuesta cambió" }
                tx.update(ref, mapOf("status" to status, "responseNote" to if (accept) "" else note.trim(), "responseBy" to uid, "respondedAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()))
                tx.set(app.collection("messages").document("interview-$id-$status"), mapOf("senderId" to uid, "text" to if (accept) "Entrevista aceptada. Puedes añadirla a tu calendario desde la tarjeta." else "Solicité otro horario para la entrevista. ${note.trim()}", "createdAt" to FieldValue.serverTimestamp()))
            }
        }.await()
        pe.tuempuje.app.notifications.NotificationEvents.enqueue(uid, jobId, applicantId, "message", "interview-$id-${if (accept) "accepted" else "reschedule"}")
    }
}
