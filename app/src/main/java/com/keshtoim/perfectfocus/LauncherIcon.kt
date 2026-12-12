package com.keshtoim.perfectfocus

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager.*

internal enum class LauncherIcon(val title: String, val art: Int, private val alias: String) {
    Eye("Всевидящее око", R.drawable.art_eye, "LauncherEye"),
    Question("Загадочная карта", R.drawable.art_question, "LauncherQuestion"),
    Hat("Магическая шляпа", R.drawable.art_hat, "LauncherHat"),
    Legend("Легендарная карта", R.drawable.art_legend, "LauncherLegend"),
    Smile("Туз абсурда", R.drawable.art_smile, "LauncherSmile");

    fun component(context: Context) = ComponentName(context, "${context.packageName}.$alias")

    fun enabled(context: Context): Boolean = when (context.packageManager.getComponentEnabledSetting(component(context))) {
        COMPONENT_ENABLED_STATE_DEFAULT -> this == Eye
        COMPONENT_ENABLED_STATE_ENABLED -> true
        else -> false
    }

    fun applyTo(context: Context) {
        val manager = context.packageManager
        // Сначала добавляем новый ярлык, чтобы не оставить приложение без входа.
        manager.setComponentEnabledSetting(component(context), COMPONENT_ENABLED_STATE_ENABLED, DONT_KILL_APP)
        for (other in entries) {
            if (other != this && other.enabled(context)) {
                manager.setComponentEnabledSetting(other.component(context), COMPONENT_ENABLED_STATE_DISABLED, DONT_KILL_APP)
            }
        }
    }
}
