package io.github.paisupervip.hexdrive.obd

/**
 * Injector pulse width derived from the factory IAP fuel table (see
 * [Pcx150FuelTable]): bilinear lookup of [IAP_US] by RPM and manifold pressure,
 * converted to milliseconds and increased by the factory dead time. Inputs are
 * clamped to the axes; the result is always finite.
 */
fun injMs(rpm: Double, mapKpa: Double): Double {
    // Engine stopped: rpm 0 means nothing is being injected. The table's clamp to its lowest
    // row would otherwise report a pulse width that does not exist.
    if (rpm <= 0.0) return 0.0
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

/** Sentinel cell id for the INJ gauge tile. Not a J1979 PID: never watched, never recorded. */
const val INJ_SLOT = -1

/**
 * A synthetic [Pid] so the INJ readout renders as an ordinary gauge tile. The arc tops out at
 * 3 ms — the factory idle band is 2.1–2.3 ms — and larger values simply fill the arc; [decode]
 * is never called, since this id is never polled.
 */
val INJ_PID = Pid(INJ_SLOT, "เวลาฉีดน้ำมัน", "ms", 0.0, 3.0) { Reading(null, "—") }

/** One computed INJ value. Shown at every rpm: the screen no longer filters it to idle. */
data class InjReading(val ms: Double)

/** Computes INJ from a sweep row's RPM (`0x0C`) and MAP (`0x0B`); null when either is missing. */
fun injFrom(row: Map<Int, Reading>): InjReading? {
    val rpm = row[0x0C]?.value ?: return null
    val map = row[0x0B]?.value ?: return null
    return InjReading(injMs(rpm, map))
}

/**
 * A fuel table the app can compute INJ from. [calPrefix] is the head of the calibration id
 * (`$0904`) that identifies the car the table belongs to, so auto-detection walks the whole
 * registry instead of hardcoding one prefix: adding a model is one line here plus its table file.
 */
data class InjModel(val id: String, val label: String, val calPrefix: String)

val PCX150_K97F = InjModel("pcx150", PCX150_LABEL, CAL_ID_PREFIX)

/** Every table the app ships, in the order the picker offers them. */
val INJ_MODELS: List<InjModel> = listOf(PCX150_K97F)

/** Menu wording, shared by the picker and the top bar so the two can never drift apart. */
const val INJ_AUTO_LABEL = "ตรวจจับอัตโนมัติ"

const val INJ_OFF_LABEL = "ปิดการแสดงค่า INJ"

const val INJ_NO_MATCH_LABEL = "ยังไม่ตรวจพบ"

/** The picker's entries: auto, then every registered model, then off. */
fun injChoices(): List<Pair<String?, String>> =
    listOf<Pair<String?, String>>(null to INJ_AUTO_LABEL) +
        INJ_MODELS.map { it.id to it.label } +
        listOf<Pair<String?, String>>("off" to INJ_OFF_LABEL)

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
    else -> INJ_MODELS.firstOrNull { calId?.take(it.calPrefix.length) == it.calPrefix }
        ?.let { InjState.Active(it) } ?: InjState.Unmatched
}

private val MODELS: Map<String, InjModel> = INJ_MODELS.associateBy { it.id }

/**
 * What the top bar shows for the current choice: the model name whether auto detected it or the
 * user picked it, [INJ_OFF_LABEL] when it was turned off, and [INJ_NO_MATCH_LABEL] when auto has
 * nothing to report yet. An unknown override falls back to whatever auto would say, because
 * [resolveInj] treats it the same way.
 */
fun injSelectionLabel(state: InjState, override: String?): String = when {
    override == "off" -> INJ_OFF_LABEL
    state is InjState.Active -> state.model.label
    else -> INJ_NO_MATCH_LABEL
}
