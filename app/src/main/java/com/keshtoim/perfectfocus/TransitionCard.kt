package com.keshtoim.perfectfocus

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.semantics.clearAndSetSemantics
import kotlin.math.*
import kotlin.random.Random

@Composable
internal fun TransitionCard(
    effect: RevealEffect,
    progress: Float,
    front: Boolean,
    backContent: @Composable () -> Unit,
    faceContent: @Composable () -> Unit
) {
    val p = progress.coerceIn(0f, 1f)
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (!effect.custom || p == 0f || p == 1f) {
            val showFace = if (effect.custom) p == 1f else front
            if (showFace) faceContent() else backContent()
        } else {
            val incoming = when (effect) {
                RevealEffect.Fire, RevealEffect.Liquid, RevealEffect.MagicDust,
                RevealEffect.Puzzle, RevealEffect.Scroll, RevealEffect.Scanline -> true
                else -> false
            }
            if (incoming) backContent() else faceContent()
            // Один слой на всю сторону: осколки и полосы повторно используют его отрисовку.
            Box(Modifier.fillMaxSize().clearAndSetSemantics {}.graphicsLayer {
                alpha = if (effect == RevealEffect.Ghost) 1f - p else 1f
            }.drawWithContent {
                if (size.minDimension <= 0f) return@drawWithContent
                when (effect) {
                    RevealEffect.Fire -> fire(p)
                    RevealEffect.Frost -> frost(p)
                    RevealEffect.Lightning -> lightning(p)
                    RevealEffect.Vortex -> vortex(p)
                    RevealEffect.Glitch -> glitch(p)
                    RevealEffect.Liquid -> liquid(p)
                    RevealEffect.BlackHole -> blackHole(p)
                    RevealEffect.MagicDust -> magicDust(p)
                    RevealEffect.Puzzle -> puzzle(p)
                    RevealEffect.Ghost -> ghost(p)
                    RevealEffect.Fan -> fan(p)
                    RevealEffect.Scroll -> scroll(p)
                    RevealEffect.Scanline -> scanline(p)
                    RevealEffect.Wave -> wave(p)
                    else -> drawContent()
                }
            }.graphicsLayer {}, contentAlignment = Alignment.Center) {
                if (incoming) faceContent() else backContent()
            }
        }
    }
}

private fun peak(p: Float) = 4f * p * (1f - p)

