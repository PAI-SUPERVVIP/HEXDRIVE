package io.github.paisupervip.hexdrive

import io.github.paisupervip.hexdrive.obd.InjState
import io.github.paisupervip.hexdrive.obd.PCX150_K36F
import io.github.paisupervip.hexdrive.obd.PCX150_K36S
import io.github.paisupervip.hexdrive.obd.PCX150_K97F
import io.github.paisupervip.hexdrive.obd.resolveInj
import org.junit.Assert.assertEquals
import org.junit.Test

class CalIdMatchTest {
    @Test
    fun calIdMatchActivatesThePcx150Table() {
        assertEquals(InjState.Active(PCX150_K97F), resolveInj(null, "0102990D01", read = true))
    }

    @Test
    fun eachCatalogModelDetectsOnItsOwnCalibrationId() {
        // Prefixes come from bin @0x788 and match the ids those ECUs report over $0904.
        assertEquals(InjState.Active(PCX150_K36F), resolveInj(null, "0101990D01", read = true))
        assertEquals(InjState.Active(PCX150_K36S), resolveInj(null, "0102180D01", read = true))
        assertEquals(InjState.Active(PCX150_K97F), resolveInj(null, "0102990D01", read = true))
    }

    @Test
    fun otherCalibrationIdsDoNotMatch() {
        listOf("HEXDRIVE-DEMOCAL", "0000000D01").forEach {
            assertEquals("$it must not match", InjState.Unmatched, resolveInj(null, it, read = true))
        }
    }

    @Test
    fun beforeTheReadNothingIsShown() {
        assertEquals(InjState.Off, resolveInj(null, null, read = false))
        assertEquals(InjState.Off, resolveInj("bogus", null, read = false))
    }

    @Test
    fun unansweredCalIdOpensThePicker() {
        assertEquals(InjState.Unmatched, resolveInj(null, null, read = true))
    }

    @Test
    fun aStaleOffChoiceFromAnOlderVersionFallsBackToAuto() {
        // The picker no longer offers "off"; an older install's stored choice just behaves
        // like any unknown id and resolves through auto-detection.
        assertEquals(InjState.Active(PCX150_K97F), resolveInj("off", "0102990D01", read = true))
    }

    @Test
    fun manualOverrideWorksWithoutACalId() {
        assertEquals(InjState.Active(PCX150_K97F), resolveInj("pcx150", null, read = false))
        assertEquals(InjState.Active(PCX150_K36F), resolveInj("pcx150-k36f", null, read = false))
        assertEquals(InjState.Active(PCX150_K36S), resolveInj("pcx150-k36s", null, read = false))
    }

    @Test
    fun unknownOverrideFallsBackToAuto() {
        assertEquals(InjState.Active(PCX150_K97F), resolveInj("bogus", "0102990D01", read = true))
        assertEquals(InjState.Unmatched, resolveInj("bogus", null, read = true))
    }
}
