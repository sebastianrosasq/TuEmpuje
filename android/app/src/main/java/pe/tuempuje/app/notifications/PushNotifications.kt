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
import androidx.core.content.ContextCompat
import androidx.work.*
import com.google.firebase.firestore.FieldValue
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import pe.tuempuje.app.MainActivity
import pe.tuempuje.app.R
import pe.tuempuje.app.data.EdgeServiceClient
import pe.tuempuje.app.data.FirebaseEnvironment
import pe.tuempuje.app.data.FirebaseServices
import pe.tuempuje.app.data.SettingsRepository
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

internal object NotificationEvents {
    @Volatile private var context: Context? = null
    fun attach(value: Context) { context = value.applicationContext }
    fun enqueue(uid: String, job: String, applicant: String, type: String, message: String = "") {
        val context = context ?: return
        val id = listOf(uid, job, applicant, type, message).joinToString("/")
        val work = OneTimeWorkRequestBuilder<NotificationEventWorker>().setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS).setInputData(workDataOf("uid" to uid, "job" to job, "applicant" to applicant, "type" to type, "message" to message))
            .addTag("notification-events/$uid").build()
        runCatching { WorkManager.getInstance(context).enqueueUniqueWork("notify/$id", ExistingWorkPolicy.APPEND_OR_REPLACE, work) }
    }
}

class NotificationEventWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val uid = inputData.getString("uid") ?: return Result.failure()
        val services = FirebaseEnvironment.create(applicationContext) ?: return Result.failure()
        if (services.auth.currentUser?.let { it.uid == uid && !it.isAnonymous } != true) return Result.success()
        return try {
            EdgeServiceClient(services).post("notify-event", JSONObject().put("opportunityId", inputData.getString("job"))
                .put("applicantId", inputData.getString("applicant")).put("type", inputData.getString("type")).put("messageId", inputData.getString("message")))
            Result.success()
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { if (runAttemptCount < 5) Result.retry() else Result.failure() }
    }
}

internal object PushRegistration {
    suspend fun sync(context: Context, services: FirebaseServices, enabled: Boolean, messages: Boolean, statuses: Boolean) = withContext(Dispatchers.IO) {
        val uid = services.auth.currentUser?.takeUnless { it.isAnonymous }?.uid ?: return@withContext
        val token = FirebaseMessaging.getInstance().token.await()
        if (services.auth.currentUser?.uid != uid) return@withContext
        val id = MessageDigest.getInstance("SHA-256").digest(token.toByteArray()).joinToString("") { "%02x".format(it) }
        val allowed = enabled && (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
        services.firestore.collection("users").document(uid).collection("devices").document(id).set(mapOf("schemaVersion" to 1, "token" to token,
            "enabled" to allowed, "messages" to messages, "statuses" to statuses, "platform" to "android", "updatedAt" to FieldValue.serverTimestamp())).await()
    }
}

class TuEmpujeMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        val work = OneTimeWorkRequestBuilder<PushRegistrationWorker>().setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
        WorkManager.getInstance(this).enqueueUniqueWork("register-push-token", ExistingWorkPolicy.REPLACE, work)
    }
    override fun onMessageReceived(message: RemoteMessage) {
        val data = message.data
        val uid = FirebaseEnvironment.create(this)?.auth?.currentUser?.takeUnless { it.isAnonymous }?.uid ?: return
        if (data["recipientId"] != uid || data["eventId"]?.matches(Regex("[a-f0-9]{64}")) != true) return
        val request = OneTimeWorkRequestBuilder<DisplayPushWorker>().setInputData(workDataOf("uid" to uid, "eventId" to data["eventId"], "type" to data["type"], "destination" to data["destination"])).build()
        WorkManager.getInstance(this).enqueueUniqueWork("push/${data["eventId"]}", ExistingWorkPolicy.KEEP, request)
    }
}

class PushRegistrationWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result { return try {
        val services = FirebaseEnvironment.create(applicationContext) ?: return Result.success()
        val settings = SettingsRepository(applicationContext).current()
        PushRegistration.sync(applicationContext, services, settings.backgroundNotifications, settings.notifyMessages, settings.notifyStatuses)
        Result.success()
    } catch (e: CancellationException) { throw e } catch (_: Exception) { if (runAttemptCount < 4) Result.retry() else Result.failure() }
    }
}

class DisplayPushWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val uid = inputData.getString("uid") ?: return Result.failure()
        val services = FirebaseEnvironment.create(applicationContext) ?: return Result.success()
        if (services.auth.currentUser?.uid != uid) return Result.success()
        val settings = try { SettingsRepository(applicationContext).current() } catch (e: CancellationException) { throw e } catch (_: Exception) { return Result.retry() }
        val type = inputData.getString("type")
        if (!settings.backgroundNotifications || (type == "message" && !settings.notifyMessages) || (type != "message" && !settings.notifyStatuses)) return Result.success()
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return Result.success()
        val event = inputData.getString("eventId") ?: return Result.failure()
        val prefs = applicationContext.getSharedPreferences("push_displayed", Context.MODE_PRIVATE)
        if (prefs.contains("$uid/$event")) return Result.success()
        val destination = inputData.getString("destination")?.takeIf { it in setOf("mensajes", "actividad") } ?: "actividad"
        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel("activity-push", "Mensajes y postulaciones", NotificationManager.IMPORTANCE_DEFAULT))
        val target = Intent(applicationContext, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra("notification_destination", destination)
        val pending = PendingIntent.getActivity(applicationContext, "$uid/$event".hashCode(), target, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val title = when (type) { "message" -> "Tienes un nuevo mensaje"; "application" -> "Recibiste una postulación"; else -> "Hay novedades en una postulación" }
        try {
            manager.notify(event, 0, NotificationCompat.Builder(applicationContext, "activity-push").setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title).setContentText("Abre TuEmpuje para consultar los detalles").setContentIntent(pending).setAutoCancel(true).setVisibility(NotificationCompat.VISIBILITY_PRIVATE).build())
            val editor = prefs.edit().putLong("$uid/$event", System.currentTimeMillis())
            prefs.all.filterValues { (it as? Long ?: 0) < System.currentTimeMillis() - 30L * 86400000 }.keys.forEach(editor::remove); editor.apply()
        } catch (_: SecurityException) { }
        return Result.success()
    }
}
