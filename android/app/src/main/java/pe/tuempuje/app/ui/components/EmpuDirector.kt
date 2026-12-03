package pe.tuempuje.app.ui.components

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Prioridad de las actuaciones de Empu. Una actuación solo puede reemplazar a otra de prioridad
 * igual o menor: un resultado verificable nunca queda tapado por una sugerencia ambiental.
 */
enum class EmpuPriority { IDLE, CONTEXT, TOUCH, NAVIGATION, OUTCOME }

data class EmpuCue(val id: Long, val priority: EmpuPriority, val source: String, val untilMillis: Long)

/**
 * Fuente única de verdad del movimiento de Empu (Fase 2 del plan).
 *
 * - Una sola actuación activa a la vez, decidida por [EmpuPriority].
 * - Tocar, desplazarse o abrir el teclado cancela lo ambiental ([interrupt]).
 * - Como máximo una sugerencia por visita de pantalla ([claimSuggestion]).
 * - Con movimiento reducido solo se aceptan resultados y toques, sin trayectorias largas.
 */
class EmpuDirector(private val clock: () -> Long = android.os.SystemClock::elapsedRealtime) {
    var active by mutableStateOf<EmpuCue?>(null)
        private set

    /** Cambia cada vez que la persona interactúa; las actuaciones ambientales lo observan para cancelarse. */
    var interruptions by mutableIntStateOf(0)
        private set

    var reduceMotion by mutableStateOf(false)

    /**
     * Los movimientos ambientales (respirar, balancearse, ondas del fondo) solo corren mientras
     * hubo interacción reciente. En reposo la pantalla deja de redibujarse.
     */
    var awake by mutableStateOf(true)
        internal set

    var foreground by mutableStateOf(true)
        internal set
    var gaze by mutableStateOf(Offset.Zero)
        private set

    /** Cambia al entrar a otra pantalla; despierta el movimiento como una interacción. */
    var screenVisits by mutableIntStateOf(0)
        private set

    var screen: String = ""
        private set

    private var nextId = 1L
    private var suggestionShown = false
    private var cameoShown = false
    private var greetingShown = false
    private var suggestions = 0
    private var cameos = 0
    private var lastSuggestion: Long? = null
    private var lastCameo: Long? = null
    private var lastTouch: Long? = null

    private fun current(): EmpuCue? = active?.takeIf { it.untilMillis > clock() }

    /** Devuelve la actuación concedida o `null` si una de mayor prioridad sigue en curso. */
    fun request(priority: EmpuPriority, source: String, durationMillis: Long): EmpuCue? {
        if (!foreground) return null
        if (reduceMotion && priority in setOf(EmpuPriority.IDLE, EmpuPriority.CONTEXT, EmpuPriority.NAVIGATION)) return null
        if (priority == EmpuPriority.TOUCH && lastTouch?.let { clock() - it < 1_500 } == true) return null
        val running = current()
        if (running != null && running.priority > priority) return null
        if (priority == EmpuPriority.TOUCH) lastTouch = clock()
        return EmpuCue(nextId++, priority, source, clock() + durationMillis).also { active = it }
    }

    fun isCurrent(cue: EmpuCue?): Boolean = cue != null && current()?.id == cue.id

    fun release(cue: EmpuCue?) {
        if (cue != null && active?.id == cue.id) active = null
    }

    /** Toque, desplazamiento o teclado: se detiene lo ambiental sin afectar resultados ni navegación. */
    fun interrupt() {
        val running = current()
        if (running != null && running.priority <= EmpuPriority.CONTEXT) active = null
        interruptions++
    }

    /** Solo la primera sugerencia de cada visita de pantalla se muestra. */
    fun claimSuggestion(source: String, durationMillis: Long): EmpuCue? {
        if (!awake || suggestionShown || suggestions >= 3 || lastSuggestion?.let { clock() - it < 60_000 } == true) return null
        val existing = current()?.takeIf { it.source == source && it.priority == EmpuPriority.CONTEXT }
        return (existing ?: request(EmpuPriority.CONTEXT, source, durationMillis))?.also {
            suggestionShown = true; suggestions++; lastSuggestion = clock()
        }
    }

    fun claimCameo(): EmpuCue? {
        if (!awake || cameoShown || cameos >= 3 || lastCameo?.let { clock() - it < 60_000 } == true) return null
        return request(EmpuPriority.CONTEXT, "exploracion", 4_000)?.also {
            cameoShown = true; cameos++; lastCameo = clock()
        }
    }

    fun claimGreeting(): Boolean {
        if (greetingShown || reduceMotion || !foreground) return false
        greetingShown = true
        return true
    }

    /** Geometry only: no field values or message content reaches the mascot. */
    fun lookAt(point: Offset) {
        gaze = Offset(point.x.coerceIn(-1f, 1f), point.y.coerceIn(-1f, 1f))
    }

    fun suspendMotion() {
        foreground = false; awake = false; active = null; interruptions++
    }

    fun enterScreen(route: String?) {
        val next = route.orEmpty()
        if (next == screen) return
        screen = next
        suggestionShown = false
        cameoShown = false
        screenVisits++
        // An outcome from a former destination must not occupy the new screen.
        active = null
    }
}

val LocalEmpuDirector = staticCompositionLocalOf<EmpuDirector?> { null }

/** Tiempo que el movimiento ambiental sigue activo después de la última interacción. */
const val AWAKE_WINDOW_MILLIS = 10_000L

/**
 * Punto único de montaje: crea el director y escucha toques, desplazamientos y teclado sin
 * consumir eventos, de modo que ningún gesto de la app cambia de comportamiento.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmpuProvider(reduceMotion: Boolean = false, content: @Composable () -> Unit) {
    val director = remember { EmpuDirector() }
    director.reduceMotion = reduceMotion
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner, director) {
        fun update() {
            if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                director.foreground = true
                director.interrupt()
            } else director.suspendMotion()
        }
        val observer = LifecycleEventObserver { _, _ -> update() }
        owner.lifecycle.addObserver(observer)
        update()
        onDispose { owner.lifecycle.removeObserver(observer); director.suspendMotion() }
    }
    val imeVisible = WindowInsets.isImeVisible
    LaunchedEffect(imeVisible) { if (imeVisible) director.interrupt() }
    LaunchedEffect(director.interruptions, director.screenVisits, director.foreground) {
        if (!director.foreground) { director.awake = false; return@LaunchedEffect }
        director.awake = true
        kotlinx.coroutines.delay(AWAKE_WINDOW_MILLIS)
        director.awake = false
    }
    CompositionLocalProvider(LocalEmpuDirector provides director) {
        Box(
            Modifier.pointerInput(director) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.type == PointerEventType.Press || event.type == PointerEventType.Scroll) {
                            director.interrupt()
                            event.changes.firstOrNull()?.let { change ->
                                if (size.width > 0 && size.height > 0) director.lookAt(Offset(
                                    change.position.x / size.width * 2f - 1f,
                                    change.position.y / size.height * 2f - 1f,
                                ))
                            }
                        }
                    }
                }
            },
        ) { EmpuArtworkProvider(content) }
    }
}
