package com.dozeoff

import android.Manifest
import android.app.AlarmManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.text.format.DateFormat
import android.text.format.DateUtils
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.dp
import com.dozeoff.ui.ActionMenu
import com.dozeoff.ui.AppSheet
import com.dozeoff.ui.AccessSheet
import com.dozeoff.ui.DozeTheme
import com.dozeoff.ui.HomeEvents
import com.dozeoff.ui.HomeScreen
import com.dozeoff.ui.HomeState
import com.dozeoff.ui.Need
import com.dozeoff.ui.Backdrop
import com.dozeoff.ui.RunningScreen
import com.dozeoff.ui.RunningState
import com.dozeoff.ui.TimeDialog
import kotlinx.coroutines.delay
import java.util.Date

private enum class Popup { NONE, ACTIONS, APPS, TIME, ACCESS }

class MainActivity : ComponentActivity() {
    /** Bumped whenever saved state or permissions may have changed. */
    private var version by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)

        val media = Apps.mediaPackages(this)
        val apps = Apps.launchable(this).sortedBy { it.packageName !in media }
        val mediaCount = apps.count { it.packageName in media }
        setContent { DozeTheme { Backdrop { App(apps, mediaCount) } } }
    }

    override fun onResume() {
        super.onResume()
        version++
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun App(apps: List<AppEntry>, mediaCount: Int) {
        var popup by remember { mutableStateOf(Popup.NONE) }
        var menuAnchor by remember { mutableStateOf(Rect.Zero) }
        // The page frosts over behind the menu (Android 12 and newer).
        val frost by animateDpAsState(if (popup == Popup.ACTIONS) 18.dp else 0.dp, label = "frost")
        var warning by remember { mutableStateOf<String?>(null) }
        var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
        LaunchedEffect(Unit) {
            while (true) {
                now = System.currentTimeMillis()
                delay(500)
            }
        }

        fun tryStart() {
            val action = Timer.action(this)
            val target = Timer.targetApp(this)
            when {
                action.needsApp && apps.none { it.packageName == target } -> popup = Popup.APPS
                missingAccess(action) != null -> popup = Popup.ACCESS
                action == Action.CLOSE_APP && target in Apps.protectedPackages(this) ->
                    toast("DozeOff won't close that app, so your alarms and phone keep working.")
                else -> warning = warnings(action).also { if (it == null) start() }
            }
        }

        // Every return to the app bumps [version].
        LaunchedEffect(version) {
            if (waitingForAccess()) {
                pendingUntil = 0
                if (missingAccess(Timer.action(this@MainActivity)) == null) tryStart()
            }
        }

        // Reading [version] makes this screen re-read saved state after a change.
        version
        val minutes = Timer.minutes(this)
        val action = Timer.action(this)
        val app = apps.firstOrNull { it.packageName == Timer.targetApp(this) }
        val end = Timer.endsAt(this)?.takeIf { it > now }

        fun choose(minutes: Int = Timer.minutes(this), action: Action = Timer.action(this), app: String? = Timer.targetApp(this)) {
            Timer.save(this, minutes, action, app, false)
            version++
        }

        when {
            end != null -> {
                val total = (end - Timer.startedAt(this)).coerceAtLeast(1)
                RunningScreen(
                    RunningState(
                        remaining = DateUtils.formatElapsedTime((end - now) / 1000),
                        fraction = (end - now).toFloat() / total,
                        endsAt = clock(end),
                        action = action,
                        appLabel = app?.label,
                    ),
                    onExtend = { Timer.extend(this); version++ },
                    onCancel = { Timer.cancel(this); version++ },
                )
            }
            else -> {
                Box(Modifier.blur(frost)) { HomeScreen(
                    HomeState(minutes, clock(now + minutes * 60_000L), action, app),
                    HomeEvents(
                        minutes = { choose(minutes = it) },
                        customTime = { popup = Popup.TIME },
                        chooseAction = { menuAnchor = it; popup = Popup.ACTIONS },
                        chooseApp = { popup = Popup.APPS },
                        start = ::tryStart,
                    ),
                ) }
            }
        }

        when (popup) {
            Popup.NONE -> Unit
            Popup.TIME -> TimeDialog(minutes, { popup = Popup.NONE }) { choose(minutes = it); popup = Popup.NONE }
            Popup.ACTIONS -> ActionMenu(
                menuAnchor, action,
                onPick = { choose(action = it); popup = Popup.NONE },
                onDismiss = { popup = Popup.NONE },
            )
            Popup.ACCESS -> missingAccess(action)?.let { need ->
                ModalBottomSheet(
                    onDismissRequest = { popup = Popup.NONE },
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                ) {
                    AccessSheet(
                        need,
                        restrictedHint = !fromPlayStore(),
                        onAllow = {
                            popup = Popup.NONE
                            openSwitch(need)
                        },
                        onDecline = { popup = Popup.NONE },
                        onAppInfo = ::openAppInfo,
                    )
                }
            }
            Popup.APPS -> ModalBottomSheet(
                onDismissRequest = { popup = Popup.NONE },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            ) {
                AppSheet(apps, mediaCount) { choose(app = it.packageName); popup = Popup.NONE }
            }
        }

        warning?.let { text ->
            AlertDialog(
                onDismissRequest = { warning = null },
                title = { Text("Before you sleep") },
                text = { Text(text) },
                confirmButton = { TextButton({ warning = null; start() }) { Text("Start anyway") } },
                dismissButton = { TextButton({ warning = null }) { Text("Go back") } },
            )
        }
    }

    private fun missingAccess(action: Action) = when {
        action == Action.PAUSE_APP && !MediaListener.isEnabled(this) -> Need.NOTIFICATION_ACCESS
        action.needsPresser && !ButtonPresser.isEnabled(this) -> Need.ACCESSIBILITY
        else -> null
    }

    private fun warnings(action: Action): String? {
        val alarm = getSystemService(AlarmManager::class.java).nextAlarmClock
        if (action != Action.POWER_OFF || alarm == null) return null
        val time = DateFormat.format("EEE h:mm a", Date(alarm.triggerTime))
        return "You have an alarm on $time. Most phones don't ring alarms while off."
    }

    private fun start() {
        askForNotifications()
        val minutes = Timer.minutes(this)
        val action = Timer.action(this)
        // Starting a power-off timer past the warning accepts that an alarm may not ring.
        val alarmAccepted = action == Action.POWER_OFF &&
            getSystemService(AlarmManager::class.java).nextAlarmClock != null
        Timer.save(this, minutes, action, Timer.targetApp(this), alarmAccepted)
        Timer.start(this, System.currentTimeMillis() + minutes * 60_000L)
        version++
    }

    /** Opens the settings screen as close to DozeOff's own switch as the phone allows. */
    private fun openSwitch(need: Need) {
        pendingUntil = SystemClock.elapsedRealtime() + PATIENCE
        val accessibility = need == Need.ACCESSIBILITY
        val service = ComponentName(
            this, if (accessibility) ButtonPresser::class.java else MediaListener::class.java
        ).flattenToString()

        if (!accessibility && Build.VERSION.SDK_INT >= 30) {
            val own = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, service)
            if (runCatching { startActivity(own) }.isSuccess) return
        }
        // These extras scroll to and highlight DozeOff's row on phones that support it.
        val row = ":settings:fragment_args_key"
        open(
            Intent(
                if (accessibility) Settings.ACTION_ACCESSIBILITY_SETTINGS
                else Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS
            )
                .putExtra(row, service)
                .putExtra(":settings:show_fragment_args", Bundle().apply { putString(row, service) })
        )
    }

    private fun openAppInfo() =
        open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))

    private fun askForNotifications() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
    }

    private fun fromPlayStore() = Build.VERSION.SDK_INT >= 30 && runCatching {
        packageManager.getInstallSourceInfo(packageName).installingPackageName == "com.android.vending"
    }.getOrDefault(false)

    private fun clock(time: Long) = DateFormat.getTimeFormat(this).format(Date(time))

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()

    private fun open(intent: Intent) {
        runCatching { startActivity(intent) }.onFailure { toast("Open this from your phone's Settings.") }
    }

    companion object {
        private const val PATIENCE = 300_000L

        /** Set while the user is in Settings granting access for a Start they tapped. */
        @Volatile
        private var pendingUntil = 0L

        private fun waitingForAccess() = SystemClock.elapsedRealtime() < pendingUntil

        /** Called the moment access is switched on, to bring the user straight back. */
        fun comeBack(context: Context) {
            if (!waitingForAccess()) return
            context.startActivity(
                Intent(context, MainActivity::class.java).addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            )
        }
    }
}
