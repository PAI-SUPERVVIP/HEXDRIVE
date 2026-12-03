package io.github.paisupervip.hexdrive

import io.github.paisupervip.hexdrive.obd.InjReading
import io.github.paisupervip.hexdrive.obd.PCX150_K36F
import io.github.paisupervip.hexdrive.obd.PCX150_K36S
import io.github.paisupervip.hexdrive.obd.PCX150_K97F
import io.github.paisupervip.hexdrive.obd.Reading
import io.github.paisupervip.hexdrive.obd.injFrom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InjFromTest {
    @Test
    fun injFromNeedsBothReadings() {
        assertNull(injFrom(emptyMap(), PCX150_K97F))
        assertNull(injFrom(mapOf(0x0C to Reading(1650.0, "1650")), PCX150_K97F))
        assertNull(injFrom(mapOf(0x0B to Reading(40.0, "40")), PCX150_K97F))
        assertNull(injFrom(mapOf(0x0C to Reading(null, "…"), 0x0B to Reading(40.0, "40")), PCX150_K97F))
    }

    @Test
    fun injReadingCarriesOnlyTheValue() {
        // Nothing left to gate on: the readout is shown at every rpm, so the reading is just
        // the computed milliseconds — no idle flag rides along to filter the screen with.
        val r = injFrom(mapOf(0x0C to Reading(1650.0, "1650"), 0x0B to Reading(40.0, "40")), PCX150_K97F)!!
        assertEquals(InjReading(r.ms), r)
        assertTrue(r.ms > 0.0)
    }

    @Test
    fun aValueIsProducedOutsideTheOldIdleBandToo() {
        val high = injFrom(mapOf(0x0C to Reading(3000.0, "3000"), 0x0B to Reading(40.0, "40")), PCX150_K97F)!!
        assertTrue("3000 rpm must still yield a pulse width", high.ms > 0.0)
    }

    @Test
    fun injFromUsesTheModelsOwnTable() {
        // Same row, three tables: the reading must follow the model in force, or the screen
        // and the CSV would disagree with the calibration id the ECU reported.
        val row = mapOf(0x0C to Reading(1700.0, "1700"), 0x0B to Reading(40.0, "40"))
        assertEquals(2.106, injFrom(row, PCX150_K97F)!!.ms, 0.001)
        assertEquals(2.042, injFrom(row, PCX150_K36F)!!.ms, 0.001)
        assertEquals(2.042, injFrom(row, PCX150_K36S)!!.ms, 0.001)
    }
}
