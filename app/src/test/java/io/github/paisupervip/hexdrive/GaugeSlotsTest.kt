package io.github.paisupervip.hexdrive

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
}
