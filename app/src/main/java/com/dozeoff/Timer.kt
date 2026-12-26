package com.dozeoff

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.provider.Settings

enum class Action(
    val label: String,
    val description: String,
    val needsPresser: Boolean,
    val needsApp: Boolean,
) {
    PAUSE_ALL("Pause everything", "Stops any music or video", false, false),
    PAUSE_APP("Pause one app", "Everything else keeps playing", false, true),
    CLOSE_APP("Close one app", "Presses Force stop for you", true, true),
    CLOSE_RECENTS("Close recent apps", "Presses Close all for you", true, false),
    POWER_OFF("Turn off phone", "Alarms may not ring", true, false),
}

/** The single sleep timer: saved settings, the system alarm and the countdown notification. */
object Timer {
    const val EXTEND_MINUTES = 10
    const val NOTIFICATION_COUNTDOWN = 1
    const val NOTIFICATION_RESULT = 2
    private const val CHANNEL = "timer"

    private fun prefs(context: Context) = context.getSharedPreferences("timer", Context.MODE_PRIVATE)

    fun minutes(context: Context) = prefs(context).getInt("minutes", 30)
    fun action(context: Context) =
        Action.entries.firstOrNull { it.name == prefs(context).getString("action", null) }
            ?: Action.PAUSE_ALL
    fun targetApp(context: Context): String? = prefs(context).getString("app", null)
    fun alarmAccepted(context: Context) = prefs(context).getBoolean("alarmAccepted", false)

    fun save(context: Context, minutes: Int, action: Action, app: String?, alarmAccepted: Boolean) =
        prefs(context).edit()
            .putInt("minutes", minutes)
            .putString("action", action.name)
            .putString("app", app)
            .putBoolean("alarmAccepted", alarmAccepted)
            .apply()

    private fun bootCount(context: Context) =
        Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)

    /** End time in epoch milliseconds, or null when no timer is running. */
    fun endsAt(context: Context): Long? {
        val end = prefs(context).getLong("endsAt", 0)
        // A reboot drops system alarms, so a timer from an earlier boot is gone.
        val sameBoot = prefs(context).getInt("boot", -1) == bootCount(context)
        return end.takeIf { sameBoot && it > System.currentTimeMillis() }
    }

    /** When the running timer was started, for drawing progress. */
    fun startedAt(context: Context) = prefs(context).getLong("startedAt", 0)

    fun start(context: Context, endsAt: Long, startedAt: Long = System.currentTimeMillis()) {
        context.getSystemService(AlarmManager::class.java).setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP, endsAt, broadcast(context, TimerReceiver.FIRE)
        )
        prefs(context).edit().putLong("endsAt", endsAt).putLong("startedAt", startedAt).putInt("boot", bootCount(context)).apply()

        val countdown = notification(context, "Sleep timer", action(context).label)
            .setOngoing(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setWhen(endsAt)
            .setShowWhen(true)
            .addAction(button(context, "+$EXTEND_MINUTES min", TimerReceiver.EXTEND))
            .addAction(button(context, "Cancel", TimerReceiver.CANCEL))
            .build()
        manager(context).apply {
            cancel(NOTIFICATION_RESULT)
            notify(NOTIFICATION_COUNTDOWN, countdown)
        }
    }

    fun extend(context: Context) {
        val end = endsAt(context) ?: return
        start(context, end + EXTEND_MINUTES * 60_000L, startedAt(context))
    }

    fun cancel(context: Context) {
        context.getSystemService(AlarmManager::class.java)
            .cancel(broadcast(context, TimerReceiver.FIRE))
        clear(context)
    }

    fun clear(context: Context) {
        prefs(context).edit().remove("endsAt").apply()
        manager(context).cancel(NOTIFICATION_COUNTDOWN)
    }

    fun notification(context: Context, title: String, text: String): Notification.Builder {
        manager(context).createNotificationChannel(
            NotificationChannel(CHANNEL, "Sleep timer", NotificationManager.IMPORTANCE_LOW)
        )
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_moon)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(open)
    }

    fun manager(context: Context): NotificationManager =
        context.getSystemService(NotificationManager::class.java)

    private fun broadcast(context: Context, action: String) = PendingIntent.getBroadcast(
        context, 0,
        Intent(context, TimerReceiver::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun button(context: Context, title: String, action: String) =
        Notification.Action.Builder(null, title, broadcast(context, action)).build()
}
