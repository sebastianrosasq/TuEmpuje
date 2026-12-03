package pe.tuempuje.app.ui.components

import android.animation.ValueAnimator
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import app.rive.ImageAsset
import app.rive.Result as RiveResult
import app.rive.Rive
import app.rive.RiveFile
import app.rive.RiveFileSource
import app.rive.RiveFrameRate
import app.rive.RivePointerInputMode
import app.rive.ViewModelInstance
import app.rive.rememberImage
import app.rive.rememberRiveFile
import app.rive.rememberRiveWorkerOrNull
import app.rive.rememberViewModelInstanceResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import pe.tuempuje.app.R
import pe.tuempuje.app.ui.InterfaceStyle
import pe.tuempuje.app.ui.LocalAppPreferences
import pe.tuempuje.app.ui.VisualStyle
import kotlin.random.Random

private data class EmpuResources(val file: RiveFile, val palette: ImageAsset?)
private val LocalEmpuResources = staticCompositionLocalOf<EmpuResources?> { null }

/** One worker and decoded file for the app. Individual characters only own their instance. */
@Composable
internal fun EmpuArtworkProvider(content: @Composable () -> Unit) {
    val context = LocalContext.current.applicationContext
    val initialized = remember(context) {
        runCatching { app.rive.runtime.kotlin.core.Rive.init(context) }.isSuccess
    }
    if (!initialized) { content(); return }
    val worker = rememberRiveWorkerOrNull(remember { mutableStateOf(null) })
    if (worker == null) { content(); return }
    val file = rememberRiveFile(RiveFileSource.RawRes.from(R.raw.empu_fiel), worker)
    val palette = LocalAppPreferences.current?.visualStyle ?: VisualStyle.FLUJO
    val resource = when (palette) {
        VisualStyle.FLUJO -> R.raw.empu_flujo
        VisualStyle.PRISMA -> R.raw.empu_prisma
        VisualStyle.HORIZONTE -> R.raw.empu_horizonte
    }
    // Byte reads happen off the UI thread. Decode runs on the shared Rive worker.
    val bytes by produceState<ByteArray?>(null, resource) {
        value = withContext(Dispatchers.IO) { context.resources.openRawResource(resource).use { it.readBytes() } }
    }
    val image = bytes?.let { rememberImage(worker, it) }
    val resolved = if (file is RiveResult.Success) EmpuResources(file.value, (image as? RiveResult.Success)?.value) else null
    CompositionLocalProvider(LocalEmpuResources provides resolved, content = content)
}

/** Explicit facial poses; no emotion is inferred from private messages or personal data. */
internal enum class EmpuExpression(val values: List<Float>) {
    SERENE(listOf(1f, 0f, 252f, 236f, 0f, 0f, 1f, 1f, 0f, 0f)),
    ATTENTIVE(listOf(1.07f, 0f, 244f, 227f, -.05f, .04f, .85f, .6f, 0f, 0f)),
    CURIOUS(listOf(1f, 0f, 243f, 238f, -.15f, .12f, .8f, .55f, 0f, 0f)),
    FOCUSED(listOf(.8f, 0f, 257f, 241f, .12f, -.12f, .6f, .1f, 0f, 0f)),
    THINKING(listOf(.9f, 0f, 244f, 239f, -.2f, .13f, .48f, .12f, 0f, 0f)),
    UNDERSTANDING(listOf(1f, 0f, 246f, 230f, 0f, 0f, .95f, .9f, 0f, 0f)),
    HAPPY(listOf(.9f, 0f, 248f, 232f, -.07f, .07f, 1.07f, 1.2f, 0f, 0f)),
    EXCITED(listOf(1.08f, 0f, 242f, 226f, -.1f, .1f, 0f, 1f, 1f, 0f)),
    PROUD(listOf(.8f, 0f, 249f, 233f, -.08f, .08f, 1.05f, .85f, 0f, 0f)),
    REASSURING(listOf(.88f, 0f, 249f, 233f, -.12f, .12f, .9f, .6f, 0f, 0f)),
    UNCERTAIN(listOf(.9f, 0f, 246f, 240f, -.23f, .18f, .48f, -.1f, 0f, 0f)),
    SURPRISED(listOf(1.14f, 0f, 240f, 224f, -.1f, .1f, 0f, 1f, 0f, 1f)),
    CONCERNED(listOf(.9f, 0f, 248f, 232f, -.25f, .25f, .6f, -.5f, 0f, 0f)),
    DISCOURAGED(listOf(.68f, 0f, 250f, 234f, -.2f, .2f, .7f, -.75f, 0f, 0f)),
    RELIEVED(listOf(.08f, 1f, 252f, 236f, 0f, 0f, .95f, .8f, 0f, 0f)),
    RESTING(listOf(.04f, 1f, 255f, 239f, 0f, 0f, .7f, .45f, 0f, 0f)),
}

