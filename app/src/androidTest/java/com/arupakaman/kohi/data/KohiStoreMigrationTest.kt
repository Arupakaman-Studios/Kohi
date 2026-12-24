package com.arupakaman.kohi.data

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KohiStoreMigrationTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @get:Rule
    val folder = TemporaryFolder(context.cacheDir)

    @Test
    fun keepsEverythingSavedByVersion106() {
        runBlocking {
            context.getSharedPreferences(KohiStore.LEGACY_PREFERENCES, Context.MODE_PRIVATE).edit()
                .putBoolean("restoreOnBoot", true)
                .putBoolean("stopOnLock", true)
                .putBoolean("stopOnLowBattery", false)
                .putInt("selectedThemeMode", AppCompatDelegate.MODE_NIGHT_YES)
                .putBoolean("isForegroundServiceRunning", true)
                .putInt("origTimeout", 30_000)
                .putInt("toggleClickCount", 4)
                .putString("selectedLanguageCode", "fr")
                .putString("selectedLanguageName", "Français")
                .commit()

            val store = KohiStore(
                PreferenceDataStoreFactory.create(migrations = KohiStore.settingsMigrations(context)) {
                    folder.root.resolve("settings.preferences_pb")
                },
                PreferenceDataStoreFactory.create(migrations = KohiStore.stateMigrations(context)) {
                    folder.root.resolve("state.preferences_pb")
                }
            )

            assertEquals(
                KohiSettings(
                    restoreOnBoot = true,
                    stopOnLock = true,
                    stopOnLowBattery = false,
                    themeMode = AppCompatDelegate.MODE_NIGHT_YES
                ),
                store.settings.first()
            )
            assertEquals(KohiState(isOn = true, originalTimeout = 30_000, clickCount = 4), store.state.first())
            assertEquals("fr", store.takeLegacyLanguage())
            assertNull(store.takeLegacyLanguage())
        }
    }

}
