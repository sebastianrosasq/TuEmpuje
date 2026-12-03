package pe.tuempuje.app.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.tasks.await
import pe.tuempuje.app.auth.AccountUiState
import pe.tuempuje.app.domain.model.ApplicationProfile
import pe.tuempuje.app.domain.model.CvUpload
import pe.tuempuje.app.profile.*
import java.io.File
import java.util.UUID

internal data class ApplicationCvChoice(val id: String, val name: String, val uri: String, val draft: ResumeDraft? = null)
internal interface ApplicationCvGateway {
    suspend fun accountIssue(): String?
    suspend fun available(): List<ApplicationCvChoice>
    suspend fun limit(): Int
    suspend fun read(uri: String, name: String): CvUpload
    suspend fun adapt(draft: ResumeDraft, profile: ApplicationProfile): ApplicationCvChoice
}

internal class ApplicationCvRepository(context: Context, private val services: FirebaseServices, private val uid: String) : ApplicationCvGateway {
    private val context = context.applicationContext
    private val drafts = ResumeDraftStore(this.context)
    private fun own() { require(services.auth.currentUser?.uid == uid) { "Tu sesión cambió" } }
    override suspend fun accountIssue(): String? {
        own()
        val identity = services.auth.currentUser ?: return "Inicia sesión antes de enviar"
        if (identity.getIdToken(false).await()?.claims?.get("email_verified") != true) return "Verifica tu correo desde tu cuenta antes de enviar"
        val profile = services.firestore.collection("users").document(uid).get(com.google.firebase.firestore.Source.SERVER).await()
        if (profile.getString("accountType") != "person") return "Las postulaciones requieren una cuenta personal"
        return pe.tuempuje.app.auth.identityError(profile.getString("dni").orEmpty(), profile.getString("phone").orEmpty(), profile.getString("documentType") ?: "DNI")
    }
    override suspend fun limit(): Int { own(); return if (SupabaseCvStorage(services).pilotEnabled()) 5_000_000 else 700_000 }
    override suspend fun available(): List<ApplicationCvChoice> = withContext(Dispatchers.IO) {
        own()
        drafts.summaries(uid).mapNotNull { item ->
            val uri = drafts.loadPdfUri(uid, item.opportunityId, item.versionId) ?: return@mapNotNull null
            ApplicationCvChoice(item.versionId ?: item.opportunityId ?: "base", item.name.ifBlank { item.goal.ifBlank { "Mi CV" } }, uri, drafts.load(uid, item.opportunityId, item.versionId))
        }
    }
    override suspend fun read(uri: String, name: String): CvUpload = withContext(Dispatchers.IO) {
        own()
        val bytes = readApplicationCvPdf(context.contentResolver, Uri.parse(uri))
        require(bytes.size <= limit()) { "Este PDF supera el límite de tu cuenta. Elige uno más pequeño" }
        val label = context.contentResolver.query(Uri.parse(uri), arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
        CvUpload(bytes, (label ?: name).take(100).ifBlank { "cv.pdf" })
    }
    override suspend fun adapt(draft: ResumeDraft, profile: ApplicationProfile): ApplicationCvChoice = withContext(Dispatchers.IO) {
        own()
        val user = services.firestore.collection("users").document(uid).get(com.google.firebase.firestore.Source.SERVER).await()
        val pdfProfile = AccountUiState(loading = false, uid = uid, displayName = profile.name, email = user.getString("email").orEmpty(),
            phone = user.getString("phone").orEmpty(), district = profile.district, skills = draft.skills, experience = draft.experience, education = draft.education, portfolio = draft.portfolio)
        val folder = File(context.cacheDir, "cv-preview").apply { mkdirs() }
        val file = File(folder, "${UUID.randomUUID()}.pdf")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        try {
            ReferenceResumeTemplates.write(context.contentResolver, uri, pdfProfile, ResumeStyle.entries.firstOrNull { it.name == draft.style } ?: ResumeStyle.PROFESSIONAL,
                draft.goal, draft.summary, draft.photoUri.takeIf { it.isNotBlank() }?.let(Uri::parse), draft.languages, draft.references)
            read(uri.toString(), "CV adaptado.pdf")
            ApplicationCvChoice("adapted/${file.nameWithoutExtension}", "CV adaptado.pdf", uri.toString(), draft)
        } catch (e: Exception) { file.delete(); throw e }
    }
}
