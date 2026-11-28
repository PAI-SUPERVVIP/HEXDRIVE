package io.github.foadsf.openobd

import io.github.foadsf.openobd.obd.LIVE_ORDER
import io.github.foadsf.openobd.obd.MONITOR_TH
import io.github.foadsf.openobd.obd.Monitor
import io.github.foadsf.openobd.obd.Readiness
import io.github.foadsf.openobd.obd.TH_NAMES
import io.github.foadsf.openobd.obd.decodeReadiness
import io.github.foadsf.openobd.obd.hex2
import io.github.foadsf.openobd.obd.isKnownPid
import io.github.foadsf.openobd.obd.knownPidIds
import io.github.foadsf.openobd.obd.milText
import io.github.foadsf.openobd.obd.orderLive
import io.github.foadsf.openobd.obd.pidInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PidLabelTest {
    @Test
    fun thaiLabelsAreBackedByRealPids() {
        TH_NAMES.forEach { (id, label) ->
            assertTrue("PID ${hex2(id)} has no definition", isKnownPid(id))
            assertTrue("PID ${hex2(id)} label is blank", label.isNotBlank())
        }
    }

    @Test
    fun displayFallsBackToEnglishName() {
        assertEquals("รอบเครื่องยนต์", pidInfo(0x0C).display)
        // Phase 2 gave every defined pid a Thai label (0x04 was the phase-1 example);
        // its English name survives for reports — pinned in englishNameSurvivesForReports.
        assertEquals("ภาระเครื่องยนต์", pidInfo(0x04).display)
        // The fallback path now applies only to pids with no definition at all.
        assertEquals(pidInfo(0x69).name, pidInfo(0x69).display)
        assertEquals("PID 69", pidInfo(0x69).display)
    }

    @Test
    fun englishNameSurvivesForReports() {
        assertEquals("Engine speed", pidInfo(0x0C).name)
        assertEquals("Engine load", pidInfo(0x04).name)
        assertEquals("Short-term fuel trim B1", pidInfo(0x06).name)
    }

    @Test
    fun undefinedPidStaysRaw() {
        assertFalse(isKnownPid(0x69))
        assertEquals("PID 69", pidInfo(0x69).name)
        assertEquals("PID 69", pidInfo(0x69).display)
    }

    @Test
    fun liveOrderHasNoUnknownOrDuplicateIds() {
        assertEquals(15, LIVE_ORDER.size)
        assertEquals(LIVE_ORDER.toSet().size, LIVE_ORDER.size)
        LIVE_ORDER.forEach { assertTrue("PID ${hex2(it)} has no definition", isKnownPid(it)) }
    }

    @Test
    fun orderLiveIsAPermutationOfItsInput() {
        val given = listOf(0x0D, 0x04, 0x0C, 0x69)
        assertEquals(given.size, orderLive(given).size)
        assertEquals(given.toSet(), orderLive(given).toSet())
        assertEquals(emptyList<Int>(), orderLive(emptyList()))
    }

    @Test
    fun orderLiveSortsListedFirstThenAscending() {
        val supported = listOf(0x69, 0x0D, 0x04, 0x0C, 0x05)
        assertEquals(listOf(0x0C, 0x05, 0x0D, 0x04, 0x69), orderLive(supported))
    }

    @Test
    fun milTextIsNullWhenReadinessIsUnknown() {
        assertNull(milText(null))
    }

    @Test
    fun milTextReportsTheLamp() {
        val on = Readiness(true, 2, false, listOf(Monitor("Misfire", true, true)))
        val off = Readiness(false, 0, false, emptyList())
        assertEquals("เปิด", milText(on))
        assertEquals("ปิด", milText(off))
    }

    @Test
    fun everyDefinedPidHasAThaiLabel() {
        val ids = knownPidIds()
        assertEquals(ids.size, TH_NAMES.size)
        ids.forEach { assertTrue("PID ${hex2(it)} missing Thai label", it in TH_NAMES) }
        TH_NAMES.forEach { (id, label) ->
            assertTrue("PID ${hex2(id)} has no definition", isKnownPid(id))
            assertTrue("PID ${hex2(id)} label is blank", label.isNotBlank())
        }
    }

    @Test
    fun approvedPhaseOneLabelsUnchanged() {
        assertEquals("การปรับชดเชยการฉีดน้ำมันระยะสั้น (STFT)", pidInfo(0x06).display)
        assertEquals("ส่วนผสมระหว่างอากาศต่อน้ำมันเชื้อเพลิง", pidInfo(0x44).display)
        assertEquals("สถานะของเกียร์", pidInfo(0xA4).display)
    }

    @Test
    fun everyReadinessMonitorHasAThaiLabel() {
        val spark = decodeReadiness(intArrayOf(0x00, 0x00, 0xFF, 0xFF))
        val diesel = decodeReadiness(intArrayOf(0x00, 0x08, 0xFF, 0xFF))
        val monitors = (spark.monitors + diesel.monitors).distinctBy { it.name }
        assertTrue("expected the full monitor set", monitors.size >= 16)
        monitors.forEach { m ->
            assertTrue("monitor ${m.name} missing Thai label", m.name in MONITOR_TH)
            assertNotEquals("monitor ${m.name} label fell back to English", m.name, m.display)
        }
    }

    @Test
    fun decodeSmoke() {
        assertEquals(2000.0, pidInfo(0x0C).decode(intArrayOf(0x1F, 0x40)).value!!, 0.0)
        assertEquals(83.0, pidInfo(0x05).decode(intArrayOf(0x7B)).value!!, 0.0)
        assertEquals(100.0, pidInfo(0x11).decode(intArrayOf(0xFF)).value!!, 0.0)
    }
}
