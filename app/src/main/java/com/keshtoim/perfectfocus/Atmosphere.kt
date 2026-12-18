package com.keshtoim.perfectfocus

import android.os.SystemClock
import android.view.Surface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import kotlin.math.*

internal enum class Ambient(val title: Int) {
    Fireflies(R.string.ambient_fireflies), Runes(R.string.ambient_runes),
    Stardust(R.string.ambient_stardust), Parallax(R.string.ambient_parallax),
    Sparks(R.string.ambient_sparks), Glint(R.string.ambient_glint),
    Rain(R.string.ambient_rain), Felt(R.string.ambient_felt)
}

private class Scene(val phase: State<Float>) {
    var tilt by mutableStateOf(Offset.Zero)
    var motion by mutableFloatStateOf(0f)
    var finger by mutableStateOf<Offset?>(null)
    val trail = mutableStateListOf<Spark>()
    val cards = mutableSetOf<LayoutCoordinates>()
    var area: LayoutCoordinates? = null
}

private data class Spark(val point: Offset, val time: Long)
private val localScene = staticCompositionLocalOf<Scene?> { null }

@Composable
internal fun Atmosphere(phase: State<Float>, content: @Composable () -> Unit) {
    val options = localOptions.current
    if (Ambient.entries.none { options[it] }) {
        content()
        return
    }
    val scene = remember(phase) { Scene(phase) }
    val power = options.intensity
    val dust = options[Ambient.Stardust]
    val sparks = options[Ambient.Sparks]
    val rain = options[Ambient.Rain]
    if (dust || options[Ambient.Parallax] || options[Ambient.Glint]) TrackTilt(scene, dust)
    var modifier = Modifier.fillMaxSize()
    if (rain) modifier = modifier.onGloballyPositioned { scene.area = it }
    if (sparks || options[Ambient.Felt]) modifier = modifier.pointerInput(scene, sparks) {
        try {
            awaitPointerEventScope {
                while (true) {
                    val changes = awaitPointerEvent(PointerEventPass.Initial).changes
                    val point = changes.firstOrNull { it.pressed }?.position
                    if (sparks && point != null && point != scene.finger) {
                        if (scene.trail.size >= 36) scene.trail.removeAt(0)
                        scene.trail.add(Spark(point, SystemClock.uptimeMillis()))
                    }
                    scene.finger = point
                }
            }
        } finally {
            scene.finger = null
            scene.trail.clear()
        }
    }
    CompositionLocalProvider(localScene provides scene) {
        Box(modifier, contentAlignment = Alignment.Center) {
            content()
            if (rain || sparks) Canvas(Modifier.matchParentSize()) {
                if (rain) pixelRain(scene, power)
                if (sparks) sparkTrail(scene, power)
            }
        }
    }
}

@Composable
private fun TrackTilt(scene: Scene, dust: Boolean) {
    val view = LocalView.current
    var rest by remember(scene) { mutableStateOf<Offset?>(null) }
    ObserveAcceleration { x, y, z ->
        val sample = when (view.display?.rotation) {
            Surface.ROTATION_90 -> Offset(y, x)
            Surface.ROTATION_180 -> Offset(x, -y)
            Surface.ROTATION_270 -> Offset(-y, -x)
            else -> Offset(-x, y)
        }
        if (rest == null) rest = sample
        val delta = (sample - (rest ?: sample)) / 5f
        val target = Offset(delta.x.coerceIn(-1f, 1f), delta.y.coerceIn(-1f, 1f))
        val change = target - scene.tilt
        if (change.getDistanceSquared() > .0001f) scene.tilt += change * .16f
        if (dust) {
            val impulse = abs(sqrt(x*x + y*y + z*z) - 9.81f) / 5f
            val energy = max(scene.motion * .91f, max(impulse, change.getDistance()))
            scene.motion = if (energy < .04f) 0f else energy.coerceAtMost(1f)
        }
    }
}

