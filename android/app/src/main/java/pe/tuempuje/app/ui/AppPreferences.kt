package pe.tuempuje.app.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.*
import pe.tuempuje.app.data.SettingsRepository
import pe.tuempuje.app.data.SettingsSnapshot
import pe.tuempuje.app.data.SavedRepository
import pe.tuempuje.app.data.SavedState
import pe.tuempuje.app.domain.model.Opportunity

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

/** UI adapter: persistence and account-scoped operations live in repositories. */
class AppPreferences(context: Context) {
    private val settings = SettingsRepository(context)
    private val saved = SavedRepository(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var snapshot by mutableStateOf(settings.initial)
    private var localData by mutableStateOf(SavedState())
    var settingsReady by mutableStateOf(false)
        private set
    var settingsError by mutableStateOf<String?>(null)
        private set

    init {
        scope.launch {
            try {
                settings.data.collect {
                    snapshot = it
                    settingsError = it.storageError
                    settingsReady = true
                }
            } catch (cancelled: CancellationException) { throw cancelled
            } catch (_: Exception) {
                settingsError = "No se pudieron cargar tus ajustes"
                settingsReady = true
            }
        }
        scope.launch { saved.state.collect { localData = it } }
        saved.selectAccount(null)
    }

    private fun update(change: (SettingsSnapshot) -> SettingsSnapshot) {
        scope.launch {
            try { settings.update(change); settingsError = null
            } catch (cancelled: CancellationException) { throw cancelled
            } catch (_: Exception) { settingsError = "No se pudo guardar el ajuste. Inténtalo otra vez" }
        }
    }

    val purpose get() = snapshot.purpose
    val interests get() = snapshot.interests
    val displayMode get() = DisplayMode.entries.firstOrNull { it.name == snapshot.displayMode } ?: DisplayMode.SYSTEM
    val visualStyle get() = visualStyleFromStorage(snapshot.visualStyle)
    val interfaceStyle get() = interfaceStyleFromStorage(snapshot.interfaceStyle)
    val introSeen get() = snapshot.introSeen
    val exploreHeroHidden get() = snapshot.exploreHeroHidden
    val reduceMotion get() = snapshot.reduceMotion
    val animatedBackground get() = snapshot.animatedBackground
    val showMascot get() = snapshot.showMascot
    val empuAmbientActions get() = snapshot.empuAmbientActions
    val empuSuggestions get() = snapshot.empuSuggestions
    val backgroundNotifications get() = snapshot.backgroundNotifications
    val notifyMessages get() = snapshot.notifyMessages
    val notifyStatuses get() = snapshot.notifyStatuses
    val notifySavedSearches get() = snapshot.notifySavedSearches
    val notificationMinutes get() = snapshot.notificationMinutes
    val motionLevel get() = motionLevelOf(reduceMotion, animatedBackground, empuAmbientActions)
    val savedItems get() = localData.items
    val hiddenIds get() = localData.hiddenIds
    val savedIds get() = savedItems.mapTo(mutableSetOf()) { it.id }
    val savedSearches get() = localData.searches
    val applicationNotes get() = localData.notes
    val savedLoading get() = localData.loading
    val savedError get() = localData.error

    fun updatePurpose(value: String, selected: Set<String>) = update { it.copy(purpose = value, interests = selected.toSet()) }
    fun updateDisplayMode(value: DisplayMode) = update { it.copy(displayMode = value.name) }
    fun updateVisualStyle(value: VisualStyle) = update { it.copy(visualStyle = value.name) }
    fun updateInterfaceStyle(value: InterfaceStyle) = update { it.copy(interfaceStyle = value.name) }
    fun markIntroSeen() = update { it.copy(introSeen = true) }
    fun hideExploreHero() = update { it.copy(exploreHeroHidden = true) }
    fun updateExploreHeroVisible(value: Boolean) = update { it.copy(exploreHeroHidden = !value) }
    fun updateReduceMotion(value: Boolean) = update { it.copy(reduceMotion = value) }
    fun updateAnimatedBackground(value: Boolean) = update { it.copy(animatedBackground = value) }
    fun updateShowMascot(value: Boolean) = update { it.copy(showMascot = value) }
    fun updateEmpuAmbientActions(value: Boolean) = update { it.copy(empuAmbientActions = value) }
    fun updateEmpuSuggestions(value: Boolean) = update { it.copy(empuSuggestions = value) }
    fun updateBackgroundNotifications(value: Boolean) = update { it.copy(backgroundNotifications = value) }
    fun updateNotifyMessages(value: Boolean) = update { it.copy(notifyMessages = value) }
    fun updateNotifyStatuses(value: Boolean) = update { it.copy(notifyStatuses = value) }
    fun updateNotifySavedSearches(value: Boolean) = update { it.copy(notifySavedSearches = value) }
    fun updateNotificationMinutes(value: Int) = update { it.copy(notificationMinutes = if (value == 30) 30 else 60) }
    fun updateMotionLevel(level: MotionLevel) = update { it.copy(reduceMotion = level == MotionLevel.NONE,
        animatedBackground = level == MotionLevel.FULL, empuAmbientActions = level == MotionLevel.FULL) }

    fun selectAccount(uid: String?) = saved.selectAccount(uid)
    fun saveSearch(name: String, query: String, category: String, location: String, mode: String,
        onlyAvailable: Boolean, noExperience: Boolean, recentDays: Int, contractType: String = "", jornada: String = "", minimumEducation: String = "", maxExperienceMonths: Int? = null, inclusiveOnly: Boolean = false) =
        saved.saveSearch(name, query, category, location, mode, onlyAvailable, noExperience, recentDays, contractType, jornada, minimumEducation, maxExperienceMonths, inclusiveOnly)
    fun removeSavedSearch(id: String) = saved.removeSavedSearch(id)
    fun updateSavedSearchAlert(id: String, enabled: Boolean) = saved.updateSavedSearchAlert(id, enabled)
    fun markSavedSearchViewed(id: String, whenViewed: Long = System.currentTimeMillis() / 1000) = saved.markSavedSearchViewed(id, whenViewed)
    fun applicationNote(opportunityId: String) = applicationNotes[opportunityId].orEmpty()
    fun saveApplicationNote(opportunityId: String, note: String) = saved.saveApplicationNote(opportunityId, note)
    fun toggleSaved(opportunity: Opportunity) = saved.toggleSaved(opportunity)
    fun hideOpportunity(id: String) = saved.hideOpportunity(id)
    fun restoreHidden() = saved.restoreHidden()
    fun removeSaved(id: String) = saved.removeSaved(id)
    fun refreshSaved(opportunities: List<Opportunity>) = saved.refreshSaved(opportunities)
    fun close() { scope.cancel(); saved.close() }
}

val LocalAppPreferences = staticCompositionLocalOf<AppPreferences?> { null }
