package com.arupakaman.kohi.broadcastReceivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.arupakaman.kohi.R
import com.arupakaman.kohi.data.KohiSharedPrefs
import com.arupakaman.kohi.services.ForegroundService
import com.arupakaman.kohi.utils.KohiRes
import com.arupakaman.kohi.utils.toast

/**
 * "Restore on unlock": turns Kohi back on when the device is unlocked.
 *
 * UNFINISHED AND INACTIVE. Kept as is for later review; users cannot reach it today:
 *  - This receiver is not registered in the manifest or in code, so [onReceive] never runs.
 *  - Nothing sets [KohiSharedPrefs.wasForegroundServiceRunningOnLock] to true. ForegroundService's
 *    PhoneStateReceiver would have to do so when "Stop on lock" turns Kohi off.
 *  - The "Restore on unlock" row in Settings is hidden.
 *
 * To finish it: ACTION_USER_PRESENT is not delivered to manifest receivers, so something must stay
 * alive while locked to receive it, but "Stop on lock" stops the only service Kohi has.
 */
class BroadcastReceiverScreenUnlock: BroadcastReceiver() {

    override fun onReceive(p0: Context?, p1: Intent?) {
        p0?.run {
            KohiRes.setContext(applicationContext)
            val action = p1?.action
            if (action == Intent.ACTION_USER_PRESENT) {
                val mPrefs = KohiSharedPrefs.getInstance(applicationContext)
                val wasRunning = mPrefs.wasForegroundServiceRunningOnLock
                val restoreOnUnlock = mPrefs.restoreOnUnlock

                if (restoreOnUnlock && wasRunning) {
                    toast(KohiRes.getString(R.string.msg_kohi_started))
                    mPrefs.wasForegroundServiceRunningOnLock = false
                    ForegroundService.startOrStopService(applicationContext, true)
                }
            }
        }
    }

}