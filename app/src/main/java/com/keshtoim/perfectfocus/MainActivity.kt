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
import android.view.HapticFeedbackConstants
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
        val clips = listOf(R.raw.snap, R.raw.paper, R.raw.roll).associateWith { sounds.load(this, it, 1) }
        setContent {
            Appearance { language, setLanguage ->
                Trick(language, setLanguage) { clip ->
                    sounds.play(clips.getValue(clip), 1f, 1f, 1, 0, 1f)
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
private fun Trick(language: String, setLanguage: (String) -> Unit, play: (Int) -> Unit) {
    var settings by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("appearance", android.content.Context.MODE_PRIVATE) }
    var back by remember {
        val saved = prefs.getString("card_back", null)
        mutableStateOf(CardBack.entries.firstOrNull { it.name == saved } ?: CardBack.Eye)
    }
    var cardText by remember { mutableStateOf(prefs.getString("card_text", null).orEmpty()) }
    val options = localOptions.current
    LaunchedEffect(options) {
        val photo = withContext(Dispatchers.IO) {
            photoFile(context).takeIf { it.exists() }?.let { android.graphics.BitmapFactory.decodeFile(it.path) }
        }
        if (options.photo == null) options.photo = photo?.asImageBitmap()
        if (back == CardBack.Photo && options.photo == null) back = CardBack.Eye
    }
    if (settings) {
        SettingsScreen(language, setLanguage, options, back, setBack = {
            back = it
            prefs.edit().putString("card_back", it.name).apply()
        }, cardText = cardText, setCardText = {
            cardText = it
            prefs.edit().putString("card_text", it.trim().ifEmpty { null }).apply()
        }) { settings = false }
        return
    }
    val phase = rememberInfiniteTransition(label = "Стол").animateFloat(
        0f, 2f * PI.toFloat(), infiniteRepeatable(tween(18000, easing = LinearEasing)), label = "Волна"
    )
    Atmosphere(phase) {
        val table = Modifier.fillMaxSize().tableMotion()
        TableArt(options.table, table, phase)
        if (options.mode.interactive) {
            InteractiveTrick(options, back, phase, play) { settings = true }
        } else {
            FlipTrick(options, back, cardText, phase, play) { settings = true }
        }
    }
}

@Composable
private fun FlipTrick(options: ShowOptions, back: CardBack, cardText: String, phase: State<Float>,
                      play: (Int) -> Unit, openSettings: () -> Unit) {
    var revealed by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    val turn = remember { Animatable(0f) }
    val stage = options[Feature.Stage]
    val endless = options.mode == TrickMode.Endless
    val shy = options.mode == TrickMode.Shy
    var attempt by remember { mutableIntStateOf(0) }
    var expression by remember { mutableIntStateOf(0) }
    val backs = remember(back) { CardBack.entries.filter { it != CardBack.Photo || back == CardBack.Photo } }
    var currentBack by remember(back) { mutableStateOf(back) }
    val nextBack = backs[(backs.indexOf(currentBack) + 1) % backs.size]
    val ready = !revealed && turn.value == 0f
    fun flip() {
        if (revealed || turn.value != 0f) return
        if (options.mode == TrickMode.Message) message = options.drawMessage(cardText)
        revealed = true
    }
    if (ready && options[Feature.Shake]) ShakeToFlip(::flip)
    val lift = remember { Animatable(0f) }
    val view = androidx.compose.ui.platform.LocalView.current
    LaunchedEffect(revealed) {
        if (revealed || turn.value != 0f) {
            val sound = options[Feature.Sound]
            val vibrate = options[Feature.Haptics]
            if (shy && revealed && attempt < 2) {
                if (sound) play(R.raw.paper)
                if (vibrate) view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                turn.animateTo(if (attempt == 0) .24f else .43f, tween(320))
                turn.animateTo(0f, tween(360))
                attempt++
                revealed = false
                return@LaunchedEffect
            }
            if (revealed && options[Feature.Pause]) {
                if (sound) play(R.raw.roll)
                lift.animateTo(1f, tween(1000))
            }
            if (revealed && sound) play(R.raw.snap)
            if (vibrate) view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            turn.animateTo(.5f, tween(310, easing = FastOutLinearInEasing))

            if (sound) play(R.raw.paper)
            turn.animateTo(if (revealed) 1f else 0f, tween(380, easing = LinearOutSlowInEasing))
            lift.snapTo(0f)
            if (shy && !revealed) {
                attempt = 0
                expression = (expression + 1) % Shyness.entries.size
            }
            if (endless) {
                currentBack = nextBack
                turn.snapTo(0f)
                revealed = false
            }
            if (vibrate) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val width = minOf(maxWidth * .71f, maxHeight * .42f, 340.dp)
        val front = turn.value >= .5f
        val hold = if (!endless && revealed && turn.value == 1f) Modifier.pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown()
                val released = withTimeoutOrNull(1000L) {
                    waitForUpOrCancellation()
                    true
                }
                if (released == null) revealed = false
            }
        } else if ((stage || shy) && ready) Modifier.combinedClickable(
            interactionSource = null, indication = null, role = Role.Button,
            onClickLabel = copyText(R.string.flip), onClick = ::flip,
            onLongClickLabel = copyText(R.string.settings), onLongClick = openSettings,
            hapticFeedbackEnabled = options[Feature.Haptics]
        ) else Modifier
        Box(Modifier.width(width).aspectRatio(101f / 145f).then(hold).graphicsLayer {
            val progress = turn.value
            val idle = if (endless) 1f else 1f - progress
            cameraDistance = 14f * density
            val dissolve = options.effect == RevealEffect.Smoke || options.effect == RevealEffect.Pixels
            if (shy && attempt < 2) {
                rotationY = 180f * progress
                if (attempt == 1) translationX = width.toPx() * .085f * progress * sin(70f * progress)
            } else if (dissolve) alpha = abs(1f - progress * 2f)
            else if (!options.effect.custom) rotationY = 180f * (progress - if (front) 1f else 0f)
            rotationZ = (1f + .8f * idle) * sin(phase.value * 4) - 2f * idle
            translationY = 5.dp.toPx() * cos(phase.value * 5) - idle * width.toPx() * .18f
            val raised = lift.value * (1f - progress)
            translationY -= width.toPx() * .12f * raised
            scaleX = 1f + .09f * sin(PI.toFloat() * progress) + .08f * raised
            scaleY = scaleX
            shape = RoundedCornerShape(width * .055f)
            clip = true
            shadowElevation = 16.dp.toPx()
        }.cardMotion(), contentAlignment = Alignment.Center) {
            val effect = if (shy && attempt < 2) RevealEffect.Classic else options.effect
            TransitionCard(effect, turn.value, front, backContent = {
                Box(Modifier.fillMaxSize().background(Color.White)) {
                    CardArt(currentBack, options.photo, phase, options.animated,
                        copyText(if (endless) currentBack.title else R.string.card_back))
                }
            }, faceContent = {
                Box(Modifier.fillMaxSize().background(if (endless) Color.White else options.paper.color),
                    contentAlignment = Alignment.Center) {
                    if (endless) {
                        CardArt(nextBack, options.photo, phase, options.animated, copyText(nextBack.title))
                    } else if (options.mode == TrickMode.Mirror) {
                        if (turn.value == 1f) MirrorCard(options.mirror)
                    } else if (shy) {
                        ShyFace(Shyness.entries[expression], phase)
                    } else if (message.isBlank()) {
                        CardText(copyText(R.string.reveal), options.ink.color, width.value * .14f)
                    } else {
                        val sizing = with(androidx.compose.ui.platform.LocalDensity.current) {
                            TextAutoSize.StepBased((width * .04f).toSp(), (width * .14f).toSp())
                        }
                        BasicText(message, Modifier.padding(width * .06f)
                            .clearAndSetSemantics { contentDescription = message },
                            style = TextStyle(fontFamily = pixelFont, color = options.ink.color, textAlign = TextAlign.Center),
                            autoSize = sizing)
                    }
                }
            })
        }
        if (!shy || attempt == 2) RevealOverlay(options.effect, turn.value, Modifier.width(width).aspectRatio(101f / 145f))
        if (ready && !stage) {
            SettingsButton(Modifier.align(Alignment.TopEnd).displayCutoutPadding().padding(16.dp), openSettings)
            FlipButton(Modifier.offset(y = width * .82f).width(width * .86f), ::flip)
        }
    }
}

@Composable
private fun CardText(text: String, color: Color, size: Float, uppercase: Boolean = false) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    BasicText(if (uppercase) text.uppercase() else text,
        Modifier.clearAndSetSemantics { contentDescription = text },
        maxLines = 1, softWrap = false,
        autoSize = with(density) { TextAutoSize.StepBased((size * .55f).dp.toSp(), size.dp.toSp()) },
        style = TextStyle(fontFamily = pixelFont, color = color))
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
