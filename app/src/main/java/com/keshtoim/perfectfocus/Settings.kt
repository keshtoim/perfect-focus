package com.keshtoim.perfectfocus

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val cream = Color(0xfffff4d6)
private val gold = Color(0xffffcd64)
private val tile = RoundedCornerShape(12.dp)
private val label = TextStyle(color = cream, fontSize = 17.sp, fontWeight = FontWeight.Bold)

@Composable
internal fun SettingsButton(modifier: Modifier, open: () -> Unit) {
    Box(modifier.size(48.dp).clip(tile).background(Color(0x88041f25))
        .clickable(role = Role.Button, onClick = open), contentAlignment = Alignment.Center) {
        Image(painterResource(R.drawable.gear), "Настройки", Modifier.size(26.dp))
    }
}

@Composable
internal fun SettingsScreen(close: () -> Unit) {
    BackHandler(onBack = close)
    val context = LocalContext.current
    var selected by remember { mutableStateOf(LauncherIcon.entries.first { it.enabled(context) }) }
    var failed by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(Color(0xff05332e)).safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 480.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).clip(tile).background(Color(0xffb23040))
                    .clickable(role = Role.Button, onClickLabel = "Назад", onClick = close),
                    contentAlignment = Alignment.Center) {
                    BasicText("←", style = label.copy(fontSize = 26.sp))
                }
                Spacer(Modifier.width(16.dp))
                BasicText("Настройки", style = label.copy(fontSize = 27.sp))
            }
            BasicText("Иконка приложения", Modifier.padding(top = 28.dp, bottom = 14.dp), label.copy(color = gold))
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
                        BasicText(icon.title, Modifier.weight(1f).padding(horizontal = 12.dp), label)
                        if (active) BasicText("✓", style = label.copy(color = gold, fontSize = 22.sp))
                    }
                }
            }
            BasicText(if (failed) "Не удалось изменить иконку. Попробуйте ещё раз."
                else "Иконка на рабочем столе может обновиться с задержкой.",
                Modifier.padding(top = 16.dp), TextStyle(fontSize = 14.sp, color = if (failed) gold else Color(0xffb2cfc5)))
        }
    }
}
