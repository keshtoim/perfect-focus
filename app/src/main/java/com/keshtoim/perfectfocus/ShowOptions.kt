package com.keshtoim.perfectfocus

import android.content.SharedPreferences
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlin.math.*

internal enum class Table(val title: Int, val base: Color, val light: Color, val shade: Color) {
    Felt(R.string.felt, Color(0xff05332e), Color(0x99109277), Color(0xb4001726)),
    Casino(R.string.casino, Color(0xff581329), Color(0x99de424f), Color(0xb4240419)),
    Mystic(R.string.mystic, Color(0xff321256), Color(0x999455e5), Color(0xb4090829)),
    Wood(R.string.wood, Color(0xff42251c), Color(0x99b66436), Color(0xb4170906))
}

internal enum class Paint(val title: Int, val color: Color) {
    Black(R.string.black_ink, Color.Black), Red(R.string.ruby, Color(0xff911632)),
    Blue(R.string.indigo, Color(0xff182871)), White(R.string.white_paper, Color.White),
    Cream(R.string.ivory, Color(0xffffe6a3)), Mint(R.string.mint, Color(0xffa6f8da));

    val dark get() = this == Black || this == Red || this == Blue
}

internal enum class Feature(val title: Int, val initial: Boolean) {
    Pause(R.string.pause, false), Sound(R.string.sound, true), Haptics(R.string.haptics, true),
    Shake(R.string.shake, false), Stage(R.string.stage, false)
}

internal enum class TrickMode(val title: Int, val help: Int? = null) {
    Message(R.string.message_trick), Endless(R.string.endless, R.string.endless_help),
    Shy(R.string.shy, R.string.shy_help),
    Gravity(R.string.gravity, R.string.gravity_help), Broken(R.string.broken, R.string.broken_help),
    Vanish(R.string.vanish, R.string.vanish_help), Chameleon(R.string.chameleon, R.string.chameleon_help),
    Pair(R.string.two_cards, R.string.two_help),
    Mirror(R.string.mode_mirror, R.string.help_mirror), Finger(R.string.mode_finger, R.string.help_finger),
    Escape(R.string.mode_escape, R.string.help_escape), Pocket(R.string.mode_pocket, R.string.help_pocket);

    val interactive get() = this != Message && this != Endless && this != Shy && this != Mirror
}

internal class ShowOptions(private val prefs: SharedPreferences) {
    var mirror by mutableStateOf(choice("mirrorStyle", MirrorStyle.entries.first()))
        private set

    fun selectMirror(value: MirrorStyle) {
        mirror = value
        prefs.edit().putString("mirrorStyle", value.name).apply()
    }

    private val ambient = mutableStateMapOf<Ambient, Boolean>().apply {
        for (item in Ambient.entries) put(item, prefs.getBoolean("ambient.${item.name}", false))
    }
    operator fun get(item: Ambient) = ambient.getValue(item)
    operator fun set(item: Ambient, enabled: Boolean) {
        ambient[item] = enabled
        prefs.edit().putBoolean("ambient.${item.name}", enabled).apply()
    }

    var intensity by mutableFloatStateOf(prefs.getFloat("intensity", .67f))
        private set

    fun selectIntensity(value: Float) {
        intensity = value
        prefs.edit().putFloat("intensity", value).apply()
    }

    var font by mutableStateOf(choice("font", PixelFont.Focus))
        private set

    fun selectFont(value: PixelFont) {
        font = value
        prefs.edit().putString("font", value.name).apply()
    }

    var mode by mutableStateOf(choice("trick", if (prefs.getBoolean("Endless", false)) TrickMode.Endless else TrickMode.Message))
        private set

    fun selectMode(value: TrickMode) {
        mode = value
        prefs.edit().putString("trick", value.name).remove("Endless").apply()
    }

    private val flags = mutableStateMapOf<Feature, Boolean>().apply {
        for (feature in Feature.entries) put(feature, prefs.getBoolean(feature.name, feature.initial))
    }
    operator fun get(feature: Feature) = flags.getValue(feature)
    operator fun set(feature: Feature, enabled: Boolean) {
        flags[feature] = enabled
        prefs.edit().putBoolean(feature.name, enabled).apply()
    }

    var effect by mutableStateOf(choice("effect", RevealEffect.Classic))
        private set

    fun selectEffect(value: RevealEffect) {
        effect = value
        prefs.edit().putString("effect", value.name).apply()
    }

    var photo by mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null)
    var animated by mutableStateOf(prefs.getBoolean("animated", true))
        private set

    fun animateBack(value: Boolean) {
        animated = value
        prefs.edit().putBoolean("animated", value).apply()
    }

    private inline fun <reified T : Enum<T>> choice(key: String, fallback: T): T =
        enumValues<T>().firstOrNull { it.name == prefs.getString(key, null) } ?: fallback

    var table by mutableStateOf(choice("table", Table.Felt))
        private set
    var ink by mutableStateOf(choice("ink", Paint.Black))
        private set
    var paper by mutableStateOf(choice("paper", Paint.White))
        private set
    var messages by mutableStateOf(prefs.getStringSet("messages", null).orEmpty().sorted())
        private set
    var shuffle by mutableStateOf(prefs.getBoolean("shuffle", false) && messages.isNotEmpty())
        private set

    fun selectTable(value: Table) {
        table = value
        prefs.edit().putString("table", value.name).apply()
    }

    fun selectColor(text: Boolean, value: Paint) {
        if (text) {
            if (value.dark == paper.dark) paper = ink
            ink = value
        } else {
            if (value.dark == ink.dark) ink = paper
            paper = value
        }
        prefs.edit().putString("ink", ink.name).putString("paper", paper.name).apply()
    }

    fun randomize(enabled: Boolean) {
        shuffle = enabled && messages.isNotEmpty()
        prefs.edit().putBoolean("shuffle", shuffle).apply()
    }

    fun updateMessages(values: List<String>) {
        messages = values.distinct().sorted()
        if (messages.isEmpty()) randomize(false)
        prefs.edit().putStringSet("messages", messages.toSet()).apply()
    }

    fun drawMessage(current: String) = if (shuffle) messages.random() else current.trim()
}

@Composable
internal fun TableArt(table: Table, modifier: Modifier, phase: State<Float>? = null) {
    Canvas(modifier) {
        drawRect(table.base)
        val t = phase?.value ?: 0f
        val w = size.width
        val h = size.height
        for (i in 0..5) {
            val a = t + i * 2.4f
            val center = Offset(w * (.5f + .56f * cos(a)), h * (.5f + .48f * sin(a * 2)))
            val color = if (i % 2 == 0) table.light else table.shade
            drawRect(Brush.radialGradient(listOf(color, Color.Transparent), center, w * .93f))
        }
        if (table == Table.Wood) {
            for (i in 0..120) {
                val x = w * i / 120f
                val grain = androidx.compose.ui.graphics.Path().apply {
                    moveTo(x, 0f)
                    cubicTo(x + w * .045f * sin(i.toFloat()), h * .35f, x - w * .035f, h * .7f, x, h)
                }
                drawPath(grain, Color(0x41160600), style = androidx.compose.ui.graphics.drawscope.Stroke(if (i % 24 == 0) w * .005f else w * .0015f))
            }
        } else {
            for (y in 0..h.toInt() step 5) drawLine(Color(0x19000b12), Offset(0f, y.toFloat()), Offset(w, y.toFloat()))
        }
    }
}
