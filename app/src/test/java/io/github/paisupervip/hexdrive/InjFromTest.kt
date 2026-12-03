package io.github.paisupervip.hexdrive

import io.github.paisupervip.hexdrive.obd.InjReading
import io.github.paisupervip.hexdrive.obd.Reading
import io.github.paisupervip.hexdrive.obd.injFrom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InjFromTest {
    @Test
    fun injFromNeedsBothReadings() {
        assertNull(injFrom(emptyMap()))
        assertNull(injFrom(mapOf(0x0C to Reading(1650.0, "1650"))))
        assertNull(injFrom(mapOf(0x0B to Reading(40.0, "40"))))
        assertNull(injFrom(mapOf(0x0C to Reading(null, "…"), 0x0B to Reading(40.0, "40"))))
    }

    @Test
    fun injReadingCarriesOnlyTheValue() {
        // Nothing left to gate on: the readout is shown at every rpm, so the reading is just
        // the computed milliseconds — no idle flag rides along to filter the screen with.
        val r = injFrom(mapOf(0x0C to Reading(1650.0, "1650"), 0x0B to Reading(40.0, "40")))!!
        assertEquals(InjReading(r.ms), r)
        assertTrue(r.ms > 0.0)
    }

    @Test
    fun aValueIsProducedOutsideTheOldIdleBandToo() {
        val high = injFrom(mapOf(0x0C to Reading(3000.0, "3000"), 0x0B to Reading(40.0, "40")))!!
        assertTrue("3000 rpm must still yield a pulse width", high.ms > 0.0)
    }
}
