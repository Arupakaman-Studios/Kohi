package com.arupakaman.kohi.ads

import com.google.android.ump.ConsentInformation.ConsentStatus
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyticsConsentTest {

    private val google = "0".repeat(754) + "1"

    private fun allowed(status: Int, gdpr: Boolean = true, purposes: String = "", vendors: String = "") =
        isAnalyticsAllowed(status, gdpr, purposes, vendors)

    @Test
    fun `off until consent is known`() {
        assertFalse(allowed(ConsentStatus.UNKNOWN, gdpr = false))
        assertFalse(allowed(ConsentStatus.REQUIRED, purposes = "1", vendors = google))
    }

    @Test
    fun `on where consent is not required`() = assertTrue(allowed(ConsentStatus.NOT_REQUIRED, gdpr = false))

    @Test
    fun `an answered form only counts when the answer is yes`() {
        assertTrue(allowed(ConsentStatus.OBTAINED, purposes = "1111111111", vendors = google))
        assertFalse(allowed(ConsentStatus.OBTAINED, purposes = "0000000000", vendors = "0".repeat(755)))
        assertFalse(allowed(ConsentStatus.OBTAINED, purposes = "0111111111", vendors = google))
        assertFalse(allowed(ConsentStatus.OBTAINED, purposes = "1", vendors = "1"))
        assertFalse(allowed(ConsentStatus.OBTAINED))
    }

}
