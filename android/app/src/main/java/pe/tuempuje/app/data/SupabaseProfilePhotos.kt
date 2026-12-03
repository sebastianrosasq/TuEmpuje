package pe.tuempuje.app.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.*
import kotlinx.coroutines.tasks.await
import okhttp3.*
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import pe.tuempuje.app.BuildConfig
import pe.tuempuje.app.profile.ReferenceResumeTemplates
import java.io.ByteArrayOutputStream
import java.util.UUID
import java.util.concurrent.TimeUnit

/** Own private portrait. JPEG re-encoding strips source metadata; no public URLs are created. */
internal class SupabaseProfilePhotos(private val services: FirebaseServices, context: Context) {
    private val appContext = context.applicationContext
    private val client = OkHttpClient.Builder().connectTimeout(12, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).writeTimeout(20, TimeUnit.SECONDS).build()
    suspend fun upload(uid: String, uri: Uri): String {
        val token = services.auth.currentUser?.getIdToken(true)?.await()
        require(services.auth.currentUser?.uid == uid && token?.claims?.get("cvStorageEnabled") == true && token.claims["role"] == "authenticated") {
            "La sincronización de fotos no está disponible para esta cuenta. Puedes usar una foto local en tu CV"
        }
        val bytes = withContext(Dispatchers.IO) {
            val image = ReferenceResumeTemplates.photo(appContext.contentResolver, uri) ?: error("No se pudo leer la imagen")
            try { ByteArrayOutputStream().use { output ->
                check(image.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, output))
                output.toByteArray().also { require(it.size in 1..500_000) { "Elige una imagen más pequeña" } }
            } } finally { image.recycle() }
        }
        val path = "$uid/${UUID.randomUUID()}.jpg"
        markPending(uid, path)
        execute(uid, path, bytes)
        return path
    }
    fun markPending(uid: String, path: String) {
        val prefs = appContext.getSharedPreferences("pending_profile_photos", Context.MODE_PRIVATE)
        prefs.edit().putStringSet(uid, prefs.getStringSet(uid, emptySet()).orEmpty().toSet() + path).apply()
    }
    fun markCommitted(uid: String, path: String) {
        val prefs = appContext.getSharedPreferences("pending_profile_photos", Context.MODE_PRIVATE)
        prefs.edit().putStringSet(uid, prefs.getStringSet(uid, emptySet()).orEmpty().toSet() - path).apply()
    }
    suspend fun download(uid: String, path: String): String {
        val bytes = execute(uid, path, null)
        return withContext(Dispatchers.IO) {
            val directory = java.io.File(appContext.filesDir, "private-profile-photos/$uid").apply { mkdirs() }
            val file = java.io.File(directory, "portrait.jpg")
            file.writeBytes(bytes)
            Uri.fromFile(file).toString()
        }
    }
    suspend fun delete(uid: String, path: String) { execute(uid, path, null, delete = true) }
    private suspend fun execute(uid: String, path: String, bytes: ByteArray?, delete: Boolean = false): ByteArray = withContext(Dispatchers.IO) {
        require(uid.matches(Regex("[A-Za-z0-9:_-]{6,128}")))
        require(path.startsWith("$uid/") && path.substringAfter('/').matches(Regex("[A-Za-z0-9-]{8,64}[.]jpg")))
        require(BuildConfig.SUPABASE_URL.startsWith("https://") && BuildConfig.SUPABASE_PUBLISHABLE_KEY.isNotBlank()) { "La sincronización de fotos no está disponible" }
        require(services.auth.currentUser?.uid == uid)
        val jwt = services.auth.currentUser?.getIdToken(false)?.await()?.token ?: error("Tu sesión cambió")
        val url = BuildConfig.SUPABASE_URL.trimEnd('/').toHttpUrl().newBuilder()
            .addPathSegments("storage/v1/object/profile-photos").apply { path.split('/').forEach(::addPathSegment) }
            .addQueryParameter("nonce", UUID.randomUUID().toString()).build()
        val request = Request.Builder().url(url).header("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
            .header("Authorization", "Bearer $jwt").header("Cache-Control", "no-store")
        when { delete -> request.delete(); bytes != null -> request.header("x-upsert", "false").post(bytes.toRequestBody("image/jpeg".toMediaType())); else -> request.get() }
        client.newCall(request.build()).execute().use { response ->
            check(response.isSuccessful || (delete && response.code == 404)) { "No se pudo sincronizar la foto. Puedes conservar la imagen local y reintentar" }
            if (delete || bytes != null) ByteArray(0) else {
                val body = response.body ?: error("La foto no está disponible")
                body.byteStream().use { input ->
                    val output = ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val count = input.read(buffer); if (count < 0) break
                        require(output.size() + count <= 500_000)
                        output.write(buffer, 0, count)
                    }
                    output.toByteArray()
                }
            }
        }
    }
}
