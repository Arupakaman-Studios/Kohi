package com.arupakaman.kohi

import android.app.Application
import android.content.Context
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.pm.ShortcutManagerCompat
import com.arupakaman.kohi.data.KohiStore
import com.arupakaman.kohi.services.KohiController
import com.arupakaman.kohi.uiModules.invisibleActivity.ActivityInvisible
import com.arupakaman.kohi.utils.subscribeToFCMTopicAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class KohiApp : Application() {

    companion object{
        const val EVENT_KOHI = "Kohi_Event"
    }

    /** For work that must outlive the screen, service or receiver that started it. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val store by lazy(LazyThreadSafetyMode.NONE) { KohiStore(this) }

    val controller by lazy(LazyThreadSafetyMode.NONE) { KohiController(this, store, scope) }

    override fun onCreate() {
        super.onCreate()

        subscribeToFCMTopicAll()

        // Set before the first activity exists, because a later change would create that activity twice.
        AppCompatDelegate.setDefaultNightMode(runBlocking { store.settings.first().themeMode })
        scope.launch {
            store.settings.map { it.themeMode }.distinctUntilChanged()
                .collect(AppCompatDelegate::setDefaultNightMode)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
            ShortcutManagerCompat.addDynamicShortcuts(this, listOf(ActivityInvisible.toggleShortcut(this)))
        }
    }

}

val Context.kohiApp: KohiApp get() = applicationContext as KohiApp
