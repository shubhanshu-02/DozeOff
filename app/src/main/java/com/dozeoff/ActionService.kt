package com.dozeoff

import android.app.AlarmManager
import android.app.KeyguardManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import android.view.KeyEvent
import kotlin.concurrent.thread

/** Carries out the chosen action when the timer ends, even with the screen locked. */
class ActionService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val working = Timer.notification(this, "Sleep timer", "Stopping playback…").build()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(WORKING, working, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(WORKING, working)
        }
        val wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "dozeoff:action")
        wakeLock.acquire(90_000)
        Timer.clear(this)

        thread {
            val result = try {
                perform()
            } catch (e: Exception) {
                "Could not finish: ${e.message}"
            }
            Log.i("DozeOff", "result: $result")
            Timer.manager(this).notify(
                Timer.NOTIFICATION_RESULT,
                Timer.notification(this, "Sleep timer finished", result).build(),
            )
            if (wakeLock.isHeld) wakeLock.release()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf(startId)
        }
        return START_NOT_STICKY
    }

    private fun perform(): String {
        val action = Timer.action(this)
        val app = Timer.targetApp(this)

        // Stop the sound first, so it goes quiet even if a later step fails.
        if (action == Action.PAUSE_APP) return pauseApp(checkNotNull(app) { "no app chosen" })
        pauseEverything()
        if (!action.needsPresser) return pauseReport()

        val presser = checkNotNull(ButtonPresser.running) { "DozeOff is turned off in Accessibility settings" }
        return when (action) {
            Action.CLOSE_APP -> {
                val target = checkNotNull(app) { "no app chosen" }
                check(target !in Apps.protectedPackages(this)) { "$target is protected" }
                if (needsPin()) stopApp(target) else presser.forceStop(target)
            }
            Action.CLOSE_RECENTS -> 
                if (needsPin()) "Playback paused. Recent apps can't be cleared while your phone needs its PIN."
                else presser.closeRecents()
            Action.POWER_OFF -> powerOff(presser)
            Action.PAUSE_ALL, Action.PAUSE_APP -> error("handled above")
        }
    }

    /** False for a swipe lock screen, and while Android keeps the phone unlocked in a trusted place. */
    private fun needsPin() = getSystemService(KeyguardManager::class.java).isDeviceLocked

    /** Android opens nothing behind a PIN, so ask the app itself to stop playing for good. */
    private fun stopApp(app: String): String {
        if (MediaListener.isEnabled(this)) MediaListener.stop(this, app)
        Thread.sleep(1_500)
        return if (getSystemService(AudioManager::class.java).isMusicActive) {
            "Something is still playing, and apps can't be closed while your phone needs its PIN."
        } else {
            "Playback stopped."
        }
    }

    private fun powerOff(presser: ButtonPresser): String {
        val alarmSet = getSystemService(AlarmManager::class.java).nextAlarmClock != null
        if (alarmSet && !Timer.alarmAccepted(this)) {
            return "Playback paused. Not powering off, because an alarm was set after the timer started."
        }
        return presser.powerOff()
    }

    private fun pauseApp(app: String): String {
        check(MediaListener.isEnabled(this)) { "notification access is off" }
        if (MediaListener.pause(this, app) == 0) return "That app had nothing playing."
        repeat(10) {
            Thread.sleep(500)
            if (!MediaListener.isPlaying(this, app)) return "Paused the app."
        }
        return "That app kept playing. Try \"Close one app\" for it."
    }

    private fun pauseEverything() {
        if (MediaListener.isEnabled(this)) MediaListener.pause(this, null)

        val audio = getSystemService(AudioManager::class.java)
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PAUSE))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PAUSE))

        // A permanent focus grab makes well-behaved players stop and stay stopped.
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build()
            )
            .build()
        audio.requestAudioFocus(request)
        Thread.sleep(2_000)
        audio.abandonAudioFocusRequest(request)
    }

    private fun pauseReport() =
        if (getSystemService(AudioManager::class.java).isMusicActive) {
            "Something is still playing. Try \"Close one app\" for it."
        } else {
            "Playback stopped."
        }

    private companion object {
        const val WORKING = 3
    }
}