private val faceProperties = listOf("eyeOpen", "closedEyes", "browLeftY", "browRightY", "browLeftAngle", "browRightAngle", "smileX", "smileY", "mouthOpen", "mouthO")
private val postureProperties = listOf("lean", "height", "leftGesture", "rightGesture", "capTilt")

// Relative to the ankles and shoulders. A held expression still has a readable
// silhouette when movement is reduced, or when the idle animation goes to sleep.
private fun EmpuExpression.posture() = when (this) {
    EmpuExpression.SERENE -> listOf(0f, 1f, -.93f, .64f, 0f)
    EmpuExpression.ATTENTIVE -> listOf(.035f, 1.014f, -.68f, .18f, -.035f)
    EmpuExpression.CURIOUS -> listOf(.079f, 1.012f, -.52f, .07f, -.068f)
    EmpuExpression.FOCUSED -> listOf(.045f, .976f, -.76f, .53f, .037f)
    EmpuExpression.THINKING -> listOf(-.062f, .985f, -.89f, -.88f, .094f)
    EmpuExpression.UNDERSTANDING -> listOf(-.04f, 1f, -.02f, -.16f, .03f)
    EmpuExpression.HAPPY -> listOf(-.035f, 1.02f, -.37f, -.19f, -.05f)
    EmpuExpression.EXCITED -> listOf(-.018f, 1.03f, .16f, -.16f, -.045f)
    EmpuExpression.PROUD -> listOf(-.045f, 1.028f, -.69f, -.24f, -.055f)
    EmpuExpression.REASSURING -> listOf(.042f, .988f, -.49f, -.24f, .045f)
    EmpuExpression.UNCERTAIN -> listOf(-.074f, .969f, .16f, -.18f, .083f)
    EmpuExpression.SURPRISED -> listOf(-.073f, 1.036f, .46f, -.49f, -.14f)
    EmpuExpression.CONCERNED -> listOf(.048f, .965f, -.6f, -.12f, .07f)
    EmpuExpression.DISCOURAGED -> listOf(.058f, .944f, -1.05f, .7f, .11f)
    EmpuExpression.RELIEVED -> listOf(-.018f, .98f, -.9f, .64f, .02f)
    EmpuExpression.RESTING -> listOf(-.036f, .957f, -.99f, .74f, .08f)
}

internal enum class EmpuWardrobe(val binding: String) {
    WORK("workOpacity"), BUSINESS("businessOpacity"), CREATIVE("creativeOpacity"), CAFE("cafeOpacity"),
    TECH("techOpacity"), LEARNER("learnerOpacity"), LOGISTICS("logisticsOpacity"), ORGANIZER("organizerOpacity");

    companion object {
        fun forCategory(category: String): EmpuWardrobe? = when (category.trim().lowercase()) {
            "creativo", "diseño y edición", "fotografía" -> CREATIVE
            "cafetería", "gastronomía", "restaurantes", "atención en cafetería" -> CAFE
            "logística", "almacén", "reparto", "operaciones y logística" -> LOGISTICS
            "tecnología", "soporte técnico", "programación" -> TECH
            else -> null
        }

        fun forOpportunity(category: String, title: String): EmpuWardrobe? {
            forCategory(category)?.let { return it }
            val terms = title.lowercase().split(Regex("[^\\p{L}]+")).toSet()
            return when {
                terms.any { it in setOf("cafetería", "barista", "café", "barismo", "cocina") } -> CAFE
                terms.any { it in setOf("almacén", "inventario", "reparto", "logística") } -> LOGISTICS
                terms.any { it in setOf("fotografía", "fotógrafo", "edición", "ilustración") } -> CREATIVE
                else -> null
            }
        }
    }
}
internal val LocalEmpuWardrobe = staticCompositionLocalOf<EmpuWardrobe?> { null }

