package com.example.warootscheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val now = System.currentTimeMillis()
        MessageStore.getAll(context)
            .filter { it.status == "PENDING" && it.triggerAtMillis > now }
            .forEach { AlarmScheduler.schedule(context, it) }
    }
}
