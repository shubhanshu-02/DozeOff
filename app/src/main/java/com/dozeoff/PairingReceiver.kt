package com.dozeoff

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.muntashirakon.adb.android.AdbMdns
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/**
 * Takes the pairing code from a notification reply. Android closes its pairing box if you
 * switch apps, so the code cannot be typed into our own screen.
 */
class PairingReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val code = RemoteInput.getResultsFromIntent(intent)?.getCharSequence(CODE)
            ?.toString()?.trim() ?: return
        show(context, Timer.notification(context, TITLE, "Pairing…"))

        val pending = goAsync()
        thread {
            try {
                pair(context, code)
            } catch (e: Exception) {
                ask(context, "Pairing failed (${e.message}). Keep the pairing box open and try the code again.")
            } finally {
                pending.finish()
            }
        }
    }

    private fun pair(context: Context, code: String) {
        val adb = AdbManager.get(context)
        check(adb.pair("127.0.0.1", pairingPort(context), code)) { "code rejected" }
        Shell.setPaired(context)

        val message = try {
            Shell.connect(context).use {
                it.run("pm", "grant", context.packageName, Manifest.permission.WRITE_SECURE_SETTINGS)
            }
            "Setup done. You can turn Wireless debugging off; DozeOff turns it on when needed."
        } catch (e: Exception) {
            "Paired, but DozeOff cannot switch Wireless debugging on by itself (${e.message}). Leave it on."
        }
        show(context, Timer.notification(context, TITLE, message))
    }

    /** The pairing service uses a random port, announced on the local network. */
    private fun pairingPort(context: Context): Int {
        val ports = LinkedBlockingQueue<Int>()
        val discovery = AdbMdns(context, AdbMdns.SERVICE_TYPE_TLS_PAIRING) { _, port ->
            if (port > 0) ports.offer(port)
        }
        discovery.start()
        try {
            return checkNotNull(ports.poll(10, TimeUnit.SECONDS)) { "no pairing box found" }
        } finally {
            discovery.stop()
        }
    }

    companion object {
        private const val CODE = "code"
        private const val TITLE = "DozeOff setup"
        private const val NOTIFICATION = 4

        fun ask(context: Context, message: String) {
            val reply = PendingIntent.getBroadcast(
                context, 0,
                Intent(context, PairingReceiver::class.java),
                // The system must be able to add the typed text to this intent.
                PendingIntent.FLAG_UPDATE_CURRENT or
                    (if (android.os.Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0),
            )
            val action = Notification.Action.Builder(null, "Enter code", reply)
                .addRemoteInput(RemoteInput.Builder(CODE).setLabel("Pairing code").build())
                .build()
            show(context, Timer.notification(context, TITLE, message).addAction(action))
        }

        private fun show(context: Context, notification: Notification.Builder) =
            Timer.manager(context).notify(NOTIFICATION, notification.build())
    }
}
