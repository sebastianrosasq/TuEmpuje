package pe.tuempuje.app.ui.components

import android.animation.ValueAnimator
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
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

private class EmpuResources(val file: RiveFile) {
    val consumers = mutableStateMapOf<Int, Int>()
    val images = mutableStateMapOf<Int, ImageAsset>()
}
private val LocalEmpuResources = staticCompositionLocalOf<EmpuResources?> { null }

/** One worker and decoded file for the app. Individual characters only own their instance. */
@Composable
internal fun EmpuArtworkProvider(content: @Composable () -> Unit) {
    val context = LocalContext.current.applicationContext
    val initialized = remember(context) {
        runCatching { app.rive.runtime.kotlin.core.Rive.init(context) }.isSuccess
    }
    val worker = if (initialized) rememberRiveWorkerOrNull(remember { mutableStateOf(null) }) else null
    val file = worker?.let { rememberRiveFile(RiveFileSource.RawRes.from(R.raw.empu_fiel), it) }
    val resources = (file as? RiveResult.Success)?.value?.let { remember(it) { EmpuResources(it) } }
    // Keep exactly one call site for the application tree while the renderer starts.
    CompositionLocalProvider(LocalEmpuResources provides resources, content = content)
    if (resources == null) return
    // Shared decode for each visible outfit. Leaving the last consumer disposes
    // the native image through rememberImage instead of keeping all 24 textures.
    resources.consumers.keys.toList().forEach { resId ->
        key(worker, resId) {
            val bytes by produceState<ByteArray?>(null) {
                value = withContext(Dispatchers.IO) { context.resources.openRawResource(resId).use { it.readBytes() } }
            }
            val decoded = bytes?.let { rememberImage(worker, it) }
            if (decoded is RiveResult.Success) {
                DisposableEffect(resources, resId, decoded.value) {
                    resources.images[resId] = decoded.value
                    onDispose { resources.images.remove(resId) }
                }
            }
        }
    }
}

/** Explicit facial poses; no emotion is inferred from private messages or personal data. */
internal enum class EmpuExpression(val values: List<Float>) {
    SERENE(listOf(1f, 0f, 259f, 244f, 0f, 0f, 1f, 13f, 0f, 0f)),
    ATTENTIVE(listOf(1.07f, 0f, 251f, 235f, -.05f, .04f, .85f, 7.8f, 0f, 0f)),
    CURIOUS(listOf(1f, 0f, 250f, 246f, -.15f, .12f, .8f, 7.15f, 0f, 0f)),
    FOCUSED(listOf(.8f, 0f, 264f, 249f, .12f, -.12f, .6f, 1.3f, 0f, 0f)),
    THINKING(listOf(.9f, 0f, 251f, 247f, -.2f, .13f, .48f, 1.56f, 0f, 0f)),
    UNDERSTANDING(listOf(1f, 0f, 253f, 238f, 0f, 0f, .95f, 11.7f, 0f, 0f)),
    HAPPY(listOf(.9f, 0f, 255f, 240f, -.07f, .07f, 1.07f, 15.6f, 0f, 0f)),
    EXCITED(listOf(1.08f, 0f, 249f, 234f, -.1f, .1f, 0f, 13f, 1f, 0f)),
    PROUD(listOf(.8f, 0f, 256f, 241f, -.08f, .08f, 1.05f, 11.05f, 0f, 0f)),
    REASSURING(listOf(.88f, 0f, 256f, 241f, -.12f, .12f, .9f, 7.8f, 0f, 0f)),
    UNCERTAIN(listOf(.9f, 0f, 253f, 248f, -.23f, .18f, .48f, -1.3f, 0f, 0f)),
    SURPRISED(listOf(1.14f, 0f, 247f, 232f, -.1f, .1f, 0f, 13f, 0f, 1f)),
    CONCERNED(listOf(.9f, 0f, 255f, 240f, -.25f, .25f, .6f, -6.5f, 0f, 0f)),
    DISCOURAGED(listOf(.68f, 0f, 257f, 242f, -.2f, .2f, .7f, -9.75f, 0f, 0f)),
    RELIEVED(listOf(.08f, 1f, 259f, 244f, 0f, 0f, .95f, 10.4f, 0f, 0f)),
    RESTING(listOf(.04f, 1f, 262f, 247f, 0f, 0f, .7f, 5.85f, 0f, 0f)),
}

