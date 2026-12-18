package com.keshtoim.perfectfocus

import android.graphics.Bitmap
import androidx.core.view.drawToBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TrickTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun snapshot(name: String) {
        val file = File("build/screens/$name.png")
        file.parentFile?.mkdirs()
        file.outputStream().use {
            ui.runOnIdle { ui.activity.window.decorView.drawToBitmap() }.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun tab(title: String) {
        ui.onNodeWithText(title).performClick().assertIsSelected()
    }

    @Config(qualifiers = "w320dp-h568dp-xhdpi")
    @Test fun narrowSettings(): Unit = with(ui) {
        onNodeWithContentDescription("Настройки").performClick()
        tab("Меню")
        onNodeWithText("Туз абсурда").performScrollTo().performClick().assertIsSelected()
        snapshot("narrow")
    }

    @Test fun chooseIconAndRecreate(): Unit = with(ui) {
        onNodeWithContentDescription("Настройки").performClick()
        tab("Меню")
        onNodeWithText("Всевидящее око").assertIsSelected()
        onNodeWithText("Магическая шляпа").performScrollTo().performClick()
        runOnIdle { check(LauncherIcon.Hat.enabled(activity)) }
        activityRule.scenario.recreate()
        onNodeWithText("Магическая шляпа").assertIsSelected()
        snapshot("settings")
        onNodeWithText("←").performClick()
        onNodeWithContentDescription("Перевернуть").assertIsDisplayed()
        onNodeWithContentDescription("Настройки").performClick()
        tab("Меню")
        onNodeWithText("Магическая шляпа").assertIsSelected()
        runOnIdle { activity.onBackPressedDispatcher.onBackPressed() }
        onNodeWithContentDescription("Рубашка карты").assertIsDisplayed()
    }

    @Test fun languageSurvivesRecreation(): Unit = with(ui) {
        onNodeWithContentDescription("Настройки").performClick()
        tab("Меню")
        onNodeWithText("EN").performClick()
        onNodeWithText("Settings").assertIsDisplayed()
        activityRule.scenario.recreate()
        onNodeWithText("EN").assertIsSelected()
        onNodeWithText("Magic Hat").performScrollTo().assertIsDisplayed()
        onNodeWithText("←").performClick()
        onNodeWithContentDescription("Card back").assertIsDisplayed()
        snapshot("english")
        onNodeWithContentDescription("Flip").performClick()
        mainClock.advanceTimeBy(900)
        onNodeWithContentDescription("Your card").assertIsDisplayed()
        snapshot("your_card")
    }

    @Test fun independentCardBack(): Unit = with(ui) {
        onNodeWithContentDescription("Настройки").performClick()
        tab("Карта")
        onNodeWithContentDescription("Магическая шляпа").assertDoesNotExist()
        onNodeWithContentDescription("Всевидящее око").assertIsSelected()
        for ((title, file) in listOf("Загадочная карта" to "Question", "Туз абсурда" to "Smile", "Легендарная карта" to "Legend")) {
            onNodeWithContentDescription(title).performClick().assertIsSelected()
            tab("Меню")
            onNodeWithText("Всевидящее око").assertIsSelected()
            onNodeWithText("←").performClick()
            onNodeWithContentDescription("Рубашка карты").assertIsDisplayed()
            snapshot(file)
            onNodeWithContentDescription("Настройки").performClick()
            tab("Карта")
        }
        activityRule.scenario.recreate()
        onNodeWithContentDescription("Легендарная карта").assertIsSelected()
        tab("Меню")
        onNodeWithText("EN").performClick()
        tab("Card")
        onNodeWithContentDescription("Legendary Card").assertIsSelected()
        snapshot("settings_en")
        tab("Menu")
        onNodeWithText("RU").performClick()
        tab("Карта")
        onNodeWithContentDescription("Легендарная карта").assertIsSelected()
        snapshot("settings_ru")
    }

    @Config(qualifiers = "w320dp-h568dp-xhdpi")
    @Test fun customCardText(): Unit = with(ui) {
        val message = "Я знал, что ты выберешь именно эту карту!"
        onNodeWithContentDescription("Настройки").performClick()
        onNode(hasSetTextAction()).performScrollTo().performTextInput(message)
        tab("Меню")
        onNodeWithText("EN").performScrollTo().performClick()
        activityRule.scenario.recreate()
        tab("Tricks")
        onNode(hasSetTextAction()).assertTextContains(message)
        onNodeWithText("←").performClick()
        onNodeWithContentDescription("Flip").performClick()
        mainClock.advanceTimeBy(900)
        onNodeWithContentDescription(message).assertIsDisplayed()
        snapshot("custom_card")
    }

    @Test fun clearCardText(): Unit = with(ui) {
        onNodeWithContentDescription("Настройки").performClick()
        onNode(hasSetTextAction()).performScrollTo().performTextInput("Туз")
        onNode(hasSetTextAction()).performTextClearance()
        tab("Меню")
        onNodeWithText("EN").performClick()
        onNodeWithText("←").performClick()
        onNodeWithContentDescription("Flip").performClick()
        mainClock.advanceTimeBy(900)
        onNodeWithContentDescription("Your card").assertIsDisplayed()
    }

    private fun chooseTrick(title: String) = with(ui) {
        onNodeWithContentDescription("Настройки").performClick()
        onNodeWithText("Карта с надписью").performClick()
        onNodeWithText(title).performScrollTo().performClick().assertIsSelected()
        onNodeWithText("←").performClick()
    }

    private fun frame(ms: Long) {
        val looper = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
        repeat((ms / 16).toInt()) {
            ui.mainClock.advanceTimeByFrame()
            looper.idleFor(java.time.Duration.ofMillis(16))
        }
        ui.waitForIdle()
    }

    @Config(qualifiers = "w320dp-h568dp-xhdpi")
    @Test fun bothChoicesLose(): Unit = with(ui) {
        chooseTrick("Фокус для двоих")
        val left = onNodeWithContentDescription("Левая карта")
        val right = onNodeWithContentDescription("Правая карта")
        val blank = onNodeWithContentDescription("Пустая карта")
        val answer = onNodeWithText("Надо было выбрать эту")
        snapshot("pair_start")
        for ((index, chosen) in listOf(left, right).withIndex()) {
            val before = chosen.fetchSemanticsNode().boundsInRoot.center.x
            mainClock.autoAdvance = false
            chosen.performClick()
            frame(700)
            blank.assertIsDisplayed()
            answer.assertDoesNotExist()
            frame(1000)
            mainClock.autoAdvance = true
            answer.assertIsDisplayed()
            val layouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
            answer.performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult) { it(layouts) }
            val layout = layouts.single()
            check(!layout.hasVisualOverflow)
            for (line in 1 until layout.lineCount) {
                check(layout.layoutInput.text.text[layout.getLineStart(line) - 1].isWhitespace())
            }
            check(kotlin.math.abs(blank.fetchSemanticsNode().boundsInRoot.center.x - before) < 3f)
            check((blank.fetchSemanticsNode().boundsInRoot.center.x < answer.fetchSemanticsNode().boundsInRoot.center.x) == (index == 0))
            snapshot("pair$index")
            blank.performClick()
            mainClock.advanceTimeBy(600)
            left.assertIsDisplayed()
            right.assertIsDisplayed()
        }
    }

    @Test fun shadowFlipAndRestore(): Unit = with(ui) {
        chooseTrick("Исчезновение")
        val card = onNodeWithContentDescription("Рубашка карты")
        val shadow = onNodeWithContentDescription("Тень карты")
        card.performClick()
        mainClock.advanceTimeBy(1400)
        card.assertDoesNotExist()
        shadow.assertIsDisplayed()
        snapshot("shadow")
        mainClock.autoAdvance = false
        shadow.performClick()
        frame(320)
        snapshot("shadow_turn")
        mainClock.autoAdvance = true
        mainClock.advanceTimeBy(900)
        shadow.performTouchInput { down(center) }
        mainClock.advanceTimeBy(1500)
        onRoot().performTouchInput { up() }
        card.assertIsDisplayed()
    }

    @Test fun moveChameleon(): Unit = with(ui) {
        chooseTrick("Карта-хамелеон")
        val card = onNodeWithContentDescription("Рубашка карты")
        val hidden = onNodeWithContentDescription("Замаскированная карта")
        card.performClick()
        mainClock.advanceTimeBy(900)
        val before = hidden.fetchSemanticsNode().boundsInRoot.top
        snapshot("camouflage")
        hidden.performTouchInput { swipe(center, center.copy(y = height * .16f)) }
        check(hidden.fetchSemanticsNode().boundsInRoot.top < before)
        snapshot("moved")
        hidden.performClick()
        mainClock.advanceTimeBy(900)
        card.assertIsDisplayed()
    }

    @Test fun gravitySlideAndReset(): Unit = with(ui) {
        val manager = org.robolectric.Shadows.shadowOf(activity.getSystemService(android.hardware.SensorManager::class.java)!!)
        val type = android.hardware.Sensor.TYPE_ACCELEROMETER
        val sensor = org.robolectric.shadows.ShadowSensor.newInstance(type)
        manager.addSensor(sensor)
        chooseTrick("Гравитация")
        waitForIdle()
        mainClock.autoAdvance = false
        mainClock.advanceTimeBy(80)
        val card = onNodeWithContentDescription("Рубашка карты", useUnmergedTree = true)
        val start = card.fetchSemanticsNode().boundsInRoot.left
        fun tilt(force: Float) = runOnIdle {
            val event = org.robolectric.shadows.ShadowSensorManager.createSensorEvent(3, type)
            event.values[0] = force
            manager.sendSensorEventToListeners(event, sensor)
        }
        tilt(0f)
        tilt(-5f)
        frame(320)
        val moved = card.fetchSemanticsNode().boundsInRoot.left
        check(moved > start) { "start=$start moved=$moved listeners=${manager.listeners.size}" }
        snapshot("gravity")
        repeat(16) { tilt(-9.81f) }
        frame(1300)
        card.assertDoesNotExist()
        onRoot().performTouchInput { click(center) }
        mainClock.advanceTimeBy(100)
        mainClock.autoAdvance = true
        card.assertIsDisplayed()
    }

    @Test fun shatterAndRestore(): Unit = with(ui) {
        chooseTrick("Разбитая карта")
        val card = onNodeWithContentDescription("Рубашка карты")
        repeat(2) { card.performClick() }
        snapshot("cracks")
        mainClock.autoAdvance = false
        card.performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        frame(360)
        snapshot("shards")
        mainClock.advanceTimeBy(1100)
        mainClock.autoAdvance = true
        card.assertDoesNotExist()
        onRoot().performTouchInput { click(center) }
        mainClock.advanceTimeBy(1000)
        card.assertIsDisplayed()
    }

    @Test fun shyReactions(): Unit = with(ui) {
        chooseTrick("Карта, которой стыдно")
        for ((index, face) in listOf("Прячется за ладонями", "Краснеет", "Прячется в шарф").withIndex()) {
            repeat(3) {
                onNodeWithContentDescription("Рубашка карты").performClick()
                mainClock.advanceTimeBy(900)
            }
            onNodeWithContentDescription(face).assertIsDisplayed()
            snapshot("shy$index")
            onNodeWithContentDescription(face).performTouchInput { down(center) }
            mainClock.advanceTimeBy(2000)
            onRoot().performTouchInput { up() }
            onNodeWithContentDescription("Рубашка карты").assertIsDisplayed()
        }
    }

    @Test fun endlessBacksAndReturnToNormal(): Unit = with(ui) {
        onNodeWithContentDescription("Настройки").performClick()
        onNode(hasSetTextAction()).performTextInput("Секрет")
        onNodeWithText("Карта с надписью").performClick()
        onNodeWithText("Бесконечный фокус").performScrollTo().performClick().assertIsSelected()
        activityRule.scenario.recreate()
        onNodeWithText("Бесконечный фокус").assertIsSelected()
        snapshot("endless_settings")
        onNodeWithText("←").performClick()
        val flip = onNodeWithContentDescription("Перевернуть")
        for (title in listOf("Загадочная карта", "Легендарная карта", "Туз абсурда", "Всевидящее око", "Загадочная карта")) {
            flip.performClick()
            mainClock.advanceTimeBy(420)
            onNodeWithContentDescription("Секрет").assertDoesNotExist()
            mainClock.advanceTimeBy(500)
            onNodeWithContentDescription(title).assertIsDisplayed()
            flip.assertIsDisplayed()
        }
        onNodeWithContentDescription("Настройки").performClick()
        tab("Карта")
        onNodeWithContentDescription("Всевидящее око").assertIsSelected()
        tab("Фокусы")
        onNodeWithText("Бесконечный фокус").performClick()
        onNodeWithText("Карта с надписью").performScrollTo().performClick()
        onNodeWithText("←").performClick()
        flip.performClick()
        mainClock.advanceTimeBy(900)
        onNodeWithContentDescription("Секрет").assertIsDisplayed()
    }

    @Test fun stageControls(): Unit = with(ui) {
        onNodeWithContentDescription("Настройки").performClick()
        tab("Показ")
        onNodeWithText("Режим выступления").performScrollTo().performClick()
        onNodeWithText("←").performClick()
        activityRule.scenario.recreate()
        onNodeWithContentDescription("Настройки").assertDoesNotExist()
        onNodeWithContentDescription("Перевернуть").assertDoesNotExist()
        val back = onNodeWithContentDescription("Рубашка карты")
        back.assertIsDisplayed()
        snapshot("stage")
        back.performClick()
        mainClock.advanceTimeBy(900)
        onNodeWithContentDescription("Твоя карта").performTouchInput { down(center) }
        mainClock.advanceTimeBy(2000)
        onRoot().performTouchInput { up() }
        back.performTouchInput { down(center) }
        mainClock.advanceTimeBy(1000)
        onRoot().performTouchInput { up() }
        tab("Показ")
        onNodeWithText("Режим выступления").performScrollTo().assertIsOn().performClick()
        onNodeWithText("←").performClick()
        onNodeWithContentDescription("Перевернуть").assertIsDisplayed()
    }

    @Test fun shakeOnlyWhenReady(): Unit = with(ui) {
        val manager = org.robolectric.Shadows.shadowOf(activity.getSystemService(android.hardware.SensorManager::class.java)!!)
        val type = android.hardware.Sensor.TYPE_ACCELEROMETER
        val sensor = org.robolectric.shadows.ShadowSensor.newInstance(type)
        manager.addSensor(sensor)
        fun sample(time: Long, force: Float) = runOnIdle {
            val event = org.robolectric.shadows.ShadowSensorManager.createSensorEvent(3, type)
            event.timestamp = time * 1_000_000L
            event.values[0] = force
            manager.sendSensorEventToListeners(event, sensor)
        }
        onNodeWithContentDescription("Настройки").performClick()
        tab("Показ")
        onNodeWithText("Переворот встряхиванием").performScrollTo().performClick().assertIsOn()
        check(manager.listeners.isEmpty())
        onNodeWithText("←").performClick()
        sample(100, 29f)
        sample(140, 9f)
        onNodeWithContentDescription("Перевернуть").assertIsDisplayed()
        sample(255, -28f)
        mainClock.advanceTimeBy(900)
        onNodeWithContentDescription("Твоя карта").assertIsDisplayed()
        check(manager.listeners.isEmpty())
    }

    @Test fun effectsAndPause(): Unit = with(ui) {
        for ((index, title) in listOf("Пиксели", "Дым", "Вспышка").withIndex()) {
            onNodeWithContentDescription("Настройки").performClick()
            tab("Эффекты")
            onNodeWithText(title).performScrollTo().performClick().assertIsSelected()
            if (index == 0) {
                tab("Показ")
                onNodeWithText("Пауза с барабанной дробью").performScrollTo().performClick()
                onNodeWithText("Звуки").performScrollTo().performClick()
                onNodeWithText("Виброотклик").performScrollTo().performClick()
                activityRule.scenario.recreate()
                tab("Эффекты")
                onNodeWithText(title).assertIsSelected()
                tab("Показ")
                onNodeWithText("Звуки").assertIsOff()
                onNodeWithText("Виброотклик").assertIsOff()
            }
            onNodeWithText("←").performClick()
            onNodeWithContentDescription("Перевернуть").assertIsDisplayed()
            mainClock.autoAdvance = false
            onNodeWithContentDescription("Перевернуть").performClick()
            mainClock.advanceTimeBy(800)
            onNodeWithContentDescription("Рубашка карты").assertIsDisplayed()
            onNodeWithContentDescription("Перевернуть").assertDoesNotExist()
            mainClock.advanceTimeBy(560)
            snapshot("effect$index")
            mainClock.advanceTimeBy(600)
            mainClock.autoAdvance = true
            onNodeWithContentDescription("Твоя карта").assertIsDisplayed()
            activityRule.scenario.recreate()
        }
    }

    private fun uploadBack(): File = with(ui) {
        onNodeWithContentDescription("Настройки").performClick()
        tab("Карта")
        onNodeWithText("Убрать свою рубашку").assertDoesNotExist()
        val source = File(activity.cacheDir, "test-back.png")
        activity.resources.openRawResource(R.drawable.back_smile).use { input ->
            source.outputStream().use { input.copyTo(it) }
        }
        onNodeWithText("+ Фото из галереи").performScrollTo().performClick()
        runOnIdle {
            val shadow = org.robolectric.Shadows.shadowOf(activity)
            val request = shadow.nextStartedActivityForResult
            check(request.intent.type == "image/*")
            shadow.receiveResult(request.intent, android.app.Activity.RESULT_OK,
                android.content.Intent().setData(android.net.Uri.fromFile(source)))
        }
        val custom = hasContentDescription("Своя рубашка")
        waitUntil(10000) { onAllNodes(custom).fetchSemanticsNodes().isNotEmpty() }
        onNode(custom).assertIsSelected()
        source
    }

    @Config(qualifiers = "w320dp-h568dp-xhdpi")
    @Test fun removeActiveBack(): Unit = with(ui) {
        val source = uploadBack()
        val original = source.readBytes()
        val remove = onNodeWithText("Убрать свою рубашку")
        remove.performScrollTo().assertIsDisplayed()
        snapshot("custom_back_settings")
        remove.performClick()
        onNodeWithText("Убрать").assertIsDisplayed()
        File("build/screens/remove_back.png").outputStream().use { stream ->
            runOnIdle { org.robolectric.shadows.ShadowDialog.getLatestDialog().window!!.decorView.drawToBitmap() }
                .compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        onNodeWithText("Отмена").performClick()
        onNodeWithContentDescription("Своя рубашка").assertIsSelected()
        check(photoFile(activity).exists())
        remove.performClick()
        onNodeWithText("Убрать").performClick()
        waitUntil(5000) { !photoFile(activity).exists() }
        remove.assertDoesNotExist()
        onNodeWithContentDescription("Своя рубашка").assertDoesNotExist()
        onNodeWithContentDescription("Всевидящее око").assertIsSelected()
        check(source.readBytes().contentEquals(original))
        activityRule.scenario.recreate()
        onNodeWithContentDescription("Всевидящее око").assertIsSelected()
        check(activity.getSharedPreferences("appearance", 0).getString("card_back", null) == CardBack.Eye.name)
    }

    @Test fun removeInactiveBack(): Unit = with(ui) {
        uploadBack()
        onNodeWithContentDescription("Загадочная карта").performScrollTo().performClick()
        tab("Меню")
        onNodeWithText("EN").performScrollTo().performClick()
        tab("Card")
        onNodeWithText("Remove custom back").performScrollTo().performClick()
        onNodeWithText("Remove").performClick()
        waitUntil(5000) { !photoFile(activity).exists() }
        onNodeWithContentDescription("Custom back").assertDoesNotExist()
        activityRule.scenario.recreate()
        onNodeWithContentDescription("Mystery Card").assertIsSelected()
    }

    @Config(qualifiers = "w320dp-h568dp-xhdpi")
    @Test fun switchPixelFonts(): Unit = with(ui) {
        onNodeWithContentDescription("Настройки").performClick()
        tab("Меню")
        onNodeWithText("Focus Pixel").assertIsSelected()
        for (font in listOf(PixelFont.Medeo, PixelFont.Pixellari, PixelFont.Cyrillic, PixelFont.Focus)) {
            onNodeWithText(font.title).performScrollTo().performClick()
            activityRule.scenario.recreate()
            onNodeWithText(font.title).assertIsSelected()
            onNodeWithText("Pix Cyrillic").performScrollTo()
            snapshot("fonts_${font.name}")
            onNodeWithText("←").performClick()
            val flip = onNodeWithContentDescription("Перевернуть")
            flip.assertIsDisplayed()
            snapshot("button_${font.name}")
            flip.performClick()
            mainClock.advanceTimeBy(900)
            val face = onNodeWithContentDescription("Твоя карта")
            face.assertIsDisplayed()
            snapshot("face_${font.name}")
            face.performTouchInput { down(center) }
            mainClock.advanceTimeBy(2000)
            onRoot().performTouchInput { up() }
            onNodeWithContentDescription("Настройки").performClick()
            tab("Меню")
        }
        onNodeWithText("EN").performClick()
        onNodeWithText("Font").performScrollTo().assertIsDisplayed()
        onAllNodesWithText("Pick a card, any card").assertCountEquals(4)
    }

    @Test fun galleryBack(): Unit = with(ui) {
        val source = uploadBack()
        val custom = hasContentDescription("Своя рубашка")
        onNodeWithText("Анимация рубашек").performScrollTo().performClick().assertIsOff()
        source.delete()
        activityRule.scenario.recreate()
        waitUntil(10000) { onAllNodes(custom).fetchSemanticsNodes().isNotEmpty() }
        onNode(custom).assertIsSelected()
        onNodeWithText("Анимация рубашек").assertIsOff()
        onNodeWithText("←").performClick()
        snapshot("photo")
    }

    @Test fun messageListAndColors(): Unit = with(ui) {
        onNodeWithContentDescription("Настройки").performClick()
        for (item in listOf("Туз", "Дама")) {
            onNode(hasSetTextAction()).performScrollTo().performTextReplacement(item)
            onNodeWithText("+ В список").performScrollTo().performClick()
        }
        onNodeWithText("Случайная надпись из списка").performScrollTo().performClick()
        tab("Стол")
        onNodeWithContentDescription("Тёмное дерево").performScrollTo().performClick()
        tab("Карта")
        onNodeWithContentDescription("Лицевая сторона: Индиго").performScrollTo().performClick()
        activityRule.scenario.recreate()
        onNodeWithContentDescription("Цвет текста: Белый").assertIsSelected()
        tab("Стол")
        onNodeWithContentDescription("Тёмное дерево").assertIsSelected()
        tab("Фокусы")
        onNodeWithContentDescription("Удалить: Дама").performScrollTo().performClick()
        onNodeWithText("Случайная надпись из списка").assertIsOn()
        onNodeWithText("←").performClick()
        onNodeWithContentDescription("Перевернуть").performClick()
        mainClock.advanceTimeBy(900)
        onNodeWithContentDescription("Туз").assertIsDisplayed()
        snapshot("wood")
    }

    private fun russian(id: Int): String {
        val config = android.content.res.Configuration(ui.activity.resources.configuration)
        config.setLocale(java.util.Locale.forLanguageTag("ru"))
        return ui.activity.createConfigurationContext(config).getString(id)
    }

    @Config(qualifiers = "w320dp-h568dp-xhdpi")
    @Test fun tableEffectsSurviveRestart(): Unit = with(ui) {
        onNodeWithContentDescription("Настройки").performClick()
        snapshot("trick_tab")
        tab("Стол")
        onNodeWithText("100%").performClick()
        check(Ambient.entries.size == 8)
        for (item in Ambient.entries) {
            onNodeWithText(russian(item.title)).performScrollTo().assertIsOff().performClick()
        }
        activityRule.scenario.recreate()
        for (item in Ambient.entries) onNodeWithText(russian(item.title)).assertIsOn()
        onNodeWithText("100%").performScrollTo().assertIsSelected()
        snapshot("room_tab")
        onNodeWithText("←").performClick()
        mainClock.autoAdvance = false
        onRoot().performTouchInput { down(center); moveBy(androidx.compose.ui.geometry.Offset(60f, 30f)) }
        frame(180)
        snapshot("ambient")
        onRoot().performTouchInput { up() }
        onNodeWithContentDescription("Перевернуть").performClick()
        frame(960)
        onNodeWithContentDescription("Твоя карта").assertIsDisplayed()
        mainClock.autoAdvance = true
    }

    @Config(qualifiers = "w320dp-h568dp-xhdpi")
    @Test fun transitionGallery(): Unit = with(ui) {
        val effects = RevealEffect.entries.filter { it.custom }
        check(effects.size == 14)
        for (effect in effects) {
            onNodeWithContentDescription("Настройки").performClick()
            tab("Эффекты")
            onNodeWithText(russian(effect.title)).performScrollTo().performClick().assertIsSelected()
            if (effect == effects.first()) snapshot("flip_tab")
            onNodeWithText("←").performClick()
            onNodeWithContentDescription("Перевернуть").assertIsDisplayed()
            mainClock.autoAdvance = false
            onNodeWithContentDescription("Перевернуть").performClick()
            frame(304)
            snapshot("transition_${effect.name}")
            frame(680)
            onNodeWithContentDescription("Твоя карта").assertIsDisplayed()
            mainClock.autoAdvance = true
            activityRule.scenario.recreate()
        }
    }

    @Test fun mirrorChoices(): Unit = with(ui) {
        onNodeWithContentDescription("Настройки").performClick()
        onNodeWithText("Карта с надписью").performClick()
        onNodeWithText("Зеркальная карта").performScrollTo().performClick()
        check(MirrorStyle.entries.size == 4)
        for (style in MirrorStyle.entries) {
            onNodeWithText(russian(style.title)).performScrollTo().performClick().assertIsSelected()
        }
        activityRule.scenario.recreate()
        onNodeWithText(russian(MirrorStyle.entries.last().title)).assertIsSelected()
        snapshot("mirror_tab")
        onNodeWithText("←").performClick()
        onNodeWithContentDescription("Перевернуть").performClick()
        mainClock.advanceTimeBy(980)
        onNodeWithContentDescription("Твоя карта").assertDoesNotExist()
        snapshot("mirror_prompt")
        onNodeWithText("Фронтальная камера недоступна.").assertIsDisplayed()
    }

    @Test fun fingerHideAndRestore(): Unit = with(ui) {
        chooseTrick("Карта под пальцем")
        val card = onNodeWithContentDescription("Рубашка карты")
        card.assertIsDisplayed()
        mainClock.autoAdvance = false
        onRoot().performTouchInput { down(center) }
        frame(1300)
        snapshot("finger")
        onRoot().performTouchInput { up() }
        frame(480)
        card.assertDoesNotExist()
        onRoot().performTouchInput { click(center) }
        frame(850)
        card.assertIsDisplayed()
        mainClock.autoAdvance = true
    }

    @Test fun catchAndReplay(): Unit = with(ui) {
        chooseTrick("Побег с экрана")
        val card = onNodeWithContentDescription("Рубашка карты")
        mainClock.autoAdvance = false
        activityRule.scenario.recreate()
        frame(1100)
        card.assertIsDisplayed()
        snapshot("eyes")
        onRoot().performTouchInput { down(center) }
        mainClock.advanceTimeBy(5200)
        card.assertIsDisplayed()
        onRoot().performTouchInput { up() }
        frame(2220)
        snapshot("runner")
        frame(2000)
        card.assertDoesNotExist()
        onRoot().performTouchInput { click(center) }
        frame(180)
        card.assertIsDisplayed()
        mainClock.autoAdvance = true
    }

    @Test fun portalAndReturn(): Unit = with(ui) {
        chooseTrick("Карманное измерение")
        val card = onNodeWithContentDescription("Рубашка карты")
        val width = card.fetchSemanticsNode().boundsInRoot.width
        mainClock.autoAdvance = false
        onRoot().performTouchInput { click(center) }
        frame(810)
        check(card.fetchSemanticsNode().boundsInRoot.width < width * .6f)
        snapshot("portal")
        onRoot().performTouchInput { click(center) }
        frame(1100)
        check(card.fetchSemanticsNode().boundsInRoot.width >= width * .99f)
        snapshot("entered")
        onRoot().performTouchInput { down(center) }
        frame(1100)
        onRoot().performTouchInput { up() }
        frame(160)
        card.assertIsDisplayed()
        mainClock.autoAdvance = true
    }

    @Test fun revealedCardFloats(): Unit = with(ui) {
        mainClock.autoAdvance = false
        activityRule.scenario.recreate()
        frame(160)
        onNodeWithContentDescription("Перевернуть").performClick()
        frame(1100)
        val face = onNodeWithContentDescription("Твоя карта")
        face.assertIsDisplayed()
        val positions = (0..2).map { index ->
            frame(480)
            snapshot("floating$index")
            face.fetchSemanticsNode().boundsInRoot.center.y
        }
        mainClock.autoAdvance = true
        check(positions.max() - positions.min() > 2f) { positions }
    }

    @Test fun flipAndReset(): Unit = with(ui) {
        val button = onNodeWithContentDescription("Перевернуть")
        val back = onNodeWithContentDescription("Рубашка карты")
        val front = onNodeWithContentDescription("Твоя карта")
        back.assertIsDisplayed()
        front.assertDoesNotExist()
        snapshot("back")
        button.performClick()
        mainClock.advanceTimeBy(900)
        button.assertDoesNotExist()
        onNodeWithContentDescription("Настройки").assertDoesNotExist()
        back.assertDoesNotExist()
        front.assertIsDisplayed()
        snapshot("front")
        front.performTouchInput { down(center); advanceEventTime(650); up() }
        mainClock.advanceTimeBy(1200)
        front.assertIsDisplayed()
        front.performTouchInput { down(center) }
        mainClock.advanceTimeBy(900)
        front.assertIsDisplayed()
        mainClock.advanceTimeBy(1100)
        onRoot().performTouchInput { up() }
        back.assertIsDisplayed()
        front.assertDoesNotExist()
        button.assertIsDisplayed()
    }
}
