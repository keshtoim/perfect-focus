package com.keshtoim.perfectfocus

import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.Role

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlin.math.*

class MainActivity : ComponentActivity() {
    private val sounds = SoundPool.Builder().setMaxStreams(2).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build()
    ).build()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
        val snap = sounds.load(this, R.raw.snap, 1)
        val paper = sounds.load(this, R.raw.paper, 1)
        setContent {
            Appearance { language, setLanguage ->
                Trick(language, setLanguage) { click ->
                    sounds.play(if (click) snap else paper, 1f, 1f, 1, 0, 1f)
                }
            }
        }
    }

    override fun onDestroy() {
        sounds.release()
        super.onDestroy()
    }
}

@Composable
private fun Trick(language: String, setLanguage: (String) -> Unit, play: (Boolean) -> Unit) {
    var settings by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("appearance", android.content.Context.MODE_PRIVATE) }
    var back by remember {
        val saved = prefs.getString("card_back", null)
        mutableStateOf(CardBack.entries.firstOrNull { it.name == saved } ?: CardBack.Eye)
    }
    var cardText by remember { mutableStateOf(prefs.getString("card_text", null).orEmpty()) }
    if (settings) {
        SettingsScreen(language, setLanguage, back, setBack = {
            back = it
            prefs.edit().putString("card_back", it.name).apply()
        }, cardText = cardText, setCardText = {
            cardText = it
            prefs.edit().putString("card_text", it.trim().ifEmpty { null }).apply()
        }) { settings = false }
        return
    }
    var revealed by remember { mutableStateOf(false) }
    val turn = remember { Animatable(0f) }
    LaunchedEffect(revealed) {
        if (revealed || turn.value != 0f) {
            if (revealed) play(true)
            turn.animateTo(.5f, tween(310, easing = FastOutLinearInEasing))
            play(false)
            turn.animateTo(if (revealed) 1f else 0f, tween(380, easing = LinearOutSlowInEasing))
        }
    }
    val phase = rememberInfiniteTransition(label = "Стол").animateFloat(
        0f, 2f * PI.toFloat(), infiniteRepeatable(tween(18000, easing = LinearEasing)), label = "Волна"
    )
    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xff05332e)), contentAlignment = Alignment.Center) {
        Felt(phase)
        val width = minOf(maxWidth * .71f, maxHeight * .42f, 340.dp)
        val front = turn.value >= .5f
        val hold = if (revealed && turn.value == 1f) Modifier.pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown()
                val released = withTimeoutOrNull(1000L) {
                    waitForUpOrCancellation()
                    true
                }
                if (released == null) revealed = false
            }
        } else Modifier
        Box(Modifier.width(width).aspectRatio(101f / 145f).then(hold).graphicsLayer {
            val progress = turn.value
            val idle = 1f - progress
            cameraDistance = 14f * density
            rotationY = 180f * (progress - if (front) 1f else 0f)
            rotationZ = idle * (1.8f * sin(phase.value * 4) - 2f)
            translationY = idle * (-width.toPx() * .18f + 5.dp.toPx() * cos(phase.value * 5))
            scaleX = 1f + .09f * sin(PI.toFloat() * progress)
            scaleY = scaleX
            shape = RoundedCornerShape(width * .055f)
            clip = true
            shadowElevation = 16.dp.toPx()
        }.background(Color.White), contentAlignment = Alignment.Center) {
            if (front) {
                if (cardText.isBlank()) {
                    CardText(copyText(R.string.reveal), Color.Black, width.value * .14f)
                } else {
                    val message = cardText.trim()
                    val sizing = with(androidx.compose.ui.platform.LocalDensity.current) {
                        TextAutoSize.StepBased((width * .04f).toSp(), (width * .14f).toSp())
                    }
                    BasicText(message, Modifier.padding(width * .06f)
                        .clearAndSetSemantics { contentDescription = message },
                        style = TextStyle(fontFamily = pixelFont, color = Color.Black, textAlign = TextAlign.Center),
                        autoSize = sizing)
                }
            } else {
                PixelArt(back.art, copyText(R.string.card_back), Modifier.fillMaxSize())
                Canvas(Modifier.fillMaxSize()) {
                    val x = ((phase.value * 3f % 6.2831855f) - 1f) * size.width
                    drawRect(Brush.linearGradient(listOf(Color.Transparent, Color(0x42fff6d1), Color.Transparent),
                        Offset(x, 0f), Offset(x + size.width * .36f, size.height * .1f)))
                }
            }
        }
        if (!revealed && turn.value == 0f) {
            SettingsButton(Modifier.align(Alignment.TopEnd).displayCutoutPadding().padding(16.dp)) { settings = true }
            FlipButton(Modifier.offset(y = width * .82f).width(width * .86f)) { revealed = true }
        }
    }
}

@Composable
private fun CardText(text: String, color: Color, size: Float, uppercase: Boolean = false) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    BasicText(if (uppercase) text.uppercase() else text,
        Modifier.clearAndSetSemantics { contentDescription = text },
        style = TextStyle(fontFamily = pixelFont, color = color, fontSize = with(density) { size.dp.toSp() }))
}

@Composable
internal fun PixelArt(id: Int, description: String, modifier: Modifier) {
    Image(ImageBitmap.imageResource(id), description, modifier,
        contentScale = ContentScale.FillBounds, filterQuality = FilterQuality.None)
}

@Composable
private fun FlipButton(modifier: Modifier, flip: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = RoundedCornerShape(10.dp)
    Box(modifier.height(62.dp).background(Color(0xff721e30), shape)
        .clickable(interaction, indication = null, role = Role.Button, onClick = flip)) {
        Box(Modifier.offset(y = if (pressed) 6.dp else 0.dp).fillMaxWidth().height(55.dp)
            .background(Color(0xffe54146), shape).border(2.dp, Color(0xffff7760), shape),
            contentAlignment = Alignment.Center) {
            BoxWithConstraints {
                CardText(copyText(R.string.flip), Color(0xfffffae1), minOf(26f, maxWidth.value * .115f), true)
            }
        }
    }
}

@Composable
private fun Felt(phase: State<Float>) {
    Canvas(Modifier.fillMaxSize()) {
        val t = phase.value
        val w = size.width
        val h = size.height
        for (i in 0..5) {
            val a = t + i * 2.4f
            val center = Offset(w * (.5f + .56f * cos(a)), h * (.5f + .48f * sin(a * 2)))
            val color = if (i % 2 == 0) Color(0x99109277) else Color(0xb4001726)
            drawRect(Brush.radialGradient(listOf(color, Color.Transparent), center, w * .93f))
        }
        for (y in 0..h.toInt() step 5) drawLine(Color(0x19000b12), Offset(0f, y.toFloat()), Offset(w, y.toFloat()))
    }
}
