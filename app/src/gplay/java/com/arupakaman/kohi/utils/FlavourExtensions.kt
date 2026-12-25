package com.arupakaman.kohi.utils

import com.arupakaman.kohi.BuildConfig
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.messaging.FirebaseMessaging

fun Throwable.reportExceptionToCrashlytics(msg: String){
    if (!BuildConfig.DEBUG) FirebaseCrashlytics.getInstance().log("MANUAL_LOGGING : $msg | Exc : $this")
}

fun subscribeToFCMTopicAll(){
    FirebaseMessaging.getInstance().subscribeToTopic("all")
}