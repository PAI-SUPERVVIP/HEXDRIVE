package io.github.paisupervip.hexdrive

import io.github.paisupervip.hexdrive.obd.CAL_ID_PREFIX
import io.github.paisupervip.hexdrive.obd.DEAD_TIME_MS
import io.github.paisupervip.hexdrive.obd.IAP_US
import io.github.paisupervip.hexdrive.obd.MAP_AXIS
import io.github.paisupervip.hexdrive.obd.PCX150_LABEL
import io.github.paisupervip.hexdrive.obd.RPM_AXIS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Pcx150FuelTableTest {
    @Test
    fun axesMatchTheFactoryBin() {
        assertEquals(35, RPM_AXIS.size)
        assertEquals(listOf(900, 1100, 1300, 1400, 1700), listOf(RPM_AXIS[0], RPM_AXIS[1], RPM_AXIS[2], RPM_AXIS[3], RPM_AXIS[7]))
        assertEquals(9600, RPM_AXIS[34])
        assertEquals(25, MAP_AXIS.size)
        assertEquals(listOf(9, 39, 98), listOf(MAP_AXIS[0], MAP_AXIS[5], MAP_AXIS[24]))
    }

    @Test
    fun tableIsThirtyFiveRowsOfTwentyFiveColumns() {
        assertEquals(875, IAP_US.size)
    }

    @Test
    fun idleAnchorsAreIntact() {
        assertEquals(1484, IAP_US[0])          // 900 rpm, first column
        assertEquals(1454, IAP_US[2 * 25])     // 1300
        assertEquals(1382, IAP_US[3 * 25])     // 1400
        assertEquals(1209, IAP_US[6 * 25])     // 1650
        assertEquals(1190, IAP_US[7 * 25])     // 1700
    }

    @Test
    fun constantsAreFactoryDerived() {
        assertEquals(0.916, DEAD_TIME_MS, 1e-9)
        assertEquals("010299", CAL_ID_PREFIX)
        assertEquals("PCX150 2020 (K97F-T01)", PCX150_LABEL)
        assertTrue("table cells are sane microseconds", IAP_US.all { it in 0..20_000 })
    }
}
