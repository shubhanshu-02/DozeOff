package com.dozeoff

object Recents {
    private val component = Regex("""realActivity=\{?([A-Za-z0-9_.]+)/""")

    /** Package names of the tasks listed by `dumpsys activity recents`, minus [keep]. */
    fun packagesToClose(dump: String, keep: Set<String>): List<String> =
        component.findAll(dump)
            .map { it.groupValues[1] }
            .filterNot { it in keep }
            .distinct()
            .toList()
}
