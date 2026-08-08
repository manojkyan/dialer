package com.smartdialer.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            // No persistent alarms scheduled by default; PhoneStateReceiver picks up
            // call state changes as soon as the OS delivers them post-boot. Hook any
            // WorkManager periodic reminder jobs here if you add scheduled digests.
        }
    }
}
