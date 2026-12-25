package com.arupakaman.kohi.utils

import android.content.Context
import android.content.res.Resources
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import com.arupakaman.kohi.R

/** The in-app language. AppCompat stores it, and on Android 13+ it is also in the system settings. */
object AppLanguage {

    /** Position in `arr_languages` of the language the app is shown in. */
    fun selectedPosition(context: Context): Int {
        val current = context.resources.configuration.locales[0].language
        return codes(context).indexOf(current).coerceAtLeast(0)
    }

    fun select(context: Context, position: Int) = apply(codes(context)[position])

    /** Applies the choice made in 1.0.6 or older, which saved the device language even if none was chosen. */
    fun applyLegacy(code: String) {
        val deviceLanguage = Resources.getSystem().configuration.locales[0].language
        if (code != deviceLanguage && AppCompatDelegate.getApplicationLocales().isEmpty) apply(code)
    }

    private fun apply(code: String) =
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(code))

    private fun codes(context: Context) = context.resources.getStringArray(R.array.arr_languages_codes)

}

/** For text shown outside activities, which does not follow the app language before Android 13. */
fun Context.inAppLanguage(): Context = ContextCompat.getContextForLanguage(this)
