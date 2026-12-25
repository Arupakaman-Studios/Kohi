package com.arupakaman.kohi.uiModules.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.arupakaman.kohi.R
import com.arupakaman.kohi.uiModules.common.ActionIcon
import com.arupakaman.kohi.uiModules.common.BodyText
import com.arupakaman.kohi.uiModules.common.KohiLogo
import com.arupakaman.kohi.uiModules.common.ProButton
import com.arupakaman.kohi.uiModules.common.ScreenColumn
import com.arupakaman.kohi.uiModules.theme.KohiTheme

@Composable
fun HomeScreen(
    isOn: Boolean,
    showProButton: Boolean,
    onToggle: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onGetPro: () -> Unit,
    modifier: Modifier = Modifier
) {
    ScreenColumn(modifier) {
        KohiLogo()
        BodyText(R.string.msg_home_one, Modifier.padding(top = 15.dp))
        BodyText(R.string.msg_home_two, Modifier.padding(top = 2.dp))
        Row(
            Modifier.fillMaxWidth().padding(top = 30.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            ActionIcon(R.drawable.ic_settings, R.string.cont_desc_settings_button, onOpenSettings)
            PowerButton(isOn, onToggle)
            ActionIcon(R.drawable.ic_info, R.string.cont_desc_about_button, onOpenAbout)
        }
        if (showProButton) {
            ProButton(R.string.action_get_pro, onGetPro, Modifier.padding(top = 40.dp))
        }
    }
}

@Composable
private fun PowerButton(isOn: Boolean, onToggle: () -> Unit) {
    Icon(
        painterResource(R.drawable.ic_power),
        contentDescription = stringResource(R.string.cont_desc_kohi_toggle_button),
        modifier = Modifier
            .clip(CircleShape)
            .background(if (isOn) MaterialTheme.colorScheme.outline else Color.Transparent)
            .toggleable(value = isOn, role = Role.Switch, onValueChange = { onToggle() })
            .padding(10.dp)
            .size(55.dp),
        tint = MaterialTheme.colorScheme.secondary
    )
}

@Composable
fun WriteSettingsDialog(onGrant: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.title_permission_required)) },
        text = { Text(stringResource(R.string.desc_write_settings_permission)) },
        textContentColor = MaterialTheme.colorScheme.onSurface,
        confirmButton = { DialogButton(R.string.action_grant, onGrant) },
        dismissButton = { DialogButton(R.string.action_cancel, onDismiss) }
    )
}

@Composable
fun DialogButton(text: Int, onClick: () -> Unit) {
    TextButton(onClick) { Text(stringResource(text), color = MaterialTheme.colorScheme.onSurface) }
}

@PreviewLightDark
@Composable
private fun HomeScreenPreview() = KohiTheme {
    HomeScreen(
        isOn = true, showProButton = true, onToggle = {}, onOpenSettings = {}, onOpenAbout = {}, onGetPro = {},
        modifier = Modifier.background(MaterialTheme.colorScheme.background)
    )
}
