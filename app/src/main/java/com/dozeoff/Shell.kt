package com.dozeoff

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.Timer as Watchdog
import kotlin.concurrent.schedule

/**
 * Commands run with adb shell rights, through the phone's own wireless debugging.
 * Blocking: never call from the main thread.
 */
class Shell private constructor(
    private val context: Context,
    private val adb: AdbManager,
    private val turnedOnByUs: Boolean,
) : AutoCloseable {

    /** Returns the command output, or throws if the command fails. */
    fun run(vararg command: String): String {
        val raw = execute(command.toList())
        val code = ShellResult.exitCode(raw)
        check(code == 0) { "${command.first()} failed: ${ShellResult.output(raw).take(200)}" }
        return ShellResult.output(raw)
    }

    fun powerOff() {
        val raw = execute(listOf("reboot", "-p"))
        // No exit status means the phone is already going down.
        val code = ShellResult.exitCode(raw)
        check(code == null || code == 0) { "power off failed: ${ShellResult.output(raw).take(200)}" }
    }

    private fun execute(command: List<String>): String {
        val stream = adb.openStream("shell:" + ShellResult.commandLine(command))
        val watchdog = Watchdog()
        watchdog.schedule(20_000) { runCatching { stream.close() } }
        val bytes = ByteArrayOutputStream()
        try {
            stream.openInputStream().copyTo(bytes)
        } catch (e: IOException) {
            // The library reports a finished command as a closed stream.
        } finally {
            watchdog.cancel()
            runCatching { stream.close() }
        }
        return bytes.toString("UTF-8")
    }

    override fun close() {
        runCatching { adb.disconnect() }
        if (turnedOnByUs) setWirelessDebugging(context, false)
    }

    companion object {
        fun isSupported() = Build.VERSION.SDK_INT >= 30

        private fun prefs(context: Context) = context.getSharedPreferences("adb", Context.MODE_PRIVATE)

        fun isPaired(context: Context) = isSupported() && prefs(context).getBoolean("paired", false)

        fun setPaired(context: Context) = prefs(context).edit().putBoolean("paired", true).apply()

        private fun canToggle(context: Context) =
            context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) ==
                PackageManager.PERMISSION_GRANTED

        private fun setWirelessDebugging(context: Context, on: Boolean) {
            if (!canToggle(context)) return
            Settings.Global.putInt(context.contentResolver, "adb_wifi_enabled", if (on) 1 else 0)
        }

        private fun tryConnect(context: Context, adb: AdbManager, timeoutMillis: Long) =
            runCatching { adb.connectTls(context, timeoutMillis) || adb.isConnected }
                .getOrDefault(false)

        fun connect(context: Context): Shell {
            check(isSupported()) { "needs Android 11 or newer" }
            val adb = AdbManager.get(context)
            // If wireless debugging is already on, leave it the way the user had it.
            if (tryConnect(context, adb, 4_000)) return Shell(context, adb, false)

            check(canToggle(context)) { "turn on Wireless debugging and try again" }
            setWirelessDebugging(context, true)
            if (tryConnect(context, adb, 12_000)) return Shell(context, adb, true)
            setWirelessDebugging(context, false)
            error("could not reach wireless debugging. Check Wi-Fi, or run setup again")
        }
    }
}
