package io.github.paisupervip.hexdrive

import io.github.paisupervip.hexdrive.obd.INJ_MODELS
import io.github.paisupervip.hexdrive.obd.INJ_OFF_LABEL
import io.github.paisupervip.hexdrive.obd.InjState
import io.github.paisupervip.hexdrive.obd.PCX150_K97F
import io.github.paisupervip.hexdrive.obd.PCX150_LABEL
import io.github.paisupervip.hexdrive.obd.injChoices
import io.github.paisupervip.hexdrive.obd.injSelectionLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The one line the top bar shows: which fuel table is in force, and how it got there. */
class InjSelectionLabelTest {
    @Test
    fun automaticSaysTheNameItDetected() {
        assertEquals(PCX150_LABEL, injSelectionLabel(InjState.Active(PCX150_K97F), override = null))
    }

    @Test
    fun aManualChoiceSaysTheNameWePicked() {
        assertEquals(PCX150_LABEL, injSelectionLabel(InjState.Active(PCX150_K97F), override = "pcx150"))
    }

    @Test
    fun turnedOffSaysSoEvenThoughTheStateIsTheSameAsUnmatched() {
        // "off" and "auto with no match" both resolve to Unmatched, so the label has to look at
        // the override to tell the user which of the two they are actually in.
        assertEquals(INJ_OFF_LABEL, injSelectionLabel(InjState.Unmatched, override = "off"))
        assertEquals(INJ_OFF_LABEL, injSelectionLabel(InjState.Off, override = "off"))
    }

    @Test
    fun automaticWithoutAMatchSaysNotDetected() {
        assertEquals("ยังไม่ตรวจพบ", injSelectionLabel(InjState.Unmatched, override = null))
        // Before the calibration id has been read there is nothing to detect yet.
        assertEquals("ยังไม่ตรวจพบ", injSelectionLabel(InjState.Off, override = null))
    }

    @Test
    fun anUnknownChoiceFallsBackToWhatAutoWouldSay() {
        // resolveInj() treats an unknown id as auto, so the line must agree with the state.
        assertEquals("ยังไม่ตรวจพบ", injSelectionLabel(InjState.Unmatched, override = "ghost"))
        assertEquals(PCX150_LABEL, injSelectionLabel(InjState.Active(PCX150_K97F), override = "ghost"))
    }
}

/** The picker menu is built from the registry, so a new table file shows up without touching UI. */
class InjChoicesTest {
    @Test
    fun thePickerIsAutoThenEveryRegisteredModelThenOff() {
        val expected = listOf("ตรวจจับอัตโนมัติ") + INJ_MODELS.map { it.label } + listOf(INJ_OFF_LABEL)
        assertEquals(expected, injChoices().map { it.second })
    }

    @Test
    fun everyEntryResolvesBackToWhatTheStateWouldUse() {
        injChoices().forEach { (key, label) ->
            when (key) {
                null -> assertEquals("ตรวจจับอัตโนมัติ", label)
                "off" -> assertEquals(INJ_OFF_LABEL, label)
                else -> assertEquals(label, INJ_MODELS.first { it.id == key }.label)
            }
        }
    }

    @Test
    fun everyModelCarriesTheCalibrationPrefixAutoDetectsOn() {
        // Without a prefix the model is reachable only by hand — auto would never find it.
        assertTrue(INJ_MODELS.isNotEmpty())
        INJ_MODELS.forEach { model -> assertTrue("${model.id} has no calPrefix", model.calPrefix.isNotEmpty()) }
    }
}
