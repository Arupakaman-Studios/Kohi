package com.arupakaman.kohi.ads

import android.content.Context
import com.google.android.ump.ConsentInformation.ConsentStatus
import com.google.android.ump.UserMessagingPlatform
import com.google.firebase.analytics.FirebaseAnalytics

/**
 * Turns Analytics on or off to match the user's choice in the consent form. The manifest keeps it off until
 * this has run once; Analytics remembers the setting after that.
 */
internal fun applyAnalyticsConsent(context: Context) {
    // The consent form stores its answers here, under names set by the IAB TCF standard.
    val answers = context.getSharedPreferences("${context.packageName}_preferences", Context.MODE_PRIVATE)
    val isAllowed = isAnalyticsAllowed(
        consentStatus = UserMessagingPlatform.getConsentInformation(context).consentStatus,
        gdprApplies = answers.getInt("IABTCF_gdprApplies", 0) == 1,
        purposeConsents = answers.getString("IABTCF_PurposeConsents", null).orEmpty(),
        vendorConsents = answers.getString("IABTCF_VendorConsents", null).orEmpty()
    )
    FirebaseAnalytics.getInstance(context).setAnalyticsCollectionEnabled(isAllowed)
}

/**
 * OBTAINED only means that the form was answered, and the answer can be no. So where GDPR applies, the user
 * must also have accepted storage on the device (purpose 1) and Google (vendor 755).
 */
internal fun isAnalyticsAllowed(
    @ConsentStatus consentStatus: Int,
    gdprApplies: Boolean,
    purposeConsents: String,
    vendorConsents: String
): Boolean = when (consentStatus) {
    ConsentStatus.NOT_REQUIRED -> true
    ConsentStatus.OBTAINED -> !gdprApplies || (purposeConsents.accepts(1) && vendorConsents.accepts(755))
    else -> false
}

/** The answers are a string of 0s and 1s, counted from 1. */
private fun String.accepts(number: Int) = getOrNull(number - 1) == '1'
