package io.github.paisupervip.hexdrive

import io.github.paisupervip.hexdrive.obd.PCX150_K97F_TABLE
import org.junit.Assert.assertEquals
import org.junit.Test

class InjLookupTest {
    @Test
    fun idleAt1700MatchesTheFactoryNote() {
        // xdf: "idle 2.1-2.3 ms @1700rpm" — 1.190 ms table + 0.916 ms dead time.
        assertEquals(2.106, PCX150_K97F_TABLE.pulseMs(1700.0, 40.0), 0.001)
    }

    @Test
    fun idleAnchorsFollowTheTable() {
        assertEquals(2.125, PCX150_K97F_TABLE.pulseMs(1650.0, 40.0), 0.001)  // 1209 us
        assertEquals(2.370, PCX150_K97F_TABLE.pulseMs(1300.0, 40.0), 0.001)  // 1454 us
        assertEquals(2.298, PCX150_K97F_TABLE.pulseMs(1400.0, 40.0), 0.001)  // 1382 us
    }

    @Test
    fun interpolatesBetweenRpmRows() {
        assertEquals(2.1155, PCX150_K97F_TABLE.pulseMs(1675.0, 40.0), 0.001) // midpoint of 1209 and 1190
    }

    @Test
    fun interpolatesBetweenMapColumns() {
        assertEquals(1.3355, PCX150_K97F_TABLE.pulseMs(8000.0, 13.0), 0.001) // midpoint of 346 and 493
    }

    @Test
    fun stoppedEngineReadsZero() {
        // Engine off but still connected: rpm is 0, nothing is being injected, so the table's
        // clamp to row 900 must not masquerade as a pulse width.
        assertEquals(0.0, PCX150_K97F_TABLE.pulseMs(0.0, 40.0), 0.0)
        assertEquals(0.0, PCX150_K97F_TABLE.pulseMs(0.0, 100.0), 0.0)
    }

    @Test
    fun clampsOutsideTheAxes() {
        assertEquals(2.400, PCX150_K97F_TABLE.pulseMs(500.0, 40.0), 0.001)   // low rpm -> row 900 (1484 us)
        assertEquals(7.044, PCX150_K97F_TABLE.pulseMs(1700.0, 200.0), 0.001) // high map -> col 24 (6128 us)
        // Duplicated 9600 rows: bracket width is zero; t is forced to 0, never NaN.
        assertEquals(PCX150_K97F_TABLE.pulseMs(9600.0, 40.0), PCX150_K97F_TABLE.pulseMs(20_000.0, 40.0), 0.0)
    }
}
