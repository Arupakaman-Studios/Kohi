package com.arupakaman.kohi.broadcastReceivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.arupakaman.kohi.R
import com.arupakaman.kohi.kohiApp
import com.arupakaman.kohi.utils.inAppLanguage
import com.arupakaman.kohi.utils.toast
import kotlinx.coroutines.flow.first

/**
 * Handles Kohi having been on when the device restarted or the app was updated: either turns it back
 * on, or puts the user's screen timeout back, because Kohi's "never" timeout survives both.
 *
 * Since Android 15 this also runs when the user opens the app after force-stopping it.
 */
class BroadcastReceiverBootCompleted: BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.kohiApp
        when (intent.action) {
            Intent.ACTION_MY_PACKAGE_REPLACED -> launchAsync(context) { app.controller.resumeIfInterrupted() }

            Intent.ACTION_BOOT_COMPLETED -> launchAsync(context) {
                if (app.store.settings.first().restoreOnBoot) {
                    if (app.store.state.first().isOn) app.toast(app.inAppLanguage().getString(R.string.msg_kohi_started))
                    app.controller.resumeIfInterrupted()
                } else {
                    app.controller.cleanUpIfInterrupted()
                }
            }
        }
    }

}
