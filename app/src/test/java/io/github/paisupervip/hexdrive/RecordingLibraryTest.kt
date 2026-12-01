package io.github.paisupervip.hexdrive

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class RecordingLibraryTest {
    private fun dir(): File =
        File.createTempFile("hexdrive-lib", "").apply { delete(); mkdirs() }

    @Test
    fun listsNewestFirstAndDropsHeaderOnlyFiles() {
        val d = dir()
        val withData = File(d, "hexdrive-20261130-090000.csv").apply {
            writeText("\"time_s\",\"Engine RPM (rpm)\"\n0.00,820.000\n")
            setLastModified(1_000L)
        }
        val headerOnly = File(d, "hexdrive-20261130-080000.csv").apply {
            writeText("\"time_s\",\"Engine RPM (rpm)\"\n")
            setLastModified(500L)
        }
        File(d, "notes.txt").writeText("not a recording")

        val listed = RecordingLibrary.list(d)

        assertEquals(listOf(withData), listed)
        assertFalse("header-only orphan must be removed, not listed", headerOnly.exists())
    }

    @Test
    fun suffixesACollidingStampInsteadOfOverwriting() {
        val d = dir()
        RecordingLibrary.uniqueFile(d, "20261201-101500").writeText("first")

        val second = RecordingLibrary.uniqueFile(d, "20261201-101500")

        assertEquals("hexdrive-20261201-101500-1.csv", second.name)
        assertEquals("first", File(d, "hexdrive-20261201-101500.csv").readText())
        assertFalse("the returned path must be free for a new recording", second.exists())
    }

    @Test
    fun emptyDirectoryYieldsEmptyList() {
        assertEquals(emptyList<File>(), RecordingLibrary.list(dir()))
        assertEquals(emptyList<File>(), RecordingLibrary.list(File(dir(), "missing")))
    }
}
