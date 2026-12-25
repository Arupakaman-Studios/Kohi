package com.arupakaman.kohi.broadcastReceivers

import android.content.BroadcastReceiver
import android.content.Context
import com.arupakaman.kohi.kohiApp
import kotlinx.coroutines.launch

/** Runs [block] after `onReceive` returns, keeping the process alive until it is done. */
internal fun BroadcastReceiver.launchAsync(context: Context, block: suspend () -> Unit) {
    val pending = goAsync()
    context.kohiApp.scope.launch {
        try {
            block()
        } finally {
            pending.finish()
        }
    }
}
