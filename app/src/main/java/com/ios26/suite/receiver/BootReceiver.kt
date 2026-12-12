package com.ios26.suite.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ios26.suite.service.OverlayService

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) OverlayService.ensureRunning(context)
    }
}
