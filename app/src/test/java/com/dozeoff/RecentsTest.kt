package com.dozeoff

import org.junit.Assert.assertEquals
import org.junit.Test

class RecentsTest {
    private val dump = """
        * Recent #0: Task{1a2b #12 type=home}
          realActivity={com.launcher/com.launcher.Home}
        * Recent #1: Task{3c4d #11 type=standard A=10234:com.music}
          realActivity={com.music/com.music.MainActivity}
        * Recent #2: Task{5e6f #10 type=standard}
          realActivity=com.video/.Player
        * Recent #3: Task{7a8b #9 type=standard}
          realActivity={com.music/com.music.OtherActivity}
    """.trimIndent()

    @Test
    fun listsEachAppOnceAndKeepsProtectedOnes() {
        assertEquals(
            listOf("com.music", "com.video"),
            Recents.packagesToClose(dump, setOf("com.launcher")),
        )
    }

    @Test
    fun emptyDumpClosesNothing() {
        assertEquals(emptyList<String>(), Recents.packagesToClose("", emptySet()))
    }
}
