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
 * "Restore on unlock": turns Kohi back on when the device is unlocked.
 *
 * UNFINISHED AND INACTIVE. Kept as is for later review; users cannot reach it today:
 *  - This receiver is not registered in the manifest or in code, so [onReceive] never runs.
 *  - Nothing sets KohiState.wasOnAtLock to true. ForegroundService's PhoneStateReceiver would have
 *    to do so when "Stop on lock" turns Kohi off.
 *  - The "Restore on unlock" row in Settings is hidden.
 *
 * To finish it: ACTION_USER_PRESENT is not delivered to manifest receivers, so something must stay
 * alive while locked to receive it, but "Stop on lock" stops the only service Kohi has.
 */
class BroadcastReceiverScreenUnlock: BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_USER_PRESENT) return
        val app = context.kohiApp
        launchAsync(context) {
            if (app.store.settings.first().restoreOnUnlock && app.store.state.first().wasOnAtLock) {
                app.toast(app.inAppLanguage().getString(R.string.msg_kohi_started))
                app.store.setWasOnAtLock(false)
                app.controller.turnOn()
            }
        }
    }

}
