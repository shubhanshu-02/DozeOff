package com.dozeoff

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.provider.Settings

data class AppEntry(val label: String, val packageName: String) {
    override fun toString() = label
}

object Apps {
    fun launchable(context: Context): List<AppEntry> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .map { AppEntry(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
            .filterNot { it.packageName == context.packageName }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    /** Apps that offer playback controls to the system, which is how music and video apps work. */
    fun mediaPackages(context: Context): Set<String> =
        context.packageManager
            .queryIntentServices(Intent("android.media.browse.MediaBrowserService"), 0)
            .map { it.serviceInfo.packageName }
            .toSet()

    /**
     * Apps that must never be force-stopped. Force-stopping cancels an app's alarms,
     * so clock and alarm apps are on the list.
     */
    fun protectedPackages(context: Context): Set<String> {
        val pm = context.packageManager
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val handlers = (pm.queryIntentActivities(home, 0) +
            pm.queryIntentActivities(Intent(AlarmClock.ACTION_SET_ALARM), 0))
            .map { it.activityInfo.packageName }
        val keyboard = Settings.Secure.getString(
            context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD
        )?.substringBefore('/')
        val nextAlarmOwner = context.getSystemService(AlarmManager::class.java)
            .nextAlarmClock?.showIntent?.creatorPackage
        return handlers.toSet() + listOfNotNull(keyboard, nextAlarmOwner) + setOf(
            context.packageName, "android", "com.android.systemui", "com.android.settings",
            "com.android.phone",
        )
    }
}
