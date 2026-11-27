package com.stringsAttached.flashlight.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.stringsAttached.flashlight.controller.FlashlightController

class TorchToggleReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == TorchService.ACTION_TOGGLE_TORCH || intent?.action == "TOGGLE_TORCH") {
            FlashlightController.toggleTorch(context)
        }
    }
}
