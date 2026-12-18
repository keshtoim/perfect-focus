package com.keshtoim.perfectfocus

import androidx.compose.animation.core.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import kotlin.math.PI
import kotlinx.coroutines.launch

@Composable
internal fun BoxWithConstraintsScope.PocketCard(
    card: Modifier, feedback: (Boolean) -> Unit, art: @Composable () -> Unit
) {
    val options = localOptions.current
    val phase = rememberInfiniteTransition(label = "Стол").animateFloat(
        0f, 2f * PI.toFloat(), infiniteRepeatable(tween(18000, easing = LinearEasing)), label = "Волна"
    )
    var reset by remember { mutableIntStateOf(0) }
    fun restart() { reset++; feedback(true) }
    if (options[Feature.Shake]) ShakeToFlip(::restart)
    key(reset, options.table) {
        var table by remember { mutableStateOf(options.table) }
        var entered by remember { mutableStateOf(false) }
        if (entered) TableArt(table, Modifier.fillMaxSize().tableMotion(), phase)
        key(table) {
            val next = Table.entries[(table.ordinal + 1) % Table.entries.size]
            val scope = rememberCoroutineScope()
            val flip = remember { Animatable(0f) }
            val zoom = remember { Animatable(0f) }
            var bounds by remember { mutableStateOf(IntSize.Zero) }
            var tilt by remember { mutableStateOf(Offset.Zero) }
            var drag by remember { mutableStateOf(Offset.Zero) }
            val open by remember { derivedStateOf { flip.value >= .5f } }
            if (open) ObserveAcceleration { x, y, _ ->
                val sample = Offset(-x, y) / android.hardware.SensorManager.GRAVITY_EARTH
                tilt = tilt * .88f + sample * .12f
            }
            fun view(): Offset {
                val shift = drag + tilt * (bounds.width * .22f)
                val limit = bounds.width * .26f
                return Offset(shift.x.coerceIn(-limit, limit), shift.y.coerceIn(-limit, limit)) * (1f - zoom.value)
            }
            if (!open) {
                Box(card.onSizeChanged { bounds = it }.graphicsLayer {
                    cameraDistance = size.width * 5f
                    rotationY = flip.value * 180f
                }.clip(RoundedCornerShape(5)).cardMotion()) { art() }
            } else {
                // Окно растёт до границ экрана, а содержимое уже имеет размеры следующей сцены.
                val window = remember { Path() }
                Box(Modifier.fillMaxSize().graphicsLayer {
                    cameraDistance = bounds.width * 5f
                    rotationY = (flip.value - 1f) * 180f
                }.drawWithContent {
                    val t = zoom.value
                    val w = bounds.width + (size.width - bounds.width) * t
                    val h = bounds.height + (size.height - bounds.height) * t
                    val rect = Rect(center.x - w / 2, center.y - h / 2, center.x + w / 2, center.y + h / 2)
                    val radius = CornerRadius(bounds.width * .07f * (1f - t))
                    window.reset()
                    window.addRoundRect(RoundRect(rect, radius))
                    clipPath(window) {
                        this@drawWithContent.drawContent()
                        if (t < 1f) drawRoundRect(Color(0xffffe4a0).copy(alpha = 1f - t), rect.topLeft,
                            rect.size, radius, style = Stroke(bounds.width * .035f))
                    }
                }, contentAlignment = Alignment.Center) {
                    TableArt(next, Modifier.fillMaxSize().graphicsLayer {
                        val margin = bounds.width * .18f * (1f - zoom.value)
                        scaleX = 1f + margin / size.width
                        scaleY = 1f + margin / size.height
                        translationX = view().x * .3f
                        translationY = view().y * .3f
                    }, phase)
                    Box(card.graphicsLayer {
                        scaleX = .46f + .54f * zoom.value
                        scaleY = scaleX
                        translationX = view().x
                        translationY = view().y
                    }.clip(RoundedCornerShape(5)).cardMotion()) { art() }
                }
            }
            Box(Modifier.fillMaxSize().pointerInput(Unit) {
                detectTapGestures(onLongPress = { restart() }, onTap = {
                    if (!flip.isRunning && !zoom.isRunning) scope.launch {
                        feedback(open)
                        if (!open) flip.animateTo(1f, tween(620)) else {
                            zoom.animateTo(1f, tween(850))
                            entered = true
                            table = next
                        }
                    }
                })
            }.pointerInput(Unit) {
                detectDragGestures { change, delta ->
                    change.consume()
                    if (open && !zoom.isRunning) {
                        val limit = bounds.width * .26f
                        val p = drag + delta
                        drag = Offset(p.x.coerceIn(-limit, limit), p.y.coerceIn(-limit, limit))
                    }
                }
            })
        }
    }
}
