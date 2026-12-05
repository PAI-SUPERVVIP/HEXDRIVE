package io.github.paisupervip.hexdrive

import io.github.paisupervip.hexdrive.obd.FuelTable
import io.github.paisupervip.hexdrive.obd.PCX150_K97F_TABLE
import org.junit.Assert.assertEquals
import org.junit.Test

/** Which live PID each table's second axis is read from. */
class FuelTableAxisPidTest {
    @Test
    fun shippedTablesDefaultToManifoldPressure() {
        assertEquals(0x0B, PCX150_K97F_TABLE.axisPid)
    }

    @Test
    fun aTableCanNameAnotherAxis() {
        val t = FuelTable(intArrayOf(1000), intArrayOf(0, 50), intArrayOf(1, 2), 0.0, axisPid = 0x11)
        assertEquals(0x11, t.axisPid)
    }
}
