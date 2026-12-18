package com.keshtoim.perfectfocus

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText

import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun BoxWithConstraintsScope.TwoCards(options: ShowOptions, phase: State<Float>, feedback: (Boolean) -> Unit, art: @Composable () -> Unit) {
    val width = minOf(maxWidth * .42f, maxHeight * .49f, 270.dp)
    val fontSize = with(LocalDensity.current) { (width * .15f).toSp() }
    var selected by remember { mutableIntStateOf(-1) }
    var busy by remember { mutableStateOf(false) }
    val first = remember { Animatable(0f) }
    val second = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    fun pick(index: Int) {
        if (busy) return
        busy = true
        scope.launch {
            if (selected < 0) {
                selected = index
                feedback(false)
                first.animateTo(1f, tween(470))
                delay(500)
                feedback(true)
                second.animateTo(1f, tween(470))
            } else {
                feedback(true)
                val reset = launch { first.animateTo(0f, tween(440)) }
                second.animateTo(0f, tween(440))
                reset.join()
                selected = -1
            }
            busy = false
        }
    }
    if (options[Feature.Shake] && selected >= 0 && !busy) ShakeToFlip { pick(selected) }
    Row(horizontalArrangement = Arrangement.spacedBy(width * .12f)) {
        repeat(2) { index ->
            val chosen = index == selected
            val progress = if (chosen) first.value else second.value
            val face = progress >= .5f
            val title = copyText(if (index == 0) R.string.left_card else R.string.right_card)
            val blank = copyText(R.string.blank_card)
            Box(Modifier.width(width).aspectRatio(101f / 145f)
                .semantics { contentDescription = if (face && chosen) blank else title }
                .clickable(enabled = !busy, role = Role.Button) { pick(index) }
                .graphicsLayer {
                    cameraDistance = 14f * density
                    rotationY = 180f * (progress - if (face) 1f else 0f)
                    val wave = phase.value * 5f + index * 1.4f
                    translationY = 4.dp.toPx() * cos(wave) * progress
                    rotationZ = (if (index == 0) -3f else 3f) * (1f - progress) + sin(wave) * progress
                    shadowElevation = 8.dp.toPx()
                    shape = RoundedCornerShape(6)
                    clip = true
                }.cardMotion().background(options.paper.color), contentAlignment = Alignment.Center) {
                if (!face) art()
                else if (!chosen) BasicText(copyText(R.string.wrong_card), Modifier.padding(width * .08f),
                    style = TextStyle(fontFamily = pixelFont, color = options.ink.color,
                        fontSize = fontSize, textAlign = TextAlign.Center))
            }
        }
    }
}
