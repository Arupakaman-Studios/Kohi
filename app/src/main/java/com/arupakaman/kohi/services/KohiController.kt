package com.arupakaman.kohi.services

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import com.arupakaman.kohi.BuildConfig
import com.arupakaman.kohi.KohiApp
import com.arupakaman.kohi.ads.InterstitialPolicy
import com.arupakaman.kohi.data.KohiStore
import com.arupakaman.kohi.utils.setFirebaseAnalyticsLogEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Turns Kohi on and off, and is the single source of truth for whether it is on. */
class KohiController(
    private val context: Context,
    private val store: KohiStore,
    private val scope: CoroutineScope
) {

    private val _isOn = MutableStateFlow(false)
    val isOn: StateFlow<Boolean> = _isOn.asStateFlow()

    // Keeps a quick on/off from saving and restoring the timeout out of order.
    private val timeoutMutex = Mutex()

    fun toggle() = if (isOn.value) turnOff() else turnOn()

    /** Starts the service right away: the system only allows it for a moment after a user action. */
    fun turnOn() {
        ContextCompat.startForegroundService(context, serviceIntent())
        if (BuildConfig.isAdsOn) scope.launch { store.updateClickCount(InterstitialPolicy::afterClick) }
        context.setFirebaseAnalyticsLogEvent(KohiApp.EVENT_KOHI, bundleOf("Kohi_Toggle" to "On"))
    }

    fun turnOff() {
        context.stopService(serviceIntent())
        context.setFirebaseAnalyticsLogEvent(KohiApp.EVENT_KOHI, bundleOf("Kohi_Toggle" to "Off"))
    }

    /** Turns Kohi back on if its process was killed while it was on. */
    suspend fun resumeIfInterrupted() {
        if (isInterrupted()) turnOn()
    }

    /** Puts the timeout back if Kohi was on before a reboot and should not come back on. */
    suspend fun cleanUpIfInterrupted() {
        if (isInterrupted()) restoreTimeout()
    }

    /** Waits for a turn-off in progress, which would otherwise look like an interruption. */
    private suspend fun isInterrupted(): Boolean =
        timeoutMutex.withLock { store.state.first().isOn } && !isOn.value

    internal fun onServiceCreated() {
        _isOn.value = true
        KohiTileService.requestTileStateUpdate(context)
    }

    internal fun onServiceDestroyed() {
        _isOn.value = false
        KohiTileService.requestTileStateUpdate(context)
        // Runs in the app's scope because the service is already gone.
        scope.launch { restoreTimeout() }
    }

    /** Returns false if the timeout could not be changed and a wake lock is needed instead. */
    internal suspend fun disableTimeout(): Boolean = timeoutMutex.withLock {
        val state = store.state.first()
        val original = ScreenTimeout.toRemember(ScreenTimeout.get(context), state.isOn, state.originalTimeout)
        // Saved first, so a crash in between can never lose the user's timeout.
        store.setOn(original)
        ScreenTimeout.set(context, ScreenTimeout.NEVER)
    }

    private suspend fun restoreTimeout() = timeoutMutex.withLock {
        val original = store.state.first().originalTimeout
        if (original > 0) ScreenTimeout.set(context, original)
        store.setOff()
    }

    private fun serviceIntent() = Intent(context, ForegroundService::class.java)

}
