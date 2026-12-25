package com.arupakaman.kohi.utils

import android.content.Context
import android.os.Bundle

/** Kohi Pro and the F-Droid version have no Analytics. */
@Suppress("UNUSED_PARAMETER", "UnusedReceiverParameter")
fun Context.setFirebaseAnalyticsLogEvent(eventName: String, params: Bundle) = Unit
