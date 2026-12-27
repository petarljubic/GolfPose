package com.example.golfpose

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Keeps the structure that CLAUDE.md describes. */
class ArchitectureTest {

    private val files = Konsist.scopeFromProduction().files

    @Test
    fun swingLogicHasNoAndroidCode() {
        val android = listOf("android.", "androidx.", "com.google.")
        assertNoImports(filesIn("sway", "swing", "history")) { import -> android.any(import::startsWith) }
    }

    /** Data flows from pose to sway, swing and history. The screens come last. */
    @Test
    fun packagesOnlyUseTheOnesBeforeThem() {
        val allowed = mapOf(
            "pose" to emptySet(),
            "settings" to setOf("swing"),
            "sway" to setOf("pose"),
            "swing" to setOf("pose", "sway"),
            "history" to setOf("pose", "swing"),
            "video" to setOf("pose"),
        )
        for ((name, others) in allowed) {
            assertNoImports(filesIn(name)) { import ->
                import.startsWith("$APP.") && import.removePrefix("$APP.").substringBefore('.') !in others + name
            }
        }
    }

    @Test
    fun screensDoNotTalkToTheCameraDirectly() {
        val screens = filesIn("ui").filterNot { it.name.endsWith("ViewModel") }
        assertNoImports(screens) { it == "$APP.pose.PoseCamera" || it == "$APP.video.VideoPoseReader" }
    }

    private fun filesIn(vararg packages: String): List<KoFileDeclaration> = packages.flatMap { name ->
        val root = "$APP.$name"
        files.filter { file -> file.packagee?.name.orEmpty().let { it == root || it.startsWith("$root.") } }
            .also { assertTrue("No files found in $name", it.isNotEmpty()) }
    }

    private fun assertNoImports(files: List<KoFileDeclaration>, isForbidden: (String) -> Boolean) {
        val found = files.flatMap { file ->
            file.imports.map { it.name }.filter(isForbidden).map { "${file.name}.kt must not import $it" }
        }
        assertEquals(found.joinToString("\n"), 0, found.size)
    }

    private companion object {
        const val APP = "com.example.golfpose"
    }
}
