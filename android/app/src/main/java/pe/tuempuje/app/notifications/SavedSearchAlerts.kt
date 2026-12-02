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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pe.tuempuje.app.MainActivity
import pe.tuempuje.app.R
import pe.tuempuje.app.data.SavedSearch
import pe.tuempuje.app.data.matches
import pe.tuempuje.app.domain.model.Opportunity

/** Uses only the feed already observed by the foreground app; never makes an extra query. */
internal object SavedSearchAlerts {
    suspend fun observe(context: Context, uid: String?, enabled: Boolean, searches: List<SavedSearch>, feed: List<Opportunity>) = withContext(Dispatchers.IO) {
        if (uid == null) return@withContext
        val prefs = context.getSharedPreferences("saved_search_matches", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis() / 1000
        val matches = searches.filter { it.alertEnabled }.flatMap { search -> feed.filter { !it.own && search.matches(it, now) }.map { "${search.id}/${it.id}" } }.toSet()
        val previous = prefs.getStringSet(uid, null)?.toSet()
        prefs.edit().putStringSet(uid, matches).apply()
        if (!enabled || previous == null || (matches - previous).isEmpty()) return@withContext
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return@withContext
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel("saved-searches", "Búsquedas guardadas", NotificationManager.IMPORTANCE_DEFAULT))
        val intent = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra("notification_destination", "explorar")
        val pending = PendingIntent.getActivity(context, 1003, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        try { manager.notify(1003, NotificationCompat.Builder(context, "saved-searches").setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Hay oportunidades para tus búsquedas").setContentText("Revisa las coincidencias actualizadas en Explorar")
            .setAutoCancel(true).setContentIntent(pending).setVisibility(NotificationCompat.VISIBILITY_PRIVATE).build()) } catch (_: SecurityException) { }
    }
}
