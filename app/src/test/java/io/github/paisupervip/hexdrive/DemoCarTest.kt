package io.github.paisupervip.hexdrive

import io.github.paisupervip.hexdrive.elm.DemoCar
import io.github.paisupervip.hexdrive.elm.DemoTransport
import io.github.paisupervip.hexdrive.elm.Elm327
import io.github.paisupervip.hexdrive.obd.DtcKind
import io.github.paisupervip.hexdrive.obd.InjState
import io.github.paisupervip.hexdrive.obd.Obd
import io.github.paisupervip.hexdrive.obd.PCX150_K97F
import io.github.paisupervip.hexdrive.obd.resolveInj
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The whole stack — framing, ELM327 link, services — against the simulated car. */
class DemoCarTest {
    private fun withCar(car: DemoCar = DemoCar.STANDARD, block: suspend (Obd) -> Unit) = runBlocking {
        val t = DemoTransport(latencyMs = 1, car = car)
        t.open()
        val obd = Obd(Elm327(t))
        assertEquals("ELM327 v1.5", obd.resetAdapter())
        block(obd)
        t.close()
    }

    @Test
    fun connectsAndReadsLiveData() = withCar { obd ->
        val probe = obd.probe()
        assertTrue(probe.online)
        assertEquals("ISO 15765-4 (CAN 11/500)", probe.protocol)
        val supported = obd.supported(1)
        assertTrue(0x0C in supported && 0x42 in supported && 0xA6 in supported)
        val rpm = obd.readPid(0x0C)!!
        assertEquals(2, rpm.size)
        assertTrue(obd.voltage()!!.endsWith("V"))
    }

    @Test
    fun protocolSearchFindsWhatTheAutomaticSearchMisses() = withCar(DemoCar.SEARCH_MISSES) { obd ->
        val probe = obd.probe()
        assertFalse(probe.online)
        assertEquals("UNABLE TO CONNECT", probe.error)
        val tried = obd.scanProtocols()
        assertEquals(listOf(1, 2, 3, 4, 5, 6), tried.map { it.protocol })
        assertEquals("BUS INIT: ...ERROR", tried[2].error)
        assertNull(tried.last().error)
        assertEquals(6, obd.protocolChoice)
        assertEquals(2, obd.readPid(0x0C)!!.size)
    }

    @Test
    fun protocolSearchWithNoAnswerReportsEachAndStaysUsable() = withCar(DemoCar.NO_OBD) { obd ->
        val tried = obd.scanProtocols()
        assertEquals((1..9).toList(), tried.map { it.protocol })
        assertTrue(tried.all { it.error == "UNABLE TO CONNECT" })
        assertEquals(0, obd.protocolChoice)
        assertEquals("A6", obd.raw("ATDPN").trim()) // back on automatic search
    }

    @Test
    fun readsAndClearsCodes() = withCar { obd ->
        obd.probe()
        assertEquals(listOf("P0171", "P0420"), obd.readDtcs(DtcKind.STORED).first.map { it.code })
        assertEquals(listOf("P0300"), obd.readDtcs(DtcKind.PENDING).first.map { it.code })
        assertEquals(listOf("P0420"), obd.readDtcs(DtcKind.PERMANENT).first.map { it.code })
        assertTrue(obd.readiness()!!.milOn)
        assertEquals("P0171", obd.freezeFrame()!!.dtc)

        assertNull(obd.clearDtcs())
        assertTrue(obd.readDtcs(DtcKind.STORED).first.isEmpty())
        assertEquals(listOf("P0420"), obd.readDtcs(DtcKind.PERMANENT).first.map { it.code })
        assertNull(obd.freezeFrame())
    }

    @Test
    fun readsVehicleInfoAcrossMultiFrameAndEcus() = withCar { obd ->
        obd.probe()
        val info = obd.vehicleInfo()
        assertEquals("DEMO0PENOBD000001", info.vin)
        assertEquals(listOf("7E8", "7E9"), info.ecus.map { it.ecu })
        assertEquals("ECM – EngineControl", info.ecus[0].name)
        assertEquals(listOf("0102990D01"), info.ecus[0].calibrations)
        assertEquals(listOf("1A2B3C4D"), info.ecus[0].cvns)
    }

    @Test
    fun monitorTestsFlagTheFailingCatalyst() = withCar { obd ->
        obd.probe()
        val tests = obd.tests()!!
        assertEquals(3, tests.size)
        assertEquals(listOf("Catalyst B1"), tests.filterNot { it.passed }.map { it.midName })
    }

    @Test
    fun terminalChangesAreUndoneBeforeTheNextRequest() = withCar { obd ->
        obd.probe()
        obd.raw("ATH0")
        obd.raw("ATE1")
        // Headers back on and echo off again, so framing still parses.
        assertEquals(2, obd.readPid(0x0C)!!.size)
        assertEquals("DEMO0PENOBD000001", obd.vehicleInfo().vin)
    }

    @Test
    fun adapterCheckSpotsTheCloneAndLeavesTheLinkWorking() = withCar { obd ->
        obd.probe()
        val report = obd.checkAdapter()
        assertEquals("1.5", report.claimed)
        assertEquals("1.4", report.behavesLike)
        assertFalse(report.acceptsAnything)
        assertTrue(report.missingForApp.isEmpty())
        assertTrue("never made" in report.verdict)
        assertEquals(listOf("P0171", "P0420"), obd.readDtcs(DtcKind.STORED).first.map { it.code })
    }

    @Test
    fun readsTheCalibrationIdOnItsOwn() = withCar { obd ->
        obd.probe()
        assertEquals("0102990D01", obd.calibrationId())
    }

    @Test
    fun demoCalIdActivatesThePcx150TableOnItsOwn() = withCar { obd ->
        // The simulated car must auto-select the INJ table the way the real one does, so the
        // readout can be exercised without a bike on the bench.
        obd.probe()
        assertEquals(InjState.Active(PCX150_K97F), resolveInj(null, obd.calibrationId(), read = true))
    }
}
