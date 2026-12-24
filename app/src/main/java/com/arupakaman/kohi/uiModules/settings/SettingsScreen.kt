package com.arupakaman.kohi.uiModules.settings

import android.content.Intent
import android.os.PowerManager
import android.provider.Settings
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.getSystemService
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.os.bundleOf
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.arupakaman.kohi.KohiApp
import com.arupakaman.kohi.R
import com.arupakaman.kohi.data.KohiSettings
import com.arupakaman.kohi.data.KohiStore
import com.arupakaman.kohi.kohiApp
import com.arupakaman.kohi.uiModules.common.KohiTopBar
import com.arupakaman.kohi.uiModules.common.ScreenColumn
import com.arupakaman.kohi.uiModules.home.DialogButton
import com.arupakaman.kohi.uiModules.invisibleActivity.ActivityInvisible
import com.arupakaman.kohi.uiModules.theme.Coffee
import com.arupakaman.kohi.utils.AppLanguage
import com.arupakaman.kohi.utils.setFirebaseAnalyticsLogEvent
import kotlinx.coroutines.launch

/**
 * Kept off on purpose: "Restore on unlock" is unfinished, so turning its switch on would do nothing.
 * See BroadcastReceiverScreenUnlock for what is missing.
 */
private const val SHOW_RESTORE_ON_UNLOCK = false

@Composable
fun SettingsScreen(settings: KohiSettings, onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.kohiApp

    fun log(key: String, value: Any) =
        context.setFirebaseAnalyticsLogEvent(KohiApp.EVENT_KOHI, bundleOf(key to value))

    // Saved in the app's scope, so leaving the screen cannot cancel it.
    fun save(event: String, value: Any, block: suspend KohiStore.() -> Unit) {
        app.scope.launch { app.store.block() }
        log(event, value)
    }

    Column {
        KohiTopBar(R.string.title_settings, onBack)
        ScreenColumn(horizontalAlignment = Alignment.Start) {
            SectionTitle(R.string.title_theme)
            // KohiApp applies the theme when the stored value changes.
            ThemePicker(settings.themeMode) { mode -> save("App_Theme_Update", "$mode") { setThemeMode(mode) } }

            SectionTitle(R.string.title_display_on_service)
            SwitchRow(R.string.title_restore_on_boot, R.string.desc_restore_on_boot, settings.restoreOnBoot) {
                save("Setting_Restore_On_Boot", it) { setRestoreOnBoot(it) }
            }
            SwitchRow(R.string.title_stop_on_lock, R.string.desc_stop_on_lock, settings.stopOnLock) {
                save("Setting_Stop_On_Lock", it) { setStopOnLock(it) }
            }
            if (SHOW_RESTORE_ON_UNLOCK) {
                SwitchRow(R.string.title_restore_on_unlock, R.string.desc_restore_on_unlock, settings.restoreOnUnlock) {
                    save("Setting_Restore_On_Unlock", it) { setRestoreOnUnlock(it) }
                }
            }

            SectionTitle(R.string.title_optimization)
            SwitchRow(R.string.title_disable_on_low_battery, R.string.desc_disable_on_low_battery, settings.stopOnLowBattery) {
                save("Setting_Stop_On_Low_Battery", it) { setStopOnLowBattery(it) }
            }
            BatteryOptimizationRow()

            SectionTitle(R.string.title_other)
            if (remember { ShortcutManagerCompat.isRequestPinShortcutSupported(context) }) {
                TextRow(stringResource(R.string.title_add_shortcut), stringResource(R.string.desc_add_shortcut)) {
                    ShortcutManagerCompat.requestPinShortcut(context, ActivityInvisible.toggleShortcut(context), null)
                    log("App_Shortcut", "Create")
                }
            }
            LanguageRow { log("App_Language_Update", it) }
        }
    }
}

@Composable
private fun SectionTitle(title: Int) {
    Text(
        stringResource(title),
        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp).semantics { heading() },
        color = MaterialTheme.colorScheme.onSurface,
        style = MaterialTheme.typography.titleMedium
    )
}

