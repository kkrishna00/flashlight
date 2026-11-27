package com.stringsAttached.flashlight.services

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.stringsAttached.flashlight.controller.FlashlightController
import com.stringsAttached.flashlight.controller.TorchMode

class TorchTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        updateTileState()
    }

    override fun onClick() {
        super.onClick()
        FlashlightController.toggleTorch(applicationContext)
        updateTileState()
    }

    private fun updateTileState() {
        val tile = qsTile ?: return
        val state = FlashlightController.state.value
        val isTorchOn = state.isTorchOn

        tile.state = if (isTorchOn) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = "Flashlight"
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            tile.subtitle = if (isTorchOn) {
                when (state.mode) {
                    TorchMode.TORCH -> "ON"
                    TorchMode.STROBE -> "Strobe ${state.strobeFrequencyHz}Hz"
                    TorchMode.SOS -> "SOS"
                    TorchMode.SCREEN -> "Screen Light"
                }
            } else {
                "OFF"
            }
        }
        tile.updateTile()
    }
}
