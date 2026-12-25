package com.arupakaman.kohi.uiModules.invisibleActivity

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.arupakaman.kohi.kohiApp
import com.arupakaman.kohi.services.ScreenTimeout
import com.arupakaman.kohi.shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** Toggles Kohi for real, through the activity that pinned shortcuts open. */
@RunWith(AndroidJUnit4::class)
class ToggleShortcutTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @Test
    fun shortcutTurnsKohiOnAndPutsTheTimeoutBack() {
        shell("appops set ${context.packageName} WRITE_SETTINGS allow")
        shell("settings put system screen_off_timeout 45000")

        tapShortcut()
        awaitState(isOn = true, timeout = ScreenTimeout.NEVER)

        tapShortcut()
        awaitState(isOn = false, timeout = 45_000)
    }

    @Test
    fun turningOffIsNotMistakenForAnInterruption() {
        shell("appops set ${context.packageName} WRITE_SETTINGS allow")
        shell("settings put system screen_off_timeout 45000")
        val controller = context.kohiApp.controller

        repeat(5) {
            tapShortcut()
            awaitState(isOn = true, timeout = ScreenTimeout.NEVER)

            // What the home screen does when it opens, at the moment Kohi has just been turned off.
            runBlocking(Dispatchers.Main) {
                controller.turnOff()
                controller.isOn.first { !it }
                controller.resumeIfInterrupted()
                delay(500)
            }
            awaitState(isOn = false, timeout = 45_000)
        }
    }

    private fun tapShortcut() {
        context.startActivity(ActivityInvisible.toggleIntent(context).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun awaitState(isOn: Boolean, timeout: Int) = runBlocking {
        withTimeout(10_000) {
            context.kohiApp.controller.isOn.first { it == isOn }
            context.kohiApp.store.state.first { it.isOn == isOn }
            while (ScreenTimeout.get(context) != timeout) delay(50)
        }
        assertEquals(timeout, ScreenTimeout.get(context))
    }

}