private fun ContentDrawScope.fire(p: Float) {
    val w = size.width
    val h = size.height
    val heat = peak(p)
    fun edge(t: Float) = h * (1f - p + heat * (.035f * sin(18f * t + 9f * p) +
        .024f * sin(51f * t - 25f * p) - .055f * abs(sin(37f * t + 12f * p)).pow(7)))
    val flame = Path().apply {
        moveTo(0f, edge(0f))
        for (i in 1..120) lineTo(w * i / 120f, edge(i / 120f))
    }
    val burned = Path().apply {
        addPath(flame)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    clipPath(burned) { this@fire.drawContent() }
    drawPath(flame, Color(0x88ed3300), alpha = heat, style = Stroke(w * .075f))
    drawPath(flame, Color(0xffff891b), alpha = heat, style = Stroke(w * .038f))
    drawPath(flame, Color(0xfffff094), alpha = heat, style = Stroke(w * .012f))
    val random = Random(17)
    repeat(48) {
        val x = random.nextFloat()
        val age = (random.nextFloat() + 3f * p) % 1f
        drawCircle(Color(0xffffb42e), w * .009f * (1f - age),
            Offset(w * x, edge(x) - h * .18f * age), alpha = heat)
    }
}

private fun ContentDrawScope.frost(p: Float) {
    val w = size.width
    val h = size.height
    val random = Random(37)
    val points = Array(6) { y -> Array(5) { x ->
        val dx = if (x in 1..3) random.nextFloat() * .6f - .3f else 0f
        val dy = if (y in 1..4) random.nextFloat() * .6f - .3f else 0f
        Offset(w * (x + dx) / 4f, h * (y + dy) / 5f)
    } }
    fun shard(a: Offset, b: Offset, c: Offset) {
        val pivot = (a + b + c) / 3f
        val t = ((p - .12f - random.nextFloat() * .22f) / .66f).coerceIn(0f, 1f)
        val angle = (random.nextFloat() - .5f) * 220f * t
        if (t >= 1f) return
        val ice = Path().apply {
            moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(c.x, c.y); close()
        }
        withTransform({
            translate((pivot.x - center.x) * t, h * (1.2f * t * t - .18f * t))
            rotate(angle, pivot)
            scale(1f - t, 1f - t, pivot)
        }) {
            clipPath(ice) { this@frost.drawContent() }
            drawPath(ice, Color(0xffa0edff), alpha = .5f * peak(p))
            drawPath(ice, Color.White, alpha = peak(p), style = Stroke(w * .006f))
        }
    }
    for (y in 0..4) for (x in 0..3) {
        val a = points[y][x]
        val b = points[y][x + 1]
        val c = points[y + 1][x + 1]
        val d = points[y + 1][x]
        if ((x + y) % 2 == 0) {
            shard(a, b, c); shard(a, c, d)
        } else {
            shard(a, b, d); shard(b, c, d)
        }
    }
}

private fun ContentDrawScope.lightning(p: Float) {
    val w = size.width
    val h = size.height
    val random = Random(11)
    val bolt = Path().apply {
        moveTo(center.x, 0f)
        for (i in 1..22) lineTo(w * (.36f + random.nextFloat() * .28f), h * i / 22f)
    }
    val split = ((p - .23f) / .77f).coerceAtLeast(0f)
    for (side in listOf(-1f, 1f)) {
        val half = Path().apply {
            addPath(bolt)
            val x = center.x * (1f + side)
            lineTo(x, h); lineTo(x, 0f); close()
        }
        translate(side * w * .68f * split) {
            clipPath(half) { this@lightning.drawContent() }
            clipRect(bottom = h * min(1f, p / .23f)) {
                drawPath(bolt, Color(0x995279ff), alpha = 1f - split, style = Stroke(w * .06f))
                drawPath(bolt, Color.White, alpha = 1f - split, style = Stroke(w * .012f))
            }
        }
    }
}

private fun ContentDrawScope.vortex(p: Float) {
    val radius = center.getDistance()
    for (i in 12 downTo 1) {
        val r = radius * i / 12f * (1f - p)
        val disc = Path().apply { addOval(Rect(center, r)) }
        clipPath(disc) {
            rotate(p * (420f - i * 27f)) {
                scale(1f - p) { this@vortex.drawContent() }
            }
        }
    }
}

private fun ContentDrawScope.liquid(p: Float) {
    val origin = Offset(center.x, size.height * .69f)
    val r = origin.getDistance() * p
    val pool = Path().apply {
        for (i in 0..96) {
            val a = i * PI.toFloat() / 48f
            val ripple = r * (1f + peak(p) * (.1f * sin(5f * a + 9f * p) + .06f * cos(8f * a - 12f * p)))
            val x = origin.x + ripple * cos(a)
            val y = origin.y + ripple * sin(a) * (.55f + .45f * p)
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    clipPath(pool) { this@liquid.drawContent() }
    drawPath(pool, Color(0x9951cfea), alpha = peak(p), style = Stroke(size.width * .035f))
    drawPath(pool, Color.White, alpha = peak(p), style = Stroke(size.width * .006f))
}

private fun ContentDrawScope.blackHole(p: Float) {
    val gravity = peak(p)
    val radius = size.width * .29f * gravity
    scale((1f - p).pow(2), 1f - p) { this@blackHole.drawContent() }
    drawCircle(Brush.radialGradient(listOf(Color.Black, Color(0xff9f69fd), Color.Transparent),
        center, radius * 1.5f), radius * 1.5f, alpha = gravity)
    drawCircle(Color.Black, radius * .72f)
    rotate(-25f) {
        scale(1f, .26f) {
            rotate(540f * p) {
                drawCircle(Brush.sweepGradient(listOf(Color.Transparent, Color(0xffffcd70),
                    Color.White, Color.Transparent)), radius * 1.6f, style = Stroke(radius * .22f))
            }
        }
    }
}

private fun ContentDrawScope.magicDust(p: Float) {
    val w = size.width
    val h = size.height
    fun edge(y: Float) = w * (1.35f * p - .35f * y)
    val sweep = Path().apply {
        moveTo(-w, 0f); lineTo(edge(0f), 0f); lineTo(edge(1f), h); lineTo(-w, h); close()
    }
    clipPath(sweep) { this@magicDust.drawContent() }
    val random = Random(39)
    repeat(110) {
        val y = random.nextFloat()
        val x = edge(y) + w * (random.nextFloat() - .5f) * .28f
        val at = Offset(x, y * h)
        val r = w * .018f * abs(sin(it + 14f * p)) * peak(p)
        val color = if (it % 3 == 0) Color.White else Color(0xffffc849)
        drawCircle(color, r * .42f, at)
        if (it % 4 == 0) {
            drawLine(color, at - Offset(r, 0f), at + Offset(r, 0f), r * .22f)
            drawLine(color, at - Offset(0f, r), at + Offset(0f, r), r * .22f)
        }
    }
}

private fun ContentDrawScope.puzzle(p: Float) {
    val w = size.width / 3f
    val h = size.height / 4f
    for (row in 0..3) for (col in 0..2) {
        val left = w * col
        val top = h * row
        val rightward = row % 2 == 0
        val order = if (rightward) 2 - col else col
        val t = (2f * p - row * .19f - order * .21f).coerceIn(0f, 1f)
        val dx = if (rightward) -left - w else size.width - left
        translate(dx * (1f - t).pow(2)) {
            clipRect(left, top, left + w, top + h) { this@puzzle.drawContent() }
            drawRect(Color.Black, Offset(left, top), Size(w, h), alpha = .4f * peak(p),
                style = Stroke(w * .018f))
        }
    }
}

private fun ContentDrawScope.ghost(p: Float) {
    val drift = size.width * .105f * sin(9f * p) * p
    translate(drift, -size.height * .46f * p) {
        scale(1f + .22f * p) { this@ghost.drawContent() }
    }
    val echo = Paint().apply { alpha = .3f * peak(p) }
    for (i in 1..2) {
        drawContext.canvas.saveLayer(Rect(Offset.Zero, size), echo)
        translate(-drift * i, -size.height * .12f * i * p) { this@ghost.drawContent() }
        drawContext.canvas.restore()
    }
}

private fun ContentDrawScope.fan(p: Float) {
    val hinge = Offset(0f, size.height)
    for (i in 4 downTo 0) {
        val t = (p * 1.6f - .15f * i).coerceIn(0f, 1f)
        rotate(-94f * t, hinge) {
            this@fan.drawContent()
            drawRect(Color.Black, alpha = i * .08f * peak(p))
            drawRect(Color(0xffffdc91), alpha = peak(p), style = Stroke(size.width * .012f))
        }
    }
}

private fun ContentDrawScope.scroll(p: Float) {
    val fold = size.height * p
    val depth = size.width * .14f * peak(p)
    clipRect(bottom = fold) { this@scroll.drawContent() }
    if (depth <= 0f) return
    clipRect(top = fold, bottom = fold + depth) {
        scale(1f, -1f, Offset(center.x, fold)) { this@scroll.drawContent() }
    }
    drawRect(Brush.verticalGradient(listOf(Color(0xaa412a18), Color(0xffffedbd), Color(0xffb57d43),
        Color(0x66000000)), fold, fold + depth), Offset(0f, fold), Size(size.width, depth))
}

private fun ContentDrawScope.scanline(p: Float) {
    val y = size.height * p
    val band = size.height * .09f
    clipRect(bottom = y) {
        this@scanline.drawContent()
        repeat(64) {
            val top = size.height * it / 64f
            drawLine(Color.Black, Offset(0f, top), Offset(size.width, top), size.height / 240f,
                alpha = .42f * peak(p))
        }
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0xdd41ffcf)), y - band, y),
            Offset(0f, y - band), Size(size.width, band), alpha = peak(p))
    }
    drawLine(Color.White, Offset(0f, y), Offset(size.width, y), size.width * .008f, alpha = peak(p))
}