internal fun Modifier.tableMotion(): Modifier = composed {
    val scene = localScene.current ?: return@composed Modifier
    val options = localOptions.current
    val power = options.intensity
    val flies = options[Ambient.Fireflies]
    val runes = options[Ambient.Runes]
    val dust = options[Ambient.Stardust]
    var layer: Modifier = Modifier
    // Вмятина остаётся под пальцем, даже если под ней сдвигается стол.
    if (options[Ambient.Felt]) layer = layer.drawWithContent {
        drawContent()
        scene.finger?.let { point ->
            val radius = 53f * density
            drawCircle(Brush.radialGradient(
                0f to Color(0x99000000), .55f to Color(0x64000000), 1f to Color.Transparent,
                center = point - Offset(0f, radius * .12f), radius = radius
            ), radius, point, alpha = power)
            drawCircle(Brush.radialGradient(
                .45f to Color.Transparent, .72f to Color(0x44ffffff), 1f to Color.Transparent,
                center = point + Offset(0f, radius * .19f), radius = radius
            ), radius, point + Offset(0f, radius * .19f), alpha = power)
        }
    }
    if (options[Ambient.Parallax]) layer = layer.graphicsLayer {
        scaleX = 1f + .08f * power
        scaleY = scaleX
        translationX = scene.tilt.x * size.width * .037f * power
        translationY = scene.tilt.y * size.height * .037f * power
    }
    if (flies || runes || dust) layer = layer.drawWithContent {
        drawContent()
        val t = scene.phase.value
        if (runes) runeCircle(t, power)
        if (flies) fireflies(t, power)
        if (dust) stardust(t, power, scene.tilt, scene.motion)
    }
    layer
}

internal fun Modifier.cardMotion(): Modifier = composed {
    val scene = localScene.current ?: return@composed Modifier
    val options = localOptions.current
    var layer: Modifier = Modifier
    if (options[Ambient.Rain]) {
        val card = remember(scene) { mutableStateOf<LayoutCoordinates?>(null) }
        DisposableEffect(scene) { onDispose { card.value?.let { scene.cards.remove(it) } } }
        layer = layer.onGloballyPositioned {
            if (card.value !== it) {
                card.value?.let { old -> scene.cards.remove(old) }
                card.value = it
                scene.cards.add(it)
            }
        }
    }
    if (options[Ambient.Glint]) {
        val power = options.intensity
        layer = layer.drawWithContent {
            drawContent()
            val tilt = scene.tilt
            val spot = center + Offset(size.width * (.62f * tilt.x - .15f), size.height * (.6f * tilt.y - .18f))
            val span = Offset(size.width * .32f, size.width * .15f)
            drawRect(Brush.linearGradient(
                0f to Color.Transparent, .4f to Color(0x24ffecc0), .54f to Color(0x80ffffff),
                .62f to Color(0x38fff8dd), 1f to Color.Transparent, start = spot - span, end = spot + span
            ), alpha = power)
        }
    }
    layer
}

private fun DrawScope.fireflies(t: Float, power: Float) {
    repeat(22) { i ->
        val angle = i * 2.4f + t
        val point = Offset(size.width * (.5f + .46f * sin(angle) + .05f * cos(angle * 5)),
            size.height * (.5f + .45f * cos(i * 1.73f + t * 2) + .04f * sin(angle * 4)))
        val glow = (.55f + .45f * cos(angle * 7)) * power
        val r = density * (1.2f + glow)
        val gold = Color(0xffffdf69)
        drawCircle(gold, r * 5f, point, alpha = glow * .08f)
        drawCircle(gold, r * 2.5f, point, alpha = glow * .22f)
        drawCircle(Color(0xfffffac0), r, point, alpha = glow)
    }
}

