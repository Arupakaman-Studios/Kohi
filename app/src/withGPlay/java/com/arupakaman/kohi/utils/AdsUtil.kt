package com.arupakaman.kohi.utils

import android.app.Activity
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

class AdsUtil(private val mActivity: Activity) {

    companion object{
        private val testDevices = listOf("A5C60121B07E5E2EB0DE428FB9E7A29D")
    }

    init {
        MobileAds.initialize(mActivity.applicationContext)

        val requestConfiguration = RequestConfiguration.Builder()
                .setTestDeviceIds(testDevices)
                .build()
        MobileAds.setRequestConfiguration(requestConfiguration)
    }

    fun loadBannerAd(adView: AdView){
        adView.loadAd(AdRequest.Builder().build())
    }

    fun destroyBannerAd(adView: AdView){
        kotlin.runCatching {
            adView.destroy()
        }
    }

    private var interstitialAd: InterstitialAd? = null
    private var interstitialUnitId: String? = null

    /** Loads the ad ahead of time, so it can be shown right after a toggle and never pops up late. */
    fun preloadInterstitialAd(adUnitId: String) {
        interstitialUnitId = adUnitId
        InterstitialAd.load(mActivity.applicationContext, adUnitId,
            AdRequest.Builder().build(), object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(p0: InterstitialAd) {
                    interstitialAd = p0
                }
            })
    }

    /** Shows the preloaded ad. Returns false if there is none, and loads one for next time. */
    fun showInterstitialAd(): Boolean {
        val ad = interstitialAd
        interstitialAd = null
        ad?.show(mActivity)
        interstitialUnitId?.let(::preloadInterstitialAd)
        return ad != null
    }

}
