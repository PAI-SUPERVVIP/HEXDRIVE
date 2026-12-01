package io.github.paisupervip.hexdrive

/**
 * The auto-reconnect backoff schedule. Pure and stateless: [Session] owns the
 * attempt counter, this object only says how long to wait before attempt N and
 * when the budget is spent.
 */
object ReconnectPolicy {
    /** Attempts before the app gives up and shows the failed state. */
    const val MAX: Int = 8

    private val SCHEDULE = listOf(1_000L, 2_000L, 4_000L, 8_000L, 16_000L, 16_000L, 16_000L, 16_000L)

    /** Milliseconds to wait before 1-based [attempt], or null when the budget is spent. */
    fun delayMs(attempt: Int): Long? = SCHEDULE.getOrNull(attempt - 1)
}
