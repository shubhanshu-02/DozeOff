package com.dozeoff

import android.app.Activity
import android.app.KeyguardManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager

/**
 * Slides away a lock screen that needs no PIN right now. Android only accepts that request
 * from an activity, so this invisible one makes it and leaves.
 */
class UnlockActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        val done = object : KeyguardManager.KeyguardDismissCallback() {
            override fun onDismissSucceeded() = finishAndRemoveTask()
            override fun onDismissCancelled() = finishAndRemoveTask()
            override fun onDismissError() = finishAndRemoveTask()
        }
        getSystemService(KeyguardManager::class.java).requestDismissKeyguard(this, done)
    }
}
