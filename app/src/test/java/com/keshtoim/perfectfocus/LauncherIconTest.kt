package com.keshtoim.perfectfocus

import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LauncherIconTest {
    @Test fun exactlyOneLauncherForEveryChoice() {
        val app = RuntimeEnvironment.getApplication()
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(app.packageName)
        fun checkIcon(expected: LauncherIcon) {
            val launchers = app.packageManager.queryIntentActivities(launcher, 0)
            assertEquals(listOf(expected.component(app).className), launchers.map { it.activityInfo.name })
            assertEquals(listOf(expected), LauncherIcon.entries.filter { it.enabled(app) })
        }
        checkIcon(LauncherIcon.Eye)
        for (icon in LauncherIcon.entries + LauncherIcon.Eye) {
            icon.applyTo(app)
            checkIcon(icon)
        }
    }
}
