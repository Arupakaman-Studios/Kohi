package com.arupakaman.kohi.uiModules.home

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.arupakaman.kohi.BuildConfig
import com.arupakaman.kohi.KohiApp
import com.arupakaman.kohi.R
import com.arupakaman.kohi.ads.HomeAds
import com.arupakaman.kohi.ads.InterstitialPolicy
import com.arupakaman.kohi.ads.createHomeAds
import com.arupakaman.kohi.databinding.ActivityHomeBinding
import com.arupakaman.kohi.kohiApp
import com.arupakaman.kohi.services.ScreenTimeout
import com.arupakaman.kohi.uiModules.base.BaseAppCompatActivity
import com.arupakaman.kohi.uiModules.gotoAboutScreen
import com.arupakaman.kohi.uiModules.gotoSettingsScreen
import com.arupakaman.kohi.uiModules.openProVersion
import com.arupakaman.kohi.utils.AppLanguage
import com.arupakaman.kohi.utils.GooglePlayUtils
import com.arupakaman.kohi.utils.invoke
import com.arupakaman.kohi.utils.setFirebaseAnalyticsLogEvent
import com.arupakaman.kohi.utils.setSafeOnClickListener
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class ActivityHome : BaseAppCompatActivity() {

    companion object{
        private const val EXTRA_KOHI_TRIGGER = "kohi_trigger"

        fun getIntent(mContext: Context, kohiTrigger: Boolean) = Intent(mContext, ActivityHome::class.java).apply {
            putExtra(EXTRA_KOHI_TRIGGER, kohiTrigger)
        }
    }

    private val mBinding by lazy { ActivityHomeBinding.inflate(layoutInflater) }

    private val mController by lazy { kohiApp.controller }
    private val mStore by lazy { kohiApp.store }

    private lateinit var mHomeAds: HomeAds

    private var mDialog: AlertDialog? = null
    private var isPermissionRequested = false

    private var clickCount = 0

    // Kohi works without this permission; only its "tap to turn off" notification is hidden.
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(mBinding.root)
        applySystemBarInsets(mBinding.root)

        mHomeAds = createHomeAds(this)

        mBinding{

            btnKohiToggle.setSafeOnClickListener {
                val adDue = InterstitialPolicy.isAdDue(clickCount)
                val toggled = toggleKohi()

                if (BuildConfig.isAdsOn && toggled) {
                    // Skipped when no ad is ready; the count stays due, so the next toggle tries again.
                    if (adDue && mHomeAds.showInterstitial()) {
                        kohiApp.scope.launch { mStore.updateClickCount { 0 } }
                    }
                    else countClick()
                }
            }

            btnSettings.setSafeOnClickListener {
                countClick()
                gotoSettingsScreen()
                setFirebaseAnalyticsLogEvent(KohiApp.EVENT_KOHI, bundleOf("Go_To_Nav" to "Settings"))
            }

            btnAbout.setSafeOnClickListener {
                countClick()
                gotoAboutScreen()
                setFirebaseAnalyticsLogEvent(KohiApp.EVENT_KOHI, bundleOf("Go_To_Nav" to "About"))
            }

            btnGetPro.setSafeOnClickListener {
                openProVersion()
            }
            btnGetPro.isVisible = BuildConfig.isAdsOn

            mHomeAds.load(adContainer)

            lifecycleScope.launch {
                mStore.takeLegacyLanguage()?.let(AppLanguage::applyLegacy)
            }
            lifecycleScope.launch {
                repeatOnLifecycle(Lifecycle.State.STARTED) {
                    launch { mStore.state.collect { clickCount = it.clickCount } }
                    launch { mController.isOn.collect { updateToggleBtn(it) } }
                    mController.resumeIfInterrupted()
                }
            }

            if (savedInstanceState == null && intent.getBooleanExtra(EXTRA_KOHI_TRIGGER, false))
                toggleKohi()

            GooglePlayUtils(this@ActivityHome).checkUpdate()

        }

    }

    override fun onResume() {
        super.onResume()
        if (isPermissionRequested){
            toggleKohi()
        }
    }

    override fun onDestroy() {
        mDialog?.let {
            if (it.isShowing){
                it.dismiss()
            }
        }

        mDialog = null
        mHomeAds.destroy()
        super.onDestroy()
    }

    private fun ActivityHomeBinding.updateToggleBtn(isRunning: Boolean){
        btnKohiToggle.setBackgroundResource(if (isRunning) R.drawable.bg_circle_primary else R.color.colorTransparent)
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun countClick() {
        if (BuildConfig.isAdsOn) kohiApp.scope.launch { mStore.updateClickCount(InterstitialPolicy::afterClick) }
    }

    /** Returns false when Kohi could not be toggled because a permission is missing. */
    private fun toggleKohi(): Boolean {
        isPermissionRequested = false
        fun startKohiService(){
            if (!mController.isOn.value) requestNotificationPermission()
            mController.toggle()
        }

        if (ScreenTimeout.canChange(this)) {
            startKohiService()
            return true
        }
        mDialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.title_permission_required)
            .setMessage(R.string.desc_write_settings_permission)
            .setCancelable(false)
            .setPositiveButton(R.string.action_grant){ dialog, _ ->
                val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS)
                    .setData(Uri.parse("package:$packageName"))
                    .addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY)
                    .addFlags(Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS)

                startActivity(intent)
                dialog.dismiss()
                mDialog = null
                isPermissionRequested = true
            }.create()

        mDialog?.show()
        return false
    }

}