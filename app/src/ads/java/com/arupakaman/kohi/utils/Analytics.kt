package com.arupakaman.kohi.utils

import android.content.Context
import android.os.Bundle
import com.arupakaman.kohi.BuildConfig
import com.google.firebase.analytics.FirebaseAnalytics

/** Dropped by Analytics until `applyAnalyticsConsent` has turned collection on. */
fun Context.setFirebaseAnalyticsLogEvent(eventName: String, params: Bundle) {
    if (!BuildConfig.DEBUG) FirebaseAnalytics.getInstance(this).logEvent(eventName, params)
}
