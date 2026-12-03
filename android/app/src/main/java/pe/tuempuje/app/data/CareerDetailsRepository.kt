package pe.tuempuje.app.data

import com.google.firebase.firestore.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import pe.tuempuje.app.domain.model.*

class CareerDetailsRepository(private val services: FirebaseServices) {
    private fun ref(uid: String) = services.firestore.collection("users").document(uid).collection("careerMetadata").document("details")
    private fun decode(doc: DocumentSnapshot): CareerDetails {
        fun rows(key: String) = (doc.get(key) as? List<*>)?.mapNotNull { it as? Map<*, *> }.orEmpty()
        fun Map<*, *>.text(key: String) = this[key] as? String ?: ""
        return CareerDetails(rows("languages").map { CareerLanguage(it.text("id"), it.text("name"), it.text("level")) },
            rows("certifications").map { CareerCertification(it.text("id"), it.text("title"), it.text("issuer"), it.text("year"), it.text("url")) },
            rows("links").map { CareerLink(it.text("id"), it.text("label"), it.text("url")) }, doc.getString("photoPath").orEmpty())
    }
    fun observe(uid: String) = callbackFlow {
        val listener = ref(uid).addSnapshotListener(MetadataChanges.INCLUDE) { doc, failure ->
            if (failure != null) close(failure)
            else if (doc != null && !doc.metadata.hasPendingWrites()) trySend(decode(doc))
        }
        awaitClose { listener.remove() }
    }
    suspend fun change(uid: String, change: (CareerDetails) -> CareerDetails) {
        require(services.auth.currentUser?.let { it.uid == uid && !it.isAnonymous } == true)
        services.firestore.runTransaction { tx ->
            val target = ref(uid)
            val next = change(decode(tx.get(target)))
            require(next.languages.size <= 8 && next.certifications.size <= 8 && next.links.size <= 8) { "Puedes guardar hasta ocho elementos por apartado" }
            require(next.languages.all { it.name.trim().length in 2..80 && it.level in listOf("Sin indicar", "A1", "A2", "B1", "B2", "C1", "C2", "Nativo") }) { "Revisa el idioma y su nivel" }
            require(next.certifications.all { it.title.trim().length in 2..160 && it.issuer.length <= 160 && (it.year.isEmpty() || it.year.matches(Regex("[0-9]{4}"))) && validCareerUrl(it.url, optional = true) }) { "Revisa el certificado, el año y el enlace HTTPS" }
            require(next.links.all { it.label.trim().length in 2..80 && validCareerUrl(it.url) }) { "Usa un nombre y un enlace HTTPS válido, sin credenciales" }
            tx.set(target, mapOf("schemaVersion" to 1, "updatedAt" to FieldValue.serverTimestamp(), "photoPath" to next.photoPath,
                "languages" to next.languages.map { mapOf("id" to it.id, "name" to it.name, "level" to it.level) },
                "certifications" to next.certifications.map { mapOf("id" to it.id, "title" to it.title, "issuer" to it.issuer, "year" to it.year, "url" to it.url) },
                "links" to next.links.map { mapOf("id" to it.id, "label" to it.label, "url" to it.url) }))
        }.await()
    }
}
