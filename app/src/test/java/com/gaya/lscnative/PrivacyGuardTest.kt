package com.gaya.lscnative

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PrivacyGuardTest {

    private fun projectRoot(): File {
        var dir = File(".").absoluteFile
        while (dir != null) {
            if (File(dir, "settings.gradle.kts").isFile) return dir
            dir = dir.parentFile
        }
        throw IllegalStateException("project root not found")
    }

    private fun sourceFiles(root: File): Sequence<File> {
        val roots = listOf(
            File(root, "app/src/main"),
            File(root, "core/src/main"),
        )
        return roots.asSequence().filter { it.isDirectory }.flatMap { rootDir ->
            rootDir.walkTopDown().filter { it.isFile && (it.extension == "kt" || it.extension == "xml") }
        }
    }

    @Test
    fun `app contains no outbound urls beyond the vendor account endpoint`() {
        val violations = sourceFiles(projectRoot())
            .map { it to it.readText() }
            .filter { (_, text) ->
                Regex("https?://(?!schemas\\.android\\.com)(?!a1\\.tuyaeu\\.com/api\\.json\")")
                    .containsMatchIn(text)
            }
            .map { (file, _) -> file.relativeTo(projectRoot()).path }
            .toList()
        assertTrue("source contains unexpected outbound URLs: $violations", violations.isEmpty())
    }

    @Test
    fun `manifest declares only approved permissions`() {
        val manifest = File(projectRoot(), "app/src/main/AndroidManifest.xml").readText()
        val declared = Regex("uses-permission android:name=\"([^\"]+)\"")
            .findAll(manifest)
            .map { it.groupValues[1] }
            .toList()
        val approved = setOf(
            "android.permission.INTERNET",
            "android.permission.CHANGE_WIFI_MULTICAST_STATE",
            "android.permission.RECEIVE_BOOT_COMPLETED",
        )
        val unexpected = declared.filterNot { it in approved }
        assertTrue("unexpected permissions: $unexpected", unexpected.isEmpty())
    }

    @Test
    fun `cleartext traffic is disabled`() {
        val config = File(projectRoot(), "app/src/main/res/xml/network_security.xml").readText()
        assertTrue(
            "cleartextTrafficPermitted must be false",
            Regex("cleartextTrafficPermitted=\"false\"").containsMatchIn(config),
        )
    }
}
