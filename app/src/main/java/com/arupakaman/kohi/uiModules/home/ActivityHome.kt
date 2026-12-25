package com.arupakaman.kohi.uiModules.home

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.core.os.bundleOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.arupakaman.kohi.BuildConfig
import com.arupakaman.kohi.KohiApp
import com.arupakaman.kohi.ads.HomeAds
import com.arupakaman.kohi.ads.InterstitialPolicy
import com.arupakaman.kohi.ads.createHomeAds
import com.arupakaman.kohi.data.KohiSettings
import com.arupakaman.kohi.kohiApp
import com.arupakaman.kohi.services.ScreenTimeout
import com.arupakaman.kohi.uiModules.about.AboutScreen
import com.arupakaman.kohi.uiModules.openProVersion
import com.arupakaman.kohi.uiModules.settings.SettingsScreen
import com.arupakaman.kohi.uiModules.theme.KohiTheme
import com.arupakaman.kohi.utils.AppLanguage
import com.arupakaman.kohi.utils.GooglePlayUtils
import com.arupakaman.kohi.utils.setFirebaseAnalyticsLogEvent
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
private data object HomeKey : NavKey

@Serializable
private data object SettingsKey : NavKey

@Serializable
private data object AboutKey : NavKey

/**
 * The app's only visible activity.
 *
 * Do not rename or move this class: launcher icons users placed on their home screen point to it.
 */
class ActivityHome : AppCompatActivity() {

    companion object{
        private const val EXTRA_KOHI_TRIGGER = "kohi_trigger"
        private const val STATE_WRITE_SETTINGS_DIALOG = "write_settings_dialog"

        fun getIntent(context: Context, kohiTrigger: Boolean) =
            Intent(context, ActivityHome::class.java).putExtra(EXTRA_KOHI_TRIGGER, kohiTrigger)
    }

    private lateinit var homeAds: HomeAds
    private lateinit var bannerContainer: FrameLayout

    private var clickCount = 0
    private var showWriteSettingsDialog by mutableStateOf(false)

    // Kohi works without this permission; only its "tap to turn off" notification is hidden.
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private val writeSettingsLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (ScreenTimeout.canChange(this)) toggleKohi()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        val transparent = SystemBarStyle.auto(Color.Transparent.toArgb(), Color.Transparent.toArgb())
        enableEdgeToEdge(transparent, transparent)
        super.onCreate(savedInstanceState)
        showWriteSettingsDialog = savedInstanceState?.getBoolean(STATE_WRITE_SETTINGS_DIALOG) == true

        bannerContainer = FrameLayout(this)
        homeAds = createHomeAds(this).apply { load(bannerContainer) }

        setContent {
            val settings by kohiApp.store.settings.collectAsStateWithLifecycle(initialValue = null)
            KohiTheme {
                // Nothing is drawn until the saved theme is known, so it never flashes the wrong one.
                settings?.let { KohiNavigation(it) }
                if (showWriteSettingsDialog) {
                    WriteSettingsDialog(
                        onGrant = {
                            showWriteSettingsDialog = false
                            writeSettingsLauncher.launch(
                                Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, "package:$packageName".toUri())
                            )
                        },
                        onDismiss = { showWriteSettingsDialog = false }
                    )
                }
            }
        }

        lifecycleScope.launch {
            kohiApp.store.takeLegacyLanguage()?.let(AppLanguage::applyLegacy)
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { kohiApp.controller.resumeIfInterrupted() }
                kohiApp.store.state.collect { clickCount = it.clickCount }
            }
        }

        if (savedInstanceState == null) {
            if (intent.getBooleanExtra(EXTRA_KOHI_TRIGGER, false)) toggleKohi()
            GooglePlayUtils(this).checkUpdate()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_WRITE_SETTINGS_DIALOG, showWriteSettingsDialog)
    }

    override fun onResume() {
        super.onResume()
        homeAds.resume()
    }

    override fun onPause() {
        homeAds.pause()
        super.onPause()
    }

    override fun onDestroy() {
        homeAds.destroy()
        super.onDestroy()
    }

    @Composable
    private fun KohiNavigation(settings: KohiSettings) {
        val backStack = rememberNavBackStack(HomeKey)
        val goBack: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }

        NavDisplay(
            backStack = backStack,
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .safeDrawingPadding(),
            onBack = goBack,
            entryProvider = entryProvider {
                entry<HomeKey> {
                    val isOn by kohiApp.controller.isOn.collectAsStateWithLifecycle()
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        HomeScreen(
                            isOn = isOn,
                            showProButton = BuildConfig.isAdsOn,
                            onToggle = ::onToggleClick,
                            onOpenSettings = dropUnlessResumed {
                                onNavigate("Settings")
                                backStack.add(SettingsKey)
                            },
                            onOpenAbout = dropUnlessResumed {
                                onNavigate("About")
                                backStack.add(AboutKey)
                            },
                            onGetPro = ::openProVersion,
                            modifier = Modifier.weight(1f)
                        )
                        if (BuildConfig.isAdsOn) Banner()
                    }
                }
                entry<SettingsKey> { SettingsScreen(settings, dropUnlessResumed(block = goBack)) }
                entry<AboutKey> { AboutScreen(dropUnlessResumed(block = goBack)) }
            }
        )
    }

    /** One banner for the activity's lifetime, so coming back to the home screen does not load another. */
    @Composable
    private fun Banner() {
        AndroidView(factory = {
            bannerContainer.apply { (parent as? ViewGroup)?.removeView(this) }
        })
    }

    private fun onNavigate(screen: String) {
        countClick()
        setFirebaseAnalyticsLogEvent(KohiApp.EVENT_KOHI, bundleOf("Go_To_Nav" to screen))
    }

    private fun onToggleClick() {
        val adDue = InterstitialPolicy.isAdDue(clickCount)
        if (!toggleKohi() || !BuildConfig.isAdsOn) return
        // The count only restarts once an ad is on screen. Until then it stays due, so the next toggle tries again.
        val isShowing = adDue && homeAds.showInterstitial(
            onShown = { kohiApp.scope.launch { kohiApp.store.updateClickCount { 0 } } }
        )
        if (!isShowing) countClick()
    }

    private fun countClick() {
        if (BuildConfig.isAdsOn) kohiApp.scope.launch { kohiApp.store.updateClickCount(InterstitialPolicy::afterClick) }
    }

    /** Returns false when Kohi could not be toggled because a permission is missing. */
    private fun toggleKohi(): Boolean {
        if (!ScreenTimeout.canChange(this)) {
            showWriteSettingsDialog = true
            return false
        }
        val controller = kohiApp.controller
        if (!controller.isOn.value) requestNotificationPermission()
        controller.toggle()
        return true
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

}
