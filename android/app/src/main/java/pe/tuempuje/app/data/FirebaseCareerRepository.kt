package pe.tuempuje.app.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.tasks.await
import pe.tuempuje.app.domain.model.*
import pe.tuempuje.app.domain.repository.CareerRepository

class FirebaseCareerRepository(private val auth: FirebaseAuth, private val db: FirebaseFirestore) : CareerRepository {
    private fun own(uid: String) {
        require(auth.currentUser?.let { it.uid == uid && !it.isAnonymous } == true) { "Inicia sesión con tu cuenta para actualizar el perfil" }
    }
    private fun collection(uid: String, name: String) = db.collection("users").document(uid).collection(name)
    override suspend fun fillEmptyLegacyFields(uid: String, skills: String, experience: String, education: String) {
        own(uid)
        val ref = db.collection("users").document(uid)
        db.runTransaction { tx ->
            val previous = tx.get(ref)
            require(previous.exists()) { "Completa primero tu perfil" }
            val values = mapOf("skills" to skills.take(500), "experience" to experience.take(1500), "education" to education.take(500))
                .filter { (key, value) -> previous.getString(key).isNullOrBlank() && value.isNotBlank() }
            if (values.isNotEmpty()) tx.update(ref, values)
        }.await()
    }
    override suspend fun migrateLegacyProfile(uid: String) {
        own(uid)
        val marker = collection(uid, "careerMetadata").document("legacyMigration")
        if (marker.get(Source.SERVER).await().exists()) return
        val alreadyStructured = collection(uid, "experiences").limit(1).get(Source.SERVER).await().isEmpty.not()
        val target = collection(uid, "experiences").document("legacy-experience")
        val source = collection(uid, "evidence").document("legacy-experience-source")
        db.runTransaction { tx ->
            val previous = tx.get(marker)
            val profile = tx.get(db.collection("users").document(uid))
            val existing = tx.get(target)
            val existingSource = tx.get(source)
            if (!previous.exists()) {
                val text = profile.getString("experience").orEmpty().trim()
                val import = !alreadyStructured && !existing.exists() && text.isNotBlank()
                if (import) {
                    val hash = java.security.MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
                    val evidence = Evidence(source.id, EvidenceSource.DECLARED, "legacy-profile", text.take(1000), hash)
                    val experience = Experience(target.id, "Experiencia declarada", tasks = text.chunked(500), evidenceIds = listOf(source.id), sourceId = "legacy-profile")
                    tx.set(source, evidence.fields() + stamps(existingSource))
                    tx.set(target, experience.fields() + stamps(existing))
                }
                tx.set(marker, mapOf("schemaVersion" to 1, "status" to if (import) "imported" else "preserved", "checkedAt" to FieldValue.serverTimestamp()))
            }
        }.await()
    }
    private fun <T> observe(query: Query, decode: (DocumentSnapshot) -> T): Flow<List<T>> = callbackFlow {
        val listener = query.limit(100).addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, failure ->
            if (failure != null) close(failure)
            else if (snapshot != null && !snapshot.metadata.hasPendingWrites()) {
                try { trySend(snapshot.documents.map(decode)) } catch (error: Exception) { close(error) }
            }
        }
        awaitClose { listener.remove() }
    }
    override fun observe(uid: String): Flow<CareerProfile> = combine(
        observe(collection(uid, "experiences"), DocumentSnapshot::experience), observe(collection(uid, "education"), DocumentSnapshot::education),
        observe(collection(uid, "skills"), DocumentSnapshot::skill), observe(collection(uid, "evidence"), DocumentSnapshot::evidence), ::CareerProfile)
    override fun observeRequirements(opportunityId: String): Flow<List<Requirement>> =
        observe(db.collection("opportunities").document(opportunityId).collection("requirements"), DocumentSnapshot::requirement)

    private suspend fun save(uid: String, name: String, id: String, fields: Map<String, Any>, sources: List<Evidence>) {
        own(uid)
        require(validCareerId(id) && sources.size <= 8)
        sources.forEach { require(validCareerId(it.id) && it.sourceId.length in 1..160 && it.quote.isNotBlank() && it.quote.length <= 1000 &&
            (it.sourceHash.isEmpty() || it.sourceHash.matches(Regex("[a-f0-9]{64}")))) { "La evidencia no tiene una fuente válida" } }
        val ref = collection(uid, name).document(id)
        db.runTransaction { tx ->
            val current = tx.get(ref)
            val previousSources = sources.associateWith { tx.get(collection(uid, "evidence").document(it.id)) }
            previousSources.forEach { (source, previous) ->
                tx.set(previous.reference, source.fields() + stamps(previous))
            }
            tx.set(ref, fields + stamps(current))
        }.await()
    }
    private fun stamps(previous: DocumentSnapshot): Map<String, Any> = mapOf("schemaVersion" to 1,
        "createdAt" to (previous.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()), "updatedAt" to FieldValue.serverTimestamp())

    override suspend fun saveExperience(uid: String, value: Experience, sources: List<Evidence>) {
        require(value.validationError() == null) { value.validationError().orEmpty() }
        save(uid, "experiences", value.id, value.fields(), sources)
    }
    override suspend fun saveEducation(uid: String, value: Education, sources: List<Evidence>) {
        require(value.institution.trim().length in 2..160 && value.program.trim().length in 2..160 && value.description.length <= 1000 &&
            value.status in setOf("Sin indicar", "En curso", "Completado", "Incompleto") && validCareerMonth(value.start) && validCareerMonth(value.end) &&
            (value.start.isEmpty() || value.end.isEmpty() || value.start <= value.end) && value.evidenceIds.size <= 8 && value.evidenceIds.all(::validCareerId)) { "Revisa los datos de formación" }
        save(uid, "education", value.id, value.fields(), sources)
    }
    override suspend fun saveSkill(uid: String, value: Skill, sources: List<Evidence>) {
        require(value.name.trim().length in 2..80 && value.level in setOf("", "Básico", "Intermedio", "Avanzado") && value.evidenceIds.size <= 8 && value.evidenceIds.all(::validCareerId)) { "Revisa la habilidad" }
        save(uid, "skills", value.id, value.fields(), sources)
    }
    override suspend fun saveRequirement(opportunityId: String, value: Requirement) {
        require(validCareerId(value.id) && value.confirmedByPublisher && value.text.trim().length in 2..500 && value.evidenceExpected.length <= 500 && value.sourceQuote.length <= 1000) { "Confirma y revisa el requisito antes de guardar" }
        val uid = auth.currentUser?.uid ?: error("Inicia sesión")
        own(uid)
        val ref = db.collection("opportunities").document(opportunityId).collection("requirements").document(value.id)
        db.runTransaction { tx ->
            val parent = ref.parent.parent!!
            val opportunity = tx.get(parent)
            val previous = tx.get(ref)
            require(opportunity.getString("ownerId") == uid && opportunity.getString("status") in setOf("published", "review") && opportunity.getLong("selectedCount") == 0L) { "La oferta ya no admite cambios" }
            tx.set(ref, value.fields() + stamps(previous))
            tx.update(parent, "updatedAt", FieldValue.serverTimestamp())
        }.await()
    }
    override suspend fun remove(uid: String, collection: String, id: String) {
        own(uid)
        require(collection in setOf("experiences", "education", "skills", "evidence") && validCareerId(id))
        collection(uid, collection).document(id).delete().await()
    }
}
