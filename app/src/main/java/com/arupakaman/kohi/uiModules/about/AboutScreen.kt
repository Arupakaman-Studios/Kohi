package com.arupakaman.kohi.uiModules.about

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.os.bundleOf
import com.arupakaman.kohi.BuildConfig
import com.arupakaman.kohi.KohiApp
import com.arupakaman.kohi.R
import com.arupakaman.kohi.ads.isAdPrivacyOptionsRequired
import com.arupakaman.kohi.ads.showAdPrivacyOptions
import com.arupakaman.kohi.uiModules.common.ActionIcon
import com.arupakaman.kohi.uiModules.common.BodyText
import com.arupakaman.kohi.uiModules.common.KohiLogo
import com.arupakaman.kohi.uiModules.common.KohiTopBar
import com.arupakaman.kohi.uiModules.common.ProButton
import com.arupakaman.kohi.uiModules.common.ScreenColumn
import com.arupakaman.kohi.uiModules.openArupakamanPlayStore
import com.arupakaman.kohi.uiModules.openContactMail
import com.arupakaman.kohi.uiModules.openProVersion
import com.arupakaman.kohi.uiModules.shareApp
import com.arupakaman.kohi.utils.GooglePlayUtils
import com.arupakaman.kohi.utils.setFirebaseAnalyticsLogEvent

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val activity = LocalActivity.current ?: return
    val showAdPrivacyOptions = remember { isAdPrivacyOptionsRequired(activity) }

    fun log(key: String, value: String) =
        activity.setFirebaseAnalyticsLogEvent(KohiApp.EVENT_KOHI, bundleOf(key to value))

    Column {
        KohiTopBar(R.string.title_about_us, onBack)
        ScreenColumn {
            KohiLogo()
            BodyText(R.string.msg_about_us, Modifier.padding(top = 15.dp))

            if (BuildConfig.isAdsOn || BuildConfig.isFDroid) {
                // The F-Droid version has no ads to remove, so it only names the paid app.
                val text = if (BuildConfig.isFDroid) R.string.kohi_pro_on_google_play else R.string.action_get_pro
                ProButton(text, {
                    activity.openProVersion()
                    log("Pro_Version", "Clicked")
                }, Modifier.padding(top = 40.dp))
            }

            Row(
                Modifier.fillMaxWidth().padding(top = 30.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                // There is no review flow without Google Play.
                if (!BuildConfig.isFDroid) {
                    ActionIcon(R.drawable.ic_rate, R.string.cont_desc_rate_app_button, {
                        GooglePlayUtils(activity).askForReview()
                        log("App_Review", "Asked")
                    })
                }
                ActionIcon(R.drawable.ic_play_store, R.string.cont_desc_more_apps_button, {
                    activity.openArupakamanPlayStore()
                    log("More_Apps", "More")
                }, size = 55.dp)
                ActionIcon(R.drawable.ic_share, R.string.cont_desc_share_button, {
                    activity.shareApp()
                    log("App_Shared", "Shared")
                })
            }

            Text(
                stringResource(R.string.title_contact_us),
                modifier = Modifier.padding(top = 40.dp).semantics { heading() },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium
            )
            Link(stringResource(R.string.email_publisher)) {
                activity.openContactMail()
                log("Contact_Dev", "Mail")
            }
            if (showAdPrivacyOptions) {
                Link(stringResource(R.string.action_ad_privacy_options)) { showAdPrivacyOptions(activity) }
            }
        }
    }
}

@Composable
private fun Link(text: String, onClick: () -> Unit) {
    Text(
        text,
        modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textDecoration = TextDecoration.Underline,
        style = MaterialTheme.typography.bodyLarge
    )
}
