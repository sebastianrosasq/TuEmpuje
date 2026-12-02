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
    ATTENTIVE(listOf(1.03f, 0f, 248f, 231f, -.05f, .04f, .85f, .8f, 0f, 0f)),
    CURIOUS(listOf(1f, 0f, 243f, 238f, -.15f, .12f, .8f, .55f, 0f, 0f)),
    FOCUSED(listOf(.8f, 0f, 257f, 241f, .12f, -.12f, .6f, .1f, 0f, 0f)),
    THINKING(listOf(.9f, 0f, 244f, 239f, -.2f, .13f, .48f, .12f, 0f, 0f)),
    UNDERSTANDING(listOf(1f, 0f, 246f, 230f, 0f, 0f, .95f, .9f, 0f, 0f)),
    HAPPY(listOf(.9f, 0f, 248f, 232f, -.07f, .07f, 1.07f, 1.2f, 0f, 0f)),
    EXCITED(listOf(.08f, 1f, 245f, 229f, -.1f, .1f, 0f, 1f, 1f, 0f)),
    PROUD(listOf(.8f, 0f, 249f, 233f, -.08f, .08f, 1.05f, .85f, 0f, 0f)),
    REASSURING(listOf(.88f, 0f, 249f, 233f, -.12f, .12f, .9f, .6f, 0f, 0f)),
    UNCERTAIN(listOf(.9f, 0f, 246f, 240f, -.23f, .18f, .48f, -.1f, 0f, 0f)),
    SURPRISED(listOf(1.14f, 0f, 240f, 224f, -.1f, .1f, 0f, 1f, 0f, 1f)),
    CONCERNED(listOf(.9f, 0f, 248f, 232f, -.25f, .25f, .6f, -.5f, 0f, 0f)),
    DISCOURAGED(listOf(.68f, 0f, 250f, 234f, -.2f, .2f, .7f, -.75f, 0f, 0f)),
    RELIEVED(listOf(.08f, 1f, 252f, 236f, 0f, 0f, .95f, .8f, 0f, 0f)),
    RESTING(listOf(.55f, 0f, 255f, 239f, 0f, 0f, .7f, .45f, 0f, 0f)),
}

private val faceProperties = listOf("eyeOpen", "closedEyes", "browLeftY", "browRightY", "browLeftAngle", "browRightAngle", "smileX", "smileY", "mouthOpen", "mouthO")
private val outfitProperties = listOf("workOpacity", "businessOpacity", "creativeOpacity", "cafeOpacity", "techOpacity", "learnerOpacity", "logisticsOpacity", "organizerOpacity")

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
internal fun EmpuRiveArtwork(mood: EmpuMood, accessory: EmpuAccessory, modifier: Modifier = Modifier, reacting: Boolean = false) {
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
    val eyePosition = remember(model) { floatArrayOf(0f, 0f) }
    // animate() writes into the Rive model; no per-frame Compose state is read in composition.
    LaunchedEffect(model, expression, motion) {
        val start = face.toList()
        if (!motion) {
            faceProperties.forEachIndexed { index, name -> model.setNumber(name, expression.values[index]); face[index] = expression.values[index] }
        } else animate(0f, 1f, animationSpec = tween(220, easing = FastOutSlowInEasing)) { fraction, _ ->
            faceProperties.forEachIndexed { index, name ->
                val value = start[index] + (expression.values[index] - start[index]) * fraction
                face[index] = value
                model.setNumber(name, value)
            }
        }
    }
    LaunchedEffect(model, resources.palette) {
        resources.palette?.let { model.setImage("atlas", it) }
    }
    val route = director?.screen.orEmpty()
    val outfit = when {
        mood == EmpuMood.REVIEWING_CV -> 1
        mood in setOf(EmpuMood.THINKING, EmpuMood.LOADING, EmpuMood.WRITING) -> 4
        route.startsWith("publicar") || route.startsWith("candidatos") || mood == EmpuMood.MESSAGING -> 7
        route.contains("bitacora") -> 5
        accessory == EmpuAccessory.BUSINESS -> 1
        else -> when (preferences?.interfaceStyle ?: InterfaceStyle.IMPULSO) {
            InterfaceStyle.EDITORIAL -> 0
            InterfaceStyle.IMPULSO -> 4
            InterfaceStyle.PASAPORTE -> 1
        }
    }
    LaunchedEffect(model, outfit) { outfitProperties.forEachIndexed { index, name -> model.setNumber(name, if (index == outfit) 1f else 0f) } }
    val action = when {
        !motion || inTransition -> 0f
        reacting || mood == EmpuMood.CELEBRATING -> 3f
        mood == EmpuMood.WALKING || mood == EmpuMood.RUNNING -> 2f
        mood in setOf(EmpuMood.THINKING, EmpuMood.REVIEWING_CV, EmpuMood.LOADING, EmpuMood.WRITING) -> 4f
        mood == EmpuMood.EXPLAINING -> 5f
        else -> 0f
    }
    LaunchedEffect(model, action) { model.setNumber("action", action) }
    val gaze = director?.gaze ?: androidx.compose.ui.geometry.Offset.Zero
    LaunchedEffect(model, gaze, motion, mood) {
        val x = if (motion && mood != EmpuMood.PASSWORD) gaze.x * 5f else 0f
        val y = if (motion && mood != EmpuMood.PASSWORD) gaze.y * 5f else 0f
        val startX = eyePosition[0]; val startY = eyePosition[1]
        animate(0f, 1f, animationSpec = tween(if (motion) 190 else 0)) { value, _ ->
            eyePosition[0] = startX + (x - startX) * value; eyePosition[1] = startY + (y - startY) * value
            model.setNumber("gazeX", eyePosition[0]); model.setNumber("gazeY", eyePosition[1])
        }
        delay(900)
        animate(1f, 0f, animationSpec = tween(if (motion) 190 else 0)) { value, _ ->
            eyePosition[0] = x * value; eyePosition[1] = y * value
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
