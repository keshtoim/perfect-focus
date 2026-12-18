package com.keshtoim.perfectfocus

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.*
import kotlin.math.*

@Composable
internal fun InteractiveTrick(options: ShowOptions, back: CardBack, phase: State<Float>, play: (Int) -> Unit, settings: () -> Unit) {
    val view = LocalView.current
    val stage = options[Feature.Stage]
    fun feedback(heavy: Boolean) {
        if (options[Feature.Sound]) play(if (heavy) R.raw.paper else R.raw.snap)
        if (options[Feature.Haptics]) view.performHapticFeedback(if (heavy) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.VIRTUAL_KEY)
    }
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val width = minOf(maxWidth * .68f, maxHeight * .42f, 340.dp)
        val card = Modifier.width(width).aspectRatio(101f / 145f)
        val art: @Composable () -> Unit = { CardArt(back, options.photo, phase, options.animated, copyText(R.string.card_back)) }
        when (options.mode) {
            TrickMode.Gravity -> GravityCard(maxWidth, maxHeight, width * .76f, options[Feature.Shake], ::feedback, art)
            TrickMode.Broken -> BrokenCard(card, options[Feature.Shake], ::feedback, art)
            TrickMode.Vanish, TrickMode.Chameleon -> HiddenCard(card, options, phase, ::feedback, art)
            TrickMode.Pair -> TwoCards(options, phase, ::feedback, art)
            TrickMode.Finger -> FingerCard(card, ::feedback, art)
            TrickMode.Escape -> EscapeCard(card, ::feedback, art)
            TrickMode.Pocket -> PocketCard(card, ::feedback, art)
            else -> error("Неизвестный интерактивный фокус")
        }
        val corner = Modifier.align(Alignment.TopEnd).displayCutoutPadding().padding(16.dp)
        if (stage) {
            Box(corner.size(56.dp).combinedClickable(interactionSource = null, indication = null,
                onLongClick = settings, onLongClickLabel = copyText(R.string.settings), onClick = {}))
        } else SettingsButton(corner, settings)
    }
}

@Composable
private fun GravityCard(screenWidth: Dp, screenHeight: Dp, width: Dp, shake: Boolean,
                        feedback: (Boolean) -> Unit, art: @Composable () -> Unit) {
    val density = LocalDensity.current
    val size = with(density) { Offset(width.toPx(), (width * (145f / 101f)).toPx()) }
    val screen = with(density) { Offset(screenWidth.toPx(), screenHeight.toPx()) }
    val limit = (screen - size) / 2f
    var position by remember(screen) { mutableStateOf(Offset.Zero) }
    var velocity by remember(screen) { mutableStateOf(Offset.Zero) }
    var tilt by remember { mutableStateOf(Offset.Zero) }
    var dragging by remember { mutableStateOf(false) }
    var escaped by remember { mutableStateOf(false) }
    var armed by remember { mutableStateOf(false) }
    var gone by remember { mutableStateOf(false) }
    fun reset() {
        position = Offset.Zero
        velocity = Offset.Zero
        tilt = Offset.Zero
        armed = false
        escaped = false
        gone = false
    }
    if (!gone) ObserveAcceleration { x, y, _ ->
        val sample = Offset(-x, y) / android.hardware.SensorManager.GRAVITY_EARTH
        tilt = tilt * .75f + sample * .25f
        if (sample.getDistance() < .65f) armed = true
    }
    if (shake) ShakeToFlip {
        if (gone) reset() else velocity = Offset(screen.x, -screen.y * 1.6f)
    }
    val moving = !gone && !dragging && (escaped || tilt.getDistance() >= .04f || velocity.getDistance() > .5f)
    LaunchedEffect(screen, moving) {
        if (!moving) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (!gone) {
            val time = withFrameNanos { it }
            val dt = ((time - last) / 1e9f).coerceIn(0f, .035f)
            last = time
            if (dragging) continue
            if (!escaped && armed && tilt.getDistance() > .94f) {
                escaped = true
                velocity = tilt * screen.y
                feedback(true)
            }
            if (escaped) {
                position += velocity * dt
                gone = abs(position.x) > (screen.x + size.x) / 2 || abs(position.y) > (screen.y + size.y) / 2
                continue
            }
            val acceleration = if (tilt.getDistance() < .04f) Offset.Zero else tilt * (screen.y * 3f)
            val v = (velocity + acceleration * dt) * exp(-1.8f * dt)
            val next = position + v * dt
            val hitX = abs(next.x) > limit.x
            val hitY = abs(next.y) > limit.y
            if ((hitX && abs(v.x) > screen.x * .45f) || (hitY && abs(v.y) > screen.y * .35f)) feedback(false)
            velocity = Offset(if (hitX) -v.x * .58f else v.x, if (hitY) -v.y * .58f else v.y)
            position = Offset(next.x.coerceIn(-limit.x, limit.x), next.y.coerceIn(-limit.y, limit.y))
        }
    }
    Box(Modifier.fillMaxSize().clickable(interactionSource = null, indication = null,
        onClickLabel = copyText(R.string.restore), onClick = ::reset), contentAlignment = Alignment.Center) {
        if (!gone) Box(Modifier.offset { IntOffset(position.x.roundToInt(), position.y.roundToInt()) }
            .width(width).aspectRatio(101f / 145f).graphicsLayer { rotationZ = (velocity.x / screen.x * 12).coerceIn(-20f, 20f) }
            .pointerInput(screen) {
                detectDragGestures(onDragStart = { dragging = true; velocity = Offset.Zero },
                    onDragCancel = { dragging = false }, onDragEnd = {
                        dragging = false
                        if (abs(position.x) > limit.x || abs(position.y) > limit.y) {
                            escaped = true
                            velocity = position / position.getDistance() * screen.y
                        }
                    }) { change, movement ->
                    change.consume()
                    position += movement
                    velocity = movement * 30f
                }
            }.clip(RoundedCornerShape(width * .055f)).cardMotion()) { art() }
    }
}

