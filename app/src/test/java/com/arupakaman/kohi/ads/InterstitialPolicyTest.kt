package com.arupakaman.kohi.ads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InterstitialPolicyTest {

    @Test
    fun `ad is due only once enough clicks are counted`() {
        var count = 0
        repeat(InterstitialPolicy.CLICKS_BEFORE_AD) {
            assertFalse(InterstitialPolicy.isAdDue(count))
            count = InterstitialPolicy.afterClick(count)
        }
        assertTrue(InterstitialPolicy.isAdDue(count))
    }

    @Test
    fun `count stops growing while an ad is due`() {
        assertEquals(
            InterstitialPolicy.CLICKS_BEFORE_AD,
            InterstitialPolicy.afterClick(InterstitialPolicy.CLICKS_BEFORE_AD)
        )
    }

}
