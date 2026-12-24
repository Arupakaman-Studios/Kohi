package com.arupakaman.kohi.utils

import android.content.Context
import android.os.Bundle

// The F-Droid flavour reports nothing.

@Suppress("UNUSED_PARAMETER", "UnusedReceiverParameter")
fun Throwable.reportExceptionToCrashlytics(msg: String) = Unit

@Suppress("UNUSED_PARAMETER", "UnusedReceiverParameter")
fun Context.setFirebaseAnalyticsLogEvent(eventName: String, params: Bundle) = Unit

fun subscribeToFCMTopicAll() = Unit
