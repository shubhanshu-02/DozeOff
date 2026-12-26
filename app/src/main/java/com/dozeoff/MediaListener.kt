package com.dozeoff

import android.content.ComponentName
import android.content.Context
import android.media.session.MediaSessionManager
import android.provider.Settings
import android.service.notification.NotificationListenerService

/** Notification access is what Android requires before an app may control other apps' media. */
class MediaListener : NotificationListenerService() {
    companion object {
        fun isEnabled(context: Context): Boolean {
            val mine = ComponentName(context, MediaListener::class.java)
            return Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
                .orEmpty()
                .split(':')
                .any { ComponentName.unflattenFromString(it) == mine }
        }

        /** Pauses matching media sessions and returns how many were found. */
        fun pause(context: Context, packageName: String?): Int {
            val sessions = context.getSystemService(MediaSessionManager::class.java)
                .getActiveSessions(ComponentName(context, MediaListener::class.java))
                .filter { packageName == null || it.packageName == packageName }
            sessions.forEach { it.transportControls.pause() }
            return sessions.size
        }
    }
}
