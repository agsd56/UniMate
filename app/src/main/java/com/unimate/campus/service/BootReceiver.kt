package com.unimate.campus.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.unimate.campus.UniMateApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == "android.intent.action.QUICKBOOT_POWERON"
        ) {
            val pending = goAsync()
            val app = context.applicationContext as UniMateApp
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    app.container.alarmScheduler.rescheduleAll()
                } finally {
                    pending.finish()
                }
            }
        }
    }
}
