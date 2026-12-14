package com.iqra.books

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SecurityLeakTest {

    @Test
    fun sourceTree_containsNoLocalPathsOrHardcodedGoogleKeys() {
        val forbiddenPrefix = "AIza" + "Sy"
        val forbiddenHome = "/home/" + "verso"
        val root = File("src").takeIf { it.exists() } ?: File("app/src")
        assertTrue("Expected source directory to exist", root.exists())

        val sourceFiles = root.walkTopDown()
            .filter { it.isFile && (it.extension == "kt" || it.extension == "xml" || it.extension == "json") }
            .toList()

        assertTrue("Expected source files", sourceFiles.isNotEmpty())
        for (file in sourceFiles) {
            if (file.name == "SecurityLeakTest.kt") continue
            val content = file.readText()
            assertFalse("Forbidden API key prefix in ${file.path}", content.contains(forbiddenPrefix))
            assertFalse("Forbidden local home path in ${file.path}", content.contains(forbiddenHome))
        }
    }
}
