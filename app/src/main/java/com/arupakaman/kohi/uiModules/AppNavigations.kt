package com.arupakaman.kohi.uiModules

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.net.toUri
import com.arupakaman.kohi.BuildConfig
import com.arupakaman.kohi.R
import com.arupakaman.kohi.uiModules.home.ActivityHome

private const val TAG = "AppNavigation"
private const val PLAY_STORE = "https://play.google.com/store/apps"

fun Context.gotoHomeScreen(triggerKohi: Boolean) {
    startActivity(ActivityHome.getIntent(this, triggerKohi))
}

fun Context.openProVersion() = openAppInPlayStore(getString(R.string.pro_version_pkg_name))

fun Context.openAppInPlayStore(id: String) {
    runCatching { startActivity(Intent(Intent.ACTION_VIEW, "market://details?id=$id".toUri())) }
        .recoverCatching { startActivity(Intent(Intent.ACTION_VIEW, "$PLAY_STORE/details?id=$id".toUri())) }
        .onFailure { Log.e(TAG, "openAppInPlayStore Exc $it") }
}

fun Context.openArupakamanPlayStore() {
    runCatching { startActivity(Intent(Intent.ACTION_VIEW, "$PLAY_STORE/developer?id=Arupakaman+Studios".toUri())) }
        .onFailure { Log.e(TAG, "openArupakamanPlayStore Exc $it") }
}

fun Context.openContactMail() {
    val email = Intent(Intent.ACTION_SENDTO, "mailto:".toUri())
        .putExtra(Intent.EXTRA_EMAIL, arrayOf(getString(R.string.email_publisher)))
        .putExtra(Intent.EXTRA_SUBJECT, getString(R.string.app_name))
        .putExtra(Intent.EXTRA_TEXT, getString(R.string.msg_enter_your_message))
    runCatching { startActivity(Intent.createChooser(email, getString(R.string.title_send_via))) }
        .onFailure { Log.e(TAG, "openContactMail Exc $it") }
}

fun Context.shareApp() {
    val message = "\n${getString(R.string.msg_share_kohi_app)} $PLAY_STORE/details?id=${BuildConfig.APPLICATION_ID}"
    val share = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_SUBJECT, getString(R.string.app_name))
        .putExtra(Intent.EXTRA_TEXT, message)
    runCatching { startActivity(Intent.createChooser(share, getString(R.string.title_share_via))) }
        .onFailure { Log.e(TAG, "shareApp Exc $it") }
}
