package com.dozeoff

/** How to recognise the few system buttons DozeOff presses. Matching is deliberately exact. */
object Buttons {
    val powerOff = setOf("power off", "turn off", "shut down")
    val forceStop = setOf("force stop", "force close")
    val closeAll = setOf("close all", "clear all")

    private val spaces = Regex("""\s+""")

    fun matches(shown: CharSequence?, wanted: Set<String>): Boolean {
        val text = shown?.toString()?.replace(spaces, " ")?.trim()?.lowercase() ?: return false
        return wanted.any { it.lowercase() == text }
    }

    /** Only the system's own windows are searched, never whatever app happens to be open. */
    fun isPowerMenu(packageName: String) =
        packageName == "android" || "systemui" in packageName || "globalactions" in packageName

    fun isRecents(packageName: String, launcher: String?) =
        packageName == launcher || "systemui" in packageName || "launcher" in packageName
}
