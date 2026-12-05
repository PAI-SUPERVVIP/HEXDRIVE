package io.github.paisupervip.hexdrive

import io.github.paisupervip.hexdrive.obd.CATALOG_MODELS
import io.github.paisupervip.hexdrive.obd.INJ_MODELS
import io.github.paisupervip.hexdrive.obd.InjState
import io.github.paisupervip.hexdrive.obd.PCX150_K36F
import io.github.paisupervip.hexdrive.obd.PCX150_K36F_TABLE
import io.github.paisupervip.hexdrive.obd.PCX150_K36S
import io.github.paisupervip.hexdrive.obd.PCX150_K36S_TABLE
import io.github.paisupervip.hexdrive.obd.TABLED_MODELS
import io.github.paisupervip.hexdrive.obd.resolveInj
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The two other PCX150 tables from the catalog: p019 (K36F-T01) and p021 (K36S-T31). */
class Pcx150K36FuelTableTest {
    @Test
    fun k36fIsTwentyNineRowsOfTwentyFiveColumns() {
        val t = PCX150_K36F_TABLE
        assertEquals(29, t.rpmAxis.size)
        assertEquals(25, t.mapAxis.size)
        assertEquals(725, t.iapUs.size)
        assertEquals(listOf(900, 1100, 9600), listOf(t.rpmAxis[0], t.rpmAxis[1], t.rpmAxis[28]))
        // Unlike p022's 9 kPa, the K36 map axis starts at 0 kPa.
        assertEquals(listOf(0, 39, 98), listOf(t.mapAxis[0], t.mapAxis[5], t.mapAxis[24]))
    }

    @Test
    fun k36sIsThirtyFiveRowsOfTwentyFiveColumns() {
        val t = PCX150_K36S_TABLE
        assertEquals(35, t.rpmAxis.size)
        assertEquals(25, t.mapAxis.size)
        assertEquals(875, t.iapUs.size)
        assertEquals(9600, t.rpmAxis[34])
        assertEquals(0, t.mapAxis[0])
    }

    @Test
    fun bothK36TablesShareTheRow900CellAndFamilyDeadTime() {
        // p021.xdf carries no anchor note of its own: its dead time is the family anchor
        // (2.400 ms, the note on p019.xdf) minus its row-900 cell — identical to p019's.
        assertEquals(1490, PCX150_K36F_TABLE.iapUs[0])
        assertEquals(1490, PCX150_K36S_TABLE.iapUs[0])
        assertEquals(0.910, PCX150_K36F_TABLE.deadTimeMs, 1e-9)
        assertEquals(0.910, PCX150_K36S_TABLE.deadTimeMs, 1e-9)
    }

    @Test
    fun pulseWidthsFollowTheFactoryAnchors() {
        // Same derivation as p022: the clamped low-rpm row reproduces the 2.400 ms anchor...
        assertEquals(2.400, PCX150_K36F_TABLE.pulseMs(500.0, 40.0), 0.001)
        assertEquals(2.400, PCX150_K36S_TABLE.pulseMs(500.0, 40.0), 0.001)
        // ...and 1700 rpm: 1.132 ms table cell + 0.910 ms dead time.
        assertEquals(2.042, PCX150_K36F_TABLE.pulseMs(1700.0, 40.0), 0.001)
        assertEquals(2.042, PCX150_K36S_TABLE.pulseMs(1700.0, 40.0), 0.001)
        // Engine stopped reads zero, like every other table.
        assertEquals(0.0, PCX150_K36F_TABLE.pulseMs(0.0, 40.0), 0.0)
        assertEquals(0.0, PCX150_K36S_TABLE.pulseMs(0.0, 40.0), 0.0)
    }

    @Test
    fun theRegistryOffersEveryCatalogModelInThePicker() {
        // Every picker entry computes INJ — except the two factory tables that are
        // volumes (mm3/st) and cannot become a pulse width.
        val withoutTable = setOf("p006", "p010")
        val expected = CATALOG_MODELS.map { it.id }.filterNot { it in withoutTable }.toSet()
        assertEquals(expected, TABLED_MODELS.keys)
        CATALOG_MODELS.forEach { model ->
            val state = resolveInj(model.id, null, read = false)
            if (model.id in withoutTable) {
                assertTrue("$model must stay name-only", state !is InjState.Active)
            } else {
                assertTrue("$model must compute", state is InjState.Active)
            }
        }
        assertEquals(TABLED_MODELS.size, INJ_MODELS.size)
    }
}
