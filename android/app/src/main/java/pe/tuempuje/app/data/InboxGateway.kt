package pe.tuempuje.app.data

import android.content.SharedPreferences

fun interface InboxSubscription { fun remove() }

interface InboxGateway {
    fun observeApplications(jobId: String, callback: (List<InboxApplication>?, Throwable?) -> Unit): InboxSubscription
    fun observeLastMessage(jobId: String, applicantId: String, callback: (InboxLastMessage?, Throwable?) -> Unit): InboxSubscription
}

interface InboxReadStore {
    fun observe(jobId: String, applicantId: String, callback: (String?) -> Unit): InboxSubscription
}

class PreferencesInboxReadStore(private val preferences: SharedPreferences, private val uid: String) : InboxReadStore {
    override fun observe(jobId: String, applicantId: String, callback: (String?) -> Unit): InboxSubscription {
        val key = "$uid/$jobId/$applicantId"
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, changed ->
            if (changed == key) callback(preferences.getString(key, null))
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        callback(preferences.getString(key, null))
        return InboxSubscription { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }
}