private fun ContentDrawScope.wave(p: Float) {
    val strip = size.width / 32f
    repeat(32) { i ->
        val phase = i / 31f
        val t = (1.5f * p - .5f * phase).coerceIn(0f, 1f)
        val dy = size.height * (t + .12f * peak(t) * sin(8f * phase - 12f * p))
        translate(0f, dy) {
            clipRect(left = i * strip, right = (i + 1) * strip) { this@wave.drawContent() }
        }
    }
}

private fun ContentDrawScope.glitch(p: Float) {
    val w = size.width
    val h = size.height / 20f
    val shift = w * .034f * peak(p)
    val slices = Random(51)
    val jitter = Random((p * 22f).toInt())
    val mask = Path()
    val offsets = FloatArray(20) { i ->
        if (p < slices.nextFloat()) mask.addRect(Rect(0f, i * h, w, (i + 1) * h))
        (jitter.nextFloat() - .5f) * shift * 5f
    }
    // Складываем цветовые каналы только в полосах, которые ещё не исчезли.
    clipPath(mask) {
        drawRect(Color.Black)
        for (channel in 0..2) {
            val matrix = ColorMatrix().apply {
                for (i in 0..2) if (channel != i) this[i, i] = 0f
            }
            val paint = Paint().apply {
                colorFilter = ColorFilter.colorMatrix(matrix)
                blendMode = BlendMode.Plus
            }
            drawContext.canvas.saveLayer(Rect(Offset.Zero, size), paint)
            offsets.forEachIndexed { i, offset ->
                clipRect(top = i * h, bottom = (i + 1) * h) {
                    translate(offset + (channel - 1) * shift) { this@glitch.drawContent() }
                }
            }
            drawContext.canvas.restore()
        }
    }
}