private val faceProperties = listOf("eyeOpen", "closedEyes", "browLeftY", "browRightY", "browLeftAngle", "browRightAngle", "smileX", "smileDepth", "mouthOpen", "mouthO")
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

internal enum class EmpuWardrobe(private val mint: Int, private val lilac: Int, private val coral: Int) {
    WORK(R.raw.empu_flujo_work, R.raw.empu_prisma_work, R.raw.empu_horizonte_work),
    BUSINESS(R.raw.empu_flujo_business, R.raw.empu_prisma_business, R.raw.empu_horizonte_business),
    CREATIVE(R.raw.empu_flujo_creative, R.raw.empu_prisma_creative, R.raw.empu_horizonte_creative),
    CAFE(R.raw.empu_flujo_cafe, R.raw.empu_prisma_cafe, R.raw.empu_horizonte_cafe),
    TECH(R.raw.empu_flujo_tech, R.raw.empu_prisma_tech, R.raw.empu_horizonte_tech),
    LEARNER(R.raw.empu_flujo_learner, R.raw.empu_prisma_learner, R.raw.empu_horizonte_learner),
    LOGISTICS(R.raw.empu_flujo_logistics, R.raw.empu_prisma_logistics, R.raw.empu_horizonte_logistics),
    ORGANIZER(R.raw.empu_flujo_organizer, R.raw.empu_prisma_organizer, R.raw.empu_horizonte_organizer);

