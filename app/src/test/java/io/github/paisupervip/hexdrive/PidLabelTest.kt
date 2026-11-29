package io.github.paisupervip.hexdrive

import io.github.paisupervip.hexdrive.obd.DTC_TH
import io.github.paisupervip.hexdrive.obd.Dtc
import io.github.paisupervip.hexdrive.obd.DtcKind
import io.github.paisupervip.hexdrive.obd.LIVE_ORDER
import io.github.paisupervip.hexdrive.obd.MONITOR_TH
import io.github.paisupervip.hexdrive.obd.Monitor
import io.github.paisupervip.hexdrive.obd.Readiness
import io.github.paisupervip.hexdrive.obd.TH_NAMES
import io.github.paisupervip.hexdrive.obd.decodeReadiness
import io.github.paisupervip.hexdrive.obd.describeDtc
import io.github.paisupervip.hexdrive.obd.describeDtcTh
import io.github.paisupervip.hexdrive.obd.dtcArea
import io.github.paisupervip.hexdrive.obd.hex2
import io.github.paisupervip.hexdrive.obd.isKnownPid
import io.github.paisupervip.hexdrive.obd.knownDtcCodes
import io.github.paisupervip.hexdrive.obd.knownPidIds
import io.github.paisupervip.hexdrive.obd.milText
import io.github.paisupervip.hexdrive.obd.orderLive
import io.github.paisupervip.hexdrive.obd.pidInfo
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
    fun everyKnownDtcHasAThaiDescription() {
        val codes = knownDtcCodes()
        assertEquals(codes.size, DTC_TH.size)
        codes.forEach { code ->
            assertTrue("DTC $code missing Thai description", code in DTC_TH)
            assertTrue("DTC $code Thai description blank", DTC_TH[code]!!.isNotBlank())
        }
    }

    @Test
    fun thaiAndEnglishDtcDescriptionsCoexist() {
        val d = Dtc("P0171", DtcKind.STORED, "ECU1")
        assertEquals("ส่วนผสมบางเกินไป (ธนาคาร 1)", d.display)
        assertEquals("System too lean (bank 1)", d.description)
    }

    @Test
    fun generatedDtcSentencesAreThai() {
        assertEquals("ตรวจพบการติดสะดุดของกระบอกสูบ 5", describeDtcTh("P0305"))
        assertEquals("วงจรหัวฉีดกระบอกสูบ 7 ทำงานผิดพลาด", describeDtcTh("P0207"))
        assertTrue("fallback must be Thai", describeDtcTh("P9999").startsWith("ไม่มีคำอธิบาย"))
        // English side untouched
        assertEquals("Cylinder 5 misfire detected", describeDtc("P0305"))
        assertEquals("No description in the built-in list. Look it up online or in the workshop manual.", describeDtc("P9999"))
    }

    @Test
    fun kindLabelsAreThaiOnScreenAndEnglishInReports() {
        assertEquals("Stored", DtcKind.STORED.title)
        assertEquals("จัดเก็บแล้ว", DtcKind.STORED.displayTitle)
        DtcKind.entries.forEach { k ->
            assertTrue("${k.title} missing Thai title", k.displayTitle.isNotBlank())
            assertNotEquals(k.note, k.displayNote)
        }
    }

    @Test
    fun areaIsThai() {
        assertEquals("มาตรฐานสากล · การวัดเชื้อเพลิงและอากาศ", dtcArea("P0171"))
    }

    @Test
    fun decodeSmoke() {
        assertEquals(2000.0, pidInfo(0x0C).decode(intArrayOf(0x1F, 0x40)).value!!, 0.0)
        assertEquals(83.0, pidInfo(0x05).decode(intArrayOf(0x7B)).value!!, 0.0)
        assertEquals(100.0, pidInfo(0x11).decode(intArrayOf(0xFF)).value!!, 0.0)
    }
}
