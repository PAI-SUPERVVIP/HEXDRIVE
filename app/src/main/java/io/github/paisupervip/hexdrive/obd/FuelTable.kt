package io.github.paisupervip.hexdrive.obd

/**
 * One factory fuel table: RPM x axis -> injector on-time in microseconds, plus the
 * injector dead time that turns that on-time into a pulse width. Every model ships
 * its own generated table file; [resolveInj] picks one by the calibration id the
 * ECU reports (or the user's manual choice). [axisPid] names the live PID the second
 * axis ([mapAxis]) is read from: manifold pressure for the MAP tables, throttle
 * position for the alpha-N ones — the parameter names keep their MAP spelling for
 * every model.
 */
class FuelTable(
    val rpmAxis: IntArray,
    val mapAxis: IntArray,
    val iapUs: IntArray,
    val deadTimeMs: Double,
    /**
     * Which live PID [mapAxis] is read from: `0x0B` manifold pressure (kPa) or
     * `0x11` throttle position (%). Defaults to `0x0B` so the shipped PCX files are
     * untouched; every generated table states its own.
     */
    val axisPid: Int = 0x0B,
) {
    /**
     * Pulse width in milliseconds: bilinear lookup of [iapUs] by RPM and the table's
     * axis value (manifold pressure in kPa, or throttle percent when [axisPid] is
     * `0x11`), converted to milliseconds and increased by the factory dead time.
     * Inputs are clamped to the axes; the result is always finite. Engine stopped
     * (rpm <= 0) means nothing is being injected, so it reads 0.0 — the clamp to the
     * lowest row would otherwise report a pulse width that does not exist.
     */
    fun pulseMs(rpm: Double, mapKpa: Double): Double {
        if (rpm <= 0.0) return 0.0
        val (r0, r1, rt) = cell(rpmAxis, rpm)
        val (m0, m1, mt) = cell(mapAxis, mapKpa)
        val v00 = iapUs[r0 * mapAxis.size + m0]
        val v01 = iapUs[r0 * mapAxis.size + m1]
        val v10 = iapUs[r1 * mapAxis.size + m0]
        val v11 = iapUs[r1 * mapAxis.size + m1]
        val top = v00 + (v01 - v00) * mt
        val bottom = v10 + (v11 - v10) * mt
        return (top + (bottom - top) * rt) / 1000.0 + deadTimeMs
    }

    /** Bracketing indices of [axis] for [v] plus the interpolation fraction, clamped to 0..1. */
    private fun cell(axis: IntArray, v: Double): Triple<Int, Int, Double> {
        val hi = (1 until axis.size).firstOrNull { axis[it] > v } ?: (axis.size - 1)
        val lo = (hi - 1).coerceAtLeast(0)
        val span = axis[hi] - axis[lo]
        val t = if (span == 0) 0.0 else ((v - axis[lo]) / span).coerceIn(0.0, 1.0)
        return Triple(lo, hi, t)
    }
}
