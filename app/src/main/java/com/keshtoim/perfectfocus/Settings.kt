package com.keshtoim.perfectfocus

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val cream = Color(0xfffff4d6)
private val gold = Color(0xffffcd64)
private val tile = RoundedCornerShape(12.dp)
private val symbol = TextStyle(color = cream, fontSize = 18.sp, lineHeight = 23.sp, fontFamily = PixelFont.Focus.family)
private val label: TextStyle @Composable get() = symbol.copy(fontFamily = pixelFont)

@Composable
internal fun SettingsButton(modifier: Modifier, open: () -> Unit) {
    Box(modifier.size(48.dp).clip(tile).background(Color(0x88041f25))
        .clickable(role = Role.Button, onClick = open), contentAlignment = Alignment.Center) {
        Image(painterResource(R.drawable.gear), copyText(R.string.settings), Modifier.size(26.dp))
    }
}

@Composable
internal fun SettingsScreen(
    language: String,
    setLanguage: (String) -> Unit,
    options: ShowOptions,
    back: CardBack,
    setBack: (CardBack) -> Unit,
    cardText: String,
    setCardText: (String) -> Unit,
    close: () -> Unit
) {
    BackHandler(onBack = close)
    val context = LocalContext.current
    var selected by remember { mutableStateOf(LauncherIcon.entries.first { it.enabled(context) }) }
    var failed by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(Color(0xff05332e)).safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 480.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).clip(tile).background(Color(0xffb23040))
                    .clickable(role = Role.Button, onClickLabel = copyText(R.string.back), onClick = close),
                    contentAlignment = Alignment.Center) {
                    BasicText("←", style = symbol.copy(fontSize = 26.sp))
                }
                Spacer(Modifier.width(16.dp))
                BasicText(copyText(R.string.settings), style = label.copy(fontSize = 28.sp, lineHeight = 34.sp))
            }
            Row(Modifier.fillMaxWidth().padding(top = 16.dp).selectableGroup(),
                verticalAlignment = Alignment.CenterVertically) {
                BasicText(copyText(R.string.language), Modifier.weight(1f), label.copy(color = gold))
                for (code in listOf("ru", "en")) {
                    val active = code == language
                    Box(Modifier.padding(start = 6.dp).size(58.dp, 48.dp).clip(tile)
                        .background(if (active) gold else Color(0xff09282a))
                        .selectable(active, role = Role.RadioButton) { setLanguage(code) },
                        contentAlignment = Alignment.Center) {
                        BasicText(code.uppercase(), style = label.copy(color = if (active) Color(0xff09282a) else cream))
                    }
                }
            }
            TrickPicker(options)
            val messageMode = options.mode == TrickMode.Message
            if (messageMode) {
                CardTextField(cardText) { options.randomize(false); setCardText(it) }
                Messages(options, cardText, setCardText)
            }
            BasicText(copyText(R.string.card_back), Modifier.padding(top = 18.dp, bottom = 10.dp), label.copy(color = gold))
            Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (item in CardBack.entries) {
                    val photo = options.photo
                    if (item == CardBack.Photo && photo == null) continue
                    val active = item == back
                    Box(Modifier.weight(1f).aspectRatio(.72f).clip(tile)
                        .background(if (active) Color(0xff17564b) else Color(0xff09282a))
                        .border(2.dp, if (active) gold else Color(0xff24605a), tile)
                        .selectable(active, role = Role.RadioButton) { setBack(item) }
                        .padding(6.dp), contentAlignment = Alignment.Center) {
                        val preview = Modifier.aspectRatio(101f / 145f).clip(RoundedCornerShape(4.dp))
                        if (item == CardBack.Photo && photo != null) Image(photo, copyText(item.title), preview)
                        else PixelArt(item.art, copyText(item.title), preview)
                    }
                }
            }
            Gallery(options, back, setBack)
            Toggle(R.string.animate_back, options.animated, options::animateBack)
            Heading(R.string.table_title)
            Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (table in Table.entries) {
                    Choice(copyText(table.title), options.table == table, { options.selectTable(table) }) {
                        TableArt(table, Modifier.fillMaxSize())
                    }
                }
            }
            val showColors = messageMode || options.mode == TrickMode.Pair
            if (showColors) for (text in listOf(true, false)) {
                Heading(if (text) R.string.ink else R.string.paper)
                Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (paint in Paint.entries) {
                        val active = paint == (if (text) options.ink else options.paper)
                        Choice(copyText(if (text) R.string.ink else R.string.paper) + ": " + copyText(paint.title), active,
                            { options.selectColor(text, paint) }) {
                            Box(Modifier.fillMaxSize().background(paint.color), contentAlignment = Alignment.Center) {
                                if (active) BasicText("✓", style = symbol.copy(color = if (paint.dark) cream else Color.Black))
                            }
                        }
                    }
                }
            }
            if (showColors) Box(Modifier.padding(top = 12.dp).fillMaxWidth().background(options.paper.color, tile).padding(14.dp),
                contentAlignment = Alignment.Center) {
                val preview = if (messageMode) cardText.ifBlank { copyText(R.string.reveal) } else copyText(R.string.wrong_card)
                BasicText(preview, style = label.copy(color = options.ink.color))
            }
            if (!options.mode.interactive) Heading(R.string.effects)
            if (!options.mode.interactive) Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (pair in RevealEffect.entries.chunked(2)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (effect in pair) {
                            val active = effect == options.effect
                            Box(Modifier.weight(1f).heightIn(min = 50.dp).clip(tile)
                                .background(if (active) gold else Color(0xff09282a))
                                .selectable(active, role = Role.RadioButton) { options.selectEffect(effect) }
                                .padding(6.dp), contentAlignment = Alignment.Center) {
                                BasicText(copyText(effect.title), style = label.copy(color = if (active) Color(0xff09282a) else cream))
                            }
                        }
                    }
                }
            }
            for (feature in Feature.entries) {
                if (options.mode.interactive && feature == Feature.Pause) continue
                if (feature == Feature.Shake && context.accelerometer() == null) {
                    BasicText(copyText(R.string.no_sensor), Modifier.padding(vertical = 8.dp), label.copy(fontSize = 16.sp))
                    continue
                }
                val title = if (feature == Feature.Shake && options.mode.interactive) R.string.motion else feature.title
                Toggle(title, options[feature]) { options[feature] = it }
            }
            BasicText(copyText(when {
                options.mode.interactive -> R.string.interactive_stage
                options.mode == TrickMode.Endless -> R.string.endless_stage
                else -> R.string.stage_help
            }),
                style = label.copy(fontSize = 16.sp, color = Color(0xffd2e5de)))
            FontPicker(options)
            Heading(R.string.app_icon)
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (icon in LauncherIcon.entries) {
                    val active = selected == icon
                    Row(Modifier.fillMaxWidth().clip(tile)
                        .background(if (active) Color(0xff17564b) else Color(0xff09282a))
                        .border(2.dp, if (active) gold else Color(0xff24605a), tile)
                        .selectable(active, role = Role.RadioButton) {
                            try {
                                icon.applyTo(context)
                                selected = icon
                                failed = false
                            } catch (_: SecurityException) {
                                failed = true
                            }
                        }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(56.dp).clip(tile), contentAlignment = Alignment.Center) {
                            Image(painterResource(icon.art), null, Modifier.requiredSize(84.dp))
                        }
                        BasicText(copyText(icon.title), Modifier.weight(1f).padding(horizontal = 12.dp), label)
                        if (active) BasicText("✓", style = symbol.copy(color = gold, fontSize = 22.sp))
                    }
                }
            }
            BasicText(if (failed) copyText(R.string.error_icon)
                else copyText(R.string.delay_icon),
                Modifier.padding(top = 16.dp), label.copy(fontSize = 16.sp, lineHeight = 21.sp, color = if (failed) gold else Color(0xffd2e5de)))
        }
    }
}

