package pe.tuempuje.app.data

import com.google.firebase.auth.FirebaseUser
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.tasks.await
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import pe.tuempuje.app.BuildConfig
import pe.tuempuje.app.domain.model.CvUpload
import pe.tuempuje.app.profile.MAX_PILOT_CV_BYTES

/** Cliente mínimo de Storage para el piloto.
 * Solo usa la publishable key y el JWT Firebase del usuario; nunca una clave de servicio. */
internal class SupabaseCvStorage(private val services: FirebaseServices) {
    private val client = OkHttpClient()
    private val baseUrl = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
    private val publishableKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY.trim()
    private val configured get() = baseUrl.startsWith("https://") && publishableKey.isNotBlank()

    data class StoredCv(val path: String, val fileName: String, val size: Int, val contentType: String = PDF)

    suspend fun pilotEnabled(): Boolean {
        if (!configured) return false
        val token = currentToken(forceRefresh = true) ?: return false
        return token.claims["cvStorageEnabled"] == true && token.claims["role"] == "authenticated"
    }

    suspend fun upload(ownerId: String, upload: CvUpload): StoredCv {
        require(configured) { "El almacenamiento de CV no está disponible" }
        require(upload.bytes.size in 5..MAX_PILOT_CV_BYTES) { "El PDF debe pesar hasta 5 MB" }
        require(upload.bytes.copyOfRange(0, 5).contentEquals("%PDF-".toByteArray())) { "Selecciona un archivo PDF válido" }
        val path = "$ownerId/${UUID.randomUUID()}.pdf"
        execute(
            Request.Builder().url("$baseUrl/storage/v1/object/$BUCKET/$path")
                .header("x-upsert", "false")
                .put(upload.bytes.toRequestBody(PDF.toMediaType()))
                .build(),
        )
        return StoredCv(path, upload.fileName.take(120).ifBlank { "cv.pdf" }, upload.bytes.size)
    }

    suspend fun download(path: String): ByteArray {
        require(configured) { "El almacenamiento de CV no está disponible" }
        return execute(Request.Builder().url("$baseUrl/storage/v1/object/$BUCKET/$path").get().build(), readBytes = true)
    }

    suspend fun share(path: String, ownerId: String, recipientId: String, opportunityId: String) {
        require(configured) { "El almacenamiento de CV no está disponible" }
        val payload = """{"object_path":"${json(path)}","owner_uid":"${json(ownerId)}","recipient_uid":"${json(recipientId)}","opportunity_id":"${json(opportunityId)}"}"""
        execute(
            Request.Builder().url("$baseUrl/rest/v1/cv_shares")
                .header("Content-Type", "application/json")
                .header("Prefer", "return=minimal")
                .post(payload.toRequestBody("application/json".toMediaType()))
                .build(),
        )
    }

    suspend fun revokeShare(path: String) {
        require(configured) { "No se pudo revocar el acceso al CV. Vuelve a intentarlo" }
        execute(Request.Builder().url("$baseUrl/rest/v1/cv_shares?object_path=eq.${path.replace("/", "%2F")}").delete().build())
    }

    suspend fun delete(path: String) {
        if (!configured) return
        execute(Request.Builder().url("$baseUrl/storage/v1/object/$BUCKET/$path").delete().build())
    }

    private suspend fun currentToken(forceRefresh: Boolean): com.google.firebase.auth.GetTokenResult? {
        val user: FirebaseUser = services.auth.currentUser ?: return null
        return user.getIdToken(forceRefresh).await()
    }

    private suspend fun execute(request: Request, readBytes: Boolean = false): ByteArray = withContext(Dispatchers.IO) {
        val token = currentToken(forceRefresh = false)?.token ?: throw IllegalStateException("Tu sesión cambió; vuelve a ingresar")
        client.newCall(request.newBuilder().header("apikey", publishableKey).header("Authorization", "Bearer $token").build()).execute().use { response ->
            if (!response.isSuccessful) {
                val message = response.body?.string()?.take(280).orEmpty()
                throw IOException(if (response.code == 401 || response.code == 403) "No tienes acceso a este CV" else "No se pudo completar la operación del CV${if (message.isBlank()) "" else ": $message"}")
            }
            if (readBytes) response.body?.bytes() ?: throw IOException("El archivo no está disponible") else ByteArray(0)
        }
    }

    private fun json(value: String) = value.replace("\\", "\\\\").replace("\"", "\\\"")

    private companion object { const val BUCKET = "application-cvs"; const val PDF = "application/pdf" }
}
