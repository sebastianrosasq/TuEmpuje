package pe.tuempuje.app.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import pe.tuempuje.app.domain.model.Opportunity
import pe.tuempuje.app.data.SavedDatabase
import pe.tuempuje.app.data.SavedOpportunity
import pe.tuempuje.app.data.SavedSearch
import pe.tuempuje.app.widgets.SavedOpportunitiesWidget
import org.json.JSONArray
import org.json.JSONObject

enum class DisplayMode { SYSTEM, LIGHT, DARK }

/** Un solo control de movimiento en lugar de tres interruptores sueltos. */
enum class MotionLevel(val label: String, val description: String) {
    FULL("Completas", "Fondo en movimiento y Empu explora las pantallas vacías"),
    SIMPLE("Sencillas", "Transiciones y reacciones de Empu, sin fondo en movimiento"),
    NONE("Ninguna", "Sin movimiento decorativo; se mantienen las confirmaciones"),
}

internal fun motionLevelOf(reduceMotion: Boolean, animatedBackground: Boolean, ambientActions: Boolean): MotionLevel = when {
    reduceMotion -> MotionLevel.NONE
    animatedBackground && ambientActions -> MotionLevel.FULL
    else -> MotionLevel.SIMPLE
}

/**
 * La interfaz define composición, componentes y jerarquía. No es una paleta.
 * La elección se guarda separada para que cualquier interfaz admita cualquier color.
 */
enum class InterfaceStyle(val label: String, val description: String) {
    EDITORIAL("Editorial", "Directa, tipográfica y compacta"),
    IMPULSO("Impulso", "Espacial, luminosa y modular"),
    PASAPORTE("Pasaporte", "Cálida, narrativa y basada en hitos"),
}

/** Paletas disponibles. Valores retirados guardados en versiones anteriores migran a Flujo. */
enum class VisualStyle(val label: String, val description: String) {
    FLUJO("Flujo", "Verde intenso y formas en movimiento"),
    PRISMA("Prisma", "Violeta y reflejos geométricos"),
    HORIZONTE("Horizonte", "Índigo y luz coral"),
}

internal fun interfaceStyleFromStorage(value: String?): InterfaceStyle =
    InterfaceStyle.entries.firstOrNull { it.name == value } ?: InterfaceStyle.IMPULSO

internal fun visualStyleFromStorage(value: String?): VisualStyle =
    VisualStyle.entries.firstOrNull { it.name == value } ?: VisualStyle.FLUJO

internal fun darkAppearance(style: VisualStyle, display: DisplayMode, systemDark: Boolean): Boolean =
    when (display) {
        DisplayMode.SYSTEM -> systemDark
        DisplayMode.LIGHT -> false
        DisplayMode.DARK -> true
    }

class AppPreferences(context: Context) {
    private val appContext = context.applicationContext
    private val storage = appContext.getSharedPreferences("apariencia", Context.MODE_PRIVATE)
    private var accountScope: String? = null
    private val savedDao = SavedDatabase.get(appContext).saved()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val savedLock = Mutex()
    private var accountJob: Job? = null

    var purpose by mutableStateOf(storage.getString("proposito", null))
        private set
    var interests by mutableStateOf(storage.getStringSet("intereses", emptySet()).orEmpty().toSet())
        private set

    fun updatePurpose(value: String, selected: Set<String>) {
        purpose = value
        interests = selected.toSet()
        storage.edit().putString("proposito", value).putStringSet("intereses", selected.toSet()).apply()
    }

    var displayMode by mutableStateOf(
        DisplayMode.entries.firstOrNull { it.name == storage.getString("tema", DisplayMode.SYSTEM.name) }
            ?: DisplayMode.SYSTEM,
    )
        private set
    var visualStyle by mutableStateOf(visualStyleFromStorage(storage.getString("estilo_visual", VisualStyle.FLUJO.name)))
        private set
    var interfaceStyle by mutableStateOf(interfaceStyleFromStorage(storage.getString("interfaz_visual", null)))
        private set
    /** La bienvenida animada se ve una sola vez por instalación. */
    var introSeen by mutableStateOf(storage.getBoolean("bienvenida_vista", false))
        private set
    fun markIntroSeen() { introSeen = true; storage.edit().putBoolean("bienvenida_vista", true).apply() }
    var exploreHeroHidden by mutableStateOf(storage.getBoolean("portada_oculta", false))
        private set
    fun hideExploreHero() { exploreHeroHidden = true; storage.edit().putBoolean("portada_oculta", true).apply() }
    var reduceMotion by mutableStateOf(storage.getBoolean("reducir_movimiento", false))
        private set
    // Apagado por defecto: el fondo en movimiento cuesta batería y no aporta a la tarea.
    var animatedBackground by mutableStateOf(storage.getBoolean("fondo_animado", false))
        private set
    var showMascot by mutableStateOf(storage.getBoolean("mostrar_empu", true))
        private set
    var empuAmbientActions by mutableStateOf(storage.getBoolean("empu_acciones_ambiente", true))
        private set
    var empuSuggestions by mutableStateOf(storage.getBoolean("empu_sugerencias", true))
        private set
    var backgroundNotifications by mutableStateOf(storage.getBoolean("avisos_periodicos", false))
        private set
    var notifyMessages by mutableStateOf(storage.getBoolean("avisar_mensajes", true))
        private set
    var notifyStatuses by mutableStateOf(storage.getBoolean("avisar_postulaciones", true))
        private set
    var notifySavedSearches by mutableStateOf(storage.getBoolean("avisar_busquedas", false))
        private set
    var notificationMinutes by mutableIntStateOf(storage.getInt("frecuencia_avisos", 60).let { if (it == 30) 30 else 60 })
        private set
    var savedItems by mutableStateOf<List<SavedOpportunity>>(emptyList())
        private set
    val savedIds: Set<String> get() = savedItems.mapTo(mutableSetOf()) { it.id }
    var savedError by mutableStateOf<String?>(null)
        private set
    var savedLoading by mutableStateOf(true)
        private set
    var savedSearches by mutableStateOf<List<SavedSearch>>(emptyList())
        private set
    var applicationNotes by mutableStateOf<Map<String, String>>(emptyMap())
        private set

