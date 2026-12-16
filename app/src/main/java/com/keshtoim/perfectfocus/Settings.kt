package com.keshtoim.perfectfocus

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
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
private val label = TextStyle(color = cream, fontSize = 18.sp, lineHeight = 23.sp, fontFamily = pixelFont)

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
                    BasicText("←", style = label.copy(fontSize = 26.sp))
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
            CardTextField(cardText, setCardText)
            BasicText(copyText(R.string.card_back), Modifier.padding(top = 18.dp, bottom = 10.dp), label.copy(color = gold))
            Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (item in CardBack.entries) {
                    val active = item == back
                    Box(Modifier.weight(1f).aspectRatio(.72f).clip(tile)
                        .background(if (active) Color(0xff17564b) else Color(0xff09282a))
                        .border(2.dp, if (active) gold else Color(0xff24605a), tile)
                        .selectable(active, role = Role.RadioButton) { setBack(item) }
                        .padding(6.dp), contentAlignment = Alignment.Center) {
                        PixelArt(item.art, copyText(item.title), Modifier.aspectRatio(101f / 145f).clip(RoundedCornerShape(4.dp)))
                    }
                }
            }
            BasicText(copyText(R.string.app_icon), Modifier.padding(top = 20.dp, bottom = 14.dp), label.copy(color = gold))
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
                        if (active) BasicText("✓", style = label.copy(color = gold, fontSize = 22.sp))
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
