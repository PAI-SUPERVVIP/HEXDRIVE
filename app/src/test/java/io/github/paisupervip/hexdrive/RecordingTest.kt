package io.github.paisupervip.hexdrive

import io.github.paisupervip.hexdrive.obd.Reading
import io.github.paisupervip.hexdrive.obd.pidInfo
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordingTest {
    private fun file(): File = File.createTempFile("hexdrive-test", ".csv").apply { deleteOnExit() }

    @Test
    fun headerUsesEnglishNamesNotThaiLabels() {
        val f = file()
        Recording(f, listOf(0x0C, 0x0D))
        val header = f.readLines().first()
        assertEquals(
            "\"time_s\",\"${pidInfo(0x0C).name} (rpm)\",\"${pidInfo(0x0D).name} (km/h)\"",
            header,
        )
        assertFalse(header.contains("รอบเครื่อง")) // Thai display must never reach the CSV
    }

    @Test
    fun recordingPadsCellsWhenTheWatchSetChanges() {
        val f = file()
        val rec = Recording(f, listOf(0x0C, 0x0D))
        rec.append(mapOf(0x0C to Reading(820.0, "820"), 0x0D to Reading(30.0, "30")))
        // The watch set changes mid-recording (a pid hid): only 0x0C answers this sweep.
        rec.append(mapOf(0x0C to Reading(850.0, "850")))
        val lines = f.readLines()
        assertEquals(3, lines.size)
        assertEquals("\"0.00\",\"820.000\",\"30.000\"", lines[1])
        assertTrue(lines[2].startsWith("\""))
        assertTrue(lines[2].endsWith(",\"\"")) // 0x0D cell padded, column order unchanged
        assertEquals(2, rec.rows)
    }

    @Test
    fun emptySweepsAreStillSkipped() {
        val f = file()
        val rec = Recording(f, listOf(0x0C))
        rec.append(emptyMap())
        assertEquals(1, f.readLines().size)
        assertEquals(0, rec.rows)
    }
}
