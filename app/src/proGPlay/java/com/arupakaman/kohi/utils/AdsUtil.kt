package com.arupakaman.kohi.utils

import android.app.Activity
import android.util.Log
import android.view.View

class AdsUtil(private val mActivity: Activity) {

    fun loadBannerAd(adView: View){
        Log.d("Nothing", "${mActivity.hashCode()} ${adView.hashCode()}")
    }

    fun preloadInterstitialAd(adUnitId: String) = Unit

    fun showInterstitialAd(): Boolean = false

    fun destroyBannerAd(adView: View){
        Log.d("Nothing", "${adView.hashCode()}")
    }

}