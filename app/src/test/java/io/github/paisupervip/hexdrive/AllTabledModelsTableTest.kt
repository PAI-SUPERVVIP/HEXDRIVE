package io.github.paisupervip.hexdrive

import io.github.paisupervip.hexdrive.obd.INJ_MODELS
import io.github.paisupervip.hexdrive.obd.NEW_TABLED_MODELS
import io.github.paisupervip.hexdrive.obd.TABLED_MODELS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Facts every shipped table must hold: factory shapes, the live PID each model
 * reads its second axis from, and spot cells verified against the bins.
 */
class AllTabledModelsTableTest {
    @Test
    fun everyTableIsWellFormed() {
        assertEquals(57, INJ_MODELS.size)
        INJ_MODELS.forEach { model ->
            val t = model.table
            assertTrue("${model.id} axisPid", t.axisPid == 0x0B || t.axisPid == 0x11)
            assertTrue("${model.id} rpm axis", t.rpmAxis.size >= 2)
            assertTrue("${model.id} second axis", t.mapAxis.size >= 2)
            (1 until t.rpmAxis.size).forEach { assertTrue("${model.id} rpm sorted", t.rpmAxis[it - 1] <= t.rpmAxis[it]) }
            (1 until t.mapAxis.size).forEach { assertTrue("${model.id} axis sorted", t.mapAxis[it - 1] <= t.mapAxis[it]) }
            assertEquals("${model.id} cells", t.rpmAxis.size * t.mapAxis.size, t.iapUs.size)
            t.iapUs.forEach { assertTrue("${model.id} cell $it", it in 0..20000) }
            assertTrue("${model.id} dead time", t.deadTimeMs in 0.0..2.4)
        }
    }

    @Test
    fun sevenModelsReadMAPAndFiftyReadThrottle() {
        // Factory axes: the PCX family plus ADV160/PCX160 are manifold-pressure tables.
        assertEquals(7, INJ_MODELS.count { it.table.axisPid == 0x0B })
        assertEquals(50, INJ_MODELS.count { it.table.axisPid == 0x11 })
    }

    @Test
    fun anchorNotesAreTheOnlySourceOfDeadTimeAmongTheNewModels() {
        // p001.xdf note "Engine ON ig OFF 2.4 ms": 2.400 - 1.476 = 0.924 ms.
        // p020.xdf carries the same note over the same family table: 2.400 - 1.490 = 0.910 ms.
        // The other 52 new models carry no anchor note, so their tables report the
        // factory cell without an added dead time (disclosed in the report, not guessed).
        assertEquals(54, NEW_TABLED_MODELS.size)
        NEW_TABLED_MODELS.forEach { (id, model) ->
            when (id) {
                "p001" -> assertEquals(0.924, model.table.deadTimeMs, 1e-9)
                "p020" -> assertEquals(0.910, model.table.deadTimeMs, 1e-9)
                else -> assertEquals("$id must not invent a dead time", 0.0, model.table.deadTimeMs, 0.0)
            }
        }
        val adv = TABLED_MODELS["p001"]!!.table
        assertEquals(1476, adv.iapUs[0])
        assertEquals(35, adv.rpmAxis.size)
        assertEquals(25, adv.mapAxis.size)
        assertEquals(0x0B, adv.axisPid)
    }

    @Test
    fun p020ShipsThePcx150FamilyMapTable() {
        // Byte-identical IAP table to p019, its own TPS table, and the family anchor note.
        val t = TABLED_MODELS["p020"]!!.table
        assertEquals(0x0B, t.axisPid)
        assertEquals(29, t.rpmAxis.size)
        assertEquals(25, t.mapAxis.size)
        assertEquals(1490, t.iapUs[0])
        assertEquals(0.910, t.deadTimeMs, 1e-9)
        assertEquals(900, t.rpmAxis[0])
        assertEquals(9600, t.rpmAxis[28])
    }

    @Test
    fun bigEndianModelsReadTheirCellsBigEndian() {
        // p049/p059 z axes carry no mmedtypeflags: bytes 07 df mean 2015 us, not 57095.
        assertEquals(2015, TABLED_MODELS["p049"]!!.table.iapUs[0])
        assertEquals(4507, TABLED_MODELS["p059"]!!.table.iapUs[0])
    }

    @Test
    fun click110IsAThrottleTable() {
        // Alpha-N: the second axis is throttle percent, so the row needs 0x11, not 0x0B.
        val t = TABLED_MODELS["p002"]!!.table
        assertEquals(0x11, t.axisPid)
        assertEquals(1904, t.iapUs[0])
        assertEquals(0, t.mapAxis[0])
    }
}
