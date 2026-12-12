package com.keshtoim.perfectfocus

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import java.util.Locale

internal enum class CardBack(val title: Int, val art: Int) {
    Eye(R.string.eye, R.drawable.back),
    Question(R.string.question, R.drawable.back_question),
    Legend(R.string.legend, R.drawable.back_legend),
    Smile(R.string.smile, R.drawable.back_smile)
}

internal val pixelFont = FontFamily(Font(R.font.pixelify_medium))
internal val interfaceFont = FontFamily(Font(R.font.play_regular))
internal val headingFont = FontFamily(Font(R.font.play_bold))
private val localStrings = compositionLocalOf<Resources> { error("Нет ресурсов языка") }

@Composable
internal fun copyText(id: Int) = localStrings.current.getString(id)

@Composable
internal fun Appearance(content: @Composable (String, (String) -> Unit) -> Unit) {
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val prefs = remember(context) { context.getSharedPreferences("appearance", Context.MODE_PRIVATE) }
    var language by remember { mutableStateOf(prefs.getString("language", "ru") ?: "ru") }
    val strings = remember(context, config, language) {
        val localized = Configuration(config).apply { setLocale(Locale.forLanguageTag(language)) }
        context.createConfigurationContext(localized).resources
    }
    CompositionLocalProvider(localStrings provides strings) {
        content(language) {
            language = it
            prefs.edit().putString("language", it).apply()
        }
    }
}
