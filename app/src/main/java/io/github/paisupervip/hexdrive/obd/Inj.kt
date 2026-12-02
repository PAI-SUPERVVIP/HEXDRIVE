package io.github.paisupervip.hexdrive.obd

/**
 * Injector pulse width derived from the factory IAP fuel table (see
 * [Pcx150FuelTable]): bilinear lookup of [IAP_US] by RPM and manifold pressure,
 * converted to milliseconds and increased by the factory dead time. Inputs are
 * clamped to the axes; the result is always finite.
 */
fun injMs(rpm: Double, mapKpa: Double): Double {
    val (r0, r1, rt) = cell(RPM_AXIS, rpm)
    val (m0, m1, mt) = cell(MAP_AXIS, mapKpa)
    val v00 = IAP_US[r0 * MAP_AXIS.size + m0]
    val v01 = IAP_US[r0 * MAP_AXIS.size + m1]
    val v10 = IAP_US[r1 * MAP_AXIS.size + m0]
    val v11 = IAP_US[r1 * MAP_AXIS.size + m1]
    val top = v00 + (v01 - v00) * mt
    val bottom = v10 + (v11 - v10) * mt
    return (top + (bottom - top) * rt) / 1000.0 + DEAD_TIME_MS
}

/** Bracketing indices of [axis] for [v] plus the interpolation fraction, clamped to 0..1. */
private fun cell(axis: IntArray, v: Double): Triple<Int, Int, Double> {
    val hi = (1 until axis.size).firstOrNull { axis[it] > v } ?: (axis.size - 1)
    val lo = (hi - 1).coerceAtLeast(0)
    val span = axis[hi] - axis[lo]
    val t = if (span == 0) 0.0 else ((v - axis[lo]) / span).coerceIn(0.0, 1.0)
    return Triple(lo, hi, t)
}
