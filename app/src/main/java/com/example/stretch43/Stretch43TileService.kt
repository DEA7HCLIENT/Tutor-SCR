package com.example.stretch43

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

class Stretch43TileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        updateTileState(StretchController.isStretched(this))
    }

    override fun onClick() {
        super.onClick()
        val newState = !StretchController.isStretched(this)
        val ok = if (newState) StretchController.enable(this) else StretchController.disable()
        if (ok) {
            StretchController.setStretched(this, newState)
            updateTileState(newState)
        }
    }

    private fun updateTileState(active: Boolean) {
        qsTile?.apply {
            state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            label = if (active) "Растяг 4:3 ✓" else "Растяг 4:3"
            updateTile()
        }
    }
}
