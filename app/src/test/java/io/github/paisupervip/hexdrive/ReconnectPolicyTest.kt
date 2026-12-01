package io.github.paisupervip.hexdrive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReconnectPolicyTest {
    @Test
    fun delayFollowsTheDocumentedSchedule() {
        assertEquals(
            listOf(1_000L, 2_000L, 4_000L, 8_000L, 16_000L, 16_000L, 16_000L, 16_000L),
            (1..8).map { ReconnectPolicy.delayMs(it) },
        )
    }

    @Test
    fun maxAttemptsIsEight() {
        assertEquals(8, ReconnectPolicy.MAX)
    }

    @Test
    fun delayIsNullOutsideTheBudget() {
        assertNull(ReconnectPolicy.delayMs(0))
        assertNull(ReconnectPolicy.delayMs(ReconnectPolicy.MAX + 1))
    }

    @Test
    fun budgetTotalsSeventyNineSeconds() {
        assertEquals(79_000L, (1..ReconnectPolicy.MAX).sumOf { ReconnectPolicy.delayMs(it)!! })
    }
}
