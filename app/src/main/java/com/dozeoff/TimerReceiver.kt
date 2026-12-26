package com.dozeoff

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class TimerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            FIRE -> context.startForegroundService(Intent(context, ActionService::class.java))
            EXTEND -> Timer.extend(context)
            CANCEL -> Timer.cancel(context)
        }
    }

    companion object {
        const val FIRE = "com.dozeoff.FIRE"
        const val EXTEND = "com.dozeoff.EXTEND"
        const val CANCEL = "com.dozeoff.CANCEL"
    }
}
