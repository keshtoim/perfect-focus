package com.keshtoim.perfectfocus

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.*
import kotlinx.coroutines.launch

@Composable
internal fun BoxWithConstraintsScope.HiddenCard(card: Modifier, options: ShowOptions, phase: State<Float>,
                                                feedback: (Boolean) -> Unit, art: @Composable () -> Unit) {
    val mimic = options.mode == TrickMode.Chameleon
    val turn = remember { Animatable(0f) }
    val spin = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val screenWidth = maxWidth
    val screenHeight = maxHeight
    val limit = with(LocalDensity.current) { Offset(screenWidth.toPx(), screenHeight.toPx()) * .43f }
    var delta by remember { mutableStateOf(Offset.Zero) }
    val hidden = turn.value == 1f
    val description = copyText(if (mimic) R.string.camouflaged else R.string.moving_shadow)
    val shape = RoundedCornerShape(6)
    fun act(reset: Boolean = false) {
        if (turn.isRunning || spin.isRunning) return
        scope.launch {
            feedback(true)
            if (!hidden) turn.animateTo(1f, tween(if (mimic) 680 else 1150))
            else if (reset || mimic) {
                turn.animateTo(0f, tween(680))
                delta = Offset.Zero
            } else {
                spin.animateTo(1f, tween(700))
                spin.snapTo(0f)
            }
        }
    }
    if (options[Feature.Shake]) ShakeToFlip { act() }
    val drag = if (hidden && mimic) Modifier.pointerInput(limit) {
        detectDragGestures { change, motion ->
            change.consume()
            val p = delta + motion
            delta = Offset(p.x.coerceIn(-limit.x, limit.x), p.y.coerceIn(-limit.y, limit.y))
        }
    } else Modifier
    Box(card.offset { IntOffset(delta.x.roundToInt(), delta.y.roundToInt()) }
        .then(drag).combinedClickable(interactionSource = null, indication = null,
            onClick = { act() }, onLongClick = { act(reset = true) }, hapticFeedbackEnabled = false),
        contentAlignment = Alignment.Center) {
        val p = turn.value
        val reverse = p >= .5f
        if (!mimic) {
            Box(Modifier.matchParentSize().graphicsLayer {
                translationX = 8.dp.toPx() * sin(phase.value * 5f)
                translationY = 14.dp.toPx() + 6.dp.toPx() * cos(phase.value * 6f)
                rotationZ = 4f * sin(phase.value * 4f)
                scaleX = abs(cos(PI.toFloat() * spin.value))
                scaleY = .96f + .06f * sin(PI.toFloat() * spin.value)
            }.background(Color(0x61000b16), shape))
        }
        Box(Modifier.matchParentSize().graphicsLayer {
            if (mimic) {
                cameraDistance = density * 14f
                rotationY = 180f * (p - if (reverse) 1f else 0f)
                shadowElevation = if (delta == Offset.Zero) 3.dp.toPx() else 14.dp.toPx()
            } else rotationZ = 4f * sin(phase.value * 4f)
            this.shape = shape
            clip = true
        }, contentAlignment = Alignment.Center) {
            if (mimic && reverse) {
                // Полотно размером со стол: при сдвиге фрагмент текстуры уезжает вместе с картой.
                TableArt(options.table, Modifier.requiredSize(screenWidth, screenHeight).tableMotion(), phase)
                Box(Modifier.matchParentSize().border(1.dp, Color.White.copy(alpha = .17f), shape)
                    .semantics { contentDescription = description })
            } else if (!mimic && hidden) {
                Box(Modifier.matchParentSize().semantics { contentDescription = description })
            } else {
                Box(Modifier.fillMaxSize().graphicsLayer { alpha = if (mimic) 1f else 1f - p }.cardMotion()) { art() }
            }
        }
    }
}
