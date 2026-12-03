package pe.tuempuje.app.data

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await
import pe.tuempuje.app.domain.model.Requirement

class RequirementsRepository(private val services: FirebaseServices) {
    suspend fun replace(opportunityId: String, items: List<Requirement>) {
        val uid = services.auth.currentUser?.uid ?: error("Inicia sesión")
        require(items.size <= 8 && items.all { it.confirmedByPublisher && it.text.trim().length in 2..500 }) { "Confirma hasta ocho requisitos" }
        val text = items.joinToString("\n") { (if (it.kind.name == "MUST") "Obligatorio: " else "Deseable: ") + it.text }
        require(text.length in 2..1500) { "Acorta los criterios para guardar una lista legible" }
        val ref = services.firestore.collection("opportunities").document(opportunityId)
        val expected = ref.get(Source.SERVER).await()
        val existing = ref.collection("requirements").get(Source.SERVER).await().documents
        services.firestore.runTransaction { tx ->
            val current = tx.get(ref)
            require(current.getString("ownerId") == uid && current.getString("status") in setOf("published", "review") && current.getLong("selectedCount") == 0L) { "Ya no puedes modificar estos requisitos" }
            require(current.getTimestamp("updatedAt") == expected.getTimestamp("updatedAt")) { "La oferta cambió. Recarga antes de guardar" }
            val previous = items.associateWith { tx.get(ref.collection("requirements").document(it.id)) }
            existing.filter { row -> items.none { it.id == row.id } }.forEach { tx.delete(it.reference) }
            previous.forEach { (item, row) -> tx.set(row.reference, item.fields() + mapOf("schemaVersion" to 1,
                "createdAt" to (row.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()), "updatedAt" to FieldValue.serverTimestamp())) }
            tx.update(ref, mapOf("requirements" to text, "updatedAt" to FieldValue.serverTimestamp()))
        }.await()
    }
}
