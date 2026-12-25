package com.arupakaman.kohi.ads

import android.view.ViewGroup

/**
 * Ads on the home screen. Each flavour supplies `createHomeAds`, `isAdPrivacyOptionsRequired` and
 * `showAdPrivacyOptions`: from `src/ads` when it has ads, from `src/noAds` when it does not.
 */
interface HomeAds {

    /** Asks for consent where the law requires it, then loads the ads that are allowed. */
    fun load(bannerContainer: ViewGroup)

    /** Shows the preloaded full-screen ad. Returns false if none is ready. */
    fun showInterstitial(): Boolean

    fun destroy()

}
