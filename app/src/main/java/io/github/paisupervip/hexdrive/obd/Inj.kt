package io.github.paisupervip.hexdrive.obd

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

/**
 * Computes INJ from a sweep row's RPM (`0x0C`) and MAP (`0x0B`) using [model]'s factory
 * table; null when either reading is missing. The model matters: the same row yields a
 * different pulse width on each table, so the screen and the CSV must agree on which
 * calibration is in force.
 */
fun injFrom(row: Map<Int, Reading>, model: InjModel): InjReading? {
    val rpm = row[0x0C]?.value ?: return null
    val map = row[0x0B]?.value ?: return null
    return InjReading(model.table.pulseMs(rpm, map))
}

/**
 * A fuel table the app can compute INJ from. [calPrefix] is the head of the calibration id
 * (`$0904`) that identifies the car the table belongs to, so auto-detection walks the whole
 * registry instead of hardcoding one prefix: adding a model is one line here plus its table file.
 */
data class InjModel(val id: String, val label: String, val calPrefix: String, val table: FuelTable)

val PCX150_K97F = InjModel("pcx150", "PCX150 2020 (K97F-T01)", "010299", PCX150_K97F_TABLE)

val PCX150_K36F = InjModel("pcx150-k36f", "PCX150 (K36F-T01)", "010199", PCX150_K36F_TABLE)

val PCX150_K36S = InjModel("pcx150-k36s", "PCX150 (K36S-T31)", "010218", PCX150_K36S_TABLE)

/** Every table the app ships, in the order the picker offers them. */
val INJ_MODELS: List<InjModel> = listOf(PCX150_K97F, PCX150_K36F, PCX150_K36S)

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
