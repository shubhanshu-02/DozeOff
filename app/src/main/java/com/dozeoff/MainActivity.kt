package com.dozeoff

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.format.DateFormat
import android.text.format.DateUtils
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import java.util.Date

class MainActivity : Activity() {
    private lateinit var minutes: EditText
    private lateinit var actions: Spinner
    private lateinit var apps: Spinner
    private lateinit var setup: TextView
    private lateinit var fix: Button
    private lateinit var countdown: TextView

    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            showTimer()
            handler.postDelayed(this, 500)
        }
    }

    private val selectedAction get() = Action.entries[actions.selectedItemPosition]
    private val selectedApp get() = (apps.selectedItem as AppEntry?)?.packageName

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.main)
        minutes = findViewById(R.id.minutes)
        actions = findViewById(R.id.actions)
        apps = findViewById(R.id.apps)
        setup = findViewById(R.id.setup)
        fix = findViewById(R.id.fix)
        countdown = findViewById(R.id.countdown)

        minutes.setText(Timer.minutes(this).toString())
        mapOf(R.id.preset15 to 15, R.id.preset30 to 30, R.id.preset45 to 45, R.id.preset60 to 60)
            .forEach { (id, value) ->
                findViewById<View>(id).setOnClickListener { minutes.setText(value.toString()) }
            }

        actions.adapter = adapter(Action.entries.map { it.label })
        actions.setSelection(Timer.action(this).ordinal)
        val installed = Apps.launchable(this)
        apps.adapter = adapter(installed)
        apps.setSelection(installed.indexOfFirst { it.packageName == Timer.targetApp(this) }.coerceAtLeast(0))
        actions.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) =
                showSetup()

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        findViewById<Button>(R.id.start).setOnClickListener { startTimer() }
        findViewById<Button>(R.id.extend).setOnClickListener { Timer.extend(this); showTimer() }
        findViewById<Button>(R.id.cancel).setOnClickListener { Timer.cancel(this); showTimer() }

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
    }

    override fun onResume() {
        super.onResume()
        showSetup()
        tick.run()
    }

    override fun onPause() {
        handler.removeCallbacks(tick)
        super.onPause()
    }

    private fun <T> adapter(items: List<T>) =
        ArrayAdapter(this, android.R.layout.simple_spinner_item, items).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }

    /** Shows only what the selected action needs. */
    private fun showSetup() {
        val action = selectedAction
        apps.visibility = if (action.needsApp) View.VISIBLE else View.GONE

        val (message, button) = when {
            action == Action.PAUSE_APP && !MediaListener.isEnabled(this) ->
                "Allow notification access so DozeOff can pause that app." to "Open settings"
            action.needsShell && !Shell.isSupported() ->
                "This needs Android 11 or newer." to null
            action.needsShell && !Shell.isPaired(this) ->
                "This needs a one-time setup using Android's wireless debugging." to "Set up"
            action.needsShell ->
                "Keep Wi-Fi connected. This cannot work without it when the timer ends." to "Set up again"
            else -> null to null
        }
        setup.text = message
        setup.visibility = if (message == null) View.GONE else View.VISIBLE
        fix.text = button
        fix.visibility = if (button == null) View.GONE else View.VISIBLE
        fix.setOnClickListener {
            if (action.needsShell) explainPairing()
            else startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
    }

    private fun explainPairing() {
        if (!Timer.manager(this).areNotificationsEnabled()) {
            Toast.makeText(this, "Allow DozeOff's notifications first.", Toast.LENGTH_LONG).show()
            return
        }
        AlertDialog.Builder(this)
            .setTitle("One-time setup")
            .setMessage(R.string.pairing_steps)
            .setPositiveButton("Open developer options") { _, _ ->
                PairingReceiver.ask(this, "Type the 6-digit pairing code here.")
                startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun onWifi(): Boolean {
        val connectivity = getSystemService(ConnectivityManager::class.java)
        return connectivity.getNetworkCapabilities(connectivity.activeNetwork)
            ?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
    }

    private fun showTimer() {
        val end = Timer.endsAt(this)
        findViewById<View>(R.id.running).visibility = if (end == null) View.GONE else View.VISIBLE
        if (end != null) {
            val seconds = (end - System.currentTimeMillis()) / 1000
            countdown.text = DateUtils.formatElapsedTime(seconds)
        }
    }

    private fun startTimer() {
        val length = minutes.text.toString().toIntOrNull()
        val action = selectedAction
        val app = selectedApp
        val problem = when {
            length == null || length !in 1..720 -> "Enter 1 to 720 minutes."
            action.needsApp && app == null -> "Choose an app."
            action == Action.PAUSE_APP && !MediaListener.isEnabled(this) -> "Allow notification access first."
            action.needsShell && !Shell.isPaired(this) -> "Finish the one-time setup first."
            action == Action.CLOSE_APP && app in Apps.protectedPackages(this) ->
                "That app is protected. Closing it could cancel alarms or break the phone's controls."
            else -> null
        }
        if (problem != null || length == null) {
            Toast.makeText(this, problem, Toast.LENGTH_LONG).show()
            return
        }

        fun begin(alarmAccepted: Boolean) {
            Timer.save(this, length, action, app, alarmAccepted)
            Timer.start(this, System.currentTimeMillis() + length * 60_000L)
            showTimer()
        }

        val alarm = getSystemService(AlarmManager::class.java).nextAlarmClock
        val warnings = buildList {
            if (action.needsShell && !onWifi()) {
                add("The phone is not on Wi-Fi. Without it, playback is paused but nothing is closed or powered off.")
            }
            if (action == Action.POWER_OFF && alarm != null) {
                val time = DateFormat.format("EEE h:mm a", Date(alarm.triggerTime))
                add("You have an alarm on $time. Most phones do not ring alarms while powered off.")
            }
        }
        if (warnings.isEmpty()) {
            begin(false)
        } else {
            AlertDialog.Builder(this)
                .setTitle("Before you sleep")
                .setMessage(warnings.joinToString("\n\n"))
                .setPositiveButton("Start anyway") { _, _ -> begin(action == Action.POWER_OFF && alarm != null) }
                .setNegativeButton("Go back", null)
                .show()
        }
    }
}
