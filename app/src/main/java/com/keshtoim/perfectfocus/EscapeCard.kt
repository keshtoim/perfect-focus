package com.keshtoim.perfectfocus

import androidx.compose.animation.core.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.sin

@Composable
internal fun BoxWithConstraintsScope.EscapeCard(
    card: Modifier, feedback: (Boolean) -> Unit, art: @Composable () -> Unit
) {
    val screenWidth = constraints.maxWidth
    var replay by remember { mutableIntStateOf(0) }
    fun restart() { replay++; feedback(true) }
    if (localOptions.current[Feature.Shake]) ShakeToFlip(::restart)
    key(replay) {
        val clock = remember { Animatable(0f) }
        var frozen by remember { mutableStateOf(false) }
        val end = 4800f
        LaunchedEffect(frozen) {
            if (!frozen) {
                clock.animateTo(end, tween((end - clock.value).toInt(), easing = LinearEasing))
                feedback(true)
            }
        }
        val gone by remember { derivedStateOf { clock.value >= end } }
        if (gone) {
            Box(Modifier.fillMaxSize().clickable(interactionSource = null, indication = null,
                onClickLabel = copyText(R.string.restore), onClick = ::restart))
        } else {
            Runner(card, clock, screenWidth, end, art) {
                frozen = it
                if (it) feedback(false)
            }
        }
    }
}

@Composable
private fun Runner(card: Modifier, clock: Animatable<Float, AnimationVector1D>, screenWidth: Int,
                   end: Float, art: @Composable () -> Unit, freeze: (Boolean) -> Unit) {
        fun progress(start: Float, duration: Float) = ((clock.value - start) / duration).coerceIn(0f, 1f)
        fun stride() = (clock.value - 3150f).coerceAtLeast(0f) * .026f
        Box(card.graphicsLayer {
            val turn = FastOutSlowInEasing.transform(progress(2100f, 660f))
            val run = progress(3150f, end - 3150f)
            rotationY = 72f * turn
            cameraDistance = size.width * 5f
            rotationZ = sin(clock.value * .005f) * progress(300f, 400f) * (1f - turn) * 6f + run * 8f
            translationX = (screenWidth + size.width) * .55f * run * run
            translationY = -size.width * (.13f * progress(2650f, 500f) + .04f * abs(sin(stride())))
        }.drawWithContent {
            val unit = size.width / 64f
            val ink = Color(0xff201b2e)
            val white = Color(0xfffff4d6)
            fun block(x: Float, y: Float, w: Float, h: Float, color: Color) =
                drawRect(color, Offset(x * unit, y * unit), Size(w * unit, h * unit))
            val growth = progress(2650f, 500f)
            if (growth > 0f) {
                for (side in -1..1 step 2) {
                    val swing = side * sin(stride())
                    val x = 32f + side * 8f
                    val y = size.height / unit - 1f
                    val steps = round(growth * (8f - 3f * (side * sin(stride() * 2f)).coerceAtLeast(0f))).toInt()
                    for (i in 0 until steps) block(x + round(i * swing), y + i, 4f, 1.1f, ink)
                    val toe = x + round(steps * swing)
                    block(toe - 1, y + steps, 11f, 4f, ink)
                    block(toe, y + steps + 1, 9f, 2f, white)
                }
            }
            drawContent()
            val eyes = progress(480f, 150f)
            if (eyes > 0f) {
                val look = -progress(800f, 180f) + 2f * progress(1420f, 200f)
                for (side in -1..1 step 2) {
                    val x = 32f + side * 7f + 3f * look
                    block(x - 6, 28f - 8 * eyes, 12f, 16 * eyes, ink)
                    block(x - 5, 28f - 7 * eyes, 10f, 14 * eyes, white)
                    block(x - 2 + 3 * look, 28f - 4 * eyes, 4f, 8 * eyes, ink)
                }
            }
        }.clip(RoundedCornerShape(5)).cardMotion().pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown().consume()
                freeze(true)
                try {
                    waitForUpOrCancellation()?.consume()
                } finally {
                    freeze(false)
                }
            }
        }) { art() }
}
