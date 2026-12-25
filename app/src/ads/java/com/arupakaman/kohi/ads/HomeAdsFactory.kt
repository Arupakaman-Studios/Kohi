package com.arupakaman.kohi.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import android.view.ViewGroup
import com.arupakaman.kohi.R
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform

fun createHomeAds(activity: Activity): HomeAds = AdMobHomeAds(activity)

/** True when the user must be able to change their ad consent, for example in the EEA and UK. */
fun isAdPrivacyOptionsRequired(context: Context): Boolean =
    UserMessagingPlatform.getConsentInformation(context).privacyOptionsRequirementStatus ==
        ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

fun showAdPrivacyOptions(activity: Activity) {
    UserMessagingPlatform.showPrivacyOptionsForm(activity) { error ->
        if (error != null) Log.e(TAG, "Privacy options: ${error.message}")
    }
}

private const val TAG = "AdMobHomeAds"

private class AdMobHomeAds(private val activity: Activity) : HomeAds {

    private val consent = UserMessagingPlatform.getConsentInformation(activity)

    private var banner: AdView? = null
    private var interstitial: InterstitialAd? = null
    private var isStarted = false
    private var isDestroyed = false

    override fun load(bannerContainer: ViewGroup) {
        consent.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            {
                if (isDestroyed) return@requestConsentInfoUpdate
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error ->
                    if (error != null) Log.e(TAG, "Consent form: ${error.message}")
                    startIfAllowed(bannerContainer)
                }
            },
            { error ->
                Log.e(TAG, "Consent update: ${error.message}")
                startIfAllowed(bannerContainer)
            }
        )
        // Consent from an earlier session still counts, so do not wait for the update.
        startIfAllowed(bannerContainer)
    }

    override fun showInterstitial(): Boolean {
        val ad = interstitial
        interstitial = null
        ad?.show(activity)
        if (isStarted) loadInterstitial()
        return ad != null
    }

    override fun destroy() {
        isDestroyed = true
        banner?.destroy()
        banner = null
        interstitial = null
    }

    private fun startIfAllowed(bannerContainer: ViewGroup) {
        if (isStarted || isDestroyed || !consent.canRequestAds()) return
        isStarted = true
        MobileAds.initialize(activity.applicationContext)

        banner = AdView(activity).apply {
            setAdSize(AdSize.BANNER)
            adUnitId = activity.getString(R.string.key_ad_mob_banner_home_unit_id)
            bannerContainer.addView(this)
            loadAd(AdRequest.Builder().build())
        }
        loadInterstitial()
    }

    private fun loadInterstitial() {
        InterstitialAd.load(
            activity.applicationContext,
            activity.getString(R.string.key_ad_mob_interstitial_home_unit_id),
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    if (!isDestroyed) interstitial = ad
                }
            }
        )
    }

}
