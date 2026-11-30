package io.github.paisupervip.hexdrive

import io.github.paisupervip.hexdrive.obd.Responsiveness
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResponsivenessTest {
    private val r = Responsiveness()

    @Test
    fun hidesOnTheThirdConsecutiveMissNotTheSecond() {
        assertFalse(r.miss(0x49))
        assertFalse(r.miss(0x49))
        assertTrue(r.miss(0x49))
        assertEquals(setOf(0x49), r.hiddenIds)
    }

    @Test
    fun aHitResetsTheMissStreak() {
        assertFalse(r.miss(0x49))
        assertFalse(r.miss(0x49))
        r.hit(0x49)
        assertFalse(r.miss(0x49))
        assertFalse(r.miss(0x49))
        assertEquals(emptySet<Int>(), r.hiddenIds)
    }

    @Test
    fun anAnswerBringsAHiddenPidBack() {
        repeat(3) { r.miss(0x4A) }
        assertEquals(setOf(0x4A), r.hiddenIds)
        assertTrue(r.hit(0x4A))
        assertEquals(emptySet<Int>(), r.hiddenIds)
        assertFalse(r.hit(0x4A)) // already visible: nothing changed
    }

    @Test
    fun sweepReprobesHiddenPidsEveryFifthCallAndSkipsWatchedOnes() {
        val watched = listOf(0x0C, 0x0D)
        repeat(3) { r.miss(0x49) } // misses do not advance the cadence
        assertEquals(watched, r.sweep(watched)) // 1
        assertEquals(watched, r.sweep(watched)) // 2
        assertEquals(emptyList<Int>(), r.sweep(emptyList())) // 3: cadence holds with nothing watched
        assertEquals(emptyList<Int>(), r.sweep(emptyList())) // 4
        assertEquals(watched + 0x49, r.sweep(watched)) // 5: re-probe frame
        assertEquals(watched, r.sweep(watched)) // 6: quiet again
        repeat(8) { r.sweep(watched) } // 7..14
        // 15th call is a probe frame: a hidden pid already in the sweep is not duplicated
        val withHidden = listOf(0x0C, 0x0D, 0x49)
        assertEquals(withHidden, r.sweep(withHidden))
    }

    @Test
    fun resetForgetsEverything() {
        repeat(3) { r.miss(0x49) }
        r.reset()
        assertEquals(emptySet<Int>(), r.hiddenIds)
        assertFalse(r.miss(0x49)) // streak restarted from zero
    }
}