    fun atlas(palette: VisualStyle) = when (palette) {
        VisualStyle.FLUJO -> mint
        VisualStyle.PRISMA -> lilac
        VisualStyle.HORIZONTE -> coral
    }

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
    EmpuMood.LOADING, EmpuMood.WRITING, EmpuMood.REVIEWING_CV, EmpuMood.RETRYING -> EmpuExpression.FOCUSED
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
    val outcome = director?.active?.takeIf { it.priority == EmpuPriority.OUTCOME }
    val motion = preferences?.reduceMotion != true && ValueAnimator.areAnimatorsEnabled()
    val awake = director?.awake ?: true
    val inTransition = LocalEmpuInTransition.current
    val expression = when {
        reacting -> EmpuExpression.EXCITED
        outcome?.source == "guardado" -> EmpuExpression.HAPPY
        outcome?.source == "postulacion" -> EmpuExpression.EXCITED
        outcome?.source == "experiencia" -> EmpuExpression.PROUD
        outcome?.source == "cv" -> EmpuExpression.PROUD
        else -> mood.expression()
    }
    val face = remember(model) { EmpuExpression.SERENE.values.toMutableList() }
    val posture = remember(model) { mutableListOf(0f, 1f, 0f, 0f, 0f) }
    val eyePosition = remember(model) { floatArrayOf(0f, 0f) }
    // animate() writes into the Rive model; no per-frame Compose state is read in composition.
    LaunchedEffect(model, expression, motion) {
        val start = face.toList()
        if (!motion || !awake || inTransition) {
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
    val atlas = outfit.atlas(preferences?.visualStyle ?: VisualStyle.FLUJO)
    DisposableEffect(resources, atlas) {
        resources.consumers[atlas] = (resources.consumers[atlas] ?: 0) + 1
        onDispose {
            val remaining = (resources.consumers[atlas] ?: 1) - 1
            if (remaining == 0) resources.consumers.remove(atlas) else resources.consumers[atlas] = remaining
        }
    }
    val image = resources.images[atlas]
    LaunchedEffect(model, image) { if (image != null) model.setImage("atlas", image) }
    LaunchedEffect(model, prop) {
        listOf("phoneOpacity", "documentOpacity", "notebookOpacity", "cameraOpacity", "cupOpacity", "parcelOpacity").forEach {
            model.setNumber(it, if (it == prop) 1f else 0f)
        }
    }
    val action = when {
        !motion || inTransition -> 0f
        outcome?.source == "guardado" -> 8f
        outcome?.source == "postulacion" || outcome?.source == "experiencia" -> 3f
        outcome?.source == "cv" -> 8f
        reacting || mood == EmpuMood.CELEBRATING -> 3f
        greeting -> 1f
        mood == EmpuMood.RUNNING -> 9f
        mood == EmpuMood.WALKING -> 2f
        mood == EmpuMood.WRITING -> 6f
        mood == EmpuMood.MESSAGING -> 7f
        mood == EmpuMood.SUCCESS || mood == EmpuMood.RETRYING -> 8f
        mood == EmpuMood.SAD || mood == EmpuMood.ALERT -> 10f
        mood in setOf(EmpuMood.THINKING, EmpuMood.REVIEWING_CV, EmpuMood.LOADING) -> 4f
        mood == EmpuMood.EXPLAINING -> 5f
        else -> 0f
    }
    LaunchedEffect(model, action) { model.setNumber("action", action) }
    LaunchedEffect(model, expression, motion, action, prop) {
        val start = posture.toList()
        val end = expression.posture().toMutableList()
        if (action == 1f || action == 2f || action == 3f || action == 9f) {
            end[2] = 0f
            end[3] = 0f
        } else if (prop != null) {
            end[3] = when (action) { 4f -> .83f; 6f, 7f -> .36f; else -> -.39f }
        }
        animate(0f, 1f, animationSpec = tween(if (motion) 245 else 0, easing = FastOutSlowInEasing)) { progress, _ ->
            postureProperties.forEachIndexed { i, field ->
                val value = start[i] + (end[i] - start[i]) * progress
                if (posture[i] != value) { posture[i] = value; model.setNumber(field, value) }
            }
        }
    }
    val gaze = director?.gaze ?: androidx.compose.ui.geometry.Offset.Zero
    LaunchedEffect(model, gaze, motion, mood, prop, awake, inTransition) {
        val target = when (mood) {
            EmpuMood.THINKING -> androidx.compose.ui.geometry.Offset(-3f, -4f)
            EmpuMood.REVIEWING_CV, EmpuMood.WRITING, EmpuMood.MESSAGING -> androidx.compose.ui.geometry.Offset(6f, -1.5f)
            EmpuMood.PASSWORD -> androidx.compose.ui.geometry.Offset(-5f, -4f)
            else -> androidx.compose.ui.geometry.Offset.Zero
        }
        val follow = motion && awake && !inTransition && prop == null && mood != EmpuMood.PASSWORD
        val x = if (follow) gaze.x * 5f else target.x
        val y = if (follow) gaze.y * 5f else target.y
        val startX = eyePosition[0]; val startY = eyePosition[1]
        animate(0f, 1f, animationSpec = tween(if (motion) 190 else 0)) { value, _ ->
            eyePosition[0] = startX + (x - startX) * value; eyePosition[1] = startY + (y - startY) * value
            model.setNumber("gazeX", eyePosition[0]); model.setNumber("gazeY", eyePosition[1])
        }
        if (!motion || !awake || inTransition) return@LaunchedEffect
        if (mood == EmpuMood.REVIEWING_CV || mood == EmpuMood.WRITING) {
            while (true) {
                for (line in listOf(1f, 3f)) {
                    animate(0f, 1f, animationSpec = tween(610)) { t, _ ->
                        eyePosition[0] = 3f + 3.7f*t
                        eyePosition[1] = line
                        model.setNumber("gazeX", eyePosition[0]); model.setNumber("gazeY", line)
                    }
                    delay(275)
                }
            }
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
                val doubleBlink = Random.nextInt(5) == 0
                repeat(if (doubleBlink) 2 else 1) { index ->
                    if (index == 1) delay(125)
                    animate(1f, .06f, animationSpec = tween(55)) { value, _ -> model.setNumber("blink", value) }
                    animate(.06f, 1f, animationSpec = tween(65)) { value, _ -> model.setNumber("blink", value) }
                }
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
    val resource = when (LocalAppPreferences.current?.visualStyle ?: VisualStyle.FLUJO) {
        VisualStyle.FLUJO -> R.drawable.empu_fiel_estatico
        VisualStyle.PRISMA -> R.drawable.empu_fiel_prisma
        VisualStyle.HORIZONTE -> R.drawable.empu_fiel_horizonte
    }
    Image(painterResource(resource), contentDescription = null, modifier = modifier)
}
