package pe.tuempuje.app.data

import android.content.Context
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val settingKeys = setOf("proposito", "intereses", "tema", "estilo_visual", "interfaz_visual", "bienvenida_vista", "portada_oculta",
    "reducir_movimiento", "fondo_animado", "mostrar_empu", "empu_acciones_ambiente", "empu_sugerencias", "avisos_periodicos",
    "avisar_mensajes", "avisar_postulaciones", "avisar_busquedas", "frecuencia_avisos")

// One DataStore instance per file. Account data and legacy Room migration markers
// are deliberately excluded from this migration's cleanup.
private val Context.appearanceDataStore by preferencesDataStore(
    name = "tuempuje-settings",
    produceMigrations = { context -> listOf(SharedPreferencesMigration(context, "apariencia", keysToMigrate = settingKeys)) },
)

data class SettingsSnapshot(
    val purpose: String? = null, val interests: Set<String> = emptySet(),
    val displayMode: String = "SYSTEM", val visualStyle: String = "FLUJO", val interfaceStyle: String = "IMPULSO",
    val introSeen: Boolean = false, val exploreHeroHidden: Boolean = false, val reduceMotion: Boolean = false,
    val animatedBackground: Boolean = false, val showMascot: Boolean = true, val empuAmbientActions: Boolean = true,
    val empuSuggestions: Boolean = true, val backgroundNotifications: Boolean = false, val notifyMessages: Boolean = true,
    val notifyStatuses: Boolean = true, val notifySavedSearches: Boolean = false, val notificationMinutes: Int = 60,
    val storageError: String? = null,
)

class SettingsRepository(context: Context) {
    private val appContext = context.applicationContext
    private val store = appContext.appearanceDataStore
    val initial = decode(appContext.getSharedPreferences("apariencia", Context.MODE_PRIVATE).all)
    val data = store.data.map { decode(it.asMap().mapKeys { entry -> entry.key.name }) }.catch { failure ->
        if (failure is IOException) emit(initial.copy(storageError = "No se pudieron leer tus ajustes guardados")) else throw failure
    }

    suspend fun current(): SettingsSnapshot = data.first()

    suspend fun update(transform: (SettingsSnapshot) -> SettingsSnapshot) {
        store.edit { values ->
            val next = transform(decode(values.asMap().mapKeys { it.key.name }))
            val purposeKey = stringPreferencesKey("proposito")
            if (next.purpose == null) values.remove(purposeKey) else values[purposeKey] = next.purpose
            values[stringSetPreferencesKey("intereses")] = next.interests.toSet()
            values[stringPreferencesKey("tema")] = next.displayMode
            values[stringPreferencesKey("estilo_visual")] = next.visualStyle
            values[stringPreferencesKey("interfaz_visual")] = next.interfaceStyle
            values[intPreferencesKey("frecuencia_avisos")] = if (next.notificationMinutes == 30) 30 else 60
            mapOf("bienvenida_vista" to next.introSeen, "portada_oculta" to next.exploreHeroHidden, "reducir_movimiento" to next.reduceMotion,
                "fondo_animado" to next.animatedBackground, "mostrar_empu" to next.showMascot, "empu_acciones_ambiente" to next.empuAmbientActions,
                "empu_sugerencias" to next.empuSuggestions, "avisos_periodicos" to next.backgroundNotifications, "avisar_mensajes" to next.notifyMessages,
                "avisar_postulaciones" to next.notifyStatuses, "avisar_busquedas" to next.notifySavedSearches)
                .forEach { (key, value) -> values[booleanPreferencesKey(key)] = value }
        }
    }

    private fun decode(values: Map<String, *>): SettingsSnapshot {
        fun flag(key: String, fallback: Boolean = false) = values[key] as? Boolean ?: fallback
        return SettingsSnapshot(
            purpose = values["proposito"] as? String,
            interests = (values["intereses"] as? Set<*>)?.filterIsInstance<String>()?.toSet().orEmpty(),
            displayMode = values["tema"] as? String ?: "SYSTEM", visualStyle = values["estilo_visual"] as? String ?: "FLUJO",
            interfaceStyle = values["interfaz_visual"] as? String ?: "IMPULSO", introSeen = flag("bienvenida_vista"), exploreHeroHidden = flag("portada_oculta"),
            reduceMotion = flag("reducir_movimiento"), animatedBackground = flag("fondo_animado"), showMascot = flag("mostrar_empu", true),
            empuAmbientActions = flag("empu_acciones_ambiente", true), empuSuggestions = flag("empu_sugerencias", true),
            backgroundNotifications = flag("avisos_periodicos"), notifyMessages = flag("avisar_mensajes", true),
            notifyStatuses = flag("avisar_postulaciones", true), notifySavedSearches = flag("avisar_busquedas"),
            notificationMinutes = if (values["frecuencia_avisos"] == 30) 30 else 60,
        )
    }
}
