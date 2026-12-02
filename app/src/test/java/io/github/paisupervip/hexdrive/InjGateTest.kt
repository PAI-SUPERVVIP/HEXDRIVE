package io.github.paisupervip.hexdrive

import io.github.paisupervip.hexdrive.obd.InjReading
import io.github.paisupervip.hexdrive.obd.Reading
import io.github.paisupervip.hexdrive.obd.inIdleWindow
import io.github.paisupervip.hexdrive.obd.injFrom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InjGateTest {
    @Test
    fun idleWindowsAreInclusive() {
        listOf(1300.0, 1400.0, 1600.0, 1700.0).forEach { assertTrue("$it must be idle", inIdleWindow(it)) }
    }

    @Test
    fun everythingOutsideIdleIsGatedOff() {
        listOf(1000.0, 1299.0, 1401.0, 1599.0, 1701.0, 3000.0).forEach { assertFalse("$it must be gated", inIdleWindow(it)) }
    }

    @Test
    fun injFromNeedsBothReadings() {
        assertNull(injFrom(emptyMap()))
        assertNull(injFrom(mapOf(0x0C to Reading(1650.0, "1650"))))
        assertNull(injFrom(mapOf(0x0B to Reading(40.0, "40"))))
        assertNull(injFrom(mapOf(0x0C to Reading(null, "…"), 0x0B to Reading(40.0, "40"))))
    }

    @Test
    fun injFromCarriesTheIdleFlag() {
        val idle = injFrom(mapOf(0x0C to Reading(1650.0, "1650"), 0x0B to Reading(40.0, "40")))!!
        assertEquals(InjReading(2.125, true), idle)
        val load = injFrom(mapOf(0x0C to Reading(3000.0, "3000"), 0x0B to Reading(40.0, "40")))!!
        assertFalse(load.atIdle)
        assertTrue(load.ms > 0.0)
    }
}
