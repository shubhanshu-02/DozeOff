package com.dozeoff

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.Path
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Presses system buttons when a sleep timer ends. It follows a fixed script for the action
 * the user chose and does nothing at any other time.
 *
 * The public methods block while screens open: never call them from the main thread.
 */
class ButtonPresser : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    override fun onServiceConnected() {
        running = this
    }

    override fun onUnbind(intent: Intent?): Boolean {
        running = null
        return super.onUnbind(intent)
    }

    fun powerOff(): String {
        wakeScreen()
        check(performGlobalAction(GLOBAL_ACTION_POWER_DIALOG)) { "the power menu did not open" }
        val labels = Buttons.powerOff + listOfNotNull(systemString("global_action_power_off"))
        val button = checkNotNull(waitFor(Buttons::isPowerMenu) { it.shows(labels) }) {
            "no Power off button found in the power menu"
        }
        press(button)
        // Several phones, Samsung among them, ask for a second tap.
        Thread.sleep(900)
        find(Buttons::isPowerMenu) { it.shows(labels) }?.let { press(it) }
        Thread.sleep(8_000)
        // Reaching this line means the phone is still on.
        performGlobalAction(GLOBAL_ACTION_BACK)
        return "Playback paused, but the phone did not turn off. It may need unlocking first."
    }

    fun forceStop(packageName: String): String {
        wakeScreen()
        val details = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        val settings = details.resolveActivity(this.packageManager)?.packageName ?: "com.android.settings"
        val inSettings = { name: String -> name == settings }
        startActivity(details)

        try {
            val labels = Buttons.forceStop + listOfNotNull(appString(settings, "force_stop"))
            val button = checkNotNull(waitFor(inSettings) { it.shows(labels) }) {
                "no Force stop button found"
            }
            if (!clickTarget(button).isEnabled) return "That app was already closed."
            press(button)

            // The dialog's confirming button, by its standard id first.
            val confirm = waitFor({ it == settings || it == "android" }) {
                it.viewIdResourceName == "android:id/button1"
            }
            press(checkNotNull(confirm) { "no confirmation appeared" })
            Thread.sleep(600)
            return "Closed the app."
        } finally {
            performGlobalAction(GLOBAL_ACTION_HOME)
        }
    }

    fun closeRecents(): String {
        wakeScreen()
        val launcher = packageManager.resolveActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0
        )?.activityInfo?.packageName
        val inRecents = { name: String -> Buttons.isRecents(name, launcher) }
        check(performGlobalAction(GLOBAL_ACTION_RECENTS)) { "recent apps did not open" }

        val labels = Buttons.closeAll + listOfNotNull(launcher?.let { appString(it, "recents_clear_all") })
        val wanted = { node: AccessibilityNodeInfo ->
            node.shows(labels) || node.viewIdResourceName?.substringAfter('/') in setOf("clear_all", "clear_all_button")
        }
        var button = waitFor(inRecents, 3_000, wanted)
        // Some launchers keep the button past the end of the list of cards.
        var swipes = 0
        while (button == null && swipes++ < 12) {
            val list = find(inRecents) { it.isScrollable } ?: break
            if (!list.performAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)) break
            button = waitFor(inRecents, 600, wanted)
        }

        if (button == null) {
            performGlobalAction(GLOBAL_ACTION_HOME)
            return "Playback paused. No Close all button was found, perhaps because no apps were open."
        }
        press(button)
        Thread.sleep(800)
        performGlobalAction(GLOBAL_ACTION_HOME)
        return "Closed recent apps."
    }

    /** Turns the screen off, where Android allows it (version 9 and newer). */
    fun sleep() {
        if (Build.VERSION.SDK_INT >= 28) performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
    }

    @Suppress("DEPRECATION") // The window flags that replace this need an activity.
    private fun wakeScreen() {
        getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.SCREEN_DIM_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP, "dozeoff:screen")
            .acquire(15_000)
        Thread.sleep(500)
    }

    private fun AccessibilityNodeInfo.shows(labels: Set<String>) =
        Buttons.matches(text, labels) || Buttons.matches(contentDescription, labels)

    private fun waitFor(
        inPackage: (String) -> Boolean,
        millis: Long = 5_000,
        wanted: (AccessibilityNodeInfo) -> Boolean,
    ): AccessibilityNodeInfo? {
        val deadline = System.currentTimeMillis() + millis
        while (true) {
            find(inPackage, wanted)?.let { return it }
            if (System.currentTimeMillis() >= deadline) return null
            Thread.sleep(250)
        }
    }

    /** Searches windows from the top down, so a dialog wins over the page behind it. */
    private fun find(
        inPackage: (String) -> Boolean,
        wanted: (AccessibilityNodeInfo) -> Boolean,
    ): AccessibilityNodeInfo? {
        val roots = windows.sortedByDescending { it.layer }.mapNotNull { it.root }
            .ifEmpty { listOfNotNull(rootInActiveWindow) }
        for (root in roots) {
            if (!inPackage(root.packageName?.toString().orEmpty())) continue
            val queue = ArrayDeque(listOf(root))
            while (queue.isNotEmpty()) {
                val node = queue.removeFirst()
                if (node.isVisibleToUser && wanted(node)) return node
                for (i in 0 until node.childCount) node.getChild(i)?.let(queue::add)
            }
        }
        return null
    }

    private fun clickTarget(node: AccessibilityNodeInfo) =
        generateSequence(node) { it.parent }.take(5).firstOrNull { it.isClickable } ?: node

    private fun press(node: AccessibilityNodeInfo) {
        val target = clickTarget(node)
        if (target.isClickable && target.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return
        // Some menus draw buttons that only answer to a touch.
        val bounds = Rect().also(node::getBoundsInScreen)
        val tap = Path().apply { moveTo(bounds.exactCenterX(), bounds.exactCenterY()) }
        dispatchGesture(
            GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(tap, 0, 60)).build(),
            null, null,
        )
    }

    /** The phone's own wording for a button, so other languages work too. */
    private fun appString(packageName: String, name: String): String? = runCatching {
        val resources = packageManager.getResourcesForApplication(packageName)
        resources.getString(resources.getIdentifier(name, "string", packageName))
    }.getOrNull()

    private fun systemString(name: String): String? = runCatching {
        val resources = Resources.getSystem()
        resources.getString(resources.getIdentifier(name, "string", "android"))
    }.getOrNull()

    companion object {
        @Volatile
        var running: ButtonPresser? = null
            private set

        fun isEnabled(context: Context): Boolean {
            val mine = ComponentName(context, ButtonPresser::class.java)
            return Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
                .orEmpty()
                .split(':')
                .any { ComponentName.unflattenFromString(it) == mine }
        }
    }
}