    init { selectAccount(null) }

    fun updateDisplayMode(value: DisplayMode) {
        displayMode = value
        storage.edit().putString("tema", value.name).apply()
    }

    fun updateVisualStyle(value: VisualStyle) {
        visualStyle = value
        storage.edit().putString("estilo_visual", value.name).apply()
    }

    fun updateInterfaceStyle(value: InterfaceStyle) {
        interfaceStyle = value
        storage.edit().putString("interfaz_visual", value.name).apply()
    }

    val motionLevel: MotionLevel get() = motionLevelOf(reduceMotion, animatedBackground, empuAmbientActions)

    fun updateMotionLevel(level: MotionLevel) {
        updateReduceMotion(level == MotionLevel.NONE)
        updateAnimatedBackground(level == MotionLevel.FULL)
        updateEmpuAmbientActions(level == MotionLevel.FULL)
    }

    fun updateReduceMotion(value: Boolean) {
        reduceMotion = value
        storage.edit().putBoolean("reducir_movimiento", value).apply()
    }

    fun updateAnimatedBackground(value: Boolean) {
        animatedBackground = value
        storage.edit().putBoolean("fondo_animado", value).apply()
    }

    fun updateShowMascot(value: Boolean) {
        showMascot = value
        storage.edit().putBoolean("mostrar_empu", value).apply()
    }

    fun updateEmpuAmbientActions(value: Boolean) {
        empuAmbientActions = value
        storage.edit().putBoolean("empu_acciones_ambiente", value).apply()
    }

    fun updateEmpuSuggestions(value: Boolean) {
        empuSuggestions = value
        storage.edit().putBoolean("empu_sugerencias", value).apply()
    }

    fun updateBackgroundNotifications(value: Boolean) {
        backgroundNotifications = value
        storage.edit().putBoolean("avisos_periodicos", value).apply()
    }

    fun updateNotifyMessages(value: Boolean) { notifyMessages = value; storage.edit().putBoolean("avisar_mensajes", value).apply() }
    fun updateNotifyStatuses(value: Boolean) { notifyStatuses = value; storage.edit().putBoolean("avisar_postulaciones", value).apply() }
    fun updateNotifySavedSearches(value: Boolean) { notifySavedSearches = value; storage.edit().putBoolean("avisar_busquedas", value).apply() }
    fun updateNotificationMinutes(value: Int) {
        notificationMinutes = if (value == 30) 30 else 60
        storage.edit().putInt("frecuencia_avisos", notificationMinutes).apply()
    }

    fun saveSearch(
        name: String,
        query: String,
        category: String,
        location: String,
        mode: String,
        onlyAvailable: Boolean,
        noExperience: Boolean,
        recentDays: Int,
    ) {
        val account = accountScope ?: return
        val cleanName = name.trim().take(42).ifBlank { "Mi búsqueda" }
        val search = SavedSearch(
            id = "${System.currentTimeMillis()}-${cleanName.hashCode()}", name = cleanName, query = query.trim().take(120),
            category = category, location = location.trim().take(100), mode = mode, onlyAvailable = onlyAvailable,
            noExperience = noExperience, recentDays = recentDays.coerceIn(0, 30),
            lastViewedAtSeconds = System.currentTimeMillis() / 1000,
        )
        savedSearches = (listOf(search) + savedSearches).take(8)
        persistSearches(account)
    }

    fun removeSavedSearch(id: String) {
        val account = accountScope ?: return
        savedSearches = savedSearches.filterNot { it.id == id }
        persistSearches(account)
    }

    fun updateSavedSearchAlert(id: String, enabled: Boolean) {
        val account = accountScope ?: return
        savedSearches = savedSearches.map { search ->
            if (search.id == id) search.copy(alertEnabled = enabled) else search
        }
        persistSearches(account)
    }

    fun markSavedSearchViewed(id: String, whenViewed: Long = System.currentTimeMillis() / 1000) {
        val account = accountScope ?: return
        savedSearches = savedSearches.map { search ->
            if (search.id == id) search.copy(lastViewedAtSeconds = whenViewed) else search
        }
        persistSearches(account)
    }

