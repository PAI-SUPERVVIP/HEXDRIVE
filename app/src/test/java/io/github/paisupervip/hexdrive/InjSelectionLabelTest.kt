package io.github.paisupervip.hexdrive

import io.github.paisupervip.hexdrive.obd.INJ_MODELS
import io.github.paisupervip.hexdrive.obd.InjState
import io.github.paisupervip.hexdrive.obd.PCX150_K97F
import io.github.paisupervip.hexdrive.obd.injChoices
import io.github.paisupervip.hexdrive.obd.injSelectionLabel
import io.github.paisupervip.hexdrive.obd.resolveInj
import org.junit.Assert.assertEquals
import org.junit.Test

/** The one line the top bar shows: which model is in force, and how it got there. */
class InjSelectionLabelTest {
    @Test
    fun automaticSaysTheNameItDetected() {
        assertEquals(PCX150_K97F.label, injSelectionLabel(InjState.Active(PCX150_K97F)))
    }

    @Test
    fun aManualChoiceSaysTheNameWePicked() {
        // The label only ever sees the resolved state, so a manual pick reads like a detection.
        assertEquals(PCX150_K97F.label, injSelectionLabel(resolveInj("pcx150", null, read = false)))
    }

    @Test
    fun automaticWithoutAMatchSaysNotDetected() {
        assertEquals("ยังไม่ตรวจพบ", injSelectionLabel(InjState.Unmatched))
        // Before the calibration id has been read there is nothing to detect yet.
        assertEquals("ยังไม่ตรวจพบ", injSelectionLabel(InjState.Off))
    }

    @Test
    fun anUnknownChoiceFallsBackToWhatAutoWouldSay() {
        // resolveInj() treats an unknown id as auto, so the line must agree with that state.
        assertEquals("ยังไม่ตรวจพบ", injSelectionLabel(resolveInj("ghost", null, read = true)))
        assertEquals(PCX150_K97F.label, injSelectionLabel(resolveInj("ghost", "0102990D01", read = true)))
    }
}

/** The picker menu is built from the catalog, so a new model shows up without touching UI. */
class InjChoicesTest {
    @Test
    fun everyEntryResolvesBackToWhatTheStateWouldUse() {
        // Each row must read the same way in the top bar once picked, table or no table.
        injChoices().forEach { (key, label) ->
            when (key) {
                null -> assertEquals("ตรวจจับอัตโนมัติ", label)
                else -> assertEquals(label, injSelectionLabel(resolveInj(key, null, read = false)))
            }
        }
    }

    @Test
    fun onlyModelsWithACalibrationPrefixAreAutoDetected() {
        // The catalog carries no calibration ids: those 53 models are reachable only by hand.
        val prefixes = INJ_MODELS.map { it.calPrefix }.filter { it.isNotEmpty() }
        assertEquals(setOf("010199", "010218", "010299"), prefixes.toSet())
        assertEquals(prefixes.size, prefixes.distinct().size)
    }

    @Test
    fun autoNeverMatchesAModelWithoutACalibrationPrefix() {
        // An empty prefix must not swallow every calibration id that comes along.
        assertEquals(InjState.Unmatched, resolveInj(null, "9999990D01", read = true))
    }
}
