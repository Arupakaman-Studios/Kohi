package com.arupakaman.kohi.ads

import android.app.Activity
import android.content.Context
import android.view.ViewGroup

@Suppress("UNUSED_PARAMETER")
fun createHomeAds(activity: Activity): HomeAds = object : HomeAds {
    override fun load(bannerContainer: ViewGroup) = Unit
    override fun showInterstitial(onShown: () -> Unit): Boolean = false
    override fun pause() = Unit
    override fun resume() = Unit
    override fun destroy() = Unit
}

@Suppress("UNUSED_PARAMETER")
fun isAdPrivacyOptionsRequired(context: Context): Boolean = false

@Suppress("UNUSED_PARAMETER")
fun showAdPrivacyOptions(activity: Activity) = Unit
