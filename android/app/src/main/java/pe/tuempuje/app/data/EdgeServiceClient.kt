package pe.tuempuje.app.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import pe.tuempuje.app.BuildConfig
import java.util.concurrent.TimeUnit

/** Only Firebase user JWT and publishable key leave Android. Server secrets are never part of BuildConfig. */
internal class EdgeServiceClient(private val auth: com.google.firebase.auth.FirebaseAuth) {
    constructor(services: FirebaseServices) : this(services.auth)
    private val http = OkHttpClient.Builder().connectTimeout(12, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS)
        .callTimeout(70, TimeUnit.SECONDS).retryOnConnectionFailure(false).build()
    suspend fun post(function: String, body: JSONObject): JSONObject {
        require(function.matches(Regex("[a-z-]{1,60}")))
        val uid = auth.currentUser?.takeUnless { it.isAnonymous }?.uid ?: error("Inicia sesión con tu cuenta")
        val token = auth.currentUser?.getIdToken(false)?.await()?.token ?: error("Vuelve a iniciar sesión")
        require(BuildConfig.SUPABASE_URL.startsWith("https://") && BuildConfig.SUPABASE_PUBLISHABLE_KEY.isNotBlank()) { "Este servicio no está disponible. Puedes continuar manualmente" }
        return withContext(Dispatchers.IO) {
            val request = Request.Builder().url(BuildConfig.SUPABASE_URL.trimEnd('/') + "/functions/v1/$function")
                .header("Authorization", "Bearer $token").header("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
                .post(body.toString().toRequestBody("application/json".toMediaType())).build()
            http.newCall(request).execute().use { response ->
                require(auth.currentUser?.uid == uid) { "Tu sesión cambió" }
                val source = response.body?.source() ?: error("No se recibió respuesta")
                require(!source.request(1_000_001)) { "La respuesta supera el límite permitido" }
                val raw = source.readUtf8()
                if (!response.isSuccessful) {
                    val code = runCatching { JSONObject(raw).optString("error") }.getOrDefault("")
                    error(when {
                        response.code == 401 -> "Vuelve a iniciar sesión para continuar"
                        response.code == 403 -> "No tienes permiso para esta operación"
                        response.code == 404 -> "El servicio no está disponible. Puedes revisar las candidaturas manualmente"
                        response.code == 409 -> "La información cambió. Cierra esta vista y actualiza antes de continuar"
                        response.code == 429 -> "Se alcanzó el límite de solicitudes. Intenta más tarde"
                        code == "service_unavailable" -> "El servicio no está disponible. Puedes continuar manualmente"
                        else -> "No se pudo completar la operación. Revisa el estado antes de reintentar"
                    })
                }
                JSONObject(raw)
            }
        }
    }
}
