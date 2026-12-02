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
import pe.tuempuje.app.MainActivity
import pe.tuempuje.app.R
import kotlinx.coroutines.CancellationException
import pe.tuempuje.app.data.FirebaseEnvironment
import pe.tuempuje.app.data.SettingsRepository
import java.util.concurrent.TimeUnit

/** Local follow-up only: no background scans, and no claim that the employer has not replied. */
internal object ApplicationFollowUp {
    fun sync(context: Context, uid: String?, statuses: Map<String, String>, submitted: Map<String, Long>, changed: Map<String, Long>) {
        val prefs = context.getSharedPreferences("application_follow_up", Context.MODE_PRIVATE)
        val manager = WorkManager.getInstance(context)
        val previous = prefs.getString("activeUid", null)
        if (previous != uid) {
            previous?.let { old ->
                manager.cancelAllWorkByTag("applications/$old")
                val edit = prefs.edit(); prefs.all.keys.filter { it.startsWith("$old/") }.forEach(edit::remove); edit.apply()
            }
            prefs.edit().putString("activeUid", uid).apply()
        }
        if (uid == null) return
        val known = prefs.all.keys.filter { it.startsWith("$uid/") }.toSet()
        val current = statuses.filterValues { it in setOf("pending", "reviewing", "shortlisted", "interview") }
        known.filter { it.substringAfter("$uid/") !in current }.forEach { key -> manager.cancelUniqueWork(key); prefs.edit().remove(key).apply() }
        current.forEach { (id, status) ->
            val key = "$uid/$id"
            val fingerprint = "$status/${submitted[id] ?: 0}/${changed[id] ?: 0}"
            if (prefs.getString(key, null) != fingerprint) {
                val work = OneTimeWorkRequestBuilder<ApplicationFollowUpWorker>().setInitialDelay(7, TimeUnit.DAYS)
                    .setInputData(workDataOf("uid" to uid, "id" to id, "fingerprint" to fingerprint))
                    .addTag("applications/$uid").build()
                manager.enqueueUniqueWork(key, ExistingWorkPolicy.REPLACE, work)
                prefs.edit().putString(key, fingerprint).apply()
            }
        }
    }
}

class ApplicationFollowUpWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val uid = inputData.getString("uid") ?: return Result.failure()
        val id = inputData.getString("id") ?: return Result.failure()
        val expected = inputData.getString("fingerprint") ?: return Result.failure()
        val prefs = applicationContext.getSharedPreferences("application_follow_up", Context.MODE_PRIVATE)
        if (prefs.getString("activeUid", null) != uid || prefs.getString("$uid/$id", null) != expected) return Result.success()
        val settings = try { SettingsRepository(applicationContext).current() } catch (cancelled: CancellationException) { throw cancelled } catch (_: Exception) { return Result.retry() }
        if (!settings.backgroundNotifications || !settings.notifyStatuses) return Result.success()
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return Result.success()
        val services = FirebaseEnvironment.create(applicationContext) ?: return Result.success()
        if (services.auth.currentUser?.let { it.uid == uid && !it.isAnonymous } != true) return Result.success()
        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel("application-follow-up", "Seguimiento de postulaciones", NotificationManager.IMPORTANCE_DEFAULT))
        val target = Intent(applicationContext, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra("notification_destination", "actividad")
        val token = PendingIntent.getActivity(applicationContext, "$uid/$id".hashCode(), target, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notice = NotificationCompat.Builder(applicationContext, "application-follow-up").setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Revisa cómo va tu postulación").setContentText("Consulta Actividad o tus mensajes para conocer novedades.")
            .setContentIntent(token).setAutoCancel(true).setVisibility(NotificationCompat.VISIBILITY_PRIVATE).build()
        try { manager.notify("follow-up/$uid/$id".hashCode(), notice) } catch (_: SecurityException) { }
        return Result.success()
    }
}