    private fun persistSearches(account: String) {
        val array = JSONArray()
        savedSearches.forEach { search ->
            array.put(JSONObject()
                .put("id", search.id).put("name", search.name).put("query", search.query).put("category", search.category)
                .put("location", search.location).put("mode", search.mode).put("onlyAvailable", search.onlyAvailable)
                .put("noExperience", search.noExperience).put("recentDays", search.recentDays)
                .put("alertEnabled", search.alertEnabled).put("lastViewedAtSeconds", search.lastViewedAtSeconds))
        }
        storage.edit().putString("busquedas_guardadas_$account", array.toString()).apply()
    }

    private fun loadSearches(account: String): List<SavedSearch> = runCatching {
        val array = JSONArray(storage.getString("busquedas_guardadas_$account", "[]"))
        buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val id = item.optString("id").takeIf { it.isNotBlank() } ?: continue
                val name = item.optString("name").trim().take(42).takeIf { it.isNotBlank() } ?: continue
                add(SavedSearch(id, name, item.optString("query").take(120), item.optString("category", "Todas"),
                    item.optString("location").take(100), item.optString("mode"), item.optBoolean("onlyAvailable"),
                    item.optBoolean("noExperience"), item.optInt("recentDays").coerceIn(0, 30),
                    item.optBoolean("alertEnabled", true), item.optLong("lastViewedAtSeconds", 0L)))
            }
        }.take(8)
    }.getOrDefault(emptyList())

    fun applicationNote(opportunityId: String): String = applicationNotes[opportunityId].orEmpty()

    fun saveApplicationNote(opportunityId: String, note: String) {
        val account = accountScope ?: return
        val clean = note.trim().take(300)
        applicationNotes = if (clean.isBlank()) applicationNotes - opportunityId else applicationNotes + (opportunityId to clean)
        val values = JSONObject()
        applicationNotes.forEach { (id, text) -> values.put(id, text) }
        storage.edit().putString("notas_postulacion_$account", values.toString()).apply()
    }

    private fun loadApplicationNotes(account: String): Map<String, String> = runCatching {
        val values = JSONObject(storage.getString("notas_postulacion_$account", "{}") ?: "{}")
        buildMap {
            values.keys().forEach { id ->
                values.optString(id).trim().take(300).takeIf { it.isNotBlank() }?.let { put(id, it) }
            }
        }
    }.getOrDefault(emptyMap())

    fun toggleSaved(opportunity: Opportunity) {
        val account = accountScope ?: return
        scope.launch {
            try {
                savedLock.withLock {
                    if (savedDao.contains(account, opportunity.id)) savedDao.remove(account, opportunity.id)
                    else savedDao.save(SavedOpportunity.from(account, opportunity))
                }
                savedError = null
                SavedOpportunitiesWidget().updateAll(appContext)
            } catch (_: Exception) {
                savedError = "No se pudo actualizar el guardado en este dispositivo"
            }
        }
    }

    fun removeSaved(id: String) {
        val account = accountScope ?: return
        scope.launch {
            try {
                savedLock.withLock { savedDao.remove(account, id) }
                savedError = null
                SavedOpportunitiesWidget().updateAll(appContext)
            } catch (_: Exception) {
                savedError = "No se pudo quitar el guardado en este dispositivo"
            }
        }
    }

    fun refreshSaved(opportunities: List<Opportunity>) {
        val account = accountScope ?: return
        val saved = savedIds
        if (saved.isEmpty()) return
        scope.launch {
            try {
                savedLock.withLock {
                    opportunities.filter { it.id in saved }.forEach {
                        if (savedDao.contains(account, it.id)) savedDao.save(SavedOpportunity.from(account, it))
                    }
                }
            } catch (_: Exception) {
                savedError = "No se pudieron actualizar las copias guardadas"
            }
        }
    }

    fun selectAccount(uid: String?) {
        val next = uid ?: "invitado"
        if (next == accountScope) return
        accountScope = next
        accountJob?.cancel()
        savedItems = emptyList()
        savedSearches = loadSearches(next)
        applicationNotes = loadApplicationNotes(next)
        savedError = null
        savedLoading = true
        accountJob = scope.launch {
            try {
                savedLock.withLock {
                    if (!storage.getBoolean("migrado_room_$next", false)) {
                        val previous = storage.getStringSet("guardados_$next", emptySet()).orEmpty().toSet()
                        savedDao.migrate(previous.map { SavedOpportunity(account = next, id = it) })
                        storage.edit().putBoolean("migrado_room_$next", true).apply()
                    }
                }
                savedDao.observe(next).collect { savedItems = it; savedLoading = false }
            } catch (exception: kotlinx.coroutines.CancellationException) {
                throw exception
            } catch (_: Exception) {
                savedError = "No se pudieron cargar los guardados de este dispositivo"
                savedLoading = false
            }
        }
    }

    fun close() { scope.cancel() }
}

val LocalAppPreferences = staticCompositionLocalOf<AppPreferences?> { null }
