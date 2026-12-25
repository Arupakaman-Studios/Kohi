package com.arupakaman.kohi.uiModules.home

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.arupakaman.kohi.R
import com.arupakaman.kohi.kohiApp
import com.arupakaman.kohi.shell
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Test
import org.junit.Rule
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavigationTest {

    @get:Rule
    val rule = createAndroidComposeRule<ActivityHome>()

    private fun text(id: Int) = rule.activity.getString(id)

    @Before
    fun resetSetting() = runBlocking { rule.activity.kohiApp.store.setStopOnLock(false) }

    @Test
    fun stopOnLockIsSavedAndShownAgain() {
        val stopOnLock = isToggleable() and hasText(text(R.string.title_stop_on_lock))

        rule.onNodeWithContentDescription(text(R.string.cont_desc_settings_button)).performScrollTo().performClick()
        rule.onNode(stopOnLock).assertIsOff().performClick()
        rule.waitUntil { runBlocking { rule.activity.kohiApp.store.settings.first().stopOnLock } }

        rule.onNodeWithContentDescription(text(R.string.cont_desc_back_button)).performClick()
        rule.onNodeWithContentDescription(text(R.string.cont_desc_settings_button)).performScrollTo().performClick()
        rule.onNode(stopOnLock).assertIsOn()
    }

    @Test
    fun permissionDialogSurvivesRotation() {
        shell("appops set ${rule.activity.packageName} WRITE_SETTINGS ignore")
        rule.onNodeWithContentDescription(text(R.string.cont_desc_kohi_toggle_button)).performScrollTo().performClick()
        rule.onNodeWithText(text(R.string.title_permission_required)).assertIsDisplayed()

        rule.activityRule.scenario.recreate()
        rule.onNodeWithText(text(R.string.title_permission_required)).assertIsDisplayed()
    }

    @Test
    fun aboutOpensFromHome() {
        rule.onNodeWithContentDescription(text(R.string.cont_desc_about_button)).performScrollTo().performClick()
        rule.onNodeWithText(text(R.string.title_contact_us)).performScrollTo().assertIsDisplayed()
    }

}
