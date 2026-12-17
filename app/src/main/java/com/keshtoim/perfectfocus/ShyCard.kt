package com.keshtoim.perfectfocus

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import kotlin.math.*

internal enum class Shyness(val title: Int) {
    Hands(R.string.hands), Blush(R.string.blush), Scarf(R.string.scarf)
}

@Composable
internal fun ShyFace(style: Shyness, phase: State<Float>) {
    Canvas(Modifier.fillMaxSize(), contentDescription = copyText(style.title)) {
        val unit = size.width / 48f
        val ink = Color(0xff301632)
        val pink = Color(0xffff7989)
        val t = phase.value
        fun rect(x: Int, y: Int, w: Int, h: Int, c: Color) {
            drawRect(c, Offset(x * unit, y * unit), Size(w * unit, h * unit))
        }
        drawRect(Color(0xffffedc9))
        val blush = if (style == Shyness.Blush) (3 + 2 * sin(t * 12)).roundToInt() else 1
        for (x in listOf(14, 31)) {
            val shift = if (x == 14) -3 else 3
            rect(x + shift - blush, 35, 3 + 2 * blush, 2 + blush, pink)
            if (style == Shyness.Blush || cos(t * 6) < -.96f) {
                rect(x - 1, 31, 5, 2, ink)
                rect(x + shift, 29, 2, 2, ink)
            } else {
                rect(x, 26, 4, 7, ink)
                rect(x + 1, 27, 2, 2, Color.White)
            }
            rect(x, 22, 4, 1, ink)
        }
        rect(21, 40, 6, 2, ink)
        rect(20, 41, 2, 2, ink)
        rect(26, 41, 2, 2, ink)
        when (style) {
            Shyness.Hands -> for (side in 0..1) {
                val x = 5 + side * 22
                val y = 24 + if (side == 1 && sin(t * 5) > .67f) 10 else 0
                rect(x, y + 10, 16, 17, ink)
                rect(x + 1, y + 11, 14, 15, Color.White)
                for (i in 0..3) {
                    val top = y + if (i == 0 || i == 3) 3 else 0
                    rect(x + i * 4, top, 4, 14, ink)
                    rect(x + i * 4 + 1, top + 1, 2, 14, Color.White)
                }
                rect(x + 2, y + 25, 12, 20, Color(0xffcc4055))
            }
            Shyness.Blush -> for (i in 0..2) {
                val y = 8 + (i + 1) * 2 + (2 * sin(t * 11 + i)).roundToInt()
                rect(32 + i * 4, y, 2, 4, Color(0xff479acf))
            }
            Shyness.Scarf -> {
                val y = 34 + (4 * sin(t * 7)).roundToInt()
                rect(0, y, 48, 42, Color(0xffb12c49))
                for (i in 0..6) rect(i * 8, y, 4, 42, Color(0xffe5485d))
                rect(0, y + 3, 48, 2, Color(0xffffcc65))
                rect(0, y + 9, 48, 2, Color(0xffffcc65))
            }
        }
    }
}
