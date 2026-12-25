package com.arupakaman.kohi.ads

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import android.util.Log
import android.view.ViewGroup
import com.arupakaman.kohi.R
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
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
        applyAnalyticsConsent(activity)
    }
}

private const val TAG = "AdMobHomeAds"

/** Google's ads can no longer be shown an hour after loading. */
private const val INTERSTITIAL_LIFETIME_MS = 55 * 60 * 1000L

private class AdMobHomeAds(private val activity: Activity) : HomeAds {

    private val consent = UserMessagingPlatform.getConsentInformation(activity)

    private var banner: AdView? = null
    private var interstitial: InterstitialAd? = null
    private var interstitialLoadedAt = 0L
    private var isLoadingInterstitial = false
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
                    applyAnalyticsConsent(activity)
                    startIfAllowed(bannerContainer)
                }
            },
            { error ->
                Log.e(TAG, "Consent update: ${error.message}")
                startIfAllowed(bannerContainer)
            }
        )
        // Consent from an earlier session still counts, so do not wait for the update.
        applyAnalyticsConsent(activity)
        startIfAllowed(bannerContainer)
    }

    override fun showInterstitial(onShown: () -> Unit): Boolean {
        val isFresh = SystemClock.elapsedRealtime() - interstitialLoadedAt < INTERSTITIAL_LIFETIME_MS
        val ad = interstitial?.takeIf { isFresh }
        interstitial = null
        ad?.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() = onShown()

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                Log.e(TAG, "Full-screen ad: ${error.message}")
            }
        }
        ad?.show(activity)
        if (isStarted) loadInterstitial()
        return ad != null
    }

    override fun pause() {
        banner?.pause()
    }

    override fun resume() {
        banner?.resume()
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
        if (isLoadingInterstitial) return
        isLoadingInterstitial = true
        InterstitialAd.load(
            activity.applicationContext,
            activity.getString(R.string.key_ad_mob_interstitial_home_unit_id),
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    isLoadingInterstitial = false
                    if (isDestroyed) return
                    interstitial = ad
                    interstitialLoadedAt = SystemClock.elapsedRealtime()
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    isLoadingInterstitial = false
                }
            }
        )
    }

}
