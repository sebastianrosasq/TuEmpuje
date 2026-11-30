package pe.tuempuje.app.ui.components

import android.animation.ValueAnimator
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import pe.tuempuje.app.ui.LocalAppPreferences
import pe.tuempuje.app.ui.theme.EmpuInk
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Estados semánticos de Empu. La actuación se resuelve dentro del personaje, no en cada pantalla. */
enum class EmpuMood(val riveValue: Float) {
    IDLE(0f), LOOKING(1f), PASSWORD(2f), THINKING(3f), LOADING(4f),
    HAPPY(5f), SUCCESS(6f), SAD(7f), EMPTY(8f), SURPRISED(9f),
    WALKING(10f), RUNNING(11f), SEARCHING(12f), EXPLAINING(13f), WRITING(14f),
    REVIEWING_CV(15f), MESSAGING(16f), CELEBRATING(17f), ALERT(18f), RESTING(19f),
}

private val EmpuCream = Color(0xFFFFF6E4)
private val EmpuCreamShade = Color(0xFFF3DCC2)
private val EmpuMint = Color(0xFF4FE2AE)
private val EmpuMintDark = Color(0xFF0D9D78)
private val EmpuShoe = Color(0xFF172833)
private val EmpuShorts = Color(0xFF243946)

@Composable
internal fun EmpuFallback(
    mood: EmpuMood,
    modifier: Modifier = Modifier,
    accessory: EmpuAccessory = EmpuAccessory.NONE,
    walkPhase: () -> Float = { 0f },
    wavePhase: () -> Float = { -1f },
) {
    val preferences = LocalAppPreferences.current
    val motion = ValueAnimator.areAnimatorsEnabled() && preferences?.reduceMotion != true
    val owner = LocalLifecycleOwner.current
    var visible by remember(owner) { mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, _ -> visible = owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    var blink by remember { mutableStateOf(false) }
    val awake = motionAwake()
    LaunchedEffect(mood, motion, visible, awake) {
        blink = false
        if (motion && visible && awake && mood !in setOf(EmpuMood.PASSWORD, EmpuMood.RESTING)) {
            while (true) {
                delay(2600L + (mood.ordinal % 4) * 580L)
                blink = true; delay(90); blink = false
                if (mood in setOf(EmpuMood.HAPPY, EmpuMood.SEARCHING) && mood.ordinal % 2 == 0) {
                    delay(130); blink = true; delay(75); blink = false
                }
            }
        }
    }
    // Respira solo con interacción reciente; en reposo queda quieto sin saltar.
    val idlePhase = rememberLoopPhase(motion && visible && awake, 2800)
    val idle = remember { derivedStateOf { idlePhase.value * (PI * 2).toFloat() } }
    val action = if (motion && visible && mood == EmpuMood.LOADING) rememberInfiniteTransition(label = "empu-accion").animateFloat(
        0f, (PI * 2).toFloat(), infiniteRepeatable(tween(1050, easing = LinearEasing)), label = "empu-carga",
    ) else remember { mutableFloatStateOf(0f) }
    val looking = mood in setOf(EmpuMood.LOOKING, EmpuMood.THINKING, EmpuMood.SEARCHING, EmpuMood.REVIEWING_CV)
    val eyeTarget by animateFloatAsState(if (looking) 3.6f else 0f, tween(if (motion) 190 else 0), label = "empu-mirada")
    val emotionLift by animateFloatAsState(
        if (mood in setOf(EmpuMood.HAPPY, EmpuMood.SUCCESS, EmpuMood.CELEBRATING)) -2.4f else 0f,
        tween(if (motion) 220 else 0), label = "empu-emocion",
    )
    val breath = sin(idle.value) * if (mood == EmpuMood.RESTING) 1.5f else 1f
    val sway = if (mood in setOf(EmpuMood.IDLE, EmpuMood.HAPPY, EmpuMood.LOOKING)) sin(idle.value * .5f) * 1.15f else 0f
    Canvas(modifier.aspectRatio(1f).graphicsLayer {
        translationY = if (motion) (breath * -1.25f + emotionLift) * density else 0f
        rotationZ = if (motion) sway else 0f
        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(.5f, .86f)
    }) {
        drawEmpuCharacter(mood, accessory, blink, idle.value, action.value, eyeTarget, walkPhase(), wavePhase(), motion)
    }
}

private fun DrawScope.drawEmpuCharacter(
    mood: EmpuMood,
    accessory: EmpuAccessory,
    blink: Boolean,
    idlePhase: Float,
    actionPhase: Float,
    eyeShift: Float,
    walkPhase: Float,
    wavePhase: Float,
    motion: Boolean,
) {
    val u = size.minDimension / 240f
    fun p(x: Float, y: Float) = Offset(x * u, y * u)
    fun line(x1: Float, y1: Float, x2: Float, y2: Float, color: Color = EmpuInk, width: Float = 6f) =
        drawLine(color, p(x1, y1), p(x2, y2), width * u, cap = StrokeCap.Round)
    fun outlinedOval(topLeft: Offset, ovalSize: Size, fill: Color, stroke: Float = 5f) {
        drawOval(fill, topLeft, ovalSize); drawOval(EmpuInk, topLeft, ovalSize, style = Stroke(stroke * u))
    }
    val walking = mood in setOf(EmpuMood.WALKING, EmpuMood.RUNNING) || walkPhase != 0f
    val phase = if (walkPhase != 0f) walkPhase else idlePhase * if (mood == EmpuMood.RUNNING) 2.2f else 1.45f
    val stride = if (walking && motion) sin(phase) * if (mood == EmpuMood.RUNNING) 13f else 8f else 0f
    val bodyBounce = if (walking && motion) -kotlin.math.abs(sin(phase)) * 3.2f else 0f
    val breath = if (motion) sin(idlePhase) else 0f
    val happy = mood in setOf(EmpuMood.HAPPY, EmpuMood.SUCCESS, EmpuMood.CELEBRATING)
    val worried = mood in setOf(EmpuMood.SAD, EmpuMood.ALERT)
    val surprised = mood == EmpuMood.SURPRISED

    val shadowWidth = if (walking) 72f - kotlin.math.abs(stride) else 82f + breath * 2f
    drawOval(Color.Black.copy(alpha = .20f), p(120f - shadowWidth / 2f, 207f), Size(shadowWidth * u, 13f * u))

    val packBob = if (walking) sin(phase + .7f) * 3f else breath * .8f
    val packPath = Path().apply {
        moveTo(61f * u, (112f + packBob) * u); quadraticTo(46f * u, 122f * u, 51f * u, 158f * u)
        quadraticTo(58f * u, 179f * u, 78f * u, 170f * u); lineTo(91f * u, 126f * u)
        quadraticTo(79f * u, 108f * u, 61f * u, (112f + packBob) * u); close()
    }
    drawPath(packPath, Brush.linearGradient(listOf(EmpuMint, EmpuMintDark), p(52f, 110f), p(88f, 176f)))
    drawPath(packPath, EmpuInk, style = Stroke(5f * u, cap = StrokeCap.Round))

    fun leg(baseX: Float, swing: Float) {
        val knee = p(baseX + swing * .36f, 185f + bodyBounce)
        val ankle = p(baseX + swing, 202f + bodyBounce)
        drawLine(EmpuInk, p(baseX, 172f + bodyBounce), knee, 17f * u, StrokeCap.Round)
        drawLine(EmpuCream, p(baseX, 172f + bodyBounce), knee, 10f * u, StrokeCap.Round)
        drawLine(EmpuInk, knee, ankle, 13f * u, StrokeCap.Round)
        drawLine(EmpuCream, knee, ankle, 7f * u, StrokeCap.Round)
        rotate(if (walking) swing * .55f else sin(idlePhase + baseX) * .5f, p(baseX + swing, 204f + bodyBounce)) {
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF304B5B), EmpuShoe)), p(baseX - 17f + swing, 196f + bodyBounce), Size(35f * u, 17f * u), CornerRadius(9f * u))
            drawRoundRect(EmpuInk, p(baseX - 17f + swing, 196f + bodyBounce), Size(35f * u, 17f * u), CornerRadius(9f * u), style = Stroke(4f * u))
            drawLine(Color.White.copy(alpha = .25f), p(baseX - 10f + swing, 200f + bodyBounce), p(baseX + 7f + swing, 200f + bodyBounce), 2f * u, StrokeCap.Round)
        }
    }
    leg(98f, -stride); leg(143f, stride)

    val torso = Path().apply {
        moveTo(84f * u, (121f + bodyBounce) * u)
        quadraticTo(120f * u, (108f + bodyBounce + breath) * u, 157f * u, (123f + bodyBounce) * u)
        lineTo(153f * u, (177f + bodyBounce) * u)
        quadraticTo(120f * u, (187f + bodyBounce) * u, 87f * u, (177f + bodyBounce) * u); close()
    }
    drawPath(torso, Brush.verticalGradient(listOf(Color.White, EmpuCream), 112f * u, 183f * u))
    drawPath(torso, EmpuInk, style = Stroke(5.5f * u, cap = StrokeCap.Round))
    drawPath(Path().apply {
        moveTo(98f * u, (127f + bodyBounce) * u)
        quadraticTo(112f * u, (119f + bodyBounce) * u, 126f * u, (123f + bodyBounce) * u)
    }, Color.White.copy(alpha = .68f), style = Stroke(4f * u, cap = StrokeCap.Round))
    drawPath(Path().apply {
        moveTo(151f * u, (135f + bodyBounce) * u)
        quadraticTo(158f * u, (151f + bodyBounce) * u, 149f * u, (168f + bodyBounce) * u)
    }, EmpuCreamShade.copy(alpha = .65f), style = Stroke(5f * u, cap = StrokeCap.Round))
    drawRoundRect(EmpuShorts, p(87f, 166f + bodyBounce), Size(67f * u, 18f * u), CornerRadius(4f * u))
    drawLine(EmpuInk, p(120f, 168f + bodyBounce), p(120f, 182f + bodyBounce), 4f * u, StrokeCap.Round)
    line(91f, 128f + bodyBounce, 84f, 165f + bodyBounce, EmpuMintDark, 7f)
    line(149f, 128f + bodyBounce, 157f, 165f + bodyBounce, EmpuMintDark, 7f)
    line(92f, 130f + bodyBounce, 86f, 162f + bodyBounce, EmpuMint, 3f)
    line(148f, 130f + bodyBounce, 154f, 162f + bodyBounce, EmpuMint, 3f)

    val automaticWave = when (mood) {
        EmpuMood.CELEBRATING -> -1.52f; EmpuMood.EXPLAINING, EmpuMood.HAPPY -> -.76f
        EmpuMood.SUCCESS -> -1.06f; EmpuMood.THINKING -> -.30f
        EmpuMood.SAD, EmpuMood.ALERT -> .34f; else -> .08f
    }
    val rightAngle = when {
        wavePhase >= 0f -> -.95f + sin(wavePhase * PI.toFloat()) * .34f
        walking -> .18f - stride / 34f
        else -> automaticWave + if (motion) sin(idlePhase * .7f) * .075f else 0f
    }
    val leftAngle = when {
        walking -> 3.0f - stride / 34f
        mood == EmpuMood.CELEBRATING -> -2.16f
        mood in setOf(EmpuMood.SEARCHING, EmpuMood.REVIEWING_CV, EmpuMood.MESSAGING, EmpuMood.WRITING) -> -.30f
        else -> 3.05f + if (motion) sin(idlePhase * .7f + PI.toFloat()) * .055f else 0f
    }
    fun arm(startX: Float, angle: Float, behindProp: Boolean = false) {
        val sy = 140f + bodyBounce
        val elbow = Offset((startX + cos(angle) * 19f) * u, (sy + sin(angle) * 19f) * u)
        val hand = Offset((startX + cos(angle) * 35f) * u, (sy + sin(angle) * 35f + 3f) * u)
        drawLine(EmpuInk, p(startX, sy), elbow, 19f * u, StrokeCap.Round)
        drawLine(EmpuCreamShade, p(startX, sy), elbow, 13f * u, StrokeCap.Round)
        drawLine(EmpuInk, elbow, hand, 18f * u, StrokeCap.Round)
        drawLine(EmpuCream, elbow, hand, 12f * u, StrokeCap.Round)
        if (!behindProp) outlinedOval(Offset(hand.x - 8.5f * u, hand.y - 8.5f * u), Size(17f * u, 17f * u), EmpuCream, 4f)
    }
    arm(84f, leftAngle, mood in setOf(EmpuMood.WRITING, EmpuMood.REVIEWING_CV, EmpuMood.MESSAGING)); arm(156f, rightAngle)

    val headY = 43f + bodyBounce + breath * .7f
    val head = Path().apply {
        moveTo(72f * u, (headY + 23f) * u); quadraticTo(89f * u, (headY + 4f) * u, 121f * u, (headY + 5f) * u)
        quadraticTo(163f * u, (headY + 5f) * u, 176f * u, (headY + 39f) * u)
        quadraticTo(185f * u, (headY + 75f) * u, 151f * u, (headY + 94f) * u)
        quadraticTo(115f * u, (headY + 108f) * u, 80f * u, (headY + 87f) * u)
        quadraticTo(53f * u, (headY + 67f) * u, 72f * u, (headY + 23f) * u); close()
    }
    drawPath(head, Brush.radialGradient(listOf(Color.White, EmpuCream, EmpuCreamShade.copy(alpha = .76f)), p(104f, headY + 34f), 93f * u))
    drawPath(head, EmpuInk, style = Stroke(6f * u, cap = StrokeCap.Round))
    drawCircle(Color.White.copy(alpha = .48f), 9f * u, p(94f, headY + 30f))
    drawArc(
        EmpuCreamShade.copy(alpha = .55f), 300f, 78f, false,
        topLeft = p(67f, headY + 9f), size = Size(111f * u, 94f * u),
        style = Stroke(3.2f * u, cap = StrokeCap.Round),
    )
    val hair = Path().apply {
        moveTo(67f * u, (headY + 31f) * u); quadraticTo(103f * u, (headY - 3f) * u, 164f * u, (headY + 20f) * u)
        lineTo(175f * u, (headY + 44f) * u); quadraticTo(146f * u, (headY + 20f) * u, 108f * u, (headY + 36f) * u)
        quadraticTo(83f * u, (headY + 48f) * u, 67f * u, (headY + 31f) * u); close()
    }
    drawPath(hair, EmpuInk)

    val cap = Path().apply {
        moveTo(58f * u, (headY + 29f) * u); quadraticTo(62f * u, (headY - 20f) * u, 120f * u, (headY - 19f) * u)
        quadraticTo(162f * u, (headY - 18f) * u, 177f * u, (headY + 13f) * u)
        quadraticTo(144f * u, (headY + 4f) * u, 107f * u, (headY + 24f) * u)
        quadraticTo(79f * u, (headY + 40f) * u, 58f * u, (headY + 29f) * u); close()
    }
    drawPath(cap, Brush.linearGradient(listOf(Color(0xFF76F1C4), EmpuMint, EmpuMintDark), p(68f, headY - 16f), p(174f, headY + 35f)))
    drawPath(cap, EmpuInk, style = Stroke(6f * u, cap = StrokeCap.Round))
    val brim = Path().apply {
        moveTo(104f * u, (headY + 21f) * u); quadraticTo(157f * u, (headY - 1f) * u, 194f * u, (headY + 20f) * u)
        quadraticTo(183f * u, (headY + 44f) * u, 135f * u, (headY + 38f) * u)
        quadraticTo(116f * u, (headY + 35f) * u, 104f * u, (headY + 21f) * u); close()
    }
    drawPath(brim, Brush.linearGradient(listOf(EmpuMint, EmpuMintDark), p(110f, headY + 8f), p(192f, headY + 40f)))
    drawPath(brim, EmpuInk, style = Stroke(6f * u, cap = StrokeCap.Round))
    drawPath(Path().apply { moveTo(76f * u, (headY + 4f) * u); quadraticTo(112f * u, (headY - 15f) * u, 146f * u, (headY + 1f) * u) }, Color.White.copy(alpha = .32f), style = Stroke(3f * u, cap = StrokeCap.Round))

    val faceY = headY + 58f
    val eyesClosed = blink || mood in setOf(EmpuMood.RESTING, EmpuMood.CELEBRATING)
    if (eyesClosed) {
        drawPath(Path().apply { moveTo(84f * u, faceY * u); quadraticTo(92f * u, (faceY - 7f) * u, 101f * u, faceY * u) }, EmpuInk, style = Stroke(4f * u, cap = StrokeCap.Round))
        drawPath(Path().apply { moveTo(133f * u, faceY * u); quadraticTo(141f * u, (faceY - 7f) * u, 150f * u, faceY * u) }, EmpuInk, style = Stroke(4f * u, cap = StrokeCap.Round))
    } else if (mood == EmpuMood.PASSWORD) {
        drawOval(EmpuInk, p(84f, faceY - 10f), Size(15f * u, 21f * u)); drawOval(EmpuInk, p(136f, faceY - 10f), Size(15f * u, 21f * u))
        line(82f, faceY - 7f, 101f, faceY + 7f, EmpuCream, 7f); line(134f, faceY + 7f, 153f, faceY - 7f, EmpuCream, 7f)
    } else {
        val eyeHeight = if (surprised) 20f else 16f
        drawOval(EmpuInk, p(87f + eyeShift, faceY - eyeHeight / 2f), Size(12f * u, eyeHeight * u))
        if (mood == EmpuMood.SUCCESS) drawPath(Path().apply { moveTo(133f * u, faceY * u); quadraticTo(141f * u, (faceY - 8f) * u, 150f * u, faceY * u) }, EmpuInk, style = Stroke(4f * u, cap = StrokeCap.Round))
        else drawOval(EmpuInk, p(137f + eyeShift, faceY - eyeHeight / 2f), Size(12f * u, eyeHeight * u))
        drawCircle(Color.White.copy(alpha = .65f), 2f * u, p(93f + eyeShift, faceY - 4f))
        if (mood != EmpuMood.SUCCESS) drawCircle(Color.White.copy(alpha = .65f), 2f * u, p(143f + eyeShift, faceY - 4f))
    }
    if (happy) {
        drawCircle(Color(0xFFFF9C8E).copy(alpha = .28f), 7f * u, p(77f, faceY + 17f)); drawCircle(Color(0xFFFF9C8E).copy(alpha = .28f), 7f * u, p(161f, faceY + 17f))
    }
    val mouth = Path().apply {
        when {
            surprised -> addOval(Rect(113f * u, (faceY + 13f) * u, 128f * u, (faceY + 31f) * u))
            worried -> { moveTo(108f * u, (faceY + 27f) * u); quadraticTo(120f * u, (faceY + 14f) * u, 133f * u, (faceY + 27f) * u) }
            mood in setOf(EmpuMood.THINKING, EmpuMood.LOADING, EmpuMood.SEARCHING) -> { moveTo(114f * u, (faceY + 22f) * u); lineTo(128f * u, (faceY + 22f) * u) }
            else -> { moveTo(106f * u, (faceY + 15f) * u); quadraticTo(120f * u, (faceY + 31f) * u, 135f * u, (faceY + 15f) * u) }
        }
    }
    drawPath(mouth, EmpuInk, style = Stroke(4.5f * u, cap = StrokeCap.Round))

    when (mood) {
        EmpuMood.SEARCHING -> { drawCircle(Color(0xFFEAFBF6), 18f * u, p(187f, 134f), style = Stroke(6f * u)); drawCircle(EmpuMintDark, 18f * u, p(187f, 134f), style = Stroke(4f * u)); line(199f, 148f, 211f, 160f, EmpuMintDark, 7f) }
        EmpuMood.WRITING -> { drawRoundRect(Brush.linearGradient(listOf(EmpuMint, EmpuMintDark)), p(164f, 132f), Size(47f * u, 55f * u), CornerRadius(7f * u)); line(176f, 146f, 199f, 146f, Color.White, 3f); line(176f, 158f, 195f, 158f, Color.White, 3f) }
        EmpuMood.REVIEWING_CV -> { drawRoundRect(Color.White, p(160f, 126f), Size(53f * u, 65f * u), CornerRadius(6f * u)); drawRoundRect(EmpuInk, p(160f, 126f), Size(53f * u, 65f * u), CornerRadius(6f * u), style = Stroke(4f * u)); drawCircle(EmpuMintDark, 6f * u, p(176f, 143f)); line(188f, 143f, 203f, 143f, EmpuMintDark, 3f); line(172f, 160f, 202f, 160f, EmpuMintDark, 3f); line(172f, 172f, 194f, 172f, EmpuMintDark, 3f) }
        EmpuMood.MESSAGING -> { drawRoundRect(EmpuMintDark, p(169f, 130f), Size(41f * u, 58f * u), CornerRadius(8f * u)); repeat(3) { drawCircle(Color.White, 3f * u, p(182f + it * 9f, 153f)) } }
        EmpuMood.LOADING -> { val orbitX = 120f + cos(actionPhase) * 27f; val orbitY = 19f + sin(actionPhase) * 7f; drawCircle(EmpuMint, 5f * u, p(orbitX, orbitY)); drawCircle(EmpuMint.copy(alpha = .28f), 10f * u, p(orbitX, orbitY)) }
        EmpuMood.CELEBRATING -> repeat(7) { index -> val angle = index / 7f * PI.toFloat() * 2f; val cx = 120f + cos(angle) * 89f; val cy = 101f + sin(angle) * 78f; rotate(index * 21f, p(cx, cy)) { drawRoundRect(if (index % 2 == 0) EmpuMint else Color(0xFFFFA38F), p(cx - 3f, cy - 7f), Size(6f * u, 14f * u), CornerRadius(2f * u)) } }
        EmpuMood.THINKING -> { drawCircle(EmpuMint.copy(alpha = .68f), 4f * u, p(188f, 66f)); drawCircle(EmpuMint.copy(alpha = .78f), 7f * u, p(201f, 51f)); drawCircle(EmpuMint.copy(alpha = .16f), 13f * u, p(216f, 32f)) }
        EmpuMood.ALERT -> { line(198f, 43f, 198f, 61f, Color(0xFFFF8A76), 5f); drawCircle(Color(0xFFFF8A76), 3f * u, p(198f, 72f)) }
        else -> Unit
    }
    if (accessory == EmpuAccessory.BUSINESS) {
        drawRoundRect(EmpuInk, p(107f, 151f + bodyBounce), Size(27f * u, 20f * u), CornerRadius(4f * u))
        drawRoundRect(EmpuMint, p(114f, 146f + bodyBounce), Size(13f * u, 9f * u), CornerRadius(3f * u), style = Stroke(3f * u))
    }
}
