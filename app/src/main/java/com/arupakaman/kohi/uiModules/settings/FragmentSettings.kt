package com.arupakaman.kohi.uiModules.settings

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.arupakaman.kohi.KohiApp
import com.arupakaman.kohi.R
import com.arupakaman.kohi.data.KohiStore
import com.arupakaman.kohi.databinding.FragmentSettingsBinding
import com.arupakaman.kohi.kohiApp
import com.arupakaman.kohi.uiModules.base.BaseFragment
import com.arupakaman.kohi.uiModules.invisibleActivity.ActivityInvisible
import com.arupakaman.kohi.utils.AppLanguage
import com.arupakaman.kohi.utils.invoke
import com.arupakaman.kohi.utils.setFirebaseAnalyticsLogEvent
import com.arupakaman.kohi.utils.setSafeOnClickListener
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class FragmentSettings : BaseFragment() {

    companion object{

        private val TAG by lazy { "FragmentSettings" }

        fun newInstance() = FragmentSettings()

    }

    private val mBinding by lazy { FragmentSettingsBinding.inflate(layoutInflater) }

    private var selLangPos = 0

    private var mDialog: AlertDialog? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        super.onCreateView(inflater, container, savedInstanceState)
        return mBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        mBinding{
            viewLifecycleOwner.lifecycleScope.launch {
                val settings = mActivity.kohiApp.store.settings.first()
                // Set before the listeners, so loading the screen never writes a preference.
                switchRestoreOnBoot.isChecked = settings.restoreOnBoot
                switchStopOnLock.isChecked = settings.stopOnLock
                switchDisableOnLowBattery.isChecked = settings.stopOnLowBattery
                // "Restore on unlock" is unfinished, so its row is hidden in fragment_settings.xml.
                // See BroadcastReceiverScreenUnlock for what is missing.
                switchRestoreOnUnlock.isChecked = settings.restoreOnUnlock
                setSelectedTheme(settings.themeMode)
                setViewListeners()
            }

            val isShortcutSupported = ShortcutManagerCompat.isRequestPinShortcutSupported(mActivity)
            clShortcut.isVisible = isShortcutSupported

        }
    }

    override fun onResume() {
        super.onResume()
        mBinding {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                setBatteryOptimizationView()
            } else clBatteryOptimization.isVisible = false
        }
    }

    override fun onDestroy() {
        if (mDialog?.isShowing == true){
            mDialog?.dismiss()
        }
        mDialog = null
        super.onDestroy()
    }

    @SuppressLint("SetTextI18n")
    private fun FragmentSettingsBinding.setViewListeners(){
        llSystemTheme.setSafeOnClickListener {
            updateTheme(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        }
        llLightTheme.setSafeOnClickListener {
            updateTheme(AppCompatDelegate.MODE_NIGHT_NO)
        }
        llDarkTheme.setSafeOnClickListener {
            updateTheme(AppCompatDelegate.MODE_NIGHT_YES)
        }

        switchRestoreOnBoot.setOnCheckedChangeListener { _, b ->
            save { setRestoreOnBoot(b) }
            mActivity.setFirebaseAnalyticsLogEvent(KohiApp.EVENT_KOHI, bundleOf("Setting_Restore_On_Boot" to b))
        }

        switchRestoreOnUnlock.setOnCheckedChangeListener { _, b ->
            save { setRestoreOnUnlock(b) }
            mActivity.setFirebaseAnalyticsLogEvent(KohiApp.EVENT_KOHI, bundleOf("Setting_Restore_On_Unlock" to b))
        }

        switchStopOnLock.setOnCheckedChangeListener { _, b ->
            save { setStopOnLock(b) }
            mActivity.setFirebaseAnalyticsLogEvent(KohiApp.EVENT_KOHI, bundleOf("Setting_Stop_On_Lock" to b))
        }

        switchDisableOnLowBattery.setOnCheckedChangeListener { _, b ->
            save { setStopOnLowBattery(b) }
            mActivity.setFirebaseAnalyticsLogEvent(KohiApp.EVENT_KOHI, bundleOf("Setting_Stop_On_Low_Battery" to b))
        }

        clBatteryOptimization.setSafeOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Intent().apply {
                    action = Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS
                    mActivity.startActivity(this)
                }
            }
        }

        clShortcut.setSafeOnClickListener {
            /*val isSuccess = */
            ShortcutManagerCompat.requestPinShortcut(mActivity,
                ActivityInvisible.toggleShortcut(mActivity), null)
            mActivity.setFirebaseAnalyticsLogEvent(KohiApp.EVENT_KOHI, bundleOf("App_Shortcut" to "Create"))

            // mActivity.toast(if (isSuccess) R.string.msg_shortcut_add_success else R.string.msg_shortcut_add_failed)
        }

        selLangPos = AppLanguage.selectedPosition(mActivity)

        tvLanguageDesc.text = getString(R.string.desc_current_language_colon) + " " + resources.getStringArray(R.array.arr_languages)[selLangPos]

        clLanguage.setSafeOnClickListener {
            mDialog = MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.title_select_language_colon)
                .setSingleChoiceItems(R.array.arr_languages, AppLanguage.selectedPosition(mActivity)){ _, which ->
                    //mActivity.toast("$which  ${Locale.CHINESE.language}")
                    selLangPos = which
                }
                .setPositiveButton(R.string.action_select){ dialog, _ ->
                    mActivity.setFirebaseAnalyticsLogEvent(KohiApp.EVENT_KOHI,
                        bundleOf("App_Language_Update" to resources.getStringArray(R.array.arr_languages)[selLangPos]))
                    dialog.dismiss()
                    mDialog = null
                    AppLanguage.select(mActivity, selLangPos)
                }
                .setNegativeButton(R.string.action_cancel){ dialog, _ ->
                    dialog.dismiss()
                    mDialog = null
                }.create()

            mDialog?.show()

        }

    }


    @RequiresApi(Build.VERSION_CODES.M)
    private fun FragmentSettingsBinding.setBatteryOptimizationView(){
        val pm = mActivity.getSystemService(Context.POWER_SERVICE) as PowerManager
        if (pm.isIgnoringBatteryOptimizations(mActivity.packageName)) {
            mActivity.setFirebaseAnalyticsLogEvent(KohiApp.EVENT_KOHI, bundleOf("App_Battery_Optimization" to true))
            clBatteryOptimization.isEnabled = false
            clBatteryOptimization.alpha = 0.4f
            tvDisableBatteryOptimizationTitle.text = getString(R.string.title_disabled_battery_optimization)
            tvDisableBatteryOptimizationDesc.text = ""
        }else{
            clBatteryOptimization.isEnabled = true
            clBatteryOptimization.alpha = 1f
            tvDisableBatteryOptimizationTitle.text = getString(R.string.title_disable_battery_optimization)
            tvDisableBatteryOptimizationDesc.text = getString(R.string.desc_disable_battery_optimization)
            mActivity.setFirebaseAnalyticsLogEvent(KohiApp.EVENT_KOHI, bundleOf("App_Battery_Optimization" to false))
        }
    }

    private fun FragmentSettingsBinding.setSelectedTheme(themeMode: Int){
        when(themeMode){
            AppCompatDelegate.MODE_NIGHT_NO -> {
                llSystemTheme.setBackgroundResource(R.color.colorTransparent)
                llDarkTheme.setBackgroundResource(R.color.colorTransparent)
                llLightTheme.setBackgroundResource(R.drawable.bg_rounded_rectangle_primary)
            }
            AppCompatDelegate.MODE_NIGHT_YES -> {
                llSystemTheme.setBackgroundResource(R.color.colorTransparent)
                llLightTheme.setBackgroundResource(R.color.colorTransparent)
                llDarkTheme.setBackgroundResource(R.drawable.bg_rounded_rectangle_primary)
            }
            else -> {
                llLightTheme.setBackgroundResource(R.color.colorTransparent)
                llDarkTheme.setBackgroundResource(R.color.colorTransparent)
                llSystemTheme.setBackgroundResource(R.drawable.bg_rounded_rectangle_primary)
            }
        }
    }

    /** Saved in the app's scope, so leaving the screen cannot cancel it. */
    private fun save(block: suspend KohiStore.() -> Unit) {
        val app = mActivity.kohiApp
        app.scope.launch { app.store.block() }
    }

    private fun updateTheme(themeMode: Int){
        mActivity.setFirebaseAnalyticsLogEvent(KohiApp.EVENT_KOHI, bundleOf("App_Theme_Update" to "$themeMode"))
        // KohiApp applies the theme when the stored value changes.
        save { setThemeMode(themeMode) }
        mBinding.setSelectedTheme(themeMode)
    }

}