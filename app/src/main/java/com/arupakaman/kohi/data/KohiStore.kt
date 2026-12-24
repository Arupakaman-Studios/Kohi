package com.arupakaman.kohi.data

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** What the user chose. Backed up and moved to new devices. */
data class KohiSettings(
    val restoreOnBoot: Boolean = false,
    val stopOnLock: Boolean = false,
    val stopOnLowBattery: Boolean = true,
    /** Unfinished feature, see BroadcastReceiverScreenUnlock. */
    val restoreOnUnlock: Boolean = false,
    val themeMode: Int = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
)

/** What is true on this device right now. Never backed up. */
data class KohiState(
    /** Kohi was turned on and not turned off since, even if its process died in between. */
    val isOn: Boolean = false,
    /** The user's own screen timeout while Kohi is on, or 0 when there is none to put back. */
    val originalTimeout: Int = 0,
    val clickCount: Int = 0,
    /** Unfinished feature, see BroadcastReceiverScreenUnlock. */
    val wasOnAtLock: Boolean = false
)

class KohiStore(
    private val settingsStore: DataStore<Preferences>,
    private val stateStore: DataStore<Preferences>
) {

    constructor(context: Context) : this(context.settingsDataStore, context.stateDataStore)

    val settings: Flow<KohiSettings> = settingsStore.data.map {
        val defaults = KohiSettings()
        KohiSettings(
            restoreOnBoot = it[RESTORE_ON_BOOT] ?: defaults.restoreOnBoot,
            stopOnLock = it[STOP_ON_LOCK] ?: defaults.stopOnLock,
            stopOnLowBattery = it[STOP_ON_LOW_BATTERY] ?: defaults.stopOnLowBattery,
            restoreOnUnlock = it[RESTORE_ON_UNLOCK] ?: defaults.restoreOnUnlock,
            themeMode = it[THEME_MODE] ?: defaults.themeMode
        )
    }.distinctUntilChanged()

    val state: Flow<KohiState> = stateStore.data.map {
        val defaults = KohiState()
        KohiState(
            isOn = it[IS_ON] ?: defaults.isOn,
            originalTimeout = it[ORIGINAL_TIMEOUT] ?: defaults.originalTimeout,
            clickCount = it[CLICK_COUNT] ?: defaults.clickCount,
            wasOnAtLock = it[WAS_ON_AT_LOCK] ?: defaults.wasOnAtLock
        )
    }.distinctUntilChanged()

    suspend fun setRestoreOnBoot(value: Boolean) = settingsStore.set(RESTORE_ON_BOOT, value)

    suspend fun setStopOnLock(value: Boolean) = settingsStore.set(STOP_ON_LOCK, value)

    suspend fun setStopOnLowBattery(value: Boolean) = settingsStore.set(STOP_ON_LOW_BATTERY, value)

    suspend fun setRestoreOnUnlock(value: Boolean) = settingsStore.set(RESTORE_ON_UNLOCK, value)

    suspend fun setThemeMode(value: Int) = settingsStore.set(THEME_MODE, value)

    suspend fun setOn(originalTimeout: Int) {
        stateStore.edit {
            it[IS_ON] = true
            it[ORIGINAL_TIMEOUT] = originalTimeout
        }
    }

    suspend fun setOff() {
        stateStore.edit {
            it[IS_ON] = false
            it[ORIGINAL_TIMEOUT] = 0
        }
    }

    suspend fun setWasOnAtLock(value: Boolean) = stateStore.set(WAS_ON_AT_LOCK, value)

    suspend fun updateClickCount(transform: (Int) -> Int) {
        stateStore.edit { it[CLICK_COUNT] = transform(it[CLICK_COUNT] ?: 0) }
    }

    /** Returns the language chosen in version 1.0.6 or older the first time it is called, then null. */
    suspend fun takeLegacyLanguage(): String? {
        val code = stateStore.data.first()[LEGACY_LANGUAGE_CODE] ?: return null
        stateStore.edit {
            it.remove(LEGACY_LANGUAGE_CODE)
            it.remove(LEGACY_LANGUAGE_NAME)
        }
        return code
    }

    private suspend fun <T> DataStore<Preferences>.set(key: Preferences.Key<T>, value: T) {
        edit { it[key] = value }
    }

    companion object {
        // Key names match the SharedPreferences file used up to version 1.0.6, which is migrated.
        const val LEGACY_PREFERENCES = "KohiSharedPrefs"

        private val RESTORE_ON_BOOT = booleanPreferencesKey("restoreOnBoot")
        private val STOP_ON_LOCK = booleanPreferencesKey("stopOnLock")
        private val STOP_ON_LOW_BATTERY = booleanPreferencesKey("stopOnLowBattery")
        private val RESTORE_ON_UNLOCK = booleanPreferencesKey("restoreOnUnlock")
        private val THEME_MODE = intPreferencesKey("selectedThemeMode")

        private val IS_ON = booleanPreferencesKey("isForegroundServiceRunning")
        private val ORIGINAL_TIMEOUT = intPreferencesKey("origTimeout")
        private val CLICK_COUNT = intPreferencesKey("toggleClickCount")
        private val WAS_ON_AT_LOCK = booleanPreferencesKey("wasForegroundServiceRunningOnLock")
        private val LEGACY_LANGUAGE_CODE = stringPreferencesKey("selectedLanguageCode")
        private val LEGACY_LANGUAGE_NAME = stringPreferencesKey("selectedLanguageName")

        fun settingsMigrations(context: Context) = migrations(
            context, RESTORE_ON_BOOT, STOP_ON_LOCK, STOP_ON_LOW_BATTERY, RESTORE_ON_UNLOCK, THEME_MODE
        )

        fun stateMigrations(context: Context) = migrations(
            context, IS_ON, ORIGINAL_TIMEOUT, CLICK_COUNT, WAS_ON_AT_LOCK, LEGACY_LANGUAGE_CODE, LEGACY_LANGUAGE_NAME
        )

        private fun migrations(
            context: Context, vararg keys: Preferences.Key<*>
        ): List<DataMigration<Preferences>> = listOf(
            SharedPreferencesMigration(context, LEGACY_PREFERENCES, keys.map { it.name }.toSet())
        )
    }

}

// The settings file name is also used in the backup rules.
private val Context.settingsDataStore by preferencesDataStore(
    name = "kohi_settings", produceMigrations = KohiStore::settingsMigrations
)

private val Context.stateDataStore by preferencesDataStore(
    name = "kohi_state", produceMigrations = KohiStore::stateMigrations
)
