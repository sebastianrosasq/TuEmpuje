package pe.tuempuje.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.NetworkType
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import org.json.JSONObject
import org.json.JSONArray
import pe.tuempuje.app.MainActivity
import pe.tuempuje.app.R
import pe.tuempuje.app.data.FirebaseEnvironment
import pe.tuempuje.app.data.SavedSearch
import pe.tuempuje.app.data.matches
import pe.tuempuje.app.domain.model.Opportunity
import java.util.concurrent.TimeUnit

object NotificationScheduler {
    private const val TAG = "tuempuje-activity-checks"
    fun update(context: Context, uid: String?, enabled: Boolean, messages: Boolean, statuses: Boolean, savedSearches: Boolean, minutes: Int) {
        val manager = WorkManager.getInstance(context)
        if (!messages || !enabled || uid == null) NotificationManagerCompat.from(context).cancel(1002)
        if (!statuses || !enabled || uid == null) NotificationManagerCompat.from(context).cancel(1001)
        if (!savedSearches || !enabled || uid == null) NotificationManagerCompat.from(context).cancel(1003)
        if (uid != null && enabled && !messages && statuses) {
            val state = context.getSharedPreferences("avisos_estado", Context.MODE_PRIVATE)
            state.getString(uid, null)?.let { stored ->
                runCatching { JSONObject(stored).put("_messages_enabled", false).toString() }.getOrNull()?.let { state.edit().putString(uid, it).apply() }
            }
        }
        if (!enabled || uid == null || (!messages && !statuses && !savedSearches)) {
            manager.cancelUniqueWork(TAG)
            if (uid != null && (!enabled || (!messages && !statuses && !savedSearches))) context.getSharedPreferences("avisos_estado", Context.MODE_PRIVATE).edit().remove(uid).apply()
            return
        }
        val request = PeriodicWorkRequestBuilder<ActivityNotificationWorker>(if (minutes == 30) 30L else 60L, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setInputData(workDataOf("uid" to uid))
            .addTag(TAG)
            .build()
        manager.enqueueUniquePeriodicWork(TAG, ExistingPeriodicWorkPolicy.UPDATE, request)
    }
}

class ActivityNotificationWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val uid = inputData.getString("uid") ?: return Result.failure()
        val prefs = applicationContext.getSharedPreferences("apariencia", Context.MODE_PRIVATE)
        val enabled = prefs.getBoolean("avisos_periodicos", false)
        val messagesEnabled = prefs.getBoolean("avisar_mensajes", true)
        val statusesEnabled = prefs.getBoolean("avisar_postulaciones", true)
        val searchesEnabled = prefs.getBoolean("avisar_busquedas", false)
        if (!enabled) return Result.success()
        if (!messagesEnabled && !statusesEnabled && !searchesEnabled) return Result.success()
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return Result.success()
        return try {
            val services = FirebaseEnvironment.create(applicationContext) ?: return Result.retry()
            if (services.auth.currentUser?.uid != uid) return Result.success()
            val firestore = services.firestore
            val state = applicationContext.getSharedPreferences("avisos_estado", Context.MODE_PRIVATE)
            val stored = state.getString(uid, null)
            val previous = if (stored == null) JSONObject() else JSONObject(stored)
            val current = JSONObject()
            val previouslyTrackedMessages = previous.optBoolean("_messages_enabled", true)
            var changedStatuses = false
            var changedMessages = false
            var changedSearches = false
            current.put("_messages_enabled", messagesEnabled)

            suspend fun inspect(ref: DocumentReference, status: String, employer: Boolean) {
                val last = if (messagesEnabled) ref.collection("messages").orderBy("createdAt", Query.Direction.DESCENDING).limit(1).get(Source.SERVER).await().documents.firstOrNull() else null
                val value = JSONObject().put("status", status).put("message", last?.id.orEmpty())
                val key = ref.path
                val old = previous.optJSONObject(key)
                val changes = detectActivityChanges(stored != null, old?.optString("status"), old?.optString("message"), status, last?.id, last?.getString("senderId"), uid, employer, previouslyTrackedMessages)
                if (statusesEnabled && changes.status) changedStatuses = true
                if (messagesEnabled && changes.message) changedMessages = true
                current.put(key, value)
            }

            firestore.collectionGroup("applications").whereEqualTo("applicantId", uid).get(Source.SERVER).await().documents.forEach { doc ->
                inspect(doc.reference, doc.getString("status").orEmpty(), false)
            }
            firestore.collection("opportunities").whereEqualTo("ownerId", uid).get(Source.SERVER).await().documents.forEach { job ->
                job.reference.collection("applications").get(Source.SERVER).await().documents.forEach { doc ->
                    inspect(doc.reference, doc.getString("status").orEmpty(), true)
                }
            }
            if (searchesEnabled) {
                val searches = readSavedSearches(prefs, uid).filter { it.alertEnabled }
                val matched = JSONArray()
                if (searches.isNotEmpty()) {
                    val now = System.currentTimeMillis() / 1000
                    firestore.collection("opportunities").whereEqualTo("status", "published").get(Source.SERVER).await().documents.forEach { doc ->
                        val item = Opportunity(
                            id = doc.id, ownerId = doc.getString("ownerId").orEmpty(), title = doc.getString("title").orEmpty(),
                            organization = doc.getString("ownerName").orEmpty(), category = doc.getString("category").orEmpty(),
                            location = doc.getString("location").orEmpty(), pay = doc.getString("pay").orEmpty(), duration = doc.getString("duration").orEmpty(),
                            description = doc.getString("description").orEmpty(), requirements = doc.getString("requirements").orEmpty(),
                            vacancies = (doc.getLong("vacancies") ?: 1).toInt(), selectedCount = (doc.getLong("selectedCount") ?: 0).toInt(), own = doc.getString("ownerId") == uid,
                            status = doc.getString("status").orEmpty(), createdAtSeconds = doc.getTimestamp("createdAt")?.seconds ?: 0L,
                            noExperienceRequired = doc.getBoolean("noExperienceRequired"), workMode = doc.getString("workMode"), applicationDeadlineSeconds = doc.getTimestamp("applicationDeadline")?.seconds,
                        )
                        searches.filter { it.matches(item, now) }.forEach { search -> matched.put("${search.id}:${item.id}") }
                    }
                }
                val old = previous.optJSONArray("_search_matches") ?: JSONArray()
                val known = (0 until old.length()).mapNotNull { old.optString(it).takeIf(String::isNotBlank) }.toSet()
                changedSearches = stored != null && (0 until matched.length()).map { matched.optString(it) }.any { it.isNotBlank() && it !in known }
                current.put("_search_matches", matched)
            }
            if (services.auth.currentUser?.uid != uid || !prefs.getBoolean("avisos_periodicos", false)) return Result.success()
            state.edit().putString(uid, current.toString()).apply()
            if (changedStatuses && prefs.getBoolean("avisar_postulaciones", true)) showNotification("actividad")
            if (changedMessages && prefs.getBoolean("avisar_mensajes", true)) showNotification("mensajes")
            if (changedSearches && prefs.getBoolean("avisar_busquedas", false)) showNotification("explorar")
            Result.success()
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            Result.retry()
        }
    }

    private fun showNotification(destination: String) {
        val isMessage = destination == "mensajes"
        val isSearch = destination == "explorar"
        val channel = when { isMessage -> "mensajes_v2"; isSearch -> "busquedas_v1"; else -> "postulaciones_v2" }
        val notificationId = when { isMessage -> 1002; isSearch -> 1003; else -> 1001 }
        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(channel, if (isMessage) "Mensajes" else if (isSearch) "Búsquedas guardadas" else "Postulaciones", NotificationManager.IMPORTANCE_DEFAULT))
        val target = Intent(applicationContext, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra("notification_destination", destination)
        val intent = PendingIntent.getActivity(applicationContext, notificationId, target, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(applicationContext, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(if (isMessage) "Novedades en tus mensajes" else if (isSearch) "Hay oportunidades para tu búsqueda" else "Novedades en tus postulaciones")
            .setContentText(if (isMessage) "Revisa tus conversaciones en TuEmpuje" else if (isSearch) "Revisa las oportunidades que coinciden con tus filtros" else "Revisa tu actividad en TuEmpuje")
            .setContentIntent(intent)
            .setAutoCancel(true)
            .build()
        if (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            NotificationManagerCompat.from(applicationContext).notify(notificationId, notification)
        }
    }
}

private fun readSavedSearches(prefs: android.content.SharedPreferences, uid: String): List<SavedSearch> = runCatching {
    val values = JSONArray(prefs.getString("busquedas_guardadas_$uid", "[]"))
    buildList {
        for (index in 0 until values.length()) {
            val value = values.optJSONObject(index) ?: continue
            val id = value.optString("id").takeIf { it.isNotBlank() } ?: continue
            val name = value.optString("name").takeIf { it.isNotBlank() } ?: continue
            add(SavedSearch(id, name, value.optString("query"), value.optString("category", "Todas"), value.optString("location"), value.optString("mode"), value.optBoolean("onlyAvailable"), value.optBoolean("noExperience"), value.optInt("recentDays").coerceIn(0, 30), value.optBoolean("alertEnabled", true), value.optLong("lastViewedAtSeconds", 0L)))
        }
    }.take(8)
}.getOrDefault(emptyList())
