package com.dozeoff

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class ShellResultTest {
    @Test
    fun buildsCommandWithExitMarker() {
        assertEquals(
            "am force-stop com.music; echo __exit:$?",
            ShellResult.commandLine(listOf("am", "force-stop", "com.music")),
        )
    }

    @Test
    fun rejectsShellMetacharacters() {
        assertThrows(IllegalArgumentException::class.java) {
            ShellResult.commandLine(listOf("am", "force-stop", "a;reboot"))
        }
    }

    @Test
    fun readsStatusAndOutput() {
        val raw = "line one\r\nline two\r\n__exit:1\r\n"
        assertEquals(1, ShellResult.exitCode(raw))
        assertEquals("line one\nline two", ShellResult.output(raw))
    }

    @Test
    fun missingMarkerHasNoStatus() {
        assertNull(ShellResult.exitCode("partial"))
    }
}
