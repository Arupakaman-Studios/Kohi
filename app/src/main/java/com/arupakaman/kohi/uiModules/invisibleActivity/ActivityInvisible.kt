package com.arupakaman.kohi.uiModules.invisibleActivity

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.core.os.bundleOf
import com.arupakaman.kohi.KohiApp
import com.arupakaman.kohi.R
import com.arupakaman.kohi.kohiApp
import com.arupakaman.kohi.services.ScreenTimeout
import com.arupakaman.kohi.uiModules.gotoHomeScreen
import com.arupakaman.kohi.utils.inAppLanguage
import com.arupakaman.kohi.utils.setFirebaseAnalyticsLogEvent

/**
 * Toggles Kohi from the home screen shortcut without showing anything.
 *
 * Do not rename or move this class: shortcuts users already pinned point to it.
 */
class ActivityInvisible : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (intent?.action == ACTION_TOGGLE) {
            if (ScreenTimeout.canChange(this)) {
                val controller = kohiApp.controller
                val wasOn = controller.isOn.value
                controller.toggle()
                setFirebaseAnalyticsLogEvent(KohiApp.EVENT_KOHI, bundleOf("Kohi_Toggle_Notif" to "is_on_$wasOn"))
            } else {
                gotoHomeScreen(true)
            }
        }

        finishAndRemoveTask()
    }

    companion object {
        private const val ACTION_TOGGLE = "toggle"

        fun toggleIntent(context: Context): Intent =
            Intent(context, ActivityInvisible::class.java).setAction(ACTION_TOGGLE)

        fun toggleShortcut(context: Context): ShortcutInfoCompat {
            val strings = context.inAppLanguage()
            return ShortcutInfoCompat.Builder(context, "kohi_toggle")
                .setIntent(toggleIntent(context))
                .setShortLabel(strings.getString(R.string.app_name))
                .setLongLabel(strings.getString(R.string.title_toggle_kohi))
                .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_shortcut))
                .setAlwaysBadged()
                .build()
        }
    }
}
