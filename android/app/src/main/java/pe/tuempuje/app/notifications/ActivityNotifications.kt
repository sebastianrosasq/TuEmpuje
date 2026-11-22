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
import pe.tuempuje.app.MainActivity
import pe.tuempuje.app.R
import pe.tuempuje.app.data.FirebaseEnvironment
import java.util.concurrent.TimeUnit

object NotificationScheduler {
    private const val TAG = "tuempuje-activity-checks"
    fun update(context: Context, uid: String?, enabled: Boolean, messages: Boolean, statuses: Boolean, minutes: Int) {
        val manager = WorkManager.getInstance(context)
        if (!messages || !enabled || uid == null) NotificationManagerCompat.from(context).cancel(1002)
        if (!statuses || !enabled || uid == null) NotificationManagerCompat.from(context).cancel(1001)
        if (uid != null && enabled && !messages && statuses) {
            val state = context.getSharedPreferences("avisos_estado", Context.MODE_PRIVATE)
            state.getString(uid, null)?.let { stored ->
                runCatching { JSONObject(stored).put("_messages_enabled", false).toString() }.getOrNull()?.let { state.edit().putString(uid, it).apply() }
            }
        }
        if (!enabled || uid == null || (!messages && !statuses)) {
            manager.cancelUniqueWork(TAG)
            if (uid != null && (!enabled || (!messages && !statuses))) context.getSharedPreferences("avisos_estado", Context.MODE_PRIVATE).edit().remove(uid).apply()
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
        if (!enabled) return Result.success()
        if (!messagesEnabled && !statusesEnabled) return Result.success()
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
            if (services.auth.currentUser?.uid != uid || !prefs.getBoolean("avisos_periodicos", false)) return Result.success()
            state.edit().putString(uid, current.toString()).apply()
            if (changedStatuses && prefs.getBoolean("avisar_postulaciones", true)) showNotification("actividad")
            if (changedMessages && prefs.getBoolean("avisar_mensajes", true)) showNotification("mensajes")
            Result.success()
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            Result.retry()
        }
    }

    private fun showNotification(destination: String) {
        val isMessage = destination == "mensajes"
        val channel = if (isMessage) "mensajes_v2" else "postulaciones_v2"
        val notificationId = if (isMessage) 1002 else 1001
        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(channel, if (isMessage) "Mensajes" else "Postulaciones", NotificationManager.IMPORTANCE_DEFAULT))
        val target = Intent(applicationContext, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra("notification_destination", destination)
        val intent = PendingIntent.getActivity(applicationContext, notificationId, target, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(applicationContext, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(if (isMessage) "Novedades en tus mensajes" else "Novedades en tus postulaciones")
            .setContentText(if (isMessage) "Revisa tus conversaciones en TuEmpuje" else "Revisa tu actividad en TuEmpuje")
            .setContentIntent(intent)
            .setAutoCancel(true)
            .build()
        if (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            NotificationManagerCompat.from(applicationContext).notify(notificationId, notification)
        }
    }
}
