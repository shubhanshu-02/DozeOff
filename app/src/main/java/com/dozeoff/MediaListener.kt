package com.dozeoff

import android.content.ComponentName
import android.content.Context
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import android.service.notification.NotificationListenerService

/** Notification access is what Android requires before an app may control other apps' media. */
class MediaListener : NotificationListenerService() {
    override fun onListenerConnected() = MainActivity.comeBack(this)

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
            val sessions = sessions(context, packageName)
            sessions.forEach { it.transportControls.pause() }
            return sessions.size
        }

        /** Most players also shut down their background service when told to stop. */
        fun stop(context: Context, packageName: String) =
            sessions(context, packageName).forEach { it.transportControls.stop() }

        fun isPlaying(context: Context, packageName: String) =
            sessions(context, packageName).any { it.playbackState?.state == PlaybackState.STATE_PLAYING }

        private fun sessions(context: Context, packageName: String?) =
            context.getSystemService(MediaSessionManager::class.java)
                .getActiveSessions(ComponentName(context, MediaListener::class.java))
                .filter { packageName == null || it.packageName == packageName }
    }
}
