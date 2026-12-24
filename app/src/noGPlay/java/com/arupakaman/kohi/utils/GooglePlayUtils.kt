package com.arupakaman.kohi.utils

import android.app.Activity

/** The F-Droid flavour has no Google libraries: F-Droid handles updates and there is no review flow. */
@Suppress("UNUSED_PARAMETER")
class GooglePlayUtils(activity: Activity) {

    fun askForReview() = Unit

    fun checkUpdate() = Unit

}
