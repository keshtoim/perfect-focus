package com.keshtoim.perfectfocus

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlin.math.*
import kotlin.random.Random

internal enum class RevealEffect(val title: Int) {
    Classic(R.string.classic), Pixels(R.string.pixels), Smoke(R.string.smoke), Flash(R.string.flash),
    Fire(R.string.transition_fire),
    Frost(R.string.transition_frost),
    Lightning(R.string.transition_lightning),
    Vortex(R.string.transition_vortex),
    Glitch(R.string.transition_glitch),
    Liquid(R.string.transition_liquid),
    BlackHole(R.string.transition_black_hole),
    MagicDust(R.string.transition_magic_dust),
    Puzzle(R.string.transition_puzzle),
    Ghost(R.string.transition_ghost),
    Fan(R.string.transition_fan),
    Scroll(R.string.transition_scroll),
    Scanline(R.string.transition_scanline),
    Wave(R.string.transition_wave)
}

internal val RevealEffect.custom: Boolean
    get() = when (this) {
        RevealEffect.Classic, RevealEffect.Pixels, RevealEffect.Smoke, RevealEffect.Flash -> false
        else -> true
    }

@Composable
internal fun RevealOverlay(effect: RevealEffect, progress: Float, modifier: Modifier) {
    if (effect.custom || effect == RevealEffect.Classic || progress <= 0f || progress >= 1f) return
    Canvas(modifier) {
        val peak = 1f - abs(progress * 2f - 1f)
        val random = Random(85)
        val w = size.width
        val h = size.height
        when (effect) {
            RevealEffect.Pixels -> {
                val cell = w / 14f
                for (i in 0 until 280) {
                    val offset = random.nextFloat() * .26f
                    val burst = ((progress - offset) * 2.2f).coerceIn(0f, 1f)
                    val x = (i % 14) * cell + (random.nextFloat() - .5f) * w * burst
                    val y = (i / 14) * cell - h * (.16f + random.nextFloat() * .34f) * burst
                    val color = when (i % 3) {
                        0 -> Color(0xffffc050)
                        1 -> Color(0xffed4058)
                        else -> Color(0xffffefbd)
                    }
                    val side = cell * (.95f - .6f * burst)
                    drawRect(color, Offset(x, y), Size(side, side), alpha = peak * burst)
                }
            }
            RevealEffect.Smoke -> repeat(30) {
                val point = Offset(w * (random.nextFloat() + .18f * sin(progress * 5f + it)),
                    h * (random.nextFloat() + .2f - .55f * progress))
                val shade = if (it % 2 == 0) Color(0xfff0e6ff) else Color(0xff9680be)
                val radius = w * (.22f + .3f * progress)
                drawCircle(Brush.radialGradient(listOf(shade, Color.Transparent), point, radius),
                    radius, point, alpha = peak * .8f)
            }
            RevealEffect.Flash -> drawCircle(Brush.radialGradient(listOf(Color.White, Color(0xffffe39c),
                Color.Transparent), center, w), w, center, alpha = peak.pow(4))
            else -> Unit
        }
    }
}