private fun DrawScope.runeCircle(t: Float, power: Float) {
    val radius = size.minDimension * .46f
    val ink = Color(0xffffd991).copy(alpha = .55f * power)
    drawCircle(ink, radius, style = Stroke(density))
    drawCircle(ink, radius * .84f, style = Stroke(density))
    repeat(24) { i ->
        rotate(t * 180f / PI.toFloat() + i * 15f) {
            val top = center - Offset(0f, radius * .975f)
            val step = radius * .052f
            val mid = top + Offset(0f, step)
            val bottom = mid + Offset(0f, step)
            val side = mid + Offset(step * (if (i % 2 == 0) 1f else -1f), 0f)
            drawLine(ink, top, bottom, density * 1.5f)
            drawLine(ink, top, side, density * 1.5f)
            if (i % 3 != 0) drawLine(ink, side, bottom, density * 1.5f)
            if (i % 4 < 2) drawLine(ink, mid, top - (side - mid), density * 1.5f)
            drawCircle(ink, density * 1.5f, center - Offset(0f, radius * .79f))
        }
    }
}

private fun DrawScope.stardust(t: Float, power: Float, tilt: Offset, energy: Float) {
    repeat(76) { i ->
        val depth = (i % 7 + 1) / 7f
        val a = i * 2.4f + t * 3
        val drift = density * depth * (9f + 48f * energy)
        val p = Offset(size.width * ((i * .618f) % 1f), size.height * ((i * .307f) % 1f)) +
            tilt * (density * depth * 57f) + Offset(cos(a), sin(a)) * drift
        val r = density * (.6f + depth + energy)
        val alpha = power * (.38f + .24f * sin(a * 4) + .36f * energy)
        drawRect(Color(0xffbdeaff), p - Offset(r, r), Size(2*r, 2*r), alpha = alpha)
        if (i % 5 == 0) drawLine(Color.White, p - Offset(0f, 3*r), p + Offset(0f, 3*r), density, alpha = alpha)
    }
}

private fun DrawScope.sparkTrail(scene: Scene, power: Float) {
    val now = SystemClock.uptimeMillis()
    if (scene.trail.isEmpty() || now - scene.trail.last().time >= 520L) return
    // Подписываемся на кадры только пока искры видны.
    scene.phase.value
    for (spark in scene.trail) {
        val age = (now - spark.time) / 520f
        if (age >= 1f) continue
        repeat(3) { i ->
            val a = spark.time % 1000L * .37f + i * 2.094f
            val p = spark.point + Offset(cos(a), sin(a) + age * .7f) * (density * (5f + age * 37f))
            val r = density * (1f - age) * 2.4f
            drawRect(if (i == 0) Color.White else Color(0xffffcb57), p, Size(r*2, r*2), alpha = power * (1f - age))
        }
    }
}

private fun DrawScope.pixelRain(scene: Scene, power: Float) {
    val turn = scene.phase.value / (2f * PI.toFloat())
    val pixel = (density * 2f).roundToInt().toFloat()
    val blue = Color(0xff9aeaff)
    val area = scene.area?.takeIf { it.isAttached } ?: return
    // Преобразуем край каждой карты в координаты стола с учётом поворота и сдвига.
    val edges = scene.cards.filter { it.isAttached }.map { card ->
        val width = card.size.width.toFloat()
        area.localPositionOf(card, Offset(width * .04f, 0f)) to
            area.localPositionOf(card, Offset(width * .96f, 0f))
    }
    repeat(55) { i ->
        val x = round(size.width * ((i * .618f + .03f) % 1f) / pixel) * pixel
        var hit = size.height
        for ((left, right) in edges) {
            if (abs(right.x - left.x) < 1f) continue
            val f = (x - left.x) / (right.x - left.x)
            if (f in 0f..1f) hit = min(hit, left.y + (right.y - left.y) * f)
        }
        val y = ((turn * (8 + i % 5) + i * .381f) % 1f) * (size.height + 8 * pixel)
        if (y < hit) {
            val length = pixel * (3 + i % 4)
            drawRect(blue, Offset(x, floor(y / pixel) * pixel - length), Size(pixel, length), alpha = power * .58f)
        } else if (hit < size.height) {
            val age = (y - hit) / (size.height * .13f)
            if (age < 1f) repeat(3) { j ->
                val dx = round((j - 1) * age * 7) * pixel
                val dy = round(age * (1f - age) * (if (j == 1) 29 else 17)) * pixel
                drawRect(blue, Offset(x + dx, hit - dy - pixel), Size(pixel, pixel), alpha = power * (1f - age))
            }
        }
    }
}
