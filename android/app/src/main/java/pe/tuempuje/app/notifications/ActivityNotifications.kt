package pe.tuempuje.app.notifications

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkManager
import androidx.work.WorkerParameters

/** Retires old periodic scans while preserving compatibility with already persisted work. */
object NotificationScheduler {
    private const val TAG = "tuempuje-activity-checks"
    @Suppress("UNUSED_PARAMETER")
    fun update(context: Context, uid: String?, enabled: Boolean, messages: Boolean, statuses: Boolean, savedSearches: Boolean, minutes: Int) {
        WorkManager.getInstance(context).cancelUniqueWork(TAG)
        WorkManager.getInstance(context).cancelAllWorkByTag(TAG)
        val manager = NotificationManagerCompat.from(context)
        if (!enabled || uid == null) manager.cancelAll()
        else {
            if (!messages) manager.cancel(1002)
            if (!statuses) manager.cancel(1001)
            if (!savedSearches) manager.cancel(1003)
        }
    }
}

/** Kept so an old installation can finish/remove its previously scheduled worker. No network reads. */
class ActivityNotificationWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result = Result.success()
}
