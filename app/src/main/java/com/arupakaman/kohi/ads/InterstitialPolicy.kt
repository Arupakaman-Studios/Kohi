package com.arupakaman.kohi.ads

/** Decides when the full-screen ad is due. It is only ever shown after the Kohi on/off button. */
object InterstitialPolicy {

    const val CLICKS_BEFORE_AD = 6

    fun isAdDue(clickCount: Int): Boolean = clickCount >= CLICKS_BEFORE_AD

    fun afterClick(clickCount: Int): Int = (clickCount + 1).coerceAtMost(CLICKS_BEFORE_AD)

}
