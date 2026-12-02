package io.github.paisupervip.hexdrive

import io.github.paisupervip.hexdrive.obd.InjState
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
    fun otherPcxCalIdsDoNotMatch() {
        listOf("0101990D01", "0102180D01", "HEXDRIVE-DEMOCAL").forEach {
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
    fun offOverrideShowsNoRowButKeepsThePicker() {
        assertEquals(InjState.Unmatched, resolveInj("off", "0102990D01", read = true))
    }

    @Test
    fun manualOverrideWorksWithoutACalId() {
        assertEquals(InjState.Active(PCX150_K97F), resolveInj("pcx150", null, read = false))
    }

    @Test
    fun unknownOverrideFallsBackToAuto() {
        assertEquals(InjState.Active(PCX150_K97F), resolveInj("bogus", "0102990D01", read = true))
        assertEquals(InjState.Unmatched, resolveInj("bogus", null, read = true))
    }
}
