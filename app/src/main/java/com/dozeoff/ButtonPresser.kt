package com.dozeoff

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.app.KeyguardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.res.Resources
import android.graphics.Color
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.TextView

/**
 * Presses system buttons when a sleep timer ends. It follows a fixed script for the action
 * the user chose and does nothing at any other time.
 *
 * The public methods block while screens open: never call them from the main thread.
 */
class ButtonPresser : AccessibilityService() {
    private val mainThread = Handler(Looper.getMainLooper())

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    override fun onServiceConnected() {
        running = this
        MainActivity.comeBack(this)
    }

    override fun onUnbind(intent: Intent?): Boolean {
        running = null
        return super.onUnbind(intent)
    }

    fun powerOff(): String = covered("Turning off…") {
        check(performGlobalAction(GLOBAL_ACTION_POWER_DIALOG)) { "the power menu did not open" }
        val labels = Buttons.powerOff + listOfNotNull(systemString("global_action_power_off"))
        val button = checkNotNull(waitFor(Buttons::isPowerMenu) { it.shows(labels) }) {
            "no Power off button found in the power menu"
        }
        press(button)
        // Several phones, Samsung among them, ask for a second tap.
        Thread.sleep(900)
        find(Buttons::isPowerMenu) { it.shows(labels) }?.let { press(it) }
        Thread.sleep(20_000)
        // Reaching this line means the phone is still on.
        performGlobalAction(GLOBAL_ACTION_BACK)
        "Playback paused, but the phone did not turn off. It may need unlocking first."
    }

