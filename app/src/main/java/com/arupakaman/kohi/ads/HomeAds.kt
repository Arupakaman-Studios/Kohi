package com.arupakaman.kohi.ads

import android.view.ViewGroup

/**
 * Ads on the home screen. Each flavour supplies `createHomeAds`, `isAdPrivacyOptionsRequired` and
 * `showAdPrivacyOptions`: from `src/ads` when it has ads, from `src/noAds` when it does not.
 */
interface HomeAds {

    /** Asks for consent where the law requires it, then loads the ads that are allowed. */
    fun load(bannerContainer: ViewGroup)

    /** Opens the preloaded full-screen ad, calling [onShown] once it is on screen. Returns false if none is ready. */
    fun showInterstitial(onShown: () -> Unit): Boolean

    fun pause()

    fun resume()

    fun destroy()

}
