package com.arupakaman.kohi.services

import android.content.ComponentName
import android.content.Context
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.os.bundleOf
import com.arupakaman.kohi.KohiApp
import com.arupakaman.kohi.kohiApp
import com.arupakaman.kohi.utils.setFirebaseAnalyticsLogEvent

class KohiTileService : TileService() {

    override fun onClick() {
        val controller = kohiApp.controller
        val wasOn = controller.isOn.value
        controller.toggle()
        setFirebaseAnalyticsLogEvent(KohiApp.EVENT_KOHI, bundleOf("Kohi_Toggle_Tile" to "is_on_$wasOn"))
    }

    override fun onStartListening() {
        super.onStartListening()
        updateTile()
    }

    override fun onTileAdded() {
        super.onTileAdded()
        updateTile()
    }

    private fun updateTile() {
        val tile = qsTile ?: return
        tile.state = if (kohiApp.controller.isOn.value) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }

    companion object {
        /** Makes the system call [onStartListening], which refreshes the tile. */
        fun requestTileStateUpdate(context: Context) =
            requestListeningState(context, ComponentName(context, KohiTileService::class.java))
    }
}
