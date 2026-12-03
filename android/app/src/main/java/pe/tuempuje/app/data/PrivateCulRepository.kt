package pe.tuempuje.app.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.google.firebase.firestore.*
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import okhttp3.*
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import pe.tuempuje.app.BuildConfig
import pe.tuempuje.app.profile.readBoundedPdf
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

internal data class PrivateCul(val provider: String, val path: String, val name: String, val size: Int, val ready: Boolean)
internal data class SelectedCul(val uri: Uri, val name: String, val bytes: ByteArray)
/** A CUL is private owner material. No employer grant, public URL, or AI upload is created. */
internal class PrivateCulRepository(private val services: FirebaseServices, private val uid: String, private val context: Context) {
    private val document get() = services.firestore.collection("users").document(uid).collection("privateDocuments").document("cul")
    private val http = OkHttpClient.Builder().connectTimeout(12,TimeUnit.SECONDS).callTimeout(40,TimeUnit.SECONDS).retryOnConnectionFailure(false).build()
    fun observe() = callbackFlow {
        val listener = document.addSnapshotListener { snapshot, error ->
            if (error != null) close(error) else trySend(snapshot?.takeIf { it.exists() }?.let { PrivateCul(it.getString("provider").orEmpty(), it.getString("storagePath").orEmpty(), it.getString("fileName").orEmpty(), it.getLong("size")?.toInt() ?: 0, it.getString("status") == "ready" && !it.metadata.hasPendingWrites()) })
        }; awaitClose { listener.remove() }
    }
    suspend fun limit(): Int {
        check(services.auth.currentUser?.uid == uid)
        val token = services.auth.currentUser?.getIdToken(true)?.await() ?: error("Inicia sesión")
        return if (BuildConfig.SUPABASE_URL.startsWith("https://") && token.claims["role"] == "authenticated" && token.claims["cvStorageEnabled"] == true) 5_000_000 else 700_000
    }
    suspend fun select(uri: Uri, limit: Int): SelectedCul = withContext(Dispatchers.IO) {
        val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }.orEmpty().take(120).ifBlank { "CUL.pdf" }
        val bytes = context.contentResolver.openInputStream(uri)?.use { readBoundedPdf(it, limit, "El PDF supera el límite de ${if (limit > 700_000) "5 MB" else "700 kB"}. Elige uno más pequeño") } ?: error("No se pudo abrir el archivo")
        SelectedCul(uri, name, bytes)
    }
    suspend fun save(selection: SelectedCul, limit: Int) {
        check(services.auth.currentUser?.uid == uid)
        require(selection.bytes.size <= limit)
        val provider = if (limit > 700_000) "supabase" else "firestore"
        val path = if (provider == "supabase") "$uid/${UUID.randomUUID()}.pdf" else ""
        val fields = mapOf("provider" to provider, "storagePath" to path, "fileName" to selection.name, "size" to selection.bytes.size, "contentType" to "application/pdf", "status" to if (provider == "supabase") "uploading" else "ready", "uploadedAt" to FieldValue.serverTimestamp()) +
            if (provider == "firestore") mapOf("data" to Blob.fromBytes(selection.bytes)) else emptyMap()
        services.firestore.runTransaction { tx -> check(!tx.get(document).exists()) { "Quita el documento anterior antes de guardar otro" }; tx.set(document, fields) }.await()
        if (provider == "supabase") {
            // Persist the random path BEFORE uploading, so interrupted uploads remain removable.
            transfer(path, selection.bytes)
            document.update("status", "ready").await()
        }
    }
    suspend fun remove() {
        val current = document.get(Source.SERVER).await()
        if (!current.exists()) return
        if (current.getString("provider") == "supabase") transfer(current.getString("storagePath").orEmpty(), delete = true)
        document.delete().await()
    }
    suspend fun preview(): Uri = withContext(Dispatchers.IO) {
        val current = document.get(Source.SERVER).await()
        check(current.getString("status") == "ready") { "El documento no terminó de guardarse" }
        val bytes = if (current.getString("provider") == "supabase") transfer(current.getString("storagePath").orEmpty()) else current.getBlob("data")?.toBytes() ?: error("Documento no disponible")
        val folder = File(context.cacheDir,"cv-preview").apply { mkdirs() }
        val file = File(folder,"cul-${UUID.randomUUID()}.pdf").apply { writeBytes(bytes) }
        FileProvider.getUriForFile(context,"${context.packageName}.files",file)
    }
    private suspend fun transfer(path: String, bytes: ByteArray? = null, delete: Boolean = false): ByteArray = withContext(Dispatchers.IO) {
        check(services.auth.currentUser?.uid == uid)
        require(uid.matches(Regex("[A-Za-z0-9_-]{1,128}")) && path.matches(Regex("${Regex.escape(uid)}/[a-fA-F0-9-]{36}[.]pdf")))
        val token = services.auth.currentUser?.getIdToken(false)?.await()?.token ?: error("Inicia sesión nuevamente")
        val url = BuildConfig.SUPABASE_URL.trimEnd('/').toHttpUrl().newBuilder().addPathSegments("storage/v1/object/career-certificates").apply { path.split('/').forEach(::addPathSegment) }.addQueryParameter("nonce",UUID.randomUUID().toString()).build()
        val request = Request.Builder().url(url).header("apikey",BuildConfig.SUPABASE_PUBLISHABLE_KEY).header("Authorization","Bearer $token").header("Cache-Control","no-store")
        when { delete -> request.delete(); bytes != null -> request.header("x-upsert","false").post(bytes.toRequestBody("application/pdf".toMediaType())); else -> request.get() }
        http.newCall(request.build()).execute().use { response ->
            check(services.auth.currentUser?.uid == uid)
            check(response.isSuccessful || (delete && response.code == 404)) { "No se confirmó la operación del documento. Comprueba tu conexión y reintenta" }
            if (delete || bytes != null) ByteArray(0) else response.body?.byteStream()?.use { readBoundedPdf(it, 5_000_000,"Documento demasiado grande") } ?: error("Documento no disponible")
        }
    }
}