@Composable
private fun BrokenCard(card: Modifier, shake: Boolean, feedback: (Boolean) -> Unit, art: @Composable () -> Unit) {
    var hits by remember { mutableIntStateOf(0) }
    val fall = remember { Animatable(0f) }
    fun hit() {
        if (fall.isRunning) return
        hits = if (hits == 3) 0 else hits + 1
        feedback(hits == 3 || hits == 0)
    }
    if (shake && hits == 3) ShakeToFlip { hits = 0; feedback(true) }
    LaunchedEffect(hits) {
        if (hits == 3) fall.animateTo(1f, tween(1050, easing = LinearEasing))
        else if (fall.value > 0f) fall.animateTo(0f, tween(800))
    }
    val action = copyText(if (hits == 3) R.string.restore else R.string.crack)
    Box(Modifier.fillMaxSize().clickable(interactionSource = null, indication = null, onClickLabel = action, onClick = ::hit),
        contentAlignment = Alignment.Center) {
        if (hits != 3 || fall.value < 1f) Box(card.drawWithContent {
            val p = fall.value
            val w = size.width
            val h = size.height
            val corners = listOf(Offset.Zero, Offset(w*.36f,0f), Offset(w*.8f,0f), Offset(w,0f),
                Offset(w,h*.22f), Offset(w,h*.63f), Offset(w,h), Offset(w*.73f,h), Offset(w*.22f,h),
                Offset(0f,h), Offset(0f,h*.61f), Offset(0f,h*.28f))
            fun bend(end: Offset, i: Int) = center + (end - center) * .57f + Offset(w * .065f * sin(i*5f), h * .05f * cos(i*3f))
            if (p == 0f) drawContent()
            for (i in corners.indices) {
                val a = corners[i]
                val j = (i + 1) % corners.size
                val b = corners[j]
                val edge = Path().apply {
                    moveTo(center.x, center.y)
                    val elbow = bend(a, i)
                    lineTo(elbow.x, elbow.y); lineTo(a.x, a.y)
                }
                if (p > 0f) {
                    val elbow = bend(b, j)
                    edge.lineTo(b.x, b.y); edge.lineTo(elbow.x, elbow.y); edge.close()
                    translate((a.x + b.x - w) * p, h * (3.5f*p*p - (.5f + .35f*sin(i*4f))*p)) {
                        rotate((i % 5 - 2) * 85f * p, (a+b+center)/3f) {
                            clipPath(edge) { this@drawWithContent.drawContent() }
                        }
                    }
                } else if (hits >= 2 || (hits == 1 && i % 3 == 1)) {
                    drawPath(edge, Color(0xff301632), style = Stroke(w * .014f))
                    drawPath(edge, Color.White, style = Stroke(w * .005f))
                }
            }
        }.clip(RoundedCornerShape(6)).cardMotion()) { art() }
    }
}