@Composable
private fun FontPicker(options: ShowOptions) {
    Heading(R.string.font_title)
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (font in PixelFont.entries) {
            val active = options.font == font
            Row(Modifier.fillMaxWidth().clip(tile)
                .background(if (active) Color(0xff17564b) else Color(0xff09282a))
                .border(2.dp, if (active) gold else Color(0xff24605a), tile)
                .selectable(active, role = Role.RadioButton) { options.selectFont(font) }
                .padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    BasicText(font.title, style = label.copy(fontFamily = font.family, color = if (active) gold else cream))
                    BasicText(copyText(R.string.font_sample), style = label.copy(fontFamily = font.family, fontSize = 16.sp))
                }
                if (active) BasicText("✓", style = symbol.copy(color = gold))
            }
        }
    }
}

@Composable
private fun TrickPicker(options: ShowOptions) {
    var expanded by remember { mutableStateOf(false) }
    Heading(R.string.tricks)
    Column(Modifier.fillMaxWidth().clip(tile).background(Color(0xff09282a)).selectableGroup()) {
        for (mode in TrickMode.entries) {
            val active = mode == options.mode
            if (!active && !expanded) continue
            Row(Modifier.fillMaxWidth().background(if (active) Color(0xff17564b) else Color.Transparent)
                .selectable(active, role = Role.RadioButton) {
                    if (expanded) options.selectMode(mode)
                    expanded = !expanded
                }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicText(copyText(mode.title), Modifier.weight(1f), label.copy(color = if (active) gold else cream))
                if (active) BasicText(if (expanded) "✓" else "+", style = symbol.copy(color = gold))
            }
        }
    }
    options.mode.help?.let {
        BasicText(copyText(it), Modifier.padding(top = 8.dp), label.copy(fontSize = 16.sp, color = Color(0xffd2e5de)))
    }
}

