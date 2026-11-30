package io.github.paisupervip.hexdrive.obd

/**
 * Learns which of the advertised PIDs the ECU actually answers, so the live
 * screen can drop rows the ECU never replies to. A PID hides after
 * [missLimit] consecutive misses and returns on the first real answer;
 * [sweep] re-probes the hidden set every [probeEvery]-th call. Pure and
 * synchronous — the Session poll loop drives it.
 */
class Responsiveness(val missLimit: Int = 3, val probeEvery: Int = 5) {
    private val misses = mutableMapOf<Int, Int>()
    private var hidden = setOf<Int>()
    private var sweepCount = 0

    /** PIDs currently hidden from the live screen. */
    val hiddenIds: Set<Int> get() = hidden

    /** Records an unanswered read; true iff this miss hid the PID. */
    fun miss(pid: Int): Boolean {
        if (pid in hidden) return false
        val n = (misses[pid] ?: 0) + 1
        misses[pid] = n
        if (n < missLimit) return false
        hidden = hidden + pid
        return true
    }

    /** Records a real answer; true iff this answer unhid the PID. */
    fun hit(pid: Int): Boolean {
        misses.remove(pid)
        if (pid !in hidden) return false
        hidden = hidden - pid
        return true
    }

    /**
     * The set to poll this sweep: [watched] plus, every [probeEvery]-th call,
     * the hidden PIDs it does not already contain.
     */
    fun sweep(watched: List<Int>): List<Int> {
        sweepCount++
        if (sweepCount % probeEvery != 0 || hidden.isEmpty()) return watched
        return watched + (hidden - watched.toSet())
    }

    /** A new connection may be a different car. */
    fun reset() {
        misses.clear()
        hidden = setOf()
        sweepCount = 0
    }
}
