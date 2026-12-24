package com.arupakaman.kohi.services

import android.content.Context
import android.provider.Settings

/** The system's screen timeout setting, in milliseconds. */
object ScreenTimeout {

    const val NEVER = Int.MAX_VALUE
    private const val SYSTEM_DEFAULT = 60_000

    fun canChange(context: Context): Boolean = Settings.System.canWrite(context)

    fun get(context: Context): Int =
        Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, SYSTEM_DEFAULT)

    /** Returns false if the system refused the change. */
    fun set(context: Context, timeout: Int): Boolean = canChange(context) && runCatching {
        Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, timeout)
    }.getOrDefault(false)

    /**
     * The timeout to put back when Kohi is turned off.
     *
     * A current value of [NEVER] is Kohi's own if it was already on, for example when the system
     * restarts the service. Otherwise it is the user's choice.
     */
    fun toRemember(current: Int, wasOn: Boolean, remembered: Int): Int =
        if (current == NEVER && wasOn && remembered > 0) remembered else current

}
