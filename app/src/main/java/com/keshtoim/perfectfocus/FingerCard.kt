package com.keshtoim.perfectfocus

import androidx.compose.animation.core.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.hypot
import kotlin.math.max

@Composable
internal fun BoxWithConstraintsScope.FingerCard(
    card: Modifier, feedback: (Boolean) -> Unit, art: @Composable () -> Unit
) {
    var reset by remember { mutableIntStateOf(0) }
    if (localOptions.current[Feature.Shake]) ShakeToFlip { reset++; feedback(true) }
    key(reset) {
        var bounds by remember { mutableStateOf(IntSize.Zero) }
        var point by remember { mutableStateOf(Offset.Zero) }
        var held by remember { mutableStateOf(false) }
        var hidden by remember { mutableStateOf(false) }
        val reveal by animateFloatAsState(
            if (hidden) 0f else if (held) .08f else 1f,
            tween(if (held) 1050 else if (hidden) 240 else 620), label = "Радиус"
        )
        val mask = remember { Path() }
        Box(card.onSizeChanged { bounds = it }.clip(RoundedCornerShape(5)).drawWithContent {
            if (reveal >= 1f) {
                drawContent()
            } else if (reveal > 0f) {
                val far = hypot(max(point.x, size.width - point.x), max(point.y, size.height - point.y))
                val tip = minOf(20.dp.toPx(), size.width * .13f)
                val radius = if (reveal <= .08f) tip * reveal / .08f
                    else tip + (far - tip) * (reveal - .08f) / .92f
                mask.reset()
                mask.addOval(Rect(point, radius))
                clipPath(mask) { this@drawWithContent.drawContent() }
            }
        }) { if (reveal > 0f) Box(Modifier.fillMaxSize().cardMotion()) { art() } }
        Box(Modifier.fillMaxSize().pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown()
                val origin = Offset((size.width - bounds.width) / 2f, (size.height - bounds.height) / 2f)
                fun local(p: Offset) = Offset((p.x - origin.x).coerceIn(0f, bounds.width.toFloat()),
                    (p.y - origin.y).coerceIn(0f, bounds.height.toFloat()))
                if (!hidden && local(down.position) != down.position - origin) return@awaitEachGesture
                down.consume()
                point = local(down.position)
                if (hidden) {
                    hidden = false
                    feedback(true)
                    return@awaitEachGesture
                }
                held = true
                feedback(false)
                try {
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (change.isConsumed) break
                        point = local(change.position)
                        change.consume()
                        if (!change.pressed) {
                            hidden = true
                            feedback(true)
                            break
                        }
                    }
                } finally {
                    held = false
                }
            }
        })
    }
}
