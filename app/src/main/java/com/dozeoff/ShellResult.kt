package com.dozeoff

/** The old-style `shell:` service has no exit status, so we print one after the command. */
object ShellResult {
    private const val MARKER = "__exit:"
    private val safeArgument = Regex("""[A-Za-z0-9_.\-]+""")

    fun commandLine(command: List<String>): String {
        require(command.all { safeArgument.matches(it) }) { "unsafe shell argument" }
        return command.joinToString(" ") + "; echo $MARKER$?"
    }

    /** Exit status, or null if the connection ended before it arrived. */
    fun exitCode(raw: String): Int? = raw.substringAfterLast(MARKER, "").trim().toIntOrNull()

    fun output(raw: String): String = raw.substringBeforeLast(MARKER).replace("\r", "").trim()
}