@Composable
private fun RowText(title: String, description: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
        if (description.isNotEmpty()) {
            Text(
                description,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun SwitchRow(title: Int, description: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(checked, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RowText(stringResource(title), stringResource(description), Modifier.weight(1f))
        Switch(
            checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                uncheckedThumbColor = Coffee,
                uncheckedTrackColor = Color.Transparent,
                uncheckedBorderColor = Coffee
            )
        )
    }
}

@Composable
private fun TextRow(title: String, description: String, enabled: Boolean = true, onClick: () -> Unit) {
    RowText(
        title,
        description,
        Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .alpha(if (enabled) 1f else 0.4f)
            .heightIn(min = 48.dp)
            .padding(horizontal = 4.dp, vertical = 8.dp)
    )
}

@Composable
private fun BatteryOptimizationRow() {
    val context = LocalContext.current
    fun isIgnored() = context.getSystemService<PowerManager>()?.isIgnoringBatteryOptimizations(context.packageName) == true

    var ignored by remember { mutableStateOf(isIgnored()) }
    LifecycleResumeEffect(Unit) {
        ignored = isIgnored()
        onPauseOrDispose { }
    }
    TextRow(
        stringResource(if (ignored) R.string.title_disabled_battery_optimization else R.string.title_disable_battery_optimization),
        if (ignored) "" else stringResource(R.string.desc_disable_battery_optimization),
        enabled = !ignored
    ) {
        // Some devices do not have this screen.
        runCatching { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
    }
}

@Composable
private fun ThemePicker(selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.SpaceEvenly) {
        ThemeOption(
            R.string.title_system, Color.White, Coffee,
            selected != AppCompatDelegate.MODE_NIGHT_NO && selected != AppCompatDelegate.MODE_NIGHT_YES
        ) { onSelect(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM) }
        ThemeOption(R.string.title_light, Color.White, Color.White, selected == AppCompatDelegate.MODE_NIGHT_NO) {
            onSelect(AppCompatDelegate.MODE_NIGHT_NO)
        }
        ThemeOption(R.string.title_dark, Coffee, Coffee, selected == AppCompatDelegate.MODE_NIGHT_YES) {
            onSelect(AppCompatDelegate.MODE_NIGHT_YES)
        }
    }
}

@Composable
private fun ThemeOption(title: Int, startColor: Color, endColor: Color, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(4.dp)
    Column(
        Modifier
            .clip(shape)
            .border(1.dp, if (selected) MaterialTheme.colorScheme.outline else Color.Transparent, shape)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 15.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.size(30.dp).clip(RoundedCornerShape(8.dp))) {
            Box(Modifier.width(15.dp).fillMaxHeight().background(startColor))
            Box(Modifier.width(15.dp).fillMaxHeight().background(endColor))
        }
        Text(
            stringResource(title),
            modifier = Modifier.padding(top = 5.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun LanguageRow(onSelected: (String) -> Unit) {
    val context = LocalContext.current
    val languages = stringArrayResource(R.array.arr_languages)
    val current = AppLanguage.selectedPosition(context)
    var showDialog by rememberSaveable { mutableStateOf(false) }

    TextRow(
        stringResource(R.string.title_change_language),
        "${stringResource(R.string.desc_current_language_colon)} ${languages[current]}"
    ) { showDialog = true }

    if (showDialog) {
        LanguageDialog(languages, current, onDismiss = { showDialog = false }) { position ->
            showDialog = false
            onSelected(languages[position])
            AppLanguage.select(context, position)
        }
    }
}

@Composable
private fun LanguageDialog(languages: Array<String>, current: Int, onDismiss: () -> Unit, onSelect: (Int) -> Unit) {
    var selected by rememberSaveable { mutableIntStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.title_select_language_colon)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).selectableGroup()) {
                languages.forEachIndexed { position, language ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .selectable(position == selected, role = Role.RadioButton) { selected = position }
                            .heightIn(min = 48.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            position == selected,
                            onClick = null,
                            colors = RadioButtonDefaults.colors(
                                selectedColor = MaterialTheme.colorScheme.onSurface,
                                unselectedColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Text(language, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        textContentColor = MaterialTheme.colorScheme.onSurface,
        confirmButton = { DialogButton(R.string.action_select) { onSelect(selected) } },
        dismissButton = { DialogButton(R.string.action_cancel, onDismiss) }
    )
}
