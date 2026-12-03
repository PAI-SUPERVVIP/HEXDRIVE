package io.github.paisupervip.hexdrive

import io.github.paisupervip.hexdrive.obd.PCX150_K97F
import io.github.paisupervip.hexdrive.obd.PCX150_K97F_TABLE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Pcx150FuelTableTest {
    @Test
    fun axesMatchTheFactoryBin() {
        val t = PCX150_K97F_TABLE
        assertEquals(35, t.rpmAxis.size)
        assertEquals(listOf(900, 1100, 1300, 1400, 1700), listOf(t.rpmAxis[0], t.rpmAxis[1], t.rpmAxis[2], t.rpmAxis[3], t.rpmAxis[7]))
        assertEquals(9600, t.rpmAxis[34])
        assertEquals(25, t.mapAxis.size)
        assertEquals(listOf(9, 39, 98), listOf(t.mapAxis[0], t.mapAxis[5], t.mapAxis[24]))
    }

    @Test
    fun tableIsThirtyFiveRowsOfTwentyFiveColumns() {
        assertEquals(875, PCX150_K97F_TABLE.iapUs.size)
    }

    @Test
    fun idleAnchorsAreIntact() {
        val t = PCX150_K97F_TABLE
        assertEquals(1484, t.iapUs[0])      // 900 rpm, first column
        assertEquals(1454, t.iapUs[2 * 25]) // 1300
        assertEquals(1382, t.iapUs[3 * 25]) // 1400
        assertEquals(1209, t.iapUs[6 * 25]) // 1650
        assertEquals(1190, t.iapUs[7 * 25]) // 1700
    }

    @Test
    fun constantsAreFactoryDerived() {
        assertEquals(0.916, PCX150_K97F_TABLE.deadTimeMs, 1e-9)
        assertEquals("010299", PCX150_K97F.calPrefix)
        assertEquals("PCX150 2020 (K97F-T01)", PCX150_K97F.label)
        assertTrue("table cells are sane microseconds", PCX150_K97F_TABLE.iapUs.all { it in 0..20_000 })
    }
}
