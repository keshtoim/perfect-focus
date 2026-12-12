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
