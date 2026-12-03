package io.github.paisupervip.hexdrive

import io.github.paisupervip.hexdrive.obd.PCX150_K36F_TABLE
import io.github.paisupervip.hexdrive.obd.PCX150_K97F_TABLE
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
        // Data cells are bare (only the header is quoted), and the time cell is
        // wall-clock (%.2f of real elapsed seconds): assert shape, not a value a
        // slow runner can legitimately produce.
        assertTrue(
            "line 1: ${lines[1]}",
            lines[1].matches(Regex("\\d+\\.\\d{2},820\\.000,30\\.000")),
        )
        assertTrue("line 2: ${lines[2]}", lines[2].matches(Regex("\\d+\\.\\d{2},850\\.000,"))) // 0x0D padded, column order unchanged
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

    @Test
    fun injColumnAppearsOnlyWhenTheFeatureIsOn() {
        val on = file()
        Recording(on, listOf(0x0C), injTable = PCX150_K97F_TABLE)
        assertTrue(on.readLines().first().endsWith(",\"INJ (ms)\""))
        val off = file()
        Recording(off, listOf(0x0C))
        assertFalse(off.readLines().first().contains("INJ"))
    }

    @Test
    fun injCellIsComputedFromTheRowRpmAndMap() {
        val f = file()
        Recording(f, listOf(0x0C, 0x0B), injTable = PCX150_K97F_TABLE).append(
            mapOf(0x0C to Reading(1700.0, "1700"), 0x0B to Reading(40.0, "40")),
        )
        assertTrue(f.readLines()[1].endsWith(",2.106"))
    }

    @Test
    fun injCellUsesTheRecordingModelsTable() {
        // The CSV records what the screen showed: K36F at the same row writes its own value.
        val f = file()
        Recording(f, listOf(0x0C, 0x0B), injTable = PCX150_K36F_TABLE).append(
            mapOf(0x0C to Reading(1700.0, "1700"), 0x0B to Reading(40.0, "40")),
        )
        assertTrue(f.readLines()[1].endsWith(",2.042"))
    }

    @Test
    fun injCellIsEmptyWhenEitherReadingIsMissing() {
        val f = file()
        Recording(f, listOf(0x0C), injTable = PCX150_K97F_TABLE).append(mapOf(0x0C to Reading(1700.0, "1700")))
        assertTrue(f.readLines()[1].matches(Regex("""\d+\.\d{2},1700\.000,""")))
    }

    @Test
    fun injCellIsWrittenOutsideIdleToo() {
        val f = file()
        Recording(f, listOf(0x0C, 0x0B), injTable = PCX150_K97F_TABLE).append(
            mapOf(0x0C to Reading(3000.0, "3000"), 0x0B to Reading(40.0, "40")),
        )
        assertTrue("CSV is not idle-gated: ${f.readLines()[1]}", f.readLines()[1].split(",").last().matches(Regex("""\d+\.\d{3}""")))
    }
}
