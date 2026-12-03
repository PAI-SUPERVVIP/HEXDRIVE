package io.github.paisupervip.hexdrive

import io.github.paisupervip.hexdrive.obd.INJ_SLOT
import io.github.paisupervip.hexdrive.obd.gaugeSlots
import org.junit.Assert.assertEquals
import org.junit.Test

class GaugeSlotsTest {
    @Test fun dropsChoicesTheCarNoLongerAnswers() {
        // 0x49 hid ⇒ it left `gaugeable`; the saved choice must not block the slot.
        assertEquals(listOf(0x0C, 0x05), gaugeSlots(listOf(0x49, 0x0C), listOf(0x0C, 0x05), 8))
    }

    @Test fun fillsGapsInGaugeableOrderAndCapsAtMax() {
        assertEquals(listOf(0x0C, 0x05, 0x46), gaugeSlots(listOf(0x0C), listOf(0x0C, 0x05, 0x46, 0x10), 3))
    }

    @Test fun survivesAnUnhidingRecomputingTheSameChoices() {
        // 0x49 answers again ⇒ gaugeable regrows, the saved choice leads the new list
        // (and the gap-fill still tops it up with 0x05, as pinned by the test above).
        assertEquals(listOf(0x49, 0x0C, 0x05), gaugeSlots(listOf(0x49, 0x0C), listOf(0x0C, 0x05, 0x49), 8))
    }

    @Test fun keepsAnInjChoiceEvenThoughItIsNotPollable() {
        // INJ is a valid value for a gauge slot but is not a J1979 pid, so it never shows up in
        // `gaugeable` — the saved choice must survive the filter and hold its position.
        assertEquals(
            listOf(INJ_SLOT, 0x0C, 0x05),
            gaugeSlots(listOf(INJ_SLOT, 0x0C), listOf(0x0C, 0x05), 8),
        )
    }

    @Test fun neverGapFillsAnEmptySlotWithInj() {
        // INJ is opt-in: a slot only ever shows it when the user picked it.
        assertEquals(listOf(0x0C, 0x05), gaugeSlots(emptyList(), listOf(0x0C, 0x05), 8))
    }
}