private fun EmpuMood.expression(): EmpuExpression = when (this) {
    EmpuMood.IDLE -> EmpuExpression.SERENE
    EmpuMood.LOOKING, EmpuMood.MESSAGING -> EmpuExpression.ATTENTIVE
    EmpuMood.SEARCHING, EmpuMood.WALKING -> EmpuExpression.CURIOUS
    EmpuMood.LOADING, EmpuMood.WRITING, EmpuMood.REVIEWING_CV -> EmpuExpression.FOCUSED
    EmpuMood.THINKING -> EmpuExpression.THINKING
    EmpuMood.EXPLAINING -> EmpuExpression.UNDERSTANDING
    EmpuMood.HAPPY -> EmpuExpression.HAPPY
    EmpuMood.CELEBRATING -> EmpuExpression.EXCITED
    EmpuMood.SUCCESS -> EmpuExpression.PROUD
    EmpuMood.PASSWORD -> EmpuExpression.RELIEVED
    EmpuMood.EMPTY -> EmpuExpression.UNCERTAIN
    EmpuMood.SURPRISED -> EmpuExpression.SURPRISED
    EmpuMood.ALERT -> EmpuExpression.CONCERNED
    EmpuMood.SAD -> EmpuExpression.REASSURING
    EmpuMood.RUNNING -> EmpuExpression.HAPPY
    EmpuMood.RESTING -> EmpuExpression.RESTING
}