@Composable
private fun Gallery(options: ShowOptions, back: CardBack, select: (CardBack) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var error by remember { mutableStateOf<Int?>(null) }
    var confirm by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            error = null
            try {
                options.photo = withContext(Dispatchers.IO) { importPhoto(context, uri) }.asImageBitmap()
                select(CardBack.Photo)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                error = R.string.photo_error
            } finally { busy = false }
        }
    }
    BasicText(copyText(if (busy) R.string.loading_photo else R.string.gallery),
        Modifier.fillMaxWidth().clickable(enabled = !busy, role = Role.Button) {
            try { picker.launch("image/*") } catch (_: android.content.ActivityNotFoundException) { error = R.string.photo_error }
        }.padding(vertical = 14.dp), label.copy(color = gold))
    if (options.photo != null) {
        BasicText(copyText(R.string.remove_back), Modifier.fillMaxWidth().clip(tile)
            .clickable(enabled = !busy, role = Role.Button) { error = null; confirm = true }
            .padding(vertical = 14.dp), label.copy(color = Color(0xffffa499)))
    }
    error?.let { BasicText(copyText(it), style = label) }
    if (confirm) {
        fun removePhoto() {
            busy = true
            scope.launch {
                val deleted = withContext(Dispatchers.IO) {
                    val file = photoFile(context)
                    file.delete() || !file.exists()
                }
                if (deleted) {
                    options.photo = null
                    if (back == CardBack.Photo) select(CardBack.Eye)
                } else error = R.string.remove_error
                busy = false
                confirm = false
            }
        }
        androidx.compose.ui.window.Dialog(onDismissRequest = { if (!busy) confirm = false }) {
            Column(Modifier.background(Color(0xff05332e), tile).border(2.dp, gold, tile)
                .verticalScroll(rememberScrollState()).padding(18.dp)) {
                BasicText(copyText(R.string.remove_prompt), style = label)
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (remove in listOf(false, true)) {
                        Box(Modifier.weight(1f).heightIn(min = 48.dp).clip(tile)
                            .background(if (remove) Color(0xffb23040) else Color(0xff17564b))
                            .clickable(enabled = !busy, role = Role.Button) {
                                if (remove) removePhoto() else confirm = false
                            }.padding(6.dp), contentAlignment = Alignment.Center) {
                            BasicText(copyText(if (remove) R.string.remove_confirm else R.string.cancel), style = label)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Heading(id: Int) {
    BasicText(copyText(id), Modifier.padding(top = 18.dp, bottom = 10.dp), label.copy(color = gold))
}

@Composable
private fun RowScope.Choice(title: String, active: Boolean, select: () -> Unit, content: @Composable () -> Unit) {
    Box(Modifier.weight(1f).height(54.dp).clip(tile).border(2.dp, if (active) gold else Color(0xff24605a), tile)
        .semantics { contentDescription = title }.selectable(active, role = Role.RadioButton, onClick = select)
        .padding(5.dp).clip(RoundedCornerShape(7.dp))) { content() }
}

@Composable
private fun Toggle(id: Int, checked: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 50.dp).clip(tile).toggleable(checked, role = Role.Switch, onValueChange = change),
        verticalAlignment = Alignment.CenterVertically) {
        BasicText(copyText(id), Modifier.weight(1f).padding(end = 8.dp), label)
        Box(Modifier.size(46.dp, 26.dp).background(if (checked) gold else Color(0xff24605a), tile).padding(4.dp),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart) {
            Box(Modifier.size(18.dp).background(if (checked) Color(0xff09282a) else cream, tile))
        }
    }
}

@Composable
private fun Messages(options: ShowOptions, value: String, select: (String) -> Unit) {
    val text = value.trim()
    if (text.isNotBlank() && text !in options.messages) {
        BasicText(copyText(R.string.save_message), Modifier.clip(tile).clickable(role = Role.Button) {
            options.updateMessages(options.messages + text)
        }.padding(vertical = 14.dp), label.copy(color = gold))
    }
    if (options.messages.isEmpty()) return
    Toggle(R.string.shuffle, options.shuffle, options::randomize)
    for (item in options.messages) {
        Row(Modifier.padding(bottom = 5.dp).background(Color(0xff09282a), tile), verticalAlignment = Alignment.CenterVertically) {
            BasicText(item, Modifier.weight(1f).selectable(item == text && !options.shuffle) {
                options.randomize(false)
                select(item)
            }.padding(12.dp), label.copy(color = if (item == text && !options.shuffle) gold else cream))
            val remove = copyText(R.string.remove_message) + ": " + item
            Box(Modifier.size(48.dp).semantics { contentDescription = remove }.clickable(role = Role.Button) {
                options.updateMessages(options.messages - item)
            }, contentAlignment = Alignment.Center) { BasicText("×", style = label) }
        }
    }
}

@Composable
private fun CardTextField(value: String, onChange: (String) -> Unit) {
    val title = copyText(R.string.card_text)
    val limit = 80
    Row(Modifier.padding(top = 18.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicText(title, Modifier.weight(1f), label.copy(color = gold))
        BasicText("${value.length}/$limit", style = label.copy(fontSize = 16.sp))
    }
    BasicTextField(value, onValueChange = {
        if (it.length <= limit) onChange(it.replace('\n', ' ').replace('\r', ' '))
    }, modifier = Modifier.fillMaxWidth().clip(tile).background(Color(0xff09282a))
        .border(2.dp, Color(0xff24605a), tile).semantics { contentDescription = title }
        .padding(14.dp), textStyle = label, cursorBrush = SolidColor(gold), singleLine = true,
        decorationBox = { input ->
            Box {
                if (value.isEmpty()) BasicText(copyText(R.string.reveal), style = label.copy(color = cream.copy(alpha = .65f)))
                input()
            }
        })
}
