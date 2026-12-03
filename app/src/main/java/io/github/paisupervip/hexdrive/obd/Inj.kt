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

/**
 * The factory idle rows: 900–1700 rpm, where the table is MAP-flat (manifold pressure does not
 * move the number). One contiguous band from the lowest row up, so a real CVT idle anywhere in
 * there is covered; 0 rpm is a stopped engine and 1701+ is where MAP starts mattering.
 */
const val IDLE_RPM_MIN = 900.0

const val IDLE_RPM_MAX = 1700.0

fun inIdleWindow(rpm: Double): Boolean = rpm in IDLE_RPM_MIN..IDLE_RPM_MAX

/** Sentinel cell id for the INJ gauge tile. Not a J1979 PID: never watched, never recorded. */
const val INJ_SLOT = -1

/**
 * A synthetic [Pid] so the INJ readout renders as an ordinary gauge tile. The arc tops out at
 * 3 ms — the factory idle band is 2.1–2.3 ms — and [decode] is never called, since this id is
 * never polled.
 */
val INJ_PID = Pid(INJ_SLOT, "เวลาฉีดน้ำมัน", "ms", 0.0, 3.0) { Reading(null, "—") }

/** One computed INJ value: [ms] plus whether the engine was inside the idle window. */
data class InjReading(val ms: Double, val atIdle: Boolean)

/** Computes INJ from a sweep row's RPM (`0x0C`) and MAP (`0x0B`); null when either is missing. */
fun injFrom(row: Map<Int, Reading>): InjReading? {
    val rpm = row[0x0C]?.value ?: return null
    val map = row[0x0B]?.value ?: return null
    return InjReading(injMs(rpm, map), inIdleWindow(rpm))
}

/** A fuel table the app can compute INJ from. */
data class InjModel(val id: String, val label: String)

val PCX150_K97F = InjModel("pcx150", PCX150_LABEL)

/** Whether INJ can be shown, and why: [Active] with the table, [Unmatched] opens the picker, [Off] shows nothing yet. */
sealed interface InjState {
    data class Active(val model: InjModel) : InjState
    data object Unmatched : InjState
    data object Off : InjState
}

/**
 * Resolves the INJ state from the stored user [override] (`null` = auto, `"off"` = never,
 * otherwise a model id), the calibration ID read after probing, and whether that read has
 * happened ([read] — until it has, nothing is shown, so no picker hint flashes early).
 */
fun resolveInj(override: String?, calId: String?, read: Boolean): InjState = when {
    override == "off" -> InjState.Unmatched // no row, but the picker stays reachable
    override != null -> MODELS[override]?.let { InjState.Active(it) } ?: auto(calId, read)
    else -> auto(calId, read)
}

private fun auto(calId: String?, read: Boolean): InjState = when {
    !read -> InjState.Off
    calId?.take(CAL_ID_PREFIX.length) == CAL_ID_PREFIX -> InjState.Active(PCX150_K97F)
    else -> InjState.Unmatched
}

private val MODELS = mapOf(PCX150_K97F.id to PCX150_K97F)