/** No paths or bitmaps rebuilt per frame: the worker advances the layered rig. */
@Composable
internal fun EmpuRiveArtwork(mood: EmpuMood, accessory: EmpuAccessory, modifier: Modifier = Modifier, reacting: Boolean = false, greeting: Boolean = false) {
    val resources = LocalEmpuResources.current
    if (resources == null) { EmpuStaticArtwork(modifier); return }
    val instance = rememberViewModelInstanceResult(resources.file)
    if (instance !is RiveResult.Success) { EmpuStaticArtwork(modifier); return }
    val model = instance.value
    val preferences = LocalAppPreferences.current
    val director = LocalEmpuDirector.current
    val motion = preferences?.reduceMotion != true && ValueAnimator.areAnimatorsEnabled()
    val awake = director?.awake ?: true
    val inTransition = LocalEmpuInTransition.current
    val expression = if (reacting) EmpuExpression.EXCITED else mood.expression()
    val face = remember(model) { EmpuExpression.SERENE.values.toMutableList() }
    val posture = remember(model) { mutableListOf(0f, 1f, 0f, 0f, 0f) }
    val eyePosition = remember(model) { floatArrayOf(0f, 0f) }
    // animate() writes into the Rive model; no per-frame Compose state is read in composition.
    LaunchedEffect(model, expression, motion) {
        val start = face.toList()
        if (!motion) {
            faceProperties.forEachIndexed { index, name -> model.setNumber(name, expression.values[index]); face[index] = expression.values[index] }
            model.setNumber("eyeOpacity", 1f - face[1])
        } else animate(0f, 1f, animationSpec = tween(220, easing = FastOutSlowInEasing)) { fraction, _ ->
            faceProperties.forEachIndexed { index, name ->
                val value = start[index] + (expression.values[index] - start[index]) * fraction
                face[index] = value
                model.setNumber(name, value)
            }
            model.setNumber("eyeOpacity", 1f - face[1])
        }
    }
    LaunchedEffect(model, resources.palette) {
        resources.palette?.let { model.setImage("atlas", it) }
    }
    val route = director?.screen.orEmpty()
    val outfit = when {
        LocalEmpuWardrobe.current != null -> requireNotNull(LocalEmpuWardrobe.current)
        mood == EmpuMood.REVIEWING_CV -> EmpuWardrobe.BUSINESS
        route.startsWith("publicar") || route.startsWith("candidatos") || mood == EmpuMood.MESSAGING -> EmpuWardrobe.ORGANIZER
        mood == EmpuMood.LOADING || mood == EmpuMood.WRITING -> EmpuWardrobe.TECH
        accessory == EmpuAccessory.BUSINESS -> EmpuWardrobe.BUSINESS
        else -> when (preferences?.interfaceStyle ?: InterfaceStyle.IMPULSO) {
            InterfaceStyle.EDITORIAL -> EmpuWardrobe.WORK
            InterfaceStyle.IMPULSO -> EmpuWardrobe.TECH
            InterfaceStyle.PASAPORTE -> EmpuWardrobe.BUSINESS
        }
    }
    val prop = when {
        reacting || greeting -> null
        mood == EmpuMood.MESSAGING -> "phoneOpacity"
        mood == EmpuMood.REVIEWING_CV -> "documentOpacity"
        mood == EmpuMood.WRITING -> "notebookOpacity"
        outfit == EmpuWardrobe.CREATIVE -> "cameraOpacity"
        outfit == EmpuWardrobe.CAFE -> "cupOpacity"
        outfit == EmpuWardrobe.LOGISTICS -> "parcelOpacity"
        else -> null
    }
    LaunchedEffect(model, outfit, prop) {
        EmpuWardrobe.entries.forEach { model.setNumber(it.binding, if (it == outfit) 1f else 0f) }
        model.setNumber("shoesOpacity", 1f)
        listOf("phoneOpacity", "documentOpacity", "notebookOpacity", "cameraOpacity", "cupOpacity", "parcelOpacity").forEach {
            model.setNumber(it, if (it == prop) 1f else 0f)
        }
    }
    val action = when {
        !motion || inTransition -> 0f
        reacting || mood == EmpuMood.CELEBRATING -> 3f
        greeting -> 1f
        mood == EmpuMood.WALKING || mood == EmpuMood.RUNNING -> 2f
        mood in setOf(EmpuMood.THINKING, EmpuMood.REVIEWING_CV, EmpuMood.LOADING, EmpuMood.WRITING) -> 4f
        mood == EmpuMood.EXPLAINING -> 5f
        else -> 0f
    }
    LaunchedEffect(model, action) { model.setNumber("action", action) }
    LaunchedEffect(model, expression, motion, action, prop) {
        val start = posture.toList()
        val end = expression.posture().toMutableList()
        if (action == 1f || action == 2f || action == 3f) {
            end[2] = 0f
            end[3] = 0f
        } else if (prop != null) {
            end[3] = if (action == 4f) .83f else -.39f
        }
        animate(0f, 1f, animationSpec = tween(if (motion) 245 else 0, easing = FastOutSlowInEasing)) { progress, _ ->
            postureProperties.forEachIndexed { i, field ->
                val value = start[i] + (end[i] - start[i]) * progress
                if (posture[i] != value) { posture[i] = value; model.setNumber(field, value) }
            }
        }
    }
    val gaze = director?.gaze ?: androidx.compose.ui.geometry.Offset.Zero
    LaunchedEffect(model, gaze, motion, mood) {
        val target = when (mood) {
            EmpuMood.THINKING -> androidx.compose.ui.geometry.Offset(-3f, -4f)
            EmpuMood.REVIEWING_CV, EmpuMood.WRITING -> androidx.compose.ui.geometry.Offset(-2f, 3f)
            EmpuMood.MESSAGING -> androidx.compose.ui.geometry.Offset(3f, 2f)
            else -> androidx.compose.ui.geometry.Offset.Zero
        }
        val x = if (motion && mood != EmpuMood.PASSWORD) gaze.x * 5f else target.x
        val y = if (motion && mood != EmpuMood.PASSWORD) gaze.y * 5f else target.y
        val startX = eyePosition[0]; val startY = eyePosition[1]
        animate(0f, 1f, animationSpec = tween(if (motion) 190 else 0)) { value, _ ->
            eyePosition[0] = startX + (x - startX) * value; eyePosition[1] = startY + (y - startY) * value
            model.setNumber("gazeX", eyePosition[0]); model.setNumber("gazeY", eyePosition[1])
        }
        delay(900)
        animate(1f, 0f, animationSpec = tween(if (motion) 190 else 0)) { value, _ ->
            eyePosition[0] = target.x + (x - target.x) * value; eyePosition[1] = target.y + (y - target.y) * value
            model.setNumber("gazeX", eyePosition[0]); model.setNumber("gazeY", eyePosition[1])
        }
    }
    LaunchedEffect(model, motion, awake, inTransition) {
        if (!motion || !awake || inTransition) { model.setNumber("blink", 1f); return@LaunchedEffect }
        try {
            while (true) {
                delay(Random.nextLong(3_000, 6_000))
                animate(1f, .06f, animationSpec = tween(55)) { value, _ -> model.setNumber("blink", value) }
                animate(.06f, 1f, animationSpec = tween(65)) { value, _ -> model.setNumber("blink", value) }
            }
        } finally { model.setNumber("blink", 1f) }
    }
    Rive(
        file = resources.file, modifier = modifier, viewModelInstance = model,
        playing = motion && awake && !inTransition,
        pointerInputMode = RivePointerInputMode.Observe,
        frameRate = RiveFrameRate.Capped(60f),
    )
}

@Composable
private fun EmpuStaticArtwork(modifier: Modifier) {
    Image(painterResource(R.drawable.empu_fiel_estatico), contentDescription = null, modifier = modifier)
}