    fun forceStop(packageName: String): String {
        if (isStopped(packageName)) return "That app was already closed."
        val details = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)
        ).addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK or
                Intent.FLAG_ACTIVITY_NO_ANIMATION or Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
        )
        val settings = details.resolveActivity(this.packageManager)?.packageName ?: "com.android.settings"
        val name = packageManager.getApplicationInfo(packageName, 0).loadLabel(packageManager)

        return covered("Closing $name…") {
            leaveLockScreen()
            startActivity(details)
            val labels = Buttons.forceStop + listOfNotNull(appString(settings, "force_stop"))
            val button = checkNotNull(waitFor({ it == settings }) { it.shows(labels) }) {
                "no Force stop button found"
            }
            check(waitUntil { button.refresh() && clickTarget(button).isEnabled }) { "Android does not allow closing $name" }
            press(button)

            // The dialog's confirming button, by its standard id first.
            val confirm = waitFor({ it == settings || it == "android" }) {
                it.viewIdResourceName == "android:id/button1"
            }
            press(checkNotNull(confirm) { "no confirmation appeared" })
            check(waitUntil { isStopped(packageName) }) { "$name did not close" }
            "Closed $name."
        }
    }

    fun closeRecents(): String = covered("Closing recent apps…") {
        leaveLockScreen()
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
        // Some launchers keep the button past the last card, on either side.
        for (direction in listOf(
            AccessibilityNodeInfo.ACTION_SCROLL_FORWARD, AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
        )) {
            for (attempt in 1..3) {
                var steps = 0
                while (button == null && steps++ < 30) {
                    val list = waitFor(inRecents, 5_000) { it.isScrollable } ?: break
                    if (!list.performAction(direction)) break
                    button = waitFor(inRecents, 700, wanted)
                }
                Log.i(TAG, "close all: direction=$direction attempt=$attempt steps=$steps found=${button != null}")
                if (button == null || becomesReady(button, 1_500)) break
                // If the button stays switched off, a finger swipe brings it fully into view.
                swipe(towardsRight = direction == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)
                button = waitFor(inRecents, 5_000, wanted)
                if (button != null && becomesReady(button, 4_000)) break
            }
            if (button != null) break
        }

        when {
            button == null ->
                "Playback paused. No Close all button was found, perhaps because no apps were open."
            press(button) -> {
                Thread.sleep(1_500)
                "Closed recent apps."
            }
            else -> {
                Thread.sleep(1_500)
                "Tapped Close all, but could not confirm that your apps closed."
            }
        }
    }

    private fun becomesReady(button: AccessibilityNodeInfo, millis: Long) = waitUntil(millis) {
        button.refresh() && clickTarget(button).run { isClickable && isEnabled }
    }

    /**
     * Runs [steps] behind a plain black screen showing [message], so menus never flash past
     * someone who is falling asleep. Ends on the home screen with the display off.
     */
    @Suppress("DEPRECATION") // The window flags that replace this wake lock need an activity.
    private fun covered(message: String, steps: () -> String): String {
        val cover = TextView(this).apply {
            text = message
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(Color.GRAY)
            setBackgroundColor(Color.BLACK)
        }
        val layout = WindowManager.LayoutParams(
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            // Touches pass through, because some buttons below only answer to a tap.
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.OPAQUE,
        )
        if (Build.VERSION.SDK_INT >= 28) {
            layout.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        val windowManager = getSystemService(WindowManager::class.java)
        val screen = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.SCREEN_DIM_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP, "dozeoff:screen")

        mainThread.post { windowManager.addView(cover, layout) }
        screen.acquire(80_000)
        Thread.sleep(500)
        try {
            return steps()
        } finally {
            performGlobalAction(GLOBAL_ACTION_HOME)
            Thread.sleep(600)
            if (Build.VERSION.SDK_INT >= 28) performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
            if (screen.isHeld) screen.release()
            Thread.sleep(600)
            mainThread.post { if (cover.isAttachedToWindow) windowManager.removeView(cover) }
        }
    }

    private fun leaveLockScreen() {
        val keyguard = getSystemService(KeyguardManager::class.java)
        if (!keyguard.isKeyguardLocked) return
        startActivity(
            Intent(this, UnlockActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
        )
        check(waitUntil(15_000) { !keyguard.isKeyguardLocked }) { "the lock screen did not open" }
    }

    private fun isStopped(packageName: String) =
        packageManager.getApplicationInfo(packageName, 0).flags and ApplicationInfo.FLAG_STOPPED != 0

    private fun waitUntil(millis: Long = 5_000, done: () -> Boolean): Boolean {
        val deadline = System.currentTimeMillis() + millis
        while (!done()) {
            if (System.currentTimeMillis() >= deadline) return false
            Thread.sleep(250)
        }
        return true
    }

    private fun AccessibilityNodeInfo.shows(labels: Set<String>) =
        Buttons.matches(text, labels) || Buttons.matches(contentDescription, labels)

    private fun waitFor(
        inPackage: (String) -> Boolean,
        millis: Long = 25_000,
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
        forgetScreen()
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

    /** Android caches what it last showed a service, which goes stale while a list scrolls. */
    private fun forgetScreen() {
        if (Build.VERSION.SDK_INT >= 33) clearCache()
        else serviceInfo?.let { serviceInfo = it } // Setting it again also empties the cache.
    }

    private fun clickTarget(node: AccessibilityNodeInfo) =
        generateSequence(node) { it.parent }.take(5).firstOrNull { it.isClickable } ?: node

    /** Waits until a button has stopped sliding, or a tap would land where it used to be. */
    private fun settle(node: AccessibilityNodeInfo) {
        val now = Rect().also(node::getBoundsInScreen)
        waitUntil(3_000) {
            val before = Rect(now)
            Thread.sleep(150)
            node.refresh()
            node.getBoundsInScreen(now)
            now == before
        }
    }

    /** Returns whether the button confirmed the press, which a plain tap cannot tell. */
    private fun press(node: AccessibilityNodeInfo): Boolean {
        settle(node)
        val target = clickTarget(node)
        val clicked = target.isClickable && target.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        Log.i(TAG, "press ${node.packageName} id=${node.viewIdResourceName} text=${node.text} " +
            "desc=${node.contentDescription} clickable=${target.isClickable} enabled=${target.isEnabled} clicked=$clicked")
        if (clicked) return true
        // Some menus draw buttons that only answer to a touch.
        val bounds = Rect().also(node::getBoundsInScreen)
        if (bounds.isEmpty || bounds.centerX() < 0 || bounds.centerY() < 0) return false
        draw(Path().apply { moveTo(bounds.exactCenterX(), bounds.exactCenterY()) }, 60)
        return false
    }

    private fun swipe(towardsRight: Boolean) {
        val screen = resources.displayMetrics
        val (from, to) = if (towardsRight) .2f to .85f else .85f to .2f
        draw(Path().apply {
            moveTo(screen.widthPixels * from, screen.heightPixels * .5f)
            lineTo(screen.widthPixels * to, screen.heightPixels * .5f)
        }, 300)
        Thread.sleep(800)
    }

    private fun draw(path: Path, millis: Long) {
        val stroke = GestureDescription.StrokeDescription(path, 0, millis)
        dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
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
        private const val TAG = "DozeOff"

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
